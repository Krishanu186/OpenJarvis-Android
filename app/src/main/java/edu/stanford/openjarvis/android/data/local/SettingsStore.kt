package edu.stanford.openjarvis.android.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import edu.stanford.openjarvis.android.data.model.AppSettings
import edu.stanford.openjarvis.android.data.model.FontSizeMode
import edu.stanford.openjarvis.android.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "openjarvis_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val API_URL = stringPreferencesKey("api_url")
        val API_KEY = stringPreferencesKey("api_key")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val DEFAULT_MODEL = stringPreferencesKey("default_model")
        val DEFAULT_AGENT = stringPreferencesKey("default_agent")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
        val SPEECH_ENABLED = booleanPreferencesKey("speech_enabled")
        val VOICE_OUTPUT_ENABLED = booleanPreferencesKey("voice_output_enabled")
        val VOICE_AUTOPLAY = booleanPreferencesKey("voice_autoplay")
        val TIME_ZONE = stringPreferencesKey("time_zone")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val MEMORY_BACKEND = stringPreferencesKey("memory_backend")
        val MEMORY_TOP_K = intPreferencesKey("memory_top_k")
        val MEMORY_MIN_SCORE = floatPreferencesKey("memory_min_score")
        val MEMORY_MAX_TOKENS = intPreferencesKey("memory_max_tokens")
        val OPT_IN_ENABLED = booleanPreferencesKey("opt_in_enabled")
        val OPT_IN_NAME = stringPreferencesKey("opt_in_name")
        val OPT_IN_EMAIL = stringPreferencesKey("opt_in_email")
        val OPT_IN_ANON_ID = stringPreferencesKey("opt_in_anon_id")
        val OPT_IN_SEEN = booleanPreferencesKey("opt_in_seen")
        val ACTIVE_CONVERSATION_ID = stringPreferencesKey("active_conversation_id")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val theme = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        val fontSize = runCatching {
            FontSizeMode.valueOf(prefs[Keys.FONT_SIZE] ?: FontSizeMode.DEFAULT.name)
        }.getOrDefault(FontSizeMode.DEFAULT)

        AppSettings(
            theme = theme,
            apiUrl = prefs[Keys.API_URL] ?: "http://10.0.2.2:8000",
            apiKey = prefs[Keys.API_KEY] ?: "",
            fontSize = fontSize,
            defaultModel = prefs[Keys.DEFAULT_MODEL] ?: "",
            defaultAgent = prefs[Keys.DEFAULT_AGENT] ?: "",
            temperature = prefs[Keys.TEMPERATURE] ?: 0.7f,
            maxTokens = prefs[Keys.MAX_TOKENS] ?: 4096,
            speechEnabled = prefs[Keys.SPEECH_ENABLED] ?: true,
            voiceOutputEnabled = prefs[Keys.VOICE_OUTPUT_ENABLED] ?: true,
            voiceAutoplay = prefs[Keys.VOICE_AUTOPLAY] ?: false,
            timeZone = prefs[Keys.TIME_ZONE] ?: "",
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            memoryBackend = prefs[Keys.MEMORY_BACKEND] ?: "sqlite",
            memoryTopK = prefs[Keys.MEMORY_TOP_K] ?: 5,
            memoryMinScore = prefs[Keys.MEMORY_MIN_SCORE] ?: 0.3f,
            memoryMaxTokens = prefs[Keys.MEMORY_MAX_TOKENS] ?: 2048,
            optInEnabled = prefs[Keys.OPT_IN_ENABLED] ?: false,
            optInDisplayName = prefs[Keys.OPT_IN_NAME] ?: "",
            optInEmail = prefs[Keys.OPT_IN_EMAIL] ?: "",
            optInAnonId = prefs[Keys.OPT_IN_ANON_ID] ?: UUID.randomUUID().toString(),
            optInModalSeen = prefs[Keys.OPT_IN_SEEN] ?: false,
        )
    }

    val activeConversationIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_CONVERSATION_ID]
    }

    suspend fun setActiveConversationId(id: String?) {
        context.dataStore.edit { prefs ->
            if (id == null) prefs.remove(Keys.ACTIVE_CONVERSATION_ID)
            else prefs[Keys.ACTIVE_CONVERSATION_ID] = id
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME] = settings.theme.name
            prefs[Keys.API_URL] = settings.apiUrl
            prefs[Keys.API_KEY] = settings.apiKey
            prefs[Keys.FONT_SIZE] = settings.fontSize.name
            prefs[Keys.DEFAULT_MODEL] = settings.defaultModel
            prefs[Keys.DEFAULT_AGENT] = settings.defaultAgent
            prefs[Keys.TEMPERATURE] = settings.temperature
            prefs[Keys.MAX_TOKENS] = settings.maxTokens
            prefs[Keys.SPEECH_ENABLED] = settings.speechEnabled
            prefs[Keys.VOICE_OUTPUT_ENABLED] = settings.voiceOutputEnabled
            prefs[Keys.VOICE_AUTOPLAY] = settings.voiceAutoplay
            prefs[Keys.TIME_ZONE] = settings.timeZone
            prefs[Keys.MEMORY_ENABLED] = settings.memoryEnabled
            prefs[Keys.MEMORY_BACKEND] = settings.memoryBackend
            prefs[Keys.MEMORY_TOP_K] = settings.memoryTopK
            prefs[Keys.MEMORY_MIN_SCORE] = settings.memoryMinScore
            prefs[Keys.MEMORY_MAX_TOKENS] = settings.memoryMaxTokens
            prefs[Keys.OPT_IN_ENABLED] = settings.optInEnabled
            prefs[Keys.OPT_IN_NAME] = settings.optInDisplayName
            prefs[Keys.OPT_IN_EMAIL] = settings.optInEmail
            if (settings.optInAnonId.isNotBlank()) {
                prefs[Keys.OPT_IN_ANON_ID] = settings.optInAnonId
            }
            prefs[Keys.OPT_IN_SEEN] = settings.optInModalSeen
        }
    }
}
