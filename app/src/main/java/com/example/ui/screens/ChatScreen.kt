package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
  settings: AppSettings,
  aiMemoryActive: Boolean,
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
  onOpenAiMemory: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current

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

  val triggerSend: (String) -> Unit = { raw ->
    if (raw.isNotBlank() && !isSending) {
      if (settings.enableHaptics) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
      onSendMessage(raw)
    }
  }

  LaunchedEffect(messages.size, isSending, settings.autoScroll) {
    if (settings.autoScroll) {
      val targetIndex = messages.size + (if (isSending) 1 else 0)
      if (targetIndex > 0) listState.animateScrollToItem(targetIndex - 1)
    }
  }

  Column(
    modifier = modifier.fillMaxSize().imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Minimalist Top Console Bar
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = cs.surface.copy(alpha = 0.88f),
    ) {
      Column {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Surface(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(studio.cornerRadius))
                .clickable { showModelSheet = true }
                .testTag("chat_model_picker_button"),
            shape = RoundedCornerShape(studio.cornerRadius),
            color = cs.surfaceContainerHigh,
            border = if (studio.borderWidth > 0.dp) BorderStroke(studio.borderWidth, studio.hairline) else null,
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
                    .background(cs.primary)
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
                    else settings.gatewayModeEnum.shortLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(Icons.Rounded.ExpandMore, "Switch model", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
          }

          IconButton(
            onClick = onOpenAiMemory,
            modifier = Modifier.testTag("chat_ai_memory_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Psychology,
              contentDescription = "AI Memory preferences",
              tint = if (aiMemoryActive) cs.primary else cs.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = { showHistorySheet = true },
            modifier = Modifier.testTag("chat_history_button"),
          ) {
            Icon(Icons.Rounded.History, stringResource(R.string.cd_history), tint = cs.onSurface)
          }
          IconButton(
            onClick = onNewChat,
            modifier = Modifier.testTag("chat_new_button"),
          ) {
            Icon(Icons.Rounded.Add, stringResource(R.string.cd_new_chat), tint = cs.primary)
          }
        }
        if (studio.borderWidth > 0.dp) {
          Box(Modifier.fillMaxWidth().height(1.dp).background(studio.hairline))
        }
      }
    }

    // Message Area
    Box(
      modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 840.dp)
    ) {
      if (messages.isEmpty() && !isSending) {
        ChatEmptyState(
          settings = settings,
          aiMemoryActive = aiMemoryActive,
          onPromptSelected = triggerSend,
          onOpenModels = { showModelSheet = true },
        )
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = studio.density.cardPad),
          verticalArrangement = Arrangement.spacedBy(studio.density.listGap),
        ) {
          items(messages, key = { it.id }) { msg ->
            ChatMessageBubble(
              message = msg,
              settings = settings,
              onCopy = {
                copyToClipboard(context, "Reply", msg.content)
                onNotify("Copied to clipboard")
              },
              onRetry = {
                val lastUser = messages.lastOrNull { it.role == "user" }?.content
                if (!lastUser.isNullOrBlank()) triggerSend(lastUser)
              },
              onSwitchClaudeDefault = {
                onSelectGatewayMode(GatewayMode.KILO_DIRECT)
                onSelectModel(CuratedCatalog.CLAUDE_OPUS_55_ID)
              },
            )
          }
          if (isSending) {
            item(key = "typing_indicator") {
              TypingIndicatorRow(modelLabel = settings.activeModelId)
            }
          }
        }
      }
    }

    // Minimalist Composer Bar
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = cs.surface.copy(alpha = 0.94f),
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (studio.borderWidth > 0.dp) {
          Box(Modifier.fillMaxWidth().height(1.dp).background(studio.hairline))
        }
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
                text = "Message ${activeModel?.displayName ?: settings.activeModelId}…",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            shape = RoundedCornerShape((studio.cornerRadius.value * 1.35f).coerceAtMost(26f).dp),
            maxLines = 5,
            keyboardOptions =
              KeyboardOptions(
                imeAction = if (settings.sendOnEnter) ImeAction.Send else ImeAction.Default
              ),
            keyboardActions =
              KeyboardActions(
                onSend = {
                  val out = promptText
                  promptText = ""
                  triggerSend(out)
                }
              ),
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
                  triggerSend(sending)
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

  // Model Picker Bottom Sheet (enabled models prioritized)
  if (showModelSheet) {
    val enabledFirst = remember(models) { models.sortedByDescending { it.isEnabledInConfig } }
    ModalBottomSheet(
      onDismissRequest = { showModelSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = cs.surfaceContainerLow,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Active Model & Route", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
          IconButton(onClick = { showModelSheet = false }) { Icon(Icons.Rounded.Close, "Close") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          GatewayMode.entries.forEach { mode ->
            FilterChip(
              selected = settings.gatewayModeEnum == mode,
              onClick = { onSelectGatewayMode(mode) },
              label = { Text(mode.shortLabel, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Text("Endpoint: ${settings.effectiveChatBaseUrl()}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        LazyColumn(modifier = Modifier.fillMaxWidth().height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items(enabledFirst, key = { it.id }) { model ->
            val selected = model.id == settings.activeModelId
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(studio.cornerRadius))
                  .clickable {
                    onSelectModel(model.id)
                    showModelSheet = false
                  },
              shape = RoundedCornerShape(studio.cornerRadius),
              color = if (selected) cs.primaryContainer.copy(alpha = 0.5f) else cs.surfaceContainer,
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
                    model.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (model.isEnabledInConfig) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(model.id, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!model.isEnabledInConfig) {
                  StatusPill("OFF", cs.surfaceContainerHighest, cs.onSurfaceVariant)
                }
                if (selected) {
                  Icon(Icons.Rounded.CheckCircle, "Selected", tint = cs.primary, modifier = Modifier.size(20.dp))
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Conversations", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
          OutlinedButton(onClick = { onNewChat(); showHistorySheet = false }) {
            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("New")
          }
        }
        if (sessions.isEmpty()) {
          Text(
            "No saved conversations yet. All history stays strictly inside com.fai.lol on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 20.dp),
          )
        } else {
          LazyColumn(modifier = Modifier.fillMaxWidth().height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sessions, key = { it.id }) { session ->
              val isActive = session.id == activeSessionId
              Surface(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(studio.cornerRadius))
                    .clickable {
                      onSelectSession(session.id)
                      showHistorySheet = false
                    },
                shape = RoundedCornerShape(studio.cornerRadius),
                color = if (isActive) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainer,
                border = BorderStroke(1.dp, if (isActive) cs.primary else studio.hairline),
              ) {
                Row(
                  modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(session.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(session.modelId, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  IconButton(onClick = { onDeleteSession(session.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.cd_delete), tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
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
  aiMemoryActive: Boolean,
  onPromptSelected: (String) -> Unit,
  onOpenModels: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current

  val starters =
    listOf(
      "Reply with exactly: ok" to "Quick zero-key gateway ping",
      "Give me a 1-line PowerShell check for http://127.0.0.1:8082/health." to "FCC server health command",
      "Explain how OpenCode maps Claude Opus 5.5 through Free Claude Code." to "How Claude 5.5 routing works",
    )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Surface(
        modifier = Modifier.size(68.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
      ) {
        Image(
          painter = painterResource(R.drawable.fai_logo),
          contentDescription = stringResource(R.string.cd_app_logo),
          contentScale = ContentScale.Crop,
        )
      }
    }
    item {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("fAI.lol", style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
        Spacer(Modifier.height(4.dp))
        Text(
          "Minimalist zero-key AI workspace powered by ${settings.activeModelId}.",
          style = MaterialTheme.typography.bodyMedium,
          color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusPill("CLAUDE 5.5 ON", cs.primaryContainer, cs.primary, showDot = true)
          if (aiMemoryActive) {
            StatusPill("MEMORY ON", cs.tertiaryContainer, cs.onTertiaryContainer)
          }
        }
      }
    }
    item {
      Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        starters.forEach { (prompt, subtitle) ->
          Surface(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(studio.cornerRadius))
                .clickable { onPromptSelected(prompt) },
            shape = RoundedCornerShape(studio.cornerRadius),
            color = cs.surfaceContainer,
            border = if (studio.borderWidth > 0.dp) BorderStroke(studio.borderWidth, studio.hairline) else null,
          ) {
            Row(
              modifier = Modifier.padding(studio.density.cardPad),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Rounded.Bolt, null, tint = cs.primary, modifier = Modifier.size(18.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(subtitle, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(prompt, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }
    }
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(studio.cornerRadius),
        color = studio.amberContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, studio.amber.copy(alpha = 0.32f)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.Shield, null, tint = studio.amber, modifier = Modifier.size(16.dp))
          Text(
            "Local-only storage (com.fai.lol). Download a backup in Settings before uninstalling.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
          )
        }
      }
    }
    item {
      OutlinedButton(onClick = onOpenModels) {
        Icon(Icons.Rounded.Hub, null, Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Manage Models")
      }
    }
  }
}

@Composable
private fun ChatMessageBubble(
  message: ChatMessage,
  settings: AppSettings,
  onCopy: () -> Unit,
  onRetry: () -> Unit,
  onSwitchClaudeDefault: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val isUser = message.role == "user"
  val r = studio.cornerRadius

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
            topStart = r,
            topEnd = r,
            bottomStart = if (isUser) r else (r.value * 0.35f).dp,
            bottomEnd = if (isUser) (r.value * 0.35f).dp else r,
          ),
        color =
          when {
            message.isError -> cs.errorContainer
            isUser -> cs.primaryContainer
            else -> cs.surfaceContainer
          },
        border =
          if (studio.borderWidth > 0.dp) {
            BorderStroke(
              studio.borderWidth,
              when {
                message.isError -> cs.error.copy(alpha = 0.5f)
                isUser -> cs.primary.copy(alpha = 0.38f)
                else -> studio.hairline
              },
            )
          } else null,
      ) {
        Column(modifier = Modifier.padding(studio.density.cardPad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (message.isError) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Rounded.ErrorOutline, null, tint = cs.error, modifier = Modifier.size(16.dp))
              Text("Gateway Error", style = MaterialTheme.typography.titleSmall, color = cs.onErrorContainer)
            }
          }

          if (settings.enableMarkdownCode) {
            val blocks = remember(message.content) { parseMessageBlocks(message.content) }
            blocks.forEach { block ->
              if (block.isCode) {
                CodeBlockCard(label = block.lang.ifBlank { "code" }, code = block.text)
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
          } else {
            Text(
              text = message.content,
              style = MaterialTheme.typography.bodyMedium,
              color =
                when {
                  message.isError -> cs.onErrorContainer
                  isUser -> cs.onPrimaryContainer
                  else -> cs.onSurface
                },
            )
          }

          if (message.isError) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(onClick = onRetry) {
                Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Retry")
              }
              OutlinedButton(onClick = onSwitchClaudeDefault) { Text("Reset Default") }
            }
          }
        }
      }

      if (!isUser && !message.isError && (settings.showModelSlug || settings.showLatency || settings.showTimestamps)) {
        Row(
          modifier = Modifier.padding(top = 2.dp, start = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (settings.showModelSlug) {
            Text(
              text = message.modelId,
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
          }
          if (settings.showLatency && message.latencyMs > 0) {
            val formatted =
              if (message.latencyMs >= 1000) String.format(Locale.US, "%.1fs", message.latencyMs / 1000f)
              else "${message.latencyMs}ms"
            Text(text = formatted, style = MaterialTheme.typography.labelSmall, color = cs.primary)
          }
          if (settings.showTimestamps) {
            val timeStr = remember(message.createdAt) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAt)) }
            Text(text = timeStr, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
          }
          IconButton(onClick = onCopy) {
            Icon(Icons.Rounded.ContentCopy, stringResource(R.string.cd_copy), tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
          }
        }
      } else if (isUser && settings.showTimestamps) {
        val timeStr = remember(message.createdAt) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAt)) }
        Text(
          text = timeStr,
          style = MaterialTheme.typography.labelSmall,
          color = cs.onSurfaceVariant,
          modifier = Modifier.padding(top = 2.dp, end = 4.dp),
        )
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
    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.3f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Rounded.AutoAwesome, null, tint = cs.primary, modifier = Modifier.size(16.dp).alpha(pulse))
      Text(
        text = "Thinking ($modelLabel)…",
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
