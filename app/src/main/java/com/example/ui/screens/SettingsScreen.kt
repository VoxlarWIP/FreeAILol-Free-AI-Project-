package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocalSnapshotInfo
import com.example.data.model.AiPreferenceRules
import com.example.data.model.AiPreferences
import com.example.data.model.AppSettings
import com.example.data.model.GatewayMode
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareText
import com.example.ui.theme.AccentSwatches
import com.example.ui.theme.AnimationMode
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.UiDensity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsTab(val label: String) {
  THEME("Theme"),
  AI_MEMORY("AI Memory"),
  CHAT_AI("Chat & AI"),
  BACKUP("Backup & JSON"),
}

@Composable
fun SettingsScreen(
  settings: AppSettings,
  aiPreferences: AiPreferences,
  generatedJson: String,
  enabledModelCount: Int,
  snapshotInfo: LocalSnapshotInfo,
  onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
  onUpdateAiPrefs: ((AiPreferences) -> AiPreferences) -> Unit,
  onReplayIntro: () -> Unit,
  onRequestDownloadBackup: () -> Unit,
  onRequestUploadBackup: () -> Unit,
  onSaveLocalSnapshot: () -> Unit,
  onResetClaudeOnly: () -> Unit,
  onWipeAllData: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  var activeTab by remember { mutableStateOf(SettingsTab.THEME) }
  var showWipeStep1 by remember { mutableStateOf(false) }
  var showWipeStep2 by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(studio.density.listGap),
    ) {
      item {
        SectionHeader(
          title = "Settings",
          subtitle = "Customize every pixel, AI memory & local backups",
          trailing = {
            OutlinedButton(
              onClick = onReplayIntro,
              modifier = Modifier.testTag("settings_replay_intro_button"),
            ) {
              Icon(Icons.Rounded.PlayCircleOutline, null, Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Intro")
            }
          },
        )
      }

      // Section Switcher Pills
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SettingsTab.entries.forEach { tab ->
            FilterChip(
              selected = activeTab == tab,
              onClick = { activeTab = tab },
              label = { Text(tab.label) },
              modifier = Modifier.testTag("settings_tab_${tab.name.lowercase()}"),
            )
          }
        }
      }

      when (activeTab) {
        SettingsTab.THEME -> item { ThemeSettingsSection(settings, onUpdateSettings) }
        SettingsTab.AI_MEMORY -> item { AiMemorySettingsSection(settings, aiPreferences, onUpdateAiPrefs) }
        SettingsTab.CHAT_AI -> item { ChatAndGenerationSection(settings, onUpdateSettings) }
        SettingsTab.BACKUP ->
          item {
            BackupAndJsonSection(
              generatedJson = generatedJson,
              enabledModelCount = enabledModelCount,
              snapshotInfo = snapshotInfo,
              onDownload = onRequestDownloadBackup,
              onUpload = onRequestUploadBackup,
              onSnapshot = onSaveLocalSnapshot,
              onResetClaudeOnly = onResetClaudeOnly,
              onRequestWipe = { showWipeStep1 = true },
              onNotify = onNotify,
            )
          }
      }

      item { Spacer(Modifier.height(16.dp)) }
    }
  }

  if (showWipeStep1) {
    AlertDialog(
      onDismissRequest = { showWipeStep1 = false },
      icon = { Icon(Icons.Rounded.WarningAmber, null, tint = studio.amber) },
      title = { Text("Delete All Local Data?") },
      text = {
        Text("Everything in com.fai.lol — chat history, AI preferences, workflows, custom models, and theme settings — is stored only on this device. Download a backup first if you want to keep it.")
      },
      confirmButton = {
        Button(
          onClick = {
            showWipeStep1 = false
            showWipeStep2 = true
          },
          colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
        ) { Text("Continue") }
      },
      dismissButton = { TextButton(onClick = { showWipeStep1 = false }) { Text("Cancel") } },
    )
  }

  if (showWipeStep2) {
    AlertDialog(
      onDismissRequest = { showWipeStep2 = false },
      icon = { Icon(Icons.Rounded.DeleteForever, null, tint = cs.error) },
      title = { Text("Final Confirmation") },
      text = { Text("This cannot be undone. Wipe everything and reset fAI.lol back to Claude Opus 5.5 default?") },
      confirmButton = {
        Button(
          onClick = {
            showWipeStep2 = false
            onWipeAllData()
          },
          colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
          modifier = Modifier.testTag("confirm_wipe_all_button"),
        ) { Text("Wipe Everything") }
      },
      dismissButton = { TextButton(onClick = { showWipeStep2 = false }) { Text("Keep Data") } },
    )
  }
}

