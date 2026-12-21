package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.BackupManager
import com.example.ui.MainViewModel
import com.example.ui.components.ambientStudioBackdrop
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.IntroScreen
import com.example.ui.screens.ModelsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.WorkflowsScreen
import com.example.ui.theme.AnimationMode
import com.example.ui.theme.FaiTheme
import com.example.ui.theme.LocalStudioColors

const val ROUTE_CHAT = "chat"
const val ROUTE_WORKFLOWS = "workflows"
const val ROUTE_MODELS = "models"
const val ROUTE_SETUP = "setup"
const val ROUTE_SETTINGS = "settings"

private data class NavDest(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val Destinations =
  listOf(
    NavDest(ROUTE_CHAT, R.string.nav_chat, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    NavDest(ROUTE_WORKFLOWS, R.string.nav_workflows, Icons.Rounded.AccountTree, Icons.Outlined.AccountTree, "nav_workflows"),
    NavDest(ROUTE_MODELS, R.string.nav_models, Icons.Rounded.Hub, Icons.Outlined.Hub, "nav_models"),
    NavDest(ROUTE_SETUP, R.string.nav_setup, Icons.Rounded.Build, Icons.Outlined.Build, "nav_setup"),
    NavDest(ROUTE_SETTINGS, R.string.nav_settings, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_settings"),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
    )
    setContent {
      val vm: MainViewModel = viewModel()
      val settings by vm.settings.collectAsStateWithLifecycle()
      val settingsLoaded by vm.settingsLoaded.collectAsStateWithLifecycle()
      val replayIntro by vm.showIntroReplay.collectAsStateWithLifecycle()

      FaiTheme(
        preset = settings.themePresetEnum,
        customAccentHex = settings.customAccentHex,
        fontChoice = settings.fontChoiceEnum,
        fontScale = settings.fontScale,
        codeFontSizeSp = settings.codeFontSizeSp,
        cornerRadiusDp = settings.cornerRadiusDp,
        density = settings.densityEnum,
        glowIntensity = settings.glowIntensity,
        showBorderHighlight = settings.showBorderHighlight,
        animationMode = settings.animationModeEnum,
      ) {
        if (!settingsLoaded) {
          Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(R.drawable.fai_logo),
              contentDescription = stringResource(R.string.cd_app_logo),
              modifier = Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)),
              contentScale = ContentScale.Crop,
            )
          }
        } else {
          val showIntro = !settings.hasCompletedIntro || replayIntro
          AnimatedContent(
            targetState = showIntro,
            transitionSpec = {
              val dur = if (settings.animationModeEnum == AnimationMode.OFF) 0 else 280
              fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
            },
            label = "intro_gate",
          ) { introActive ->
            if (introActive) {
              IntroScreen(onFinish = vm::completeIntro)
            } else {
              FaiMainApp(vm = vm)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FaiMainApp(vm: MainViewModel) {
  val settings by vm.settings.collectAsStateWithLifecycle()
  val activeModelId by vm.activeModelId.collectAsStateWithLifecycle()
  val aiPreferences by vm.aiPreferences.collectAsStateWithLifecycle()
  val models by vm.models.collectAsStateWithLifecycle()
  val filteredModels by vm.filteredModels.collectAsStateWithLifecycle()
  val workflows by vm.workflows.collectAsStateWithLifecycle()
  val workflowRunState by vm.workflowRunState.collectAsStateWithLifecycle()
  val sessions by vm.sessions.collectAsStateWithLifecycle()
  val activeSessionId by vm.activeSessionId.collectAsStateWithLifecycle()
  val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
  val attachedFiles by vm.attachedFiles.collectAsStateWithLifecycle()
  val pendingCodeDownload by vm.pendingCodeDownload.collectAsStateWithLifecycle()
  val isSending by vm.isSending.collectAsStateWithLifecycle()
  val modelSearch by vm.modelSearch.collectAsStateWithLifecycle()
  val selectedFamily by vm.selectedFamily.collectAsStateWithLifecycle()
  val freeOnly by vm.freeOnly.collectAsStateWithLifecycle()
  val enabledOnly by vm.enabledOnly.collectAsStateWithLifecycle()
  val syncState by vm.syncState.collectAsStateWithLifecycle()
  val activeProbe by vm.activeProbe.collectAsStateWithLifecycle()
  val probeResults by vm.probeResults.collectAsStateWithLifecycle()
  val generatedJson by vm.generatedOpenCodeJson.collectAsStateWithLifecycle()
  val snapshotInfo by vm.snapshotInfo.collectAsStateWithLifecycle()
  val pendingRestore by vm.pendingRestoreBackup.collectAsStateWithLifecycle()
  val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

  val exportBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) vm.exportBackupToUri(uri)
    }

  val importBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) vm.importBackupFromUri(uri)
    }

  val codeFilePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) vm.attachCodeFile(uri)
    }

  val saveCodeFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
      if (uri != null) vm.writePendingCodeToUri(uri) else vm.clearPendingCodeDownload()
    }

  LaunchedEffect(pendingCodeDownload) {
    val pending = pendingCodeDownload ?: return@LaunchedEffect
    saveCodeFileLauncher.launch(pending.fileName)
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(toastMessage) {
    val msg = toastMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    vm.consumeToast()
  }

  val navigateTo: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current

  BoxWithConstraints(modifier = Modifier.fillMaxSize().ambientStudioBackdrop()) {
    val useRail = maxWidth >= 600.dp

    if (useRail) {
      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = cs.surface.copy(alpha = 0.94f),
            header = {
              Spacer(Modifier.height(10.dp))
              Image(
                painter = painterResource(R.drawable.fai_logo),
                contentDescription = stringResource(R.string.cd_app_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
              )
              Spacer(Modifier.height(10.dp))
            },
          ) {
            Destinations.forEach { dest ->
              val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(dest.route) },
                icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, stringResource(dest.labelRes)) },
                label = { Text(stringResource(dest.labelRes)) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = cs.primary,
                    selectedTextColor = cs.primary,
                    indicatorColor = cs.primaryContainer,
                  ),
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
          if (studio.borderWidth > 0.dp) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(studio.hairline))
          }
          FaiNavHost(
            navController = navController,
            vm = vm,
            settings = settings,
            activeModelId = activeModelId,
            aiPreferences = aiPreferences,
            models = models,
            filteredModels = filteredModels,
            workflows = workflows,
            workflowRunState = workflowRunState,
            sessions = sessions,
            activeSessionId = activeSessionId,
            activeMessages = activeMessages,
            attachedFiles = attachedFiles,
            isSending = isSending,
            modelSearch = modelSearch,
            selectedFamily = selectedFamily,
            freeOnly = freeOnly,
            enabledOnly = enabledOnly,
            syncState = syncState,
            activeProbe = activeProbe,
            probeResults = probeResults,
            generatedJson = generatedJson,
            snapshotInfo = snapshotInfo,
            onNavigateToChat = { navigateTo(ROUTE_CHAT) },
            onNavigateToSettings = { navigateTo(ROUTE_SETTINGS) },
            onRequestPickCodeFile = { codeFilePickerLauncher.launch(arrayOf("*/*")) },
            onRequestDownloadBackup = { exportBackupLauncher.launch(BackupManager.suggestFileName()) },
            onRequestUploadBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      }
    } else {
      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
          Surface(color = cs.surface.copy(alpha = 0.96f)) {
            Box(modifier = Modifier.navigationBarsPadding()) {
              NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
                Destinations.forEach { dest ->
                  val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateTo(dest.route) },
                    icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, stringResource(dest.labelRes)) },
                    label = { Text(stringResource(dest.labelRes)) },
                    colors =
                      NavigationBarItemDefaults.colors(
                        selectedIconColor = cs.primary,
                        selectedTextColor = cs.primary,
                        indicatorColor = cs.primaryContainer,
                      ),
                    modifier = Modifier.testTag(dest.testTag),
                  )
                }
              }
              if (studio.borderWidth > 0.dp) {
                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(1.dp).background(studio.hairline))
              }
            }
          }
        },
      ) { innerPadding ->
        FaiNavHost(
          navController = navController,
          vm = vm,
          settings = settings,
          activeModelId = activeModelId,
          aiPreferences = aiPreferences,
          models = models,
          filteredModels = filteredModels,
          workflows = workflows,
          workflowRunState = workflowRunState,
          sessions = sessions,
          activeSessionId = activeSessionId,
          activeMessages = activeMessages,
          attachedFiles = attachedFiles,
          isSending = isSending,
          modelSearch = modelSearch,
          selectedFamily = selectedFamily,
          freeOnly = freeOnly,
          enabledOnly = enabledOnly,
          syncState = syncState,
          activeProbe = activeProbe,
          probeResults = probeResults,
          generatedJson = generatedJson,
          snapshotInfo = snapshotInfo,
          onNavigateToChat = { navigateTo(ROUTE_CHAT) },
          onNavigateToSettings = { navigateTo(ROUTE_SETTINGS) },
          onRequestPickCodeFile = { codeFilePickerLauncher.launch(arrayOf("*/*")) },
          onRequestDownloadBackup = { exportBackupLauncher.launch(BackupManager.suggestFileName()) },
          onRequestUploadBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
          modifier =
            Modifier
              .fillMaxSize()
              .statusBarsPadding()
              .padding(bottom = innerPadding.calculateBottomPadding()),
        )
      }
    }
  }

  // Backup Restore Preview & Confirmation Dialog
  pendingRestore?.let { backup ->
    AlertDialog(
      onDismissRequest = vm::dismissPendingRestore,
      icon = { Icon(Icons.Rounded.Restore, null, tint = cs.primary) },
      title = { Text("Restore Backup File?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("App: ${backup.appId} (v${backup.schemaVersion})", style = MaterialTheme.typography.labelMedium, color = cs.primary)
          Text("Exported: ${backup.formattedDate()}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
          Spacer(Modifier.height(4.dp))
          Text("• ${backup.sessions.size} chat session(s), ${backup.messages.size} message(s)")
          Text("• ${backup.models.size} model(s), ${backup.workflows.size} workflow(s)")
          Text("• Settings: ${if (backup.settings != null) "Included" else "None"}  |  AI Memory: ${if (backup.aiPreferences != null) "Included" else "None"}")
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = { vm.confirmRestoreBackup(replaceAll = false) }) { Text("Merge") }
          Button(
            onClick = { vm.confirmRestoreBackup(replaceAll = true) },
            modifier = Modifier.testTag("confirm_restore_replace_button"),
          ) { Text("Replace All") }
        }
      },
      dismissButton = { TextButton(onClick = vm::dismissPendingRestore) { Text("Cancel") } },
    )
  }
}

