package com.example.data

import com.example.data.local.FreeAILolDatabase
import com.example.data.model.AppSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.CuratedCatalog
import com.example.data.model.GatewayMode
import com.example.data.model.ModelItem
import com.example.data.model.ProbeResult
import com.example.data.network.CatalogSyncResult
import com.example.data.network.ChatCompletionResult
import com.example.data.network.GatewayClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FreeAILolRepository(
  private val db: FreeAILolDatabase,
  private val client: GatewayClient = GatewayClient(),
) {
  private val modelDao = db.modelDao()
  private val chatDao = db.chatDao()
  private val settingsDao = db.settingsDao()

  val models: Flow<List<ModelItem>> = modelDao.observeAll()
  val sessions: Flow<List<ChatSession>> = chatDao.observeSessions()
  val settings: Flow<AppSettings> = settingsDao.observe().map { it ?: AppSettings() }

  fun observeMessages(sessionId: String): Flow<List<ChatMessage>> =
    chatDao.observeMessages(sessionId)

  suspend fun ensureSeeded() {
    val currentSettings = settingsDao.get()
    if (currentSettings == null) {
      settingsDao.upsert(AppSettings())
    }
    if (modelDao.count() == 0) {
      val providerId = currentSettings?.customProviderId ?: "kilo-free"
      modelDao.insertAllIgnore(CuratedCatalog.defaultModels(providerId))
    }
  }

  suspend fun updateSettings(transform: (AppSettings) -> AppSettings): AppSettings {
    val current = settingsDao.get() ?: AppSettings()
    val updated = transform(current).copy(id = 1)
    settingsDao.upsert(updated)
    return updated
  }

  suspend fun setModelEnabled(modelId: String, enabled: Boolean) {
    modelDao.setEnabled(modelId, enabled)
  }

  suspend fun setModelFavorite(modelId: String, favorite: Boolean) {
    modelDao.setFavorite(modelId, favorite)
  }

  suspend fun upsertModel(model: ModelItem) {
    modelDao.upsert(model)
  }

  suspend fun deleteModel(modelId: String) {
    modelDao.deleteById(modelId)
  }

  suspend fun syncLiveKiloModels(): Result<CatalogSyncResult> {
    val current = settingsDao.get() ?: AppSettings()
    val result = client.fetchKiloLiveModels(current.customProviderId)
    result.onSuccess { sync ->
      // Keep user favorites/enabled toggles intact for already existing items
      sync.addedOrUpdated.forEach { item ->
        val existing = modelDao.getById(item.id)
        if (existing == null) {
          modelDao.upsert(item)
        } else {
          modelDao.upsert(
            existing.copy(
              displayName = item.displayName,
              contextLimit = item.contextLimit,
              outputLimit = item.outputLimit,
              supportsVision = item.supportsVision || existing.supportsVision,
              isFree = item.isFree,
              description = item.description.ifBlank { existing.description },
            )
          )
        }
      }
    }
    return result
  }

  suspend fun createNewSession(modelId: String): ChatSession {
    val session =
      ChatSession(
        id = UUID.randomUUID().toString(),
        title = "New Chat",
        modelId = modelId,
      )
    chatDao.upsertSession(session)
    return session
  }

  suspend fun deleteSession(sessionId: String) {
    chatDao.clearMessages(sessionId)
    chatDao.deleteSession(sessionId)
  }

  suspend fun clearSessionMessages(sessionId: String) {
    chatDao.clearMessages(sessionId)
  }

  suspend fun sendMessage(
    sessionId: String,
    sessionTitleCurrent: String,
    userText: String,
  ): Result<ChatCompletionResult> {
    val settings = settingsDao.get() ?: AppSettings()
    val history = chatDao.getValidMessages(sessionId)
    val selectedModel = settings.activeModelId
    val resolvedModel = settings.resolvedModelIdForChat(selectedModel)

    val now = System.currentTimeMillis()
    val userMsg =
      ChatMessage(
        id = UUID.randomUUID().toString(),
        sessionId = sessionId,
        role = "user",
        content = userText,
        modelId = selectedModel,
        createdAt = now,
      )
    chatDao.insertMessage(userMsg)

    val newTitle =
      if (sessionTitleCurrent == "New Chat" || sessionTitleCurrent.isBlank()) {
        userText.trim().replace('\n', ' ').take(40)
      } else {
        sessionTitleCurrent
      }
    chatDao.updateSessionMeta(sessionId, newTitle, selectedModel, now)

    val result =
      client.sendChatCompletion(
        baseUrl = settings.effectiveChatBaseUrl(),
        apiKey = settings.effectiveChatApiKey(),
        modelId = resolvedModel,
        systemPrompt = settings.systemPrompt,
        history = history,
        userPrompt = userText,
        tryAnthropicFallback = settings.gatewayModeEnum == GatewayMode.FCC_LOCAL,
      )

    result.fold(
      onSuccess = { reply ->
        chatDao.insertMessage(
          ChatMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = "assistant",
            content = reply.reply,
            modelId = reply.resolvedModel,
            latencyMs = reply.latencyMs,
            createdAt = System.currentTimeMillis(),
            isError = false,
          )
        )
        chatDao.updateSessionMeta(sessionId, newTitle, selectedModel, System.currentTimeMillis())
      },
      onFailure = { err ->
        chatDao.insertMessage(
          ChatMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = "assistant",
            content = err.message ?: "Request failed. Check your connection or gateway settings.",
            modelId = resolvedModel,
            createdAt = System.currentTimeMillis(),
            isError = true,
          )
        )
      },
    )

    return result
  }

  suspend fun checkFccHealth(): ProbeResult {
    val s = settingsDao.get() ?: AppSettings()
    return client.checkFccHealth(s.fccBaseUrl)
  }

  suspend fun createFccKiloProvider(): ProbeResult {
    val s = settingsDao.get() ?: AppSettings()
    val res = client.createFccKiloProvider(s.fccBaseUrl, s.customProviderName)
    if (res.success && !res.discoveredProviderId.isNullOrBlank()) {
      updateSettings { it.copy(customProviderId = res.discoveredProviderId) }
    }
    return res
  }

  suspend fun setFccDefaultModel(): ProbeResult {
    val s = settingsDao.get() ?: AppSettings()
    return client.setFccDefaultModel(s.fccBaseUrl, s.customProviderId)
  }

  suspend fun verifyFccMessages(): ProbeResult {
    val s = settingsDao.get() ?: AppSettings()
    return client.verifyFccMessages(s.fccBaseUrl, s.customProviderId)
  }

  suspend fun pingKiloDirect(): ProbeResult = client.pingKiloDirect()
}
