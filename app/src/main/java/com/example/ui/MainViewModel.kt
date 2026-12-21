package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FreeAILolRepository
import com.example.data.local.AttachedCodeFile
import com.example.data.local.BackupManager
import com.example.data.local.CodeFileHelper
import com.example.data.local.FreeAILolDatabase
import com.example.data.local.LocalSnapshotInfo
import com.example.data.local.ParsedBackup
import com.example.data.model.AiPreferences
import com.example.data.model.AppSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.CuratedCatalog
import com.example.data.model.GatewayMode
import com.example.data.model.ModelFamily
import com.example.data.model.ModelItem
import com.example.data.model.ModelSource
import com.example.data.model.OpenCodeConfigGenerator
import com.example.data.model.ProbeAction
import com.example.data.model.ProbeResult
import com.example.data.model.WorkflowCategory
import com.example.data.model.WorkflowItem
import com.example.data.model.WorkflowRunStatus
import com.example.data.model.WorkflowStepDef
import com.example.data.model.WorkflowStepKind
import com.example.data.model.WorkflowStepRuntime
import com.example.ui.theme.AnimationMode
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.UiDensity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class SyncBannerState(
  val isSyncing: Boolean = false,
  val message: String? = null,
  val isError: Boolean = false,
)

data class WorkflowRunState(
  val workflowId: String? = null,
  val isRunning: Boolean = false,
  val stepStates: List<WorkflowStepRuntime> = emptyList(),
  val inputText: String = "",
)

