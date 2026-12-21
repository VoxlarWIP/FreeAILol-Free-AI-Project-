package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.components.ambientStudioBackdrop
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.ModelsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.FreeAILolTheme
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ThemePreference

const val ROUTE_CHAT = "chat"
const val ROUTE_MODELS = "models"
const val ROUTE_SETUP = "setup"
const val ROUTE_CONFIG = "config"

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
    NavDest(ROUTE_MODELS, R.string.nav_models, Icons.Rounded.Hub, Icons.Outlined.Hub, "nav_models"),
    NavDest(ROUTE_SETUP, R.string.nav_setup, Icons.Rounded.Build, Icons.Outlined.Build, "nav_setup"),
    NavDest(ROUTE_CONFIG, R.string.nav_config, Icons.Rounded.Code, Icons.Outlined.Code, "nav_config"),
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
      FreeAILolTheme(themePreference = settings.themePreferenceEnum) {
        FreeAILolApp(vm = vm)
      }
    }
  }
}

@Composable
private fun FreeAILolApp(vm: MainViewModel) {
  val settings by vm.settings.collectAsStateWithLifecycle()
  val models by vm.models.collectAsStateWithLifecycle()
  val filteredModels by vm.filteredModels.collectAsStateWithLifecycle()
  val sessions by vm.sessions.collectAsStateWithLifecycle()
  val activeSessionId by vm.activeSessionId.collectAsStateWithLifecycle()
  val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
  val isSending by vm.isSending.collectAsStateWithLifecycle()
  val modelSearch by vm.modelSearch.collectAsStateWithLifecycle()
  val selectedFamily by vm.selectedFamily.collectAsStateWithLifecycle()
  val freeOnly by vm.freeOnly.collectAsStateWithLifecycle()
  val syncState by vm.syncState.collectAsStateWithLifecycle()
  val activeProbe by vm.activeProbe.collectAsStateWithLifecycle()
  val probeResults by vm.probeResults.collectAsStateWithLifecycle()
  val generatedJson by vm.generatedOpenCodeJson.collectAsStateWithLifecycle()
  val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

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

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .ambientStudioBackdrop()
  ) {
    val useRail = maxWidth >= 600.dp

    if (useRail) {
      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
      ) { innerPadding ->
        Row(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(innerPadding)
        ) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = cs.surface.copy(alpha = 0.92f),
            header = {
              Spacer(Modifier.height(10.dp))
              Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = cs.primaryContainer,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    Icons.Rounded.Terminal,
                    contentDescription = stringResource(R.string.app_name),
                    tint = cs.primary,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
              Spacer(Modifier.height(10.dp))
            },
          ) {
            Destinations.forEach { dest ->
              val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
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
          Box(
            modifier =
              Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(studio.hairline)
          )
          AppNavHost(
            navController = navController,
            vm = vm,
            settings = settings,
            models = models,
            filteredModels = filteredModels,
            sessions = sessions,
            activeSessionId = activeSessionId,
            activeMessages = activeMessages,
            isSending = isSending,
            modelSearch = modelSearch,
            selectedFamily = selectedFamily,
            freeOnly = freeOnly,
            syncState = syncState,
            activeProbe = activeProbe,
            probeResults = probeResults,
            generatedJson = generatedJson,
            onNavigateToChat = { navigateTo(ROUTE_CHAT) },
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
          Surface(
            color = cs.surface.copy(alpha = 0.96f),
            tonalElevation = 2.dp,
          ) {
            Box(
              modifier = Modifier.navigationBarsPadding()
            ) {
              NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
              ) {
                Destinations.forEach { dest ->
                  val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateTo(dest.route) },
                    icon = {
                      Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes),
                      )
                    },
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
              Box(
                modifier =
                  Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(studio.hairline)
              )
            }
          }
        },
      ) { innerPadding ->
        AppNavHost(
          navController = navController,
          vm = vm,
          settings = settings,
          models = models,
          filteredModels = filteredModels,
          sessions = sessions,
          activeSessionId = activeSessionId,
          activeMessages = activeMessages,
          isSending = isSending,
          modelSearch = modelSearch,
          selectedFamily = selectedFamily,
          freeOnly = freeOnly,
          syncState = syncState,
          activeProbe = activeProbe,
          probeResults = probeResults,
          generatedJson = generatedJson,
          onNavigateToChat = { navigateTo(ROUTE_CHAT) },
          modifier =
            Modifier
              .fillMaxSize()
              .statusBarsPadding()
              .padding(bottom = innerPadding.calculateBottomPadding()),
        )
      }
    }
  }
}

@Composable
private fun AppNavHost(
  navController: androidx.navigation.NavHostController,
  vm: MainViewModel,
  settings: com.example.data.model.AppSettings,
  models: List<com.example.data.model.ModelItem>,
  filteredModels: List<com.example.data.model.ModelItem>,
  sessions: List<com.example.data.model.ChatSession>,
  activeSessionId: String?,
  activeMessages: List<com.example.data.model.ChatMessage>,
  isSending: Boolean,
  modelSearch: String,
  selectedFamily: com.example.data.model.ModelFamily,
  freeOnly: Boolean,
  syncState: com.example.ui.SyncBannerState,
  activeProbe: com.example.data.model.ProbeAction?,
  probeResults: Map<com.example.data.model.ProbeAction, com.example.data.model.ProbeResult>,
  generatedJson: String,
  onNavigateToChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  NavHost(
    navController = navController,
    startDestination = ROUTE_CHAT,
    modifier = modifier,
  ) {
    composable(ROUTE_CHAT) {
      ChatScreen(
        settings = settings,
        models = models,
        sessions = sessions,
        activeSessionId = activeSessionId,
        messages = activeMessages,
        isSending = isSending,
        onSendMessage = vm::sendMessage,
        onNewChat = vm::startNewChat,
        onSelectSession = vm::selectSession,
        onDeleteSession = vm::deleteSession,
        onSelectModel = vm::selectActiveModel,
        onSelectGatewayMode = vm::setGatewayMode,
        onNotify = vm::notify,
      )
    }
    composable(ROUTE_MODELS) {
      ModelsScreen(
        allModels = models,
        filteredModels = filteredModels,
        activeModelId = settings.activeModelId,
        searchQuery = modelSearch,
        selectedFamily = selectedFamily,
        freeOnly = freeOnly,
        syncState = syncState,
        onSearchChange = vm::setModelSearch,
        onSelectFamily = vm::setSelectedFamily,
        onFreeOnlyChange = vm::setFreeOnly,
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
    composable(ROUTE_CONFIG) {
      ConfigScreen(
        settings = settings,
        generatedJson = generatedJson,
        enabledModelCount = models.count { it.isEnabledInConfig },
        onSaveConfig = vm::saveGatewayConfig,
        onSelectTheme = vm::setTheme,
        onNotify = vm::notify,
      )
    }
  }
}