@Composable
private fun FaiNavHost(
  navController: NavHostController,
  vm: MainViewModel,
  settings: com.example.data.model.AppSettings,
  activeModelId: String,
  aiPreferences: com.example.data.model.AiPreferences,
  models: List<com.example.data.model.ModelItem>,
  filteredModels: List<com.example.data.model.ModelItem>,
  workflows: List<com.example.data.model.WorkflowItem>,
  workflowRunState: com.example.ui.WorkflowRunState,
  sessions: List<com.example.data.model.ChatSession>,
  activeSessionId: String?,
  activeMessages: List<com.example.data.model.ChatMessage>,
  attachedFiles: List<com.example.data.local.AttachedCodeFile>,
  isSending: Boolean,
  modelSearch: String,
  selectedFamily: com.example.data.model.ModelFamily,
  freeOnly: Boolean,
  enabledOnly: Boolean,
  syncState: com.example.ui.SyncBannerState,
  activeProbe: com.example.data.model.ProbeAction?,
  probeResults: Map<com.example.data.model.ProbeAction, com.example.data.model.ProbeResult>,
  generatedJson: String,
  snapshotInfo: com.example.data.local.LocalSnapshotInfo,
  onNavigateToChat: () -> Unit,
  onNavigateToSettings: () -> Unit,
  onRequestPickCodeFile: () -> Unit,
  onRequestDownloadBackup: () -> Unit,
  onRequestUploadBackup: () -> Unit,
  modifier: Modifier = Modifier,
) {
  NavHost(navController = navController, startDestination = ROUTE_CHAT, modifier = modifier) {
    composable(ROUTE_CHAT) {
      ChatScreen(
        settings = settings,
        activeModelId = activeModelId,
        aiMemoryActive = aiPreferences.isEnabled,
        models = models,
        sessions = sessions,
        activeSessionId = activeSessionId,
        messages = activeMessages,
        attachedFiles = attachedFiles,
        isSending = isSending,
        onSendMessage = vm::sendMessage,
        onPickCodeFile = onRequestPickCodeFile,
        onRemoveAttachment = vm::removeAttachment,
        onStopGeneration = vm::stopGeneration,
        onDownloadCode = vm::prepareCodeDownload,
        onContinueCode = vm::continueUnfinishedCode,
        onContinueMessage = vm::continueMessage,
        onNewChat = vm::startNewChat,
        onSelectSession = vm::selectSession,
        onDeleteSession = vm::deleteSession,
        onSelectModel = vm::selectActiveModel,
        onSelectGatewayMode = vm::setGatewayMode,
        onOpenAiMemory = onNavigateToSettings,
        onNotify = vm::notify,
      )
    }
    composable(ROUTE_WORKFLOWS) {
      WorkflowsScreen(
        workflows = workflows,
        runState = workflowRunState,
        onRunWorkflow = vm::runWorkflow,
        onCancelRun = vm::cancelWorkflowRun,
        onSaveWorkflow = vm::saveWorkflow,
        onDeleteWorkflow = vm::deleteWorkflow,
        onDuplicateWorkflow = vm::duplicateWorkflow,
        onSendOutputToChat = { title, out ->
          vm.sendWorkflowOutputToChat(title, out)
          onNavigateToChat()
        },
        onNotify = vm::notify,
      )
    }
    composable(ROUTE_MODELS) {
      ModelsScreen(
        allModels = models,
        filteredModels = filteredModels,
        activeModelId = activeModelId,
        searchQuery = modelSearch,
        selectedFamily = selectedFamily,
        freeOnly = freeOnly,
        enabledOnly = enabledOnly,
        syncState = syncState,
        onSearchChange = vm::setModelSearch,
        onSelectFamily = vm::setSelectedFamily,
        onFreeOnlyChange = vm::setFreeOnly,
        onEnabledOnlyChange = vm::setEnabledOnly,
        onSyncLiveCatalog = vm::syncLiveKiloCatalog,
        onDismissSyncBanner = vm::clearSyncBanner,
        onToggleEnabled = vm::toggleModelEnabled,
        onToggleFavorite = vm::toggleModelFavorite,
        onUseInChat = { model ->
          vm.selectActiveModel(model.id)
          onNavigateToChat()
        },
        onDeleteModel = vm::deleteModel,
        onAddCustomModel = vm::addCustomModel,
      )
    }
    composable(ROUTE_SETUP) {
      SetupScreen(
        settings = settings,
        models = models,
        activeProbe = activeProbe,
        probeResults = probeResults,
        onToggleStepComplete = vm::toggleSetupStepCompleted,
        onRunProbe = vm::runProbe,
        onNotify = vm::notify,
      )
    }
    composable(ROUTE_SETTINGS) {
      SettingsScreen(
        settings = settings,
        aiPreferences = aiPreferences,
        generatedJson = generatedJson,
        enabledModelCount = models.count { it.isEnabledInConfig },
        snapshotInfo = snapshotInfo,
        onUpdateSettings = vm::updateSettings,
        onUpdateAiPrefs = vm::updateAiPreferences,
        onReplayIntro = vm::replayIntro,
        onRequestDownloadBackup = onRequestDownloadBackup,
        onRequestUploadBackup = onRequestUploadBackup,
        onSaveLocalSnapshot = vm::saveLocalSnapshot,
        onResetClaudeOnly = vm::resetToClaudeOnly,
        onWipeAllData = vm::wipeAllLocalData,
        onNotify = vm::notify,
      )
    }
  }
}
