package edu.stanford.openjarvis.android.data.repository

import edu.stanford.openjarvis.android.data.local.ConversationDao
import edu.stanford.openjarvis.android.data.local.ConversationEntity
import edu.stanford.openjarvis.android.data.local.SettingsStore
import edu.stanford.openjarvis.android.data.model.AppSettings
import edu.stanford.openjarvis.android.data.model.ChatMessage
import edu.stanford.openjarvis.android.data.model.Conversation
import edu.stanford.openjarvis.android.data.model.ConversationExportBundle
import edu.stanford.openjarvis.android.data.remote.OpenJarvisApiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class OpenJarvisRepository(
    private val conversationDao: ConversationDao,
    val settingsStore: SettingsStore,
    val api: OpenJarvisApiClient,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val messageListSerializer = ListSerializer(ChatMessage.serializer())

    val conversationsFlow: Flow<List<Conversation>> = conversationDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    val activeConversationIdFlow: Flow<String?> = settingsStore.activeConversationIdFlow

    suspend fun saveSettings(settings: AppSettings) {
        settingsStore.saveSettings(settings)
    }

    suspend fun setActiveConversationId(id: String?) {
        settingsStore.setActiveConversationId(id)
    }

    suspend fun upsertConversation(conversation: Conversation) {
        conversationDao.upsert(conversation.toEntity())
    }

    suspend fun deleteConversation(id: String) {
        conversationDao.deleteById(id)
    }

    suspend fun clearAllConversations() {
        conversationDao.deleteAll()
        settingsStore.setActiveConversationId(null)
    }

    suspend fun exportConversationsJson(activeId: String?): String {
        val list = conversationDao.getAll().map { it.toDomain() }
        val bundle = ConversationExportBundle(
            version = 1,
            conversations = list.associateBy { it.id },
            activeId = activeId,
        )
        return json.encodeToString(ConversationExportBundle.serializer(), bundle)
    }

    suspend fun importConversationsJson(raw: String): Int {
        val bundle = json.decodeFromString(ConversationExportBundle.serializer(), raw)
        val entities = bundle.conversations.values.map { it.toEntity() }
        conversationDao.upsertAll(entities)
        return entities.size
    }

    private fun ConversationEntity.toDomain(): Conversation {
        val messages = runCatching {
            json.decodeFromString(messageListSerializer, messagesJson)
        }.getOrDefault(emptyList())
        return Conversation(
            id = id,
            title = title,
            createdAt = createdAt,
            updatedAt = updatedAt,
            model = model,
            messages = messages,
        )
    }

    private fun Conversation.toEntity(): ConversationEntity {
        return ConversationEntity(
            id = id,
            title = title,
            createdAt = createdAt,
            updatedAt = updatedAt,
            model = model,
            messagesJson = json.encodeToString(messageListSerializer, messages),
        )
    }
}