data class PendingCodeDownload(
  val fileName: String,
  val mimeType: String,
  val content: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repo = FreeAILolRepository(FreeAILolDatabase.getInstance(application))

  val settings: StateFlow<AppSettings> =
    repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

  val aiPreferences: StateFlow<AiPreferences> =
    repo.aiPreferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiPreferences())

  val models: StateFlow<List<ModelItem>> =
    repo.models.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val workflows: StateFlow<List<WorkflowItem>> =
    repo.workflows.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val sessions: StateFlow<List<ChatSession>> =
    repo.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _activeSessionId = MutableStateFlow<String?>(null)
  val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

  val activeMessages: StateFlow<List<ChatMessage>> =
    _activeSessionId
      .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeMessages(id) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _isSending = MutableStateFlow(false)
  val isSending: StateFlow<Boolean> = _isSending.asStateFlow()
  private var chatJob: Job? = null

  private val _activeModelOverride = MutableStateFlow<String?>(null)
  val activeModelId: StateFlow<String> =
    combine(settings, _activeModelOverride) { s, override ->
      override ?: s.activeModelId
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CuratedCatalog.CLAUDE_OPUS_55_ID)

  private val _attachedFiles = MutableStateFlow<List<AttachedCodeFile>>(emptyList())
  val attachedFiles: StateFlow<List<AttachedCodeFile>> = _attachedFiles.asStateFlow()

  private val _pendingCodeDownload = MutableStateFlow<PendingCodeDownload?>(null)
  val pendingCodeDownload: StateFlow<PendingCodeDownload?> = _pendingCodeDownload.asStateFlow()

  private val _modelSearch = MutableStateFlow("")
  val modelSearch: StateFlow<String> = _modelSearch.asStateFlow()

  private val _selectedFamily = MutableStateFlow(ModelFamily.ALL)
  val selectedFamily: StateFlow<ModelFamily> = _selectedFamily.asStateFlow()

  private val _freeOnly = MutableStateFlow(false)
  val freeOnly: StateFlow<Boolean> = _freeOnly.asStateFlow()

  private val _enabledOnly = MutableStateFlow(false)
  val enabledOnly: StateFlow<Boolean> = _enabledOnly.asStateFlow()

  private val _syncState = MutableStateFlow(SyncBannerState())
  val syncState: StateFlow<SyncBannerState> = _syncState.asStateFlow()

  private val _activeProbe = MutableStateFlow<ProbeAction?>(null)
  val activeProbe: StateFlow<ProbeAction?> = _activeProbe.asStateFlow()

  private val _probeResults = MutableStateFlow<Map<ProbeAction, ProbeResult>>(emptyMap())
  val probeResults: StateFlow<Map<ProbeAction, ProbeResult>> = _probeResults.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _showIntroReplay = MutableStateFlow(false)
  val showIntroReplay: StateFlow<Boolean> = _showIntroReplay.asStateFlow()

  private val _settingsLoaded = MutableStateFlow(false)
  val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

  private val _workflowRunState = MutableStateFlow(WorkflowRunState())
  val workflowRunState: StateFlow<WorkflowRunState> = _workflowRunState.asStateFlow()
  private var workflowJob: Job? = null

  private val _pendingRestoreBackup = MutableStateFlow<ParsedBackup?>(null)
  val pendingRestoreBackup: StateFlow<ParsedBackup?> = _pendingRestoreBackup.asStateFlow()

  private val _snapshotInfo = MutableStateFlow(BackupManager.getLocalSnapshotInfo(appContext))
  val snapshotInfo: StateFlow<LocalSnapshotInfo> = _snapshotInfo.asStateFlow()

  val filteredModels: StateFlow<List<ModelItem>> =
    combine(models, _modelSearch, _selectedFamily, _freeOnly, _enabledOnly) {
      all, query, family, freeOnly, enabledOnly ->
      val q = query.trim().lowercase()
      all.filter { item ->
        val matchesFamily = family == ModelFamily.ALL || item.familyEnum == family
        val matchesFree = !freeOnly || item.isFree
        val matchesEnabled = !enabledOnly || item.isEnabledInConfig
        val matchesQuery =
          q.isEmpty() ||
            item.displayName.lowercase().contains(q) ||
            item.id.lowercase().contains(q) ||
            item.providerLabel.lowercase().contains(q) ||
            item.description.lowercase().contains(q)
        matchesFamily && matchesFree && matchesEnabled && matchesQuery
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val generatedOpenCodeJson: StateFlow<String> =
    combine(settings, models) { s, m -> OpenCodeConfigGenerator.generateOpenCodeJson(s, m) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "{}")

  init {
    viewModelScope.launch {
      repo.ensureSeeded()
      _settingsLoaded.value = true
      refreshSnapshotInfo()
    }
    viewModelScope.launch {
      repo.sessions.collect { list ->
        if (_activeSessionId.value == null && list.isNotEmpty()) {
          _activeSessionId.value = list.first().id
        } else if (list.none { it.id == _activeSessionId.value }) {
          _activeSessionId.value = list.firstOrNull()?.id
        }
      }
    }
    viewModelScope.launch {
      repo.settings.collect { s ->
        if (_activeModelOverride.value == s.activeModelId) {
          _activeModelOverride.value = null
        }
      }
    }
  }

  fun consumeToast() { _toastMessage.value = null }
  fun notify(message: String) { _toastMessage.value = message }

  // --- Intro ---
  fun completeIntro() {
    _showIntroReplay.value = false
    viewModelScope.launch {
      repo.updateSettings { it.copy(hasCompletedIntro = true) }
    }
  }

  fun replayIntro() {
    _showIntroReplay.value = true
  }

  // --- Chat ---
  fun selectSession(sessionId: String) { _activeSessionId.value = sessionId }

  fun startNewChat() {
    chatJob?.cancel()
    chatJob = null
    _isSending.value = false
    viewModelScope.launch {
      val created = repo.createNewSession(activeModelId.value)
      _activeSessionId.value = created.id
    }
  }

  fun stopGeneration() {
    chatJob?.cancel()
    chatJob = null
    _isSending.value = false
    _toastMessage.value = "Generation stopped"
  }

  fun deleteSession(sessionId: String) {
    viewModelScope.launch {
      repo.deleteSession(sessionId)
      if (_activeSessionId.value == sessionId) _activeSessionId.value = null
    }
  }

  fun clearCurrentChat() {
    val id = _activeSessionId.value ?: return
    viewModelScope.launch {
      repo.clearSessionMessages(id)
      _toastMessage.value = "Conversation cleared"
    }
  }

  // --- Code Attachments & Download ---
  fun attachCodeFile(uri: Uri) {
    if (_attachedFiles.value.size >= 5) {
      _toastMessage.value = "Maximum 5 code files per message"
      return
    }
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          CodeFileHelper.readCodeFile(appContext, uri, UUID.randomUUID().toString())
        }
      result.fold(
        onSuccess = { file ->
          val updated = _attachedFiles.value.filterNot { it.fileName == file.fileName } + file
          _attachedFiles.value = updated
          val note = if (file.unfinishedReason != null) " • Unfinished detected" else ""
          _toastMessage.value = "Attached ${file.fileName} (${file.lineCount}L)$note"
        },
        onFailure = { err ->
          _toastMessage.value = err.message ?: "Unsupported file type"
        },
      )
    }
  }

  fun removeAttachment(id: String) {
    _attachedFiles.value = _attachedFiles.value.filterNot { it.id == id }
  }

  fun clearAttachments() {
    _attachedFiles.value = emptyList()
  }

  fun prepareCodeDownload(lang: String, code: String) {
    val ext = CodeFileHelper.fileExtensionForLanguage(lang)
    _pendingCodeDownload.value =
      PendingCodeDownload(
        fileName = CodeFileHelper.suggestedDownloadName(lang),
        mimeType = CodeFileHelper.mimeTypeForExtension(ext),
        content = code,
      )
  }

  fun writePendingCodeToUri(uri: Uri) {
    val pending = _pendingCodeDownload.value ?: return
    _pendingCodeDownload.value = null
    viewModelScope.launch {
      runCatching {
        withContext(Dispatchers.IO) {
          appContext.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(pending.content.toByteArray(Charsets.UTF_8))
          } ?: error("Could not open destination file.")
        }
      }.fold(
        onSuccess = { _toastMessage.value = "Saved ${pending.fileName}" },
        onFailure = { _toastMessage.value = "Save failed: ${it.message}" },
      )
    }
  }

  fun clearPendingCodeDownload() {
    _pendingCodeDownload.value = null
  }

  fun sendMessage(rawText: String) {
    val text = rawText.trim()
    val files = _attachedFiles.value
    if ((text.isEmpty() && files.isEmpty()) || _isSending.value) return
    _attachedFiles.value = emptyList()

    val displayText =
      if (files.isEmpty()) {
        text
      } else {
        val summary =
          files.joinToString(", ") { f ->
            if (f.unfinishedReason != null) "${f.fileName} (${f.lineCount}L, unfinished)"
            else "${f.fileName} (${f.lineCount}L)"
          }
        val body =
          text.ifBlank {
            if (files.any { it.unfinishedReason != null }) "Continue this unfinished code cleanly."
            else "Review the attached code file(s)."
          }
        "Attached: $summary\n\n$body"
      }

    val promptOverride =
      if (files.isNotEmpty()) CodeFileHelper.composePromptWithAttachments(text, files) else null

    val modelAtSend = activeModelId.value
    chatJob?.cancel()
    chatJob =
      viewModelScope.launch {
        _isSending.value = true
        try {
          val currentSession =
            sessions.value.firstOrNull { it.id == _activeSessionId.value }
              ?: repo.createNewSession(modelAtSend).also {
                _activeSessionId.value = it.id
              }
          repo.sendMessage(
            sessionId = currentSession.id,
            sessionTitleCurrent = currentSession.title,
            userText = displayText,
            aiPromptOverride = promptOverride,
            activeModelOverride = modelAtSend,
          )
        } catch (_: CancellationException) {
          // Stopped or model switched mid-flight
        } finally {
          _isSending.value = false
          chatJob = null
        }
      }
  }

  fun continueUnfinishedCode(lang: String, code: String, reason: String?) {
    val cleanCode =
      code.replace("// [Response cut off by max_tokens — tap Continue Code to finish]", "").trimEnd()
    val tail = cleanCode.takeLast(1200)
    val langLabel = lang.ifBlank { "code" }
    val displayText =
      "Continue unfinished $langLabel" + (if (!reason.isNullOrBlank()) " ($reason)" else "")
    val aiPrompt =
      buildString {
        append("The following ").append(langLabel).append(" code is unfinished")
        if (!reason.isNullOrBlank()) append(" (issue: ").append(reason).append(")")
        append(". Continue EXACTLY from where it stops without repeating already-written lines. ")
        append("Keep matching indentation, preserve variable/function names, and close all open blocks cleanly inside a ```")
        append(lang.ifBlank { "text" }).append(" code block.\n\n")
        append("Tail of unfinished code:\n```").append(lang.ifBlank { "text" }).append('\n')
        append(tail).append("\n```")
      }

    val modelAtSend = activeModelId.value
    chatJob?.cancel()
    chatJob =
      viewModelScope.launch {
        _isSending.value = true
        try {
          val currentSession =
            sessions.value.firstOrNull { it.id == _activeSessionId.value }
              ?: repo.createNewSession(modelAtSend).also {
                _activeSessionId.value = it.id
              }
          repo.sendMessage(
            sessionId = currentSession.id,
            sessionTitleCurrent = currentSession.title,
            userText = displayText,
            aiPromptOverride = aiPrompt,
            activeModelOverride = modelAtSend,
          )
        } catch (_: CancellationException) {
          // Stopped or switched
        } finally {
          _isSending.value = false
          chatJob = null
        }
      }
  }

  fun continueMessage(messageContent: String) {
    val cleaned =
      messageContent.replace("// [Response cut off by max_tokens — tap Continue Code to finish]", "").trimEnd()
    val check = CodeFileHelper.detectUnfinishedCode(cleaned)
    val reason =
      check.reason
        ?: if (messageContent.contains("cut off by max_tokens", ignoreCase = true)) {
          "Hit max_tokens limit"
        } else {
          "Incomplete output"
        }
    val detectedFenceLang =
      Regex("```([a-zA-Z0-9_+-]*)").findAll(cleaned).lastOrNull()?.groups?.get(1)?.value.orEmpty()
    continueUnfinishedCode(detectedFenceLang.ifBlank { "code" }, cleaned, reason)
  }

  fun sendWorkflowOutputToChat(title: String, output: String) {
    if (output.isBlank()) return
    val modelAtSend = activeModelId.value
    chatJob?.cancel()
    chatJob =
      viewModelScope.launch {
        val created = repo.createNewSession(modelAtSend)
        _activeSessionId.value = created.id
        _isSending.value = true
        try {
          repo.sendMessage(
            sessionId = created.id,
            sessionTitleCurrent = title.take(40),
            userText = "Here is the output from workflow \"$title\":\n\n$output\n\nSummarize next steps concisely.",
            activeModelOverride = modelAtSend,
          )
        } catch (_: CancellationException) {
          // Cancelled
        } finally {
          _isSending.value = false
          chatJob = null
        }
      }
  }

  // --- Models ---
  fun setModelSearch(query: String) { _modelSearch.value = query }
  fun setSelectedFamily(family: ModelFamily) { _selectedFamily.value = family }
  fun setFreeOnly(enabled: Boolean) { _freeOnly.value = enabled }
  fun setEnabledOnly(enabled: Boolean) { _enabledOnly.value = enabled }

  fun selectActiveModel(modelId: String) {
    val wasSending = _isSending.value
    if (wasSending) {
      chatJob?.cancel()
      chatJob = null
      _isSending.value = false
    }
    _activeModelOverride.value = modelId
    viewModelScope.launch {
      repo.updateSettings { it.copy(activeModelId = modelId) }
      _toastMessage.value =
        if (wasSending) "Stopped & switched to $modelId"
        else "Switched to $modelId"
    }
  }

  fun toggleModelEnabled(model: ModelItem, enabled: Boolean) {
    viewModelScope.launch { repo.setModelEnabled(model.id, enabled) }
  }

  fun resetToClaudeOnly() {
    chatJob?.cancel()
    chatJob = null
    _isSending.value = false
    _activeModelOverride.value = CuratedCatalog.CLAUDE_OPUS_55_ID
    viewModelScope.launch {
      repo.enableOnlyModel(CuratedCatalog.CLAUDE_OPUS_55_ID)
      _toastMessage.value = "Only Claude Opus 5.5 is enabled"
    }
  }

  fun toggleModelFavorite(model: ModelItem) {
    viewModelScope.launch { repo.setModelFavorite(model.id, !model.isFavorite) }
  }

  fun addCustomModel(
    id: String,
    displayName: String,
    providerLabel: String,
    contextLimit: Int,
    outputLimit: Int,
    isFree: Boolean,
    supportsTools: Boolean,
    supportsVision: Boolean,
  ) {
    val cleanId = id.trim()
    if (cleanId.isEmpty()) return
    viewModelScope.launch {
      val family = CuratedCatalog.classifyFamily(cleanId)
      val model =
        ModelItem(
          id = cleanId,
          displayName = displayName.trim().ifBlank { cleanId.substringAfter('/') },
          family = family.name,
          providerLabel = providerLabel.trim().ifBlank { "Custom" },
          source = ModelSource.CUSTOM.name,
          contextLimit = contextLimit.coerceAtLeast(4096),
          outputLimit = outputLimit.coerceAtLeast(1024),
          supportsTools = supportsTools,
          supportsVision = supportsVision,
          isFree = isFree,
          isEnabledInConfig = true,
          isFavorite = true,
          description = "User-added model included in opencode.json.",
          fccRouteHint = "Custom provider route",
        )
      repo.upsertModel(model)
      _toastMessage.value = "Added ${model.displayName}"
    }
  }

  fun deleteModel(modelId: String) {
    viewModelScope.launch {
      repo.deleteModel(modelId)
      _toastMessage.value = "Removed $modelId"
    }
  }

  fun syncLiveKiloCatalog() {
    if (_syncState.value.isSyncing) return
    viewModelScope.launch {
      _syncState.value = SyncBannerState(isSyncing = true, message = "Fetching live Kilo Gateway catalog...")
      repo.syncLiveKiloModels().fold(
        onSuccess = { sync ->
          _syncState.value =
            SyncBannerState(
              isSyncing = false,
              message = "Synced ${sync.addedOrUpdated.size} models (filtered ${sync.filteredOutTrash} low-tier). New ones start OFF.",
              isError = false,
            )
        },
        onFailure = { err ->
          _syncState.value =
            SyncBannerState(
              isSyncing = false,
              message = err.message ?: "Failed to fetch live catalog",
              isError = true,
            )
        },
      )
    }
  }

  fun clearSyncBanner() { _syncState.value = SyncBannerState() }

  // --- Workflows ---
  fun saveWorkflow(
    existingId: String?,
    title: String,
    description: String,
    category: WorkflowCategory,
    steps: List<WorkflowStepDef>,
  ) {
    if (title.isBlank() || steps.isEmpty()) return
    viewModelScope.launch {
      val item =
        WorkflowItem(
          id = existingId ?: "wf_${UUID.randomUUID().toString().take(8)}",
          title = title.trim(),
          description = description.trim(),
          category = category.name,
          stepsJson = WorkflowItem.encodeSteps(steps),
          isBuiltIn = false,
        )
      repo.upsertWorkflow(item)
      _toastMessage.value = "Saved workflow \"${item.title}\""
    }
  }

  fun deleteWorkflow(id: String) {
    viewModelScope.launch {
      repo.deleteWorkflow(id)
      _toastMessage.value = "Workflow deleted"
    }
  }

  fun duplicateWorkflow(item: WorkflowItem) {
    viewModelScope.launch {
      val copy =
        item.copy(
          id = "wf_${UUID.randomUUID().toString().take(8)}",
          title = "${item.title} (Copy)",
          isBuiltIn = false,
          lastRunAt = 0L,
          createdAt = System.currentTimeMillis(),
        )
      repo.upsertWorkflow(copy)
      _toastMessage.value = "Duplicated workflow"
    }
  }

  fun cancelWorkflowRun() {
    workflowJob?.cancel()
    workflowJob = null
    _workflowRunState.value = _workflowRunState.value.copy(isRunning = false)
    _toastMessage.value = "Workflow stopped"
  }

  fun runWorkflow(workflow: WorkflowItem, inputText: String) {
    val steps = workflow.parsedSteps()
    if (steps.isEmpty()) return
    workflowJob?.cancel()

    val initialStates =
      steps.map { WorkflowStepRuntime(it.id, it.title, it.kind, WorkflowRunStatus.IDLE) }
    _workflowRunState.value =
      WorkflowRunState(
        workflowId = workflow.id,
        isRunning = true,
        stepStates = initialStates,
        inputText = inputText,
      )

    workflowJob =
      viewModelScope.launch {
        var previousOutput = ""
        var runtimeStates = initialStates.toMutableList()
        var hadError = false

        for ((index, step) in steps.withIndex()) {
          runtimeStates[index] = runtimeStates[index].copy(status = WorkflowRunStatus.RUNNING)
          _workflowRunState.value = _workflowRunState.value.copy(stepStates = runtimeStates.toList())

          val startNs = System.nanoTime()
          when (step.kind) {
            WorkflowStepKind.AI_PROMPT -> {
              val prompt =
                step.instruction
                  .replace("{{input}}", inputText.ifBlank { "No input provided." })
                  .replace("{{previous}}", previousOutput.ifBlank { inputText.ifBlank { "None." } })
              val res = repo.runSinglePrompt(prompt)
              val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
              res.fold(
                onSuccess = { out ->
                  previousOutput = out.reply
                  runtimeStates[index] =
                    runtimeStates[index].copy(
                      status = WorkflowRunStatus.DONE,
                      output = out.reply,
                      latencyMs = out.latencyMs.takeIf { it > 0 } ?: elapsedMs,
                    )
                },
                onFailure = { err ->
                  hadError = true
                  runtimeStates[index] =
                    runtimeStates[index].copy(
                      status = WorkflowRunStatus.ERROR,
                      output = err.message ?: "AI request failed",
                      latencyMs = elapsedMs,
                    )
                },
              )
            }
            WorkflowStepKind.FCC_PROBE -> {
              val probe =
                when (step.probeAction ?: ProbeAction.HEALTH) {
                  ProbeAction.HEALTH -> repo.checkFccHealth()
                  ProbeAction.CREATE_PROVIDER -> repo.createFccKiloProvider()
                  ProbeAction.SET_DEFAULT_MODEL -> repo.setFccDefaultModel()
                  ProbeAction.VERIFY_MESSAGES -> repo.verifyFccMessages()
                  ProbeAction.KILO_PING -> repo.pingKiloDirect()
                }
              previousOutput = "${probe.summary}\n${probe.rawPayload}".trim()
              _probeResults.value = _probeResults.value + (probe.action to probe)
              runtimeStates[index] =
                runtimeStates[index].copy(
                  status = if (probe.success) WorkflowRunStatus.DONE else WorkflowRunStatus.ERROR,
                  output = previousOutput,
                  latencyMs = probe.latencyMs,
                )
              if (!probe.success) hadError = true
            }
          }

          _workflowRunState.value = _workflowRunState.value.copy(stepStates = runtimeStates.toList())
          if (hadError) break
        }

        repo.markWorkflowRun(workflow.id)
        _workflowRunState.value = _workflowRunState.value.copy(isRunning = false)
        _toastMessage.value =
          if (hadError) "Workflow paused on error" else "Workflow completed (${steps.size} steps)"
      }
  }

  // --- Setup & Probes ---
  fun toggleSetupStepCompleted(stepNumber: Int) {
    viewModelScope.launch {
      repo.updateSettings { current ->
        val mutable = current.completedStepsSet.toMutableSet()
        if (!mutable.add(stepNumber)) mutable.remove(stepNumber)
        current.copy(completedSetupStepsCsv = mutable.sorted().joinToString(","))
      }
    }
  }

  fun runProbe(action: ProbeAction) {
    if (_activeProbe.value != null) return
    viewModelScope.launch {
      _activeProbe.value = action
      val res =
        when (action) {
          ProbeAction.HEALTH -> repo.checkFccHealth()
          ProbeAction.CREATE_PROVIDER -> repo.createFccKiloProvider()
          ProbeAction.SET_DEFAULT_MODEL -> repo.setFccDefaultModel()
          ProbeAction.VERIFY_MESSAGES -> repo.verifyFccMessages()
          ProbeAction.KILO_PING -> repo.pingKiloDirect()
        }
      _probeResults.value = _probeResults.value + (action to res)
      _toastMessage.value = res.summary
      _activeProbe.value = null
    }
  }

  // --- Settings & Theme Engine ---
  fun updateSettings(transform: (AppSettings) -> AppSettings) {
    viewModelScope.launch { repo.updateSettings(transform) }
  }

  fun setThemePreset(preset: ThemePreset) = updateSettings { it.copy(themePreset = preset.name) }
  fun setCustomAccent(hex: String) = updateSettings { it.copy(customAccentHex = hex) }
  fun setFontChoice(choice: AppFontChoice) = updateSettings { it.copy(fontChoice = choice.name) }
  fun setDensity(density: UiDensity) = updateSettings { it.copy(uiDensity = density.name) }
  fun setAnimationMode(mode: AnimationMode) = updateSettings { it.copy(animationMode = mode.name) }
  fun setGatewayMode(mode: GatewayMode) = updateSettings { it.copy(gatewayMode = mode.name) }

  fun updateAiPreferences(transform: (AiPreferences) -> AiPreferences) {
    viewModelScope.launch { repo.updateAiPreferences(transform) }
  }

  // --- Backup & Restore (com.fai.lol) ---
  fun refreshSnapshotInfo() {
    _snapshotInfo.value = BackupManager.getLocalSnapshotInfo(appContext)
  }

  fun saveLocalSnapshot() {
    viewModelScope.launch {
      runCatching {
        val json = repo.exportFullBackupJson()
        withContext(Dispatchers.IO) { BackupManager.writeLocalSnapshot(appContext, json) }
      }.fold(
        onSuccess = { file ->
          refreshSnapshotInfo()
          _toastMessage.value = "Saved snapshot: ${file.name}"
        },
        onFailure = { _toastMessage.value = "Snapshot failed: ${it.message}" },
      )
    }
  }

  fun exportBackupToUri(uri: Uri) {
    viewModelScope.launch {
      runCatching {
        val json = repo.exportFullBackupJson()
        withContext(Dispatchers.IO) {
          appContext.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
          } ?: error("Could not open destination file.")
          // Also mirror a copy in com.fai.lol local snapshot folder
          BackupManager.writeLocalSnapshot(appContext, json)
        }
      }.fold(
        onSuccess = {
          refreshSnapshotInfo()
          _toastMessage.value = "Backup downloaded successfully"
        },
        onFailure = { _toastMessage.value = "Export failed: ${it.message}" },
      )
    }
  }

  fun importBackupFromUri(uri: Uri) {
    viewModelScope.launch {
      runCatching {
        val raw =
          withContext(Dispatchers.IO) {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
              input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Could not read selected file.")
          }
        BackupManager.decodeBackup(raw).getOrThrow()
      }.fold(
        onSuccess = { parsed -> _pendingRestoreBackup.value = parsed },
        onFailure = { _toastMessage.value = "Invalid backup file: ${it.message}" },
      )
    }
  }

  fun dismissPendingRestore() {
    _pendingRestoreBackup.value = null
  }

  fun confirmRestoreBackup(replaceAll: Boolean) {
    val parsed = _pendingRestoreBackup.value ?: return
    _pendingRestoreBackup.value = null
    viewModelScope.launch {
      repo.restoreBackup(parsed, replaceAll = replaceAll)
      _toastMessage.value =
        if (replaceAll) "Restored full backup (${parsed.sessions.size} chats, ${parsed.messages.size} messages)"
        else "Merged backup into com.fai.lol"
    }
  }

  fun wipeAllLocalData() {
    chatJob?.cancel()
    chatJob = null
    _isSending.value = false
    _activeModelOverride.value = CuratedCatalog.CLAUDE_OPUS_55_ID
    _attachedFiles.value = emptyList()
    _pendingCodeDownload.value = null
    viewModelScope.launch {
      repo.wipeAllLocalData()
      _activeSessionId.value = null
      _probeResults.value = emptyMap()
      _workflowRunState.value = WorkflowRunState()
      _toastMessage.value = "All local data wiped & reset to Claude Opus 5.5"
    }
  }
}
