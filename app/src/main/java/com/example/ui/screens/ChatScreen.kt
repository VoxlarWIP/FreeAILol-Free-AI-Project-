package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.CuratedCatalog
import com.example.data.model.GatewayMode
import com.example.data.model.ModelItem
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.FamilyBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.LocalStudioColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
  settings: AppSettings,
  models: List<ModelItem>,
  sessions: List<ChatSession>,
  activeSessionId: String?,
  messages: List<ChatMessage>,
  isSending: Boolean,
  onSendMessage: (String) -> Unit,
  onNewChat: () -> Unit,
  onSelectSession: (String) -> Unit,
  onDeleteSession: (String) -> Unit,
  onSelectModel: (String) -> Unit,
  onSelectGatewayMode: (GatewayMode) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val context = LocalContext.current

  var promptText by rememberSaveable { mutableStateOf("") }
  var showModelSheet by remember { mutableStateOf(false) }
  var showHistorySheet by remember { mutableStateOf(false) }

  val listState = rememberLazyListState()
  val activeModel =
    remember(models, settings.activeModelId) {
      models.firstOrNull { it.id == settings.activeModelId }
    }
  val resolvedModelLabel = settings.resolvedModelIdForChat(settings.activeModelId)
  val isAliasedDirect =
    settings.gatewayModeEnum == GatewayMode.KILO_DIRECT &&
      resolvedModelLabel != settings.activeModelId

  LaunchedEffect(messages.size, isSending) {
    val targetIndex = messages.size + (if (isSending) 1 else 0)
    if (targetIndex > 0) {
      listState.animateScrollToItem(targetIndex - 1)
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Top Console Bar
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = cs.surface.copy(alpha = 0.88f),
      tonalElevation = 1.dp,
    ) {
      Column {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          // Model Selector Pill
          Surface(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable { showModelSheet = true }
                .testTag("chat_model_picker_button"),
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, studio.hairline),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                      if (settings.gatewayModeEnum == GatewayMode.KILO_DIRECT) cs.primary
                      else cs.secondary
                    )
              )
              Spacer(Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = activeModel?.displayName ?: settings.activeModelId,
                  style = MaterialTheme.typography.titleSmall,
                  color = cs.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    if (isAliasedDirect) "${settings.gatewayModeEnum.shortLabel} → $resolvedModelLabel"
                    else "${settings.gatewayModeEnum.shortLabel} • Zero Key",
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = "Change model",
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          IconButton(
            onClick = { showHistorySheet = true },
            modifier = Modifier.testTag("chat_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = stringResource(R.string.cd_history),
              tint = cs.onSurface,
            )
          }
          IconButton(
            onClick = onNewChat,
            modifier = Modifier.testTag("chat_new_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = stringResource(R.string.cd_new_chat),
              tint = cs.primary,
            )
          }
        }
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(1.dp)
              .background(studio.hairline)
        )
      }
    }

    // Message Area
    Box(
      modifier =
        Modifier
          .weight(1f)
          .fillMaxWidth()
          .widthIn(max = 840.dp)
    ) {
      if (messages.isEmpty() && !isSending) {
        ChatEmptyState(
          settings = settings,
          onPromptSelected = { onSendMessage(it) },
          onOpenModels = { showModelSheet = true },
        )
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(messages, key = { it.id }) { msg ->
            ChatMessageBubble(
              message = msg,
              onCopy = {
                copyToClipboard(context, "Reply", msg.content)
                onNotify("Copied to clipboard")
              },
              onRetry = {
                val lastUser = messages.lastOrNull { it.role == "user" }?.content
                if (!lastUser.isNullOrBlank()) onSendMessage(lastUser)
              },
              onSwitchKiloFree = {
                onSelectGatewayMode(GatewayMode.KILO_DIRECT)
                onSelectModel(CuratedCatalog.KILO_AUTO_FREE_ID)
              },
            )
          }
          if (isSending) {
            item(key = "typing_indicator") {
              TypingIndicatorRow(modelLabel = resolvedModelLabel)
            }
          }
        }
      }
    }

    // Composer Bar
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = cs.surface.copy(alpha = 0.94f),
      tonalElevation = 2.dp,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(1.dp)
              .background(studio.hairline)
        )
        Row(
          modifier =
            Modifier
              .widthIn(max = 840.dp)
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = promptText,
            onValueChange = { promptText = it },
            modifier = Modifier.weight(1f).testTag("chat_prompt_input"),
            placeholder = {
              Text(
                text = "Ask $resolvedModelLabel anything…",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            shape = RoundedCornerShape(22.dp),
            maxLines = 5,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = cs.surfaceContainerHigh,
                unfocusedContainerColor = cs.surfaceContainer,
                focusedBorderColor = cs.primary,
                unfocusedBorderColor = studio.hairline,
              ),
          )
          Surface(
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = promptText.isNotBlank() && !isSending) {
                  val sending = promptText
                  promptText = ""
                  onSendMessage(sending)
                }
                .testTag("chat_send_button"),
            shape = CircleShape,
            color = if (promptText.isNotBlank() && !isSending) cs.primary else cs.surfaceContainerHighest,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.cd_send_message),
                tint = if (promptText.isNotBlank() && !isSending) cs.onPrimary else cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }

  // Model Picker Bottom Sheet
  if (showModelSheet) {
    ModalBottomSheet(
      onDismissRequest = { showModelSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = cs.surfaceContainerLow,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Switch Model & Route",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = { showModelSheet = false }) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
          }
        }
        // Gateway Mode Chips
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GatewayMode.entries.forEach { mode ->
            FilterChip(
              selected = settings.gatewayModeEnum == mode,
              onClick = { onSelectGatewayMode(mode) },
              label = { Text(mode.shortLabel, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Text(
          text = "Endpoint: ${settings.effectiveChatBaseUrl()}",
          style = MaterialTheme.typography.labelSmall,
          color = cs.onSurfaceVariant,
        )
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(models, key = { it.id }) { model ->
            val selected = model.id == settings.activeModelId
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    onSelectModel(model.id)
                    showModelSheet = false
                  },
              shape = RoundedCornerShape(14.dp),
              color = if (selected) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainer,
              border = BorderStroke(1.dp, if (selected) cs.primary else studio.hairline),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FamilyBadge(model.familyEnum)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = model.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (model.isFree) {
                  StatusPill(
                    text = "FREE",
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                  )
                }
                if (selected) {
                  Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // History Bottom Sheet
  if (showHistorySheet) {
    ModalBottomSheet(
      onDismissRequest = { showHistorySheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = cs.surfaceContainerLow,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Conversations",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = {
              onNewChat()
              showHistorySheet = false
            }
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("New")
          }
        }
        if (sessions.isEmpty()) {
          Text(
            text = "No saved conversations yet. Send a prompt to start one.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(sessions, key = { it.id }) { session ->
              val isActive = session.id == activeSessionId
              Surface(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      onSelectSession(session.id)
                      showHistorySheet = false
                    },
                shape = RoundedCornerShape(12.dp),
                color = if (isActive) cs.secondaryContainer.copy(alpha = 0.45f) else cs.surfaceContainer,
                border = BorderStroke(1.dp, if (isActive) cs.secondary else studio.hairline),
              ) {
                Row(
                  modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = session.title,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = session.modelId,
                      style = MaterialTheme.typography.labelSmall,
                      color = cs.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(onClick = { onDeleteSession(session.id) }) {
                    Icon(
                      Icons.Rounded.DeleteOutline,
                      contentDescription = stringResource(R.string.cd_delete),
                      tint = cs.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChatEmptyState(
  settings: AppSettings,
  onPromptSelected: (String) -> Unit,
  onOpenModels: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current

  val starters =
    listOf(
      "Reply with exactly: ok" to "Verify zero-key Kilo Free gateway",
      "Give me a 1-line PowerShell command to check if http://127.0.0.1:8082/health returns 200." to
        "Health probe command for FCC",
      "Explain clearly how Free Claude Code routes Claude model names inside OpenCode." to
        "How FCC routing aliases work",
      "Write a minimal Kotlin OkHttp snippet to call https://api.kilo.ai/api/gateway/v1/chat/completions with kilo-auto/free." to
        "Generate gateway code snippet",
    )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Surface(
        modifier = Modifier.size(60.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.primaryContainer,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Terminal,
            contentDescription = null,
            tint = cs.primary,
            modifier = Modifier.size(30.dp),
          )
        }
      }
    }
    item {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "FreeAILol Console",
          style = MaterialTheme.typography.headlineMedium,
          color = cs.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Live keyless chat through Kilo Free Gateway or your own local Free Claude Code proxy.",
          style = MaterialTheme.typography.bodyMedium,
          color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusPill(
            text = "NO API KEY NEEDED",
            containerColor = cs.primaryContainer,
            contentColor = cs.onPrimaryContainer,
            showDot = true,
          )
          StatusPill(
            text = settings.gatewayModeEnum.shortLabel.uppercase(),
            containerColor = cs.secondaryContainer,
            contentColor = cs.onSecondaryContainer,
          )
        }
      }
    }
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = studio.amberContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, studio.amber.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            Icons.Rounded.Shield,
            contentDescription = null,
            tint = studio.amber,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Free auto-routing tiers may log prompts to improve partner models. Avoid sending secrets or private keys.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurface,
          )
        }
      }
    }
    item {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "QUICK LAUNCH",
          style = MaterialTheme.typography.labelSmall,
          color = cs.onSurfaceVariant,
          modifier = Modifier.padding(start = 4.dp),
        )
        starters.forEach { (prompt, subtitle) ->
          Surface(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onPromptSelected(prompt) },
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, studio.hairline),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                Icons.Rounded.Bolt,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(18.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.titleSmall,
                  color = cs.onSurface,
                )
                Text(
                  text = prompt,
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
        Spacer(Modifier.height(4.dp))
        OutlinedButton(
          onClick = onOpenModels,
          modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
          Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Pick model or switch route")
        }
      }
    }
  }
}

@Composable
private fun ChatMessageBubble(
  message: ChatMessage,
  onCopy: () -> Unit,
  onRetry: () -> Unit,
  onSwitchKiloFree: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val isUser = message.role == "user"

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
  ) {
    Column(
      modifier = Modifier.widthIn(max = if (isUser) 320.dp else 560.dp),
      horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
      Surface(
        shape =
          RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = if (isUser) 18.dp else 6.dp,
            bottomEnd = if (isUser) 6.dp else 18.dp,
          ),
        color =
          when {
            message.isError -> cs.errorContainer
            isUser -> cs.primaryContainer
            else -> cs.surfaceContainer
          },
        border =
          BorderStroke(
            1.dp,
            when {
              message.isError -> cs.error.copy(alpha = 0.5f)
              isUser -> cs.primary.copy(alpha = 0.35f)
              else -> studio.hairline
            },
          ),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (message.isError) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = cs.error,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Gateway Error",
                style = MaterialTheme.typography.titleSmall,
                color = cs.onErrorContainer,
              )
            }
          }

          val blocks = remember(message.content) { parseMessageBlocks(message.content) }
          blocks.forEach { block ->
            if (block.isCode) {
              CodeBlockCard(
                label = block.lang.ifBlank { "code" },
                code = block.text,
              )
            } else if (block.text.isNotBlank()) {
              Text(
                text = block.text,
                style = MaterialTheme.typography.bodyMedium,
                color =
                  when {
                    message.isError -> cs.onErrorContainer
                    isUser -> cs.onPrimaryContainer
                    else -> cs.onSurface
                  },
              )
            }
          }

          if (message.isError) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(onClick = onRetry) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Retry")
              }
              OutlinedButton(onClick = onSwitchKiloFree) {
                Text("Use Kilo Free")
              }
            }
          }
        }
      }

      if (!isUser && !message.isError) {
        Row(
          modifier = Modifier.padding(top = 2.dp, start = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = message.modelId,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (message.latencyMs > 0) {
            val formatted =
              if (message.latencyMs >= 1000) String.format("%.1fs", message.latencyMs / 1000f)
              else "${message.latencyMs}ms"
            Text(
              text = "• $formatted",
              style = MaterialTheme.typography.labelSmall,
              color = cs.primary,
            )
          }
          IconButton(onClick = onCopy) {
            Icon(
              Icons.Rounded.ContentCopy,
              contentDescription = stringResource(R.string.cd_copy),
              tint = cs.onSurfaceVariant,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TypingIndicatorRow(modelLabel: String) {
  val cs = MaterialTheme.colorScheme
  val transition = rememberInfiniteTransition(label = "typing")
  val pulse by
    transition.animateFloat(
      initialValue = 0.35f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
      label = "pulse",
    )

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = cs.surfaceContainer,
    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        Icons.Rounded.AutoAwesome,
        contentDescription = null,
        tint = cs.primary,
        modifier = Modifier.size(16.dp).alpha(pulse),
      )
      Text(
        text = "Routing via $modelLabel…",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = cs.onSurfaceVariant,
      )
    }
  }
}

private data class MessageBlock(val isCode: Boolean, val lang: String, val text: String)

private fun parseMessageBlocks(content: String): List<MessageBlock> {
  val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
  val result = mutableListOf<MessageBlock>()
  var cursor = 0
  regex.findAll(content).forEach { match ->
    if (match.range.first > cursor) {
      val plain = content.substring(cursor, match.range.first).trim()
      if (plain.isNotEmpty()) result.add(MessageBlock(false, "", plain))
    }
    val lang = match.groups[1]?.value.orEmpty()
    val code = match.groups[2]?.value.orEmpty().trimEnd()
    result.add(MessageBlock(true, lang, code))
    cursor = match.range.last + 1
  }
  if (cursor < content.length) {
    val tail = content.substring(cursor).trim()
    if (tail.isNotEmpty()) result.add(MessageBlock(false, "", tail))
  }
  return if (result.isEmpty()) listOf(MessageBlock(false, "", content)) else result
}
