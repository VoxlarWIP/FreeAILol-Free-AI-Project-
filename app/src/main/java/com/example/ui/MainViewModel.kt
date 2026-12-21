package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FreeAILolRepository
import com.example.data.local.FreeAILolDatabase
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
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SyncBannerState(
  val isSyncing: Boolean = false,
  val message: String? = null,
  val isError: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = FreeAILolRepository(FreeAILolDatabase.getInstance(application))

  val settings: StateFlow<AppSettings> =
    repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

  val models: StateFlow<List<ModelItem>> =
    repo.models.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

  private val _modelSearch = MutableStateFlow("")
  val modelSearch: StateFlow<String> = _modelSearch.asStateFlow()

  private val _selectedFamily = MutableStateFlow(ModelFamily.ALL)
  val selectedFamily: StateFlow<ModelFamily> = _selectedFamily.asStateFlow()

  private val _freeOnly = MutableStateFlow(false)
  val freeOnly: StateFlow<Boolean> = _freeOnly.asStateFlow()

  private val _syncState = MutableStateFlow(SyncBannerState())
  val syncState: StateFlow<SyncBannerState> = _syncState.asStateFlow()

  private val _activeProbe = MutableStateFlow<ProbeAction?>(null)
  val activeProbe: StateFlow<ProbeAction?> = _activeProbe.asStateFlow()

  private val _probeResults = MutableStateFlow<Map<ProbeAction, ProbeResult>>(emptyMap())
  val probeResults: StateFlow<Map<ProbeAction, ProbeResult>> = _probeResults.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  val filteredModels: StateFlow<List<ModelItem>> =
    combine(models, _modelSearch, _selectedFamily, _freeOnly) { all, query, family, freeOnly ->
      val q = query.trim().lowercase()
      all.filter { item ->
        val matchesFamily = family == ModelFamily.ALL || item.familyEnum == family
        val matchesFree = !freeOnly || item.isFree
        val matchesQuery =
          q.isEmpty() ||
            item.displayName.lowercase().contains(q) ||
            item.id.lowercase().contains(q) ||
            item.providerLabel.lowercase().contains(q) ||
            item.description.lowercase().contains(q)
        matchesFamily && matchesFree && matchesQuery
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val generatedOpenCodeJson: StateFlow<String> =
    combine(settings, models) { s, m -> OpenCodeConfigGenerator.generateOpenCodeJson(s, m) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "{}")

  init {
    viewModelScope.launch {
      repo.ensureSeeded()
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
  }

  fun consumeToast() {
    _toastMessage.value = null
  }

  fun notify(message: String) {
    _toastMessage.value = message
  }

  fun setModelSearch(query: String) {
    _modelSearch.value = query
  }

  fun setSelectedFamily(family: ModelFamily) {
    _selectedFamily.value = family
  }

  fun setFreeOnly(enabled: Boolean) {
    _freeOnly.value = enabled
  }

  fun selectSession(sessionId: String) {
    _activeSessionId.value = sessionId
  }

  fun startNewChat() {
    viewModelScope.launch {
      val s = settings.value
      val created = repo.createNewSession(s.activeModelId)
      _activeSessionId.value = created.id
    }
  }

  fun deleteSession(sessionId: String) {
    viewModelScope.launch {
      repo.deleteSession(sessionId)
      if (_activeSessionId.value == sessionId) {
        _activeSessionId.value = null
      }
    }
  }

  fun clearCurrentChat() {
    val id = _activeSessionId.value ?: return
    viewModelScope.launch {
      repo.clearSessionMessages(id)
      _toastMessage.value = "Conversation cleared"
    }
  }

  fun sendMessage(rawText: String) {
    val text = rawText.trim()
    if (text.isEmpty() || _isSending.value) return
    viewModelScope.launch {
      _isSending.value = true
      try {
        val currentSession =
          sessions.value.firstOrNull { it.id == _activeSessionId.value }
            ?: repo.createNewSession(settings.value.activeModelId).also {
              _activeSessionId.value = it.id
            }
        repo.sendMessage(
          sessionId = currentSession.id,
          sessionTitleCurrent = currentSession.title,
          userText = text,
        )
      } finally {
        _isSending.value = false
      }
    }
  }

  fun selectActiveModel(modelId: String) {
    viewModelScope.launch {
      repo.updateSettings { it.copy(activeModelId = modelId) }
      _toastMessage.value = "Active model: $modelId"
    }
  }

  fun toggleModelEnabled(model: ModelItem, enabled: Boolean) {
    viewModelScope.launch { repo.setModelEnabled(model.id, enabled) }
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
          description = "User-added model included in your opencode.json config.",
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
      val result = repo.syncLiveKiloModels()
      result.fold(
        onSuccess = { sync ->
          _syncState.value =
            SyncBannerState(
              isSyncing = false,
              message = "Synced ${sync.addedOrUpdated.size} quality models (filtered ${sync.filteredOutTrash} low-tier/non-chat)",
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

  fun clearSyncBanner() {
    _syncState.value = SyncBannerState()
  }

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

  fun saveGatewayConfig(
    mode: GatewayMode,
    fccBaseUrl: String,
    customProviderId: String,
    customProviderName: String,
    customGatewayUrl: String,
    customApiKey: String,
    systemPrompt: String,
  ) {
    viewModelScope.launch {
      repo.updateSettings { current ->
        current.copy(
          gatewayMode = mode.name,
          fccBaseUrl = fccBaseUrl.trim().ifBlank { "http://127.0.0.1:8082" },
          customProviderId = customProviderId.trim().ifBlank { "kilo-free" },
          customProviderName = customProviderName.trim().ifBlank { "Kilo Free" },
          customGatewayUrl = customGatewayUrl.trim().ifBlank { "https://api.kilo.ai/api/gateway/v1" },
          customApiKey = customApiKey.trim(),
          systemPrompt = systemPrompt.trim(),
        )
      }
      _toastMessage.value = "Gateway config saved"
    }
  }

  fun setGatewayMode(mode: GatewayMode) {
    viewModelScope.launch {
      repo.updateSettings { it.copy(gatewayMode = mode.name) }
    }
  }

  fun cycleTheme() {
    viewModelScope.launch {
      repo.updateSettings { current ->
        val next =
          when (current.themePreferenceEnum) {
            ThemePreference.DARK -> ThemePreference.LIGHT
            ThemePreference.LIGHT -> ThemePreference.SYSTEM
            ThemePreference.SYSTEM -> ThemePreference.DARK
          }
        current.copy(themePreference = next.name)
      }
    }
  }

  fun setTheme(preference: ThemePreference) {
    viewModelScope.launch {
      repo.updateSettings { it.copy(themePreference = preference.name) }
    }
  }
}
