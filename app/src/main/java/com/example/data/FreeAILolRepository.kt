package com.example.data

import com.example.data.local.BackupManager
import com.example.data.local.FreeAILolDatabase
import com.example.data.local.ParsedBackup
import com.example.data.model.AiPreferences
import com.example.data.model.AppSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.CuratedCatalog
import com.example.data.model.GatewayMode
import com.example.data.model.ModelItem
import com.example.data.model.ProbeResult
import com.example.data.model.WorkflowItem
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
  private val aiPrefsDao = db.aiPreferencesDao()
  private val workflowDao = db.workflowDao()

  val models: Flow<List<ModelItem>> = modelDao.observeAll()
  val sessions: Flow<List<ChatSession>> = chatDao.observeSessions()
  val settings: Flow<AppSettings> = settingsDao.observe().map { it ?: AppSettings() }
  val aiPreferences: Flow<AiPreferences> = aiPrefsDao.observe().map { it ?: AiPreferences() }
  val workflows: Flow<List<WorkflowItem>> = workflowDao.observeAll()

  fun observeMessages(sessionId: String): Flow<List<ChatMessage>> =
    chatDao.observeMessages(sessionId)

  suspend fun ensureSeeded() {
    val currentSettings = settingsDao.get()
    if (currentSettings == null) {
      settingsDao.upsert(AppSettings(activeModelId = CuratedCatalog.CLAUDE_OPUS_55_ID))
    }
    if (aiPrefsDao.get() == null) {
      aiPrefsDao.upsert(AiPreferences())
    }
    if (modelDao.count() == 0) {
      val providerId = currentSettings?.customProviderId ?: "kilo-free"
      modelDao.insertAllIgnore(CuratedCatalog.defaultModels(providerId))
    }
    workflowDao.insertAllIgnore(CuratedCatalog.defaultWorkflows())
  }

  suspend fun updateSettings(transform: (AppSettings) -> AppSettings): AppSettings {
    val current = settingsDao.get() ?: AppSettings()
    val updated = transform(current).copy(id = 1)
    settingsDao.upsert(updated)
    return updated
  }

  suspend fun updateAiPreferences(transform: (AiPreferences) -> AiPreferences): AiPreferences {
    val current = aiPrefsDao.get() ?: AiPreferences()
    val updated = transform(current).copy(id = 1)
    aiPrefsDao.upsert(updated)
    return updated
  }

  suspend fun setModelEnabled(modelId: String, enabled: Boolean) {
    modelDao.setEnabled(modelId, enabled)
  }

  suspend fun enableOnlyModel(modelId: String) {
    modelDao.enableOnly(modelId)
    updateSettings { it.copy(activeModelId = modelId) }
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

  suspend fun upsertWorkflow(item: WorkflowItem) {
    workflowDao.upsert(item)
  }

  suspend fun deleteWorkflow(id: String) {
    workflowDao.deleteById(id)
  }

  suspend fun markWorkflowRun(id: String) {
    workflowDao.updateLastRun(id, System.currentTimeMillis())
  }

  suspend fun syncLiveKiloModels(): Result<CatalogSyncResult> {
    val current = settingsDao.get() ?: AppSettings()
    val result = client.fetchKiloLiveModels(current.customProviderId)
    result.onSuccess { sync ->
      sync.addedOrUpdated.forEach { item ->
        val existing = modelDao.getById(item.id)
        if (existing == null) {
          // Newly discovered models start OFF so Claude Opus 5.5 stays clean by default
          modelDao.upsert(item.copy(isEnabledInConfig = false, isFavorite = false))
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
    aiPromptOverride: String? = null,
    activeModelOverride: String? = null,
  ): Result<ChatCompletionResult> {
    val settings = settingsDao.get() ?: AppSettings()
    val aiPrefs = aiPrefsDao.get() ?: AiPreferences()
    val effectiveSystem = aiPrefs.buildSystemContext(settings.systemPrompt)
    val history = chatDao.getValidMessages(sessionId)
    val selectedModel = activeModelOverride ?: settings.activeModelId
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

    val promptToSend = aiPromptOverride ?: userText
    val result =
      client.sendChatCompletion(
        baseUrl = settings.effectiveChatBaseUrl(),
        apiKey = settings.effectiveChatApiKey(),
        modelId = resolvedModel,
        systemPrompt = effectiveSystem,
        history = history,
        userPrompt = promptToSend,
        tryAnthropicFallback = settings.gatewayModeEnum == GatewayMode.FCC_LOCAL,
        temperature = settings.temperature,
        maxTokens = settings.maxTokens,
        topP = settings.topP,
        historyWindow = settings.historyWindow,
      )

    result.fold(
      onSuccess = { reply ->
        val displayModel =
          when {
            reply.resolvedModel == selectedModel -> selectedModel
            selectedModel != resolvedModel -> "$selectedModel → ${reply.resolvedModel}"
            else -> reply.resolvedModel
          }
        val finalReply =
          if (reply.wasCutOff) {
            reply.reply + "\n\n// [Response cut off by max_tokens — tap Continue Code to finish]"
          } else {
            reply.reply
          }
        chatDao.insertMessage(
          ChatMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = "assistant",
            content = finalReply,
            modelId = displayModel,
            latencyMs = reply.latencyMs,
            createdAt = System.currentTimeMillis(),
            isError = false,
          )
        )
        chatDao.updateSessionMeta(sessionId, newTitle, selectedModel, System.currentTimeMillis())
      },
      onFailure = { err ->
        if (err is kotlinx.coroutines.CancellationException) throw err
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

  suspend fun runSinglePrompt(prompt: String): Result<ChatCompletionResult> {
    val settings = settingsDao.get() ?: AppSettings()
    val aiPrefs = aiPrefsDao.get() ?: AiPreferences()
    val effectiveSystem = aiPrefs.buildSystemContext(settings.systemPrompt)
    val resolvedModel = settings.resolvedModelIdForChat(settings.activeModelId)
    return client.sendChatCompletion(
      baseUrl = settings.effectiveChatBaseUrl(),
      apiKey = settings.effectiveChatApiKey(),
      modelId = resolvedModel,
      systemPrompt = effectiveSystem,
      history = emptyList(),
      userPrompt = prompt,
      tryAnthropicFallback = settings.gatewayModeEnum == GatewayMode.FCC_LOCAL,
      temperature = settings.temperature,
      maxTokens = settings.maxTokens,
      topP = settings.topP,
      historyWindow = 2,
    )
  }

  suspend fun exportFullBackupJson(): String {
    return BackupManager.encodeBackup(
      settings = settingsDao.get() ?: AppSettings(),
      aiPreferences = aiPrefsDao.get() ?: AiPreferences(),
      models = modelDao.getAllNow(),
      workflows = workflowDao.getAllNow(),
      sessions = chatDao.getAllSessionsNow(),
      messages = chatDao.getAllMessagesNow(),
    )
  }

  suspend fun restoreBackup(backup: ParsedBackup, replaceAll: Boolean) {
    if (replaceAll) {
      chatDao.deleteAllMessages()
      chatDao.deleteAllSessions()
      modelDao.deleteAll()
      workflowDao.deleteAll()
    }
    if (replaceAll || backup.settings != null) {
      backup.settings?.let { settingsDao.upsert(it.copy(id = 1)) }
    }
    if (replaceAll || backup.aiPreferences != null) {
      backup.aiPreferences?.let { aiPrefsDao.upsert(it.copy(id = 1)) }
    }
    if (backup.models.isNotEmpty()) {
      modelDao.upsertAll(backup.models)
    } else if (replaceAll) {
      modelDao.insertAllIgnore(CuratedCatalog.defaultModels())
    }
    if (backup.workflows.isNotEmpty()) {
      workflowDao.upsertAll(backup.workflows)
    } else if (replaceAll) {
      workflowDao.insertAllIgnore(CuratedCatalog.defaultWorkflows())
    }
    if (backup.sessions.isNotEmpty()) {
      chatDao.upsertSessions(backup.sessions)
    }
    if (backup.messages.isNotEmpty()) {
      chatDao.insertMessages(backup.messages)
    }
  }

  suspend fun wipeAllLocalData() {
    chatDao.deleteAllMessages()
    chatDao.deleteAllSessions()
    modelDao.deleteAll()
    workflowDao.deleteAll()
    aiPrefsDao.deleteAll()
    settingsDao.deleteAll()
    ensureSeeded()
  }

  suspend fun checkFccHealth(): ProbeResult =
    client.checkFccHealth((settingsDao.get() ?: AppSettings()).fccBaseUrl)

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