@Composable
private fun ThemeSettingsSection(
  settings: AppSettings,
  onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current

  Column(verticalArrangement = Arrangement.spacedBy(studio.density.listGap)) {
    SettingsCard(title = "Theme Preset") {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ThemePreset.entries.forEach { preset ->
          val selected = settings.themePresetEnum == preset
          Surface(
            modifier =
              Modifier
                .width(104.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onUpdateSettings { it.copy(themePreset = preset.name) } }
                .testTag("theme_preset_${preset.name.lowercase()}"),
            shape = RoundedCornerShape(14.dp),
            color = preset.bg,
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) cs.primary else preset.hairline),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(preset.primary))
                Box(Modifier.size(14.dp).clip(CircleShape).background(preset.tertiary))
              }
              Text(
                text = preset.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = if (preset.isLight) Color(0xFF0A120A) else Color(0xFFF3F6F3),
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    SettingsCard(title = "Custom Accent Override") {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AccentSwatches.forEach { (hex, color) ->
          val isDefault = hex.isEmpty()
          val selected = settings.customAccentHex.equals(hex, ignoreCase = true)
          Box(
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onUpdateSettings { it.copy(customAccentHex = hex) } },
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(if (isDefault) settings.themePresetEnum.primary else color)
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) cs.onBackground else cs.outlineVariant,
                    shape = CircleShape,
                  ),
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  Icons.Rounded.Check,
                  contentDescription = "Selected accent",
                  tint = Color.Black,
                  modifier = Modifier.size(16.dp),
                )
              } else if (isDefault) {
                Icon(
                  Icons.Rounded.AutoAwesome,
                  contentDescription = "Preset default",
                  tint = Color.Black.copy(alpha = 0.7f),
                  modifier = Modifier.size(14.dp),
                )
              }
            }
          }
        }
      }
    }

    SettingsCard(title = "Typography & Geometry") {
      Text("Font Family", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFontChoice.entries.forEach { choice ->
          FilterChip(
            selected = settings.fontChoiceEnum == choice,
            onClick = { onUpdateSettings { it.copy(fontChoice = choice.name) } },
            label = { Text(choice.label) },
          )
        }
      }

      SliderRow(
        label = "UI Font Scale",
        valueText = "${(settings.fontScale * 100).toInt()}%",
        value = settings.fontScale,
        range = 0.85f..1.20f,
        onChange = { v -> onUpdateSettings { it.copy(fontScale = v) } },
      )
      SliderRow(
        label = "Code Font Size",
        valueText = "${settings.codeFontSizeSp.toInt()}sp",
        value = settings.codeFontSizeSp,
        range = 10f..16f,
        onChange = { v -> onUpdateSettings { it.copy(codeFontSizeSp = v) } },
      )
      SliderRow(
        label = "Corner Radius",
        valueText = "${settings.cornerRadiusDp.toInt()}dp",
        value = settings.cornerRadiusDp,
        range = 6f..24f,
        onChange = { v -> onUpdateSettings { it.copy(cornerRadiusDp = v) } },
      )

      Text("Layout Density", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UiDensity.entries.forEach { d ->
          FilterChip(
            selected = settings.densityEnum == d,
            onClick = { onUpdateSettings { it.copy(uiDensity = d.name) } },
            label = { Text(d.label) },
          )
        }
      }
    }

    SettingsCard(title = "Effects & Motion") {
      SliderRow(
        label = "Ambient Glow Intensity",
        valueText = "${(settings.glowIntensity * 100).toInt()}%",
        value = settings.glowIntensity,
        range = 0f..1.5f,
        onChange = { v -> onUpdateSettings { it.copy(glowIntensity = v) } },
      )
      ToggleRow(
        title = "Crisp Hairline Borders",
        subtitle = "Show thin geometric borders around cards and code blocks",
        checked = settings.showBorderHighlight,
        onCheckedChange = { c -> onUpdateSettings { it.copy(showBorderHighlight = c) } },
      )
      Text("Animation Mode", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimationMode.entries.forEach { mode ->
          FilterChip(
            selected = settings.animationModeEnum == mode,
            onClick = { onUpdateSettings { it.copy(animationMode = mode.name) } },
            label = { Text(mode.label) },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMemorySettingsSection(
  settings: AppSettings,
  prefs: AiPreferences,
  onUpdatePrefs: ((AiPreferences) -> AiPreferences) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val assembledPreview =
    remember(settings.systemPrompt, prefs) {
      prefs.buildSystemContext(settings.systemPrompt)
    }

  Column(verticalArrangement = Arrangement.spacedBy(studio.density.listGap)) {
    SettingsCard(title = "AI Preferences (Memory)") {
      ToggleRow(
        title = "Let AI Read These Preferences",
        subtitle = "Automatically injected into every Chat & AI Workflow step",
        checked = prefs.isEnabled,
        onCheckedChange = { c -> onUpdatePrefs { it.copy(isEnabled = c) } },
      )
      OutlinedTextField(
        value = prefs.preferredName,
        onValueChange = { v -> onUpdatePrefs { it.copy(preferredName = v) } },
        label = { Text("Your Name / Handle") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_pref_name_input"),
      )
      OutlinedTextField(
        value = prefs.userRole,
        onValueChange = { v -> onUpdatePrefs { it.copy(userRole = v) } },
        label = { Text("Role / Expertise (e.g. Android Dev, Founder)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = prefs.primaryStack,
        onValueChange = { v -> onUpdatePrefs { it.copy(primaryStack = v) } },
        label = { Text("Preferred Tech Stack / Tools") },
        placeholder = { Text("Kotlin, Compose, Python, OpenCode, FCC…") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = prefs.outputLanguage,
        onValueChange = { v -> onUpdatePrefs { it.copy(outputLanguage = v) } },
        label = { Text("Output Language") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    SettingsCard(title = "Response Style & Quick Rules") {
      ChipGroupRow(
        label = "Tone",
        options = listOf("Direct", "Friendly", "Technical", "Minimal"),
        selected = prefs.responseTone,
        onSelect = { v -> onUpdatePrefs { it.copy(responseTone = v) } },
      )
      ChipGroupRow(
        label = "Length",
        options = listOf("Short", "Balanced", "Detailed"),
        selected = prefs.responseLength,
        onSelect = { v -> onUpdatePrefs { it.copy(responseLength = v) } },
      )
      ChipGroupRow(
        label = "Code Comments",
        options = listOf("None", "Minimal", "Explained"),
        selected = prefs.codeCommentStyle,
        onSelect = { v -> onUpdatePrefs { it.copy(codeCommentStyle = v) } },
      )

      Text("Active Rules", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val currentRules = prefs.activeRulesSet
        AiPreferenceRules.forEach { rule ->
          FilterChip(
            selected = rule.key in currentRules,
            onClick = {
              onUpdatePrefs { current ->
                val set = current.activeRulesSet.toMutableSet()
                if (!set.add(rule.key)) set.remove(rule.key)
                current.copy(activeRulesCsv = set.joinToString(","))
              }
            },
            label = { Text(rule.label) },
          )
        }
      }

      OutlinedTextField(
        value = prefs.customInstructions,
        onValueChange = { v -> onUpdatePrefs { it.copy(customInstructions = v) } },
        label = { Text("Custom Instructions for AI to Read") },
        placeholder = { Text("Always output runnable code. Avoid filler intros. Prefer concise bullets…") },
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth().testTag("ai_pref_custom_instructions"),
      )
    }

    SettingsCard(title = "Live System Context Preview") {
      CodeBlockCard(label = "Injected into every request", code = assembledPreview)
    }
  }
}

@Composable
private fun ChatAndGenerationSection(
  settings: AppSettings,
  onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  var showKey by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(studio.density.listGap)) {
    SettingsCard(title = "Gateway & FCC Routing") {
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GatewayMode.entries.forEach { mode ->
          FilterChip(
            selected = settings.gatewayModeEnum == mode,
            onClick = { onUpdateSettings { it.copy(gatewayMode = mode.name) } },
            label = { Text(mode.shortLabel) },
          )
        }
      }
      OutlinedTextField(
        value = settings.fccBaseUrl,
        onValueChange = { v -> onUpdateSettings { it.copy(fccBaseUrl = v) } },
        label = { Text("FCC Server URL") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("config_fcc_url_input"),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = settings.customProviderId,
          onValueChange = { v -> onUpdateSettings { it.copy(customProviderId = v) } },
          label = { Text("custom_provider_id") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = settings.customProviderName,
          onValueChange = { v -> onUpdateSettings { it.copy(customProviderName = v) } },
          label = { Text("Display Name") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
      if (settings.gatewayModeEnum == GatewayMode.CUSTOM) {
        OutlinedTextField(
          value = settings.customGatewayUrl,
          onValueChange = { v -> onUpdateSettings { it.copy(customGatewayUrl = v) } },
          label = { Text("Custom OpenAI-Compatible Base URL") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = settings.customApiKey,
          onValueChange = { v -> onUpdateSettings { it.copy(customApiKey = v) } },
          label = { Text("Optional API Key") },
          singleLine = true,
          visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showKey = !showKey }) {
              Icon(if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Toggle key")
            }
          },
          modifier = Modifier.fillMaxWidth(),
        )
      }
      OutlinedTextField(
        value = settings.systemPrompt,
        onValueChange = { v -> onUpdateSettings { it.copy(systemPrompt = v) } },
        label = { Text("Base System Prompt") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    SettingsCard(title = "AI Generation Parameters") {
      SliderRow(
        label = "Temperature (Creativity)",
        valueText = String.format(Locale.US, "%.2f", settings.temperature),
        value = settings.temperature,
        range = 0f..1.4f,
        onChange = { v -> onUpdateSettings { it.copy(temperature = v) } },
      )
      SliderRow(
        label = "Max Output Tokens",
        valueText = "${settings.maxTokens}",
        value = settings.maxTokens.toFloat(),
        range = 256f..8192f,
        onChange = { v -> onUpdateSettings { it.copy(maxTokens = (v.toInt() / 128) * 128) } },
      )
      SliderRow(
        label = "Top-P Sampling",
        valueText = String.format(Locale.US, "%.2f", settings.topP),
        value = settings.topP,
        range = 0.2f..1.0f,
        onChange = { v -> onUpdateSettings { it.copy(topP = v) } },
      )
      SliderRow(
        label = "History Context Window",
        valueText = "${settings.historyWindow} msgs",
        value = settings.historyWindow.toFloat(),
        range = 2f..36f,
        onChange = { v -> onUpdateSettings { it.copy(historyWindow = v.toInt()) } },
      )
    }

    SettingsCard(title = "Chat Experience") {
      ToggleRow("Auto-Scroll Replies", "Keep view pinned to latest message", settings.autoScroll) { c ->
        onUpdateSettings { it.copy(autoScroll = c) }
      }
      ToggleRow("Show Timestamps", "Display subtle time labels on messages", settings.showTimestamps) { c ->
        onUpdateSettings { it.copy(showTimestamps = c) }
      }
      ToggleRow("Show Latency Pill", "Display response time in ms / seconds", settings.showLatency) { c ->
        onUpdateSettings { it.copy(showLatency = c) }
      }
      ToggleRow("Show Model Slug", "Display which model answered each bubble", settings.showModelSlug) { c ->
        onUpdateSettings { it.copy(showModelSlug = c) }
      }
      ToggleRow("Haptic Feedback", "Subtle tap vibration on send & completion", settings.enableHaptics) { c ->
        onUpdateSettings { it.copy(enableHaptics = c) }
      }
      ToggleRow("Syntax Code Cards", "Render ``` code fences in copyable dark cards", settings.enableMarkdownCode) { c ->
        onUpdateSettings { it.copy(enableMarkdownCode = c) }
      }
      ToggleRow("Send on Enter", "Submit message with keyboard Enter action", settings.sendOnEnter) { c ->
        onUpdateSettings { it.copy(sendOnEnter = c) }
      }
    }
  }
}

@Composable
private fun BackupAndJsonSection(
  generatedJson: String,
  enabledModelCount: Int,
  snapshotInfo: LocalSnapshotInfo,
  onDownload: () -> Unit,
  onUpload: () -> Unit,
  onSnapshot: () -> Unit,
  onResetClaudeOnly: () -> Unit,
  onRequestWipe: () -> Unit,
  onNotify: (String) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val context = LocalContext.current

  Column(verticalArrangement = Arrangement.spacedBy(studio.density.listGap)) {
    // Mandatory Local-Storage Warning Banner
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(studio.cornerRadius),
      color = studio.amberContainer.copy(alpha = 0.55f),
      border = BorderStroke(1.dp, studio.amber.copy(alpha = 0.6f)),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Icon(Icons.Rounded.WarningAmber, null, tint = studio.amber, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.local_storage_warning_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = studio.amber,
          )
          Text(
            text = stringResource(R.string.local_storage_warning_body),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurface,
          )
        }
      }
    }

    // Download / Upload Backup Card
    SettingsCard(title = "Full Backup & Restore (.json)") {
      Text(
        text = "Exports and restores chats, messages, AI memory preferences, workflows, models, and every theme/setting in one portable file.",
        style = MaterialTheme.typography.bodySmall,
        color = cs.onSurfaceVariant,
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onDownload,
          modifier = Modifier.weight(1f).height(48.dp).testTag("backup_download_button"),
        ) {
          Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Download")
        }
        OutlinedButton(
          onClick = onUpload,
          modifier = Modifier.weight(1f).height(48.dp).testTag("backup_upload_button"),
        ) {
          Icon(Icons.Rounded.UploadFile, null, Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Restore")
        }
      }
      OutlinedButton(
        onClick = onSnapshot,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Rounded.Save, null, Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Save Snapshot to com.fai.lol/backups")
      }
      val latestText =
        if (snapshotInfo.lastSnapshotTime > 0L) {
          val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(snapshotInfo.lastSnapshotTime))
          "${snapshotInfo.fileCount} snapshot(s) • latest $fmt"
        } else {
          "No local snapshots saved yet inside ${snapshotInfo.folderPath}"
        }
      Text(latestText, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    }

    // Live opencode.json Export
    SettingsCard(title = "OpenCode Config (opencode.json)") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusPill("$enabledModelCount ENABLED", cs.primaryContainer, cs.primary)
        Text("~/.config/opencode/", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            copyToClipboard(context, "opencode.json", generatedJson)
            onNotify("Copied opencode.json")
          },
          modifier = Modifier.weight(1f).testTag("config_copy_json_button"),
        ) {
          Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Copy JSON")
        }
        OutlinedButton(
          onClick = { shareText(context, "opencode.json", generatedJson) },
          modifier = Modifier.weight(1f).testTag("config_share_json_button"),
        ) {
          Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Share")
        }
      }
      CodeBlockCard(label = "opencode.json", code = generatedJson, isJson = true, onCopied = { onNotify("Copied") })
    }

    // Danger Zone
    SettingsCard(title = "Reset & Danger Zone") {
      OutlinedButton(
        onClick = onResetClaudeOnly,
        modifier = Modifier.fillMaxWidth().testTag("reset_claude_only_button"),
      ) {
        Icon(Icons.Rounded.RestartAlt, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Reset Models: Claude Opus 5.5 Only")
      }
      Button(
        onClick = onRequestWipe,
        colors = ButtonDefaults.buttonColors(containerColor = cs.errorContainer, contentColor = cs.error),
        modifier = Modifier.fillMaxWidth().testTag("wipe_all_local_data_button"),
      ) {
        Icon(Icons.Rounded.DeleteForever, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Wipe All Local Data")
      }
    }
  }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(studio.cornerRadius),
    color = cs.surfaceContainer,
    border = if (studio.borderWidth > 0.dp) BorderStroke(studio.borderWidth, studio.hairline) else null,
  ) {
    Column(
      modifier = Modifier.padding(studio.density.cardPad),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
      content()
    }
  }
}

@Composable
private fun SliderRow(
  label: String,
  valueText: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  onChange: (Float) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
      Text(valueText, style = MaterialTheme.typography.labelSmall, color = cs.primary)
    }
    Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun ChipGroupRow(
  label: String,
  options: List<String>,
  selected: String,
  onSelect: (String) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      options.forEach { option ->
        FilterChip(selected = selected == option, onClick = { onSelect(option) }, label = { Text(option) })
      }
    }
  }
}
