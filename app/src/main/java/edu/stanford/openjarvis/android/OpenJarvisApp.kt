package edu.stanford.openjarvis.android

import android.app.Application
import edu.stanford.openjarvis.android.data.local.OpenJarvisDatabase
import edu.stanford.openjarvis.android.data.local.SettingsStore
import edu.stanford.openjarvis.android.data.remote.OpenJarvisApiClient
import edu.stanford.openjarvis.android.data.repository.OpenJarvisRepository

class OpenJarvisApp : Application() {
    lateinit var repository: OpenJarvisRepository
        private set

    @Volatile
    var currentApiUrl: String = "http://10.0.2.2:8000"
    @Volatile
    var currentApiKey: String = ""
    @Volatile
    var currentTimeZone: String = ""

    override fun onCreate() {
        super.onCreate()
        val database = OpenJarvisDatabase.getInstance(this)
        val settingsStore = SettingsStore(this)
        val apiClient = OpenJarvisApiClient(
            baseUrlProvider = { currentApiUrl },
            apiKeyProvider = { currentApiKey },
            timeZoneProvider = { currentTimeZone },
        )
        repository = OpenJarvisRepository(
            conversationDao = database.conversationDao(),
            settingsStore = settingsStore,
            api = apiClient,
        )
    }
}
