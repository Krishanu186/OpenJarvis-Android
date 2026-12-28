package edu.stanford.openjarvis.android.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import edu.stanford.openjarvis.android.data.local.SecureTokenStore
import edu.stanford.openjarvis.android.data.model.GoogleTokenBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Official Google OAuth 2.0 Authorization Code + PKCE (RFC 8252 loopback) client.
 * Requests only the minimal scopes required for identity + Gmail integration.
 * Never asks for or stores a Google password.
 */
class GoogleAuthManager(
    private val context: Context,
    private val tokenStore: SecureTokenStore,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeServer: ServerSocket? = null

    fun currentBundle(): GoogleTokenBundle = tokenStore.load()

    fun cancelPendingSignIn() {
        runCatching { activeServer?.close() }
        activeServer = null
    }

    suspend fun signInWithGoogle(
        clientId: String,
        optionalClientSecret: String = "",
    ): GoogleTokenBundle = withContext(Dispatchers.IO) {
        val cleanClientId = clientId.trim()
        require(cleanClientId.isNotBlank()) { "Enter your Google OAuth 2.0 Client ID first." }
        require(cleanClientId.contains(".apps.googleusercontent.com")) {
            "Client ID should end with .apps.googleusercontent.com"
        }

        cancelPendingSignIn()

        val codeVerifier = generateCodeVerifier()
        val codeChallenge = generateCodeChallenge(codeVerifier)
        val state = generateState()

        val serverSocket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        serverSocket.soTimeout = 180_000 // 3-minute login window
        activeServer = serverSocket
        val port = serverSocket.localPort
        val redirectUri = "http://127.0.0.1:$port/oauth2redirect"

        val authUrl = buildString {
            append("https://accounts.google.com/o/oauth2/v2/auth")
            append("?client_id=").append(enc(cleanClientId))
            append("&redirect_uri=").append(enc(redirectUri))
            append("&response_type=code")
            append("&scope=").append(enc(REQUIRED_SCOPES))
            append("&code_challenge=").append(enc(codeChallenge))
            append("&code_challenge_method=S256")
            append("&state=").append(enc(state))
            append("&access_type=offline")
            append("&prompt=consent")
        }

        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }

        val callbackParams = try {
            waitForLoopbackCallback(serverSocket)
        } finally {
            runCatching { serverSocket.close() }
            if (activeServer === serverSocket) activeServer = null
        }

        val errorParam = callbackParams["error"]
        if (!errorParam.isNullOrBlank()) {
            throw IOException("Google sign-in cancelled or denied: $errorParam")
        }
        val returnedState = callbackParams["state"]
        if (returnedState != state) {
            throw IOException("OAuth state mismatch — sign-in aborted for security.")
        }
        val code = callbackParams["code"] ?: throw IOException("No authorization code received from Google.")

        val exchanged = exchangeAuthCode(
            code = code,
            codeVerifier = codeVerifier,
            redirectUri = redirectUri,
            clientId = cleanClientId,
            optionalClientSecret = optionalClientSecret.trim(),
        )

        val profile = fetchUserInfo(exchanged.accessToken)
        val bundle = exchanged.copy(
            email = profile.first,
            displayName = profile.second,
            clientId = cleanClientId,
            optionalClientSecret = optionalClientSecret.trim(),
        )
        tokenStore.save(bundle)
        bundle
    }

    suspend fun getValidAccessToken(): String = withContext(Dispatchers.IO) {
        val bundle = tokenStore.load()
        if (!bundle.isConnected) throw IOException("Google account is not connected.")
        if (bundle.accessToken.isNotBlank() && !bundle.isAccessTokenExpired) {
            return@withContext bundle.accessToken
        }
        if (bundle.refreshToken.isBlank()) {
            throw IOException("Google session expired. Please reconnect your account.")
        }
        val refreshed = refreshAccessToken(bundle)
        tokenStore.save(refreshed)
        refreshed.accessToken
    }

    suspend fun disconnect(): Unit = withContext(Dispatchers.IO) {
        val bundle = tokenStore.load()
        val tokenToRevoke = bundle.refreshToken.ifBlank { bundle.accessToken }
        if (tokenToRevoke.isNotBlank()) {
            runCatching {
                val form = FormBody.Builder().add("token", tokenToRevoke).build()
                val req = Request.Builder()
                    .url("https://oauth2.googleapis.com/revoke")
                    .post(form)
                    .build()
                client.newCall(req).execute().use { /* best-effort revoke */ }
            }
        }
        tokenStore.clear()
    }

    private fun exchangeAuthCode(
        code: String,
        codeVerifier: String,
        redirectUri: String,
        clientId: String,
        optionalClientSecret: String,
    ): GoogleTokenBundle {
        val formBuilder = FormBody.Builder()
            .add("code", code)
            .add("client_id", clientId)
            .add("redirect_uri", redirectUri)
            .add("grant_type", "authorization_code")
            .add("code_verifier", codeVerifier)
        if (optionalClientSecret.isNotBlank()) {
            formBuilder.add("client_secret", optionalClientSecret)
        }
        val req = Request.Builder()
            .url("https://oauth2.googleapis.com/token")
            .post(formBuilder.build())
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = extractOAuthError(body)
                throw IOException("Token exchange failed (HTTP ${resp.code}): $msg")
            }
            val obj = json.parseToJsonElement(body).jsonObject
            val accessToken = obj["access_token"]?.jsonPrimitive?.content.orEmpty()
            val refreshToken = obj["refresh_token"]?.jsonPrimitive?.content.orEmpty()
            val expiresIn = obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
            val scope = obj["scope"]?.jsonPrimitive?.content.orEmpty()
            return GoogleTokenBundle(
                accessToken = accessToken,
                refreshToken = refreshToken,
                expiresAtEpochMs = System.currentTimeMillis() + expiresIn * 1000L,
                scope = scope,
            )
        }
    }

    private fun refreshAccessToken(bundle: GoogleTokenBundle): GoogleTokenBundle {
        val formBuilder = FormBody.Builder()
            .add("refresh_token", bundle.refreshToken)
            .add("client_id", bundle.clientId)
            .add("grant_type", "refresh_token")
        if (bundle.optionalClientSecret.isNotBlank()) {
            formBuilder.add("client_secret", bundle.optionalClientSecret)
        }
        val req = Request.Builder()
            .url("https://oauth2.googleapis.com/token")
            .post(formBuilder.build())
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException("Session refresh failed (HTTP ${resp.code}): ${extractOAuthError(body)}")
            }
            val obj = json.parseToJsonElement(body).jsonObject
            val newAccess = obj["access_token"]?.jsonPrimitive?.content.orEmpty()
            val expiresIn = obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
            return bundle.copy(
                accessToken = newAccess,
                expiresAtEpochMs = System.currentTimeMillis() + expiresIn * 1000L,
            )
        }
    }

    private fun fetchUserInfo(accessToken: String): Pair<String, String> {
        val req = Request.Builder()
            .url("https://openidconnect.googleapis.com/v1/userinfo")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Could not read Google account profile (HTTP ${resp.code}).")
            val obj = json.parseToJsonElement(body).jsonObject
            val email = obj["email"]?.jsonPrimitive?.content.orEmpty()
            val name = obj["name"]?.jsonPrimitive?.content ?: email.substringBefore('@')
            return email to name
        }
    }

    private fun waitForLoopbackCallback(serverSocket: ServerSocket): Map<String, String> {
        serverSocket.accept().use { socket ->
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine().orEmpty()
            val query = requestLine.substringAfter("?", "").substringBefore(" ")
            val params = parseQueryString(query)
            val ok = params.containsKey("code")
            val html = if (ok) {
                "<html><body style='font-family:sans-serif;text-align:center;padding:40px;background:#0a0a0b;color:#ededef;'>" +
                    "<h2 style='color:#22d3ee;'>Connected to OpenJarvis</h2>" +
                    "<p>You can close this tab and return to the app.</p></body></html>"
            } else {
                "<html><body style='font-family:sans-serif;text-align:center;padding:40px;background:#0a0a0b;color:#ededef;'>" +
                    "<h2 style='color:#ff6b6b;'>Sign-in Incomplete</h2>" +
                    "<p>Return to OpenJarvis to retry.</p></body></html>"
            }
            val bytes = html.toByteArray(Charsets.UTF_8)
            val response = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
            socket.getOutputStream().apply {
                write(response.toByteArray(Charsets.UTF_8))
                write(bytes)
                flush()
            }
            return params
        }
    }

    private fun extractOAuthError(body: String): String = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        obj["error_description"]?.jsonPrimitive?.content
            ?: obj["error"]?.jsonPrimitive?.content
            ?: body.take(200)
    }.getOrDefault(body.take(200))

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    companion object {
        const val REQUIRED_SCOPES = "openid email profile https://www.googleapis.com/auth/gmail.modify"

        fun generateCodeVerifier(): String {
            val bytes = ByteArray(32)
            SecureRandom().nextBytes(bytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        fun generateCodeChallenge(verifier: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
        }

        fun generateState(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        fun parseQueryString(query: String): Map<String, String> {
            if (query.isBlank()) return emptyMap()
            return query.split("&").mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                k to v
            }.toMap()
        }
    }
}
