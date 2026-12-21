package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.GatewayMode
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareText
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ThemePreference

@Composable
fun ConfigScreen(
  settings: AppSettings,
  generatedJson: String,
  enabledModelCount: Int,
  onSaveConfig: (
    mode: GatewayMode,
    fccBaseUrl: String,
    customProviderId: String,
    customProviderName: String,
    customGatewayUrl: String,
    customApiKey: String,
    systemPrompt: String,
  ) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val context = LocalContext.current

  var mode by remember { mutableStateOf(settings.gatewayModeEnum) }
  var fccUrl by remember { mutableStateOf(settings.fccBaseUrl) }
  var providerId by remember { mutableStateOf(settings.customProviderId) }
  var providerName by remember { mutableStateOf(settings.customProviderName) }
  var customUrl by remember { mutableStateOf(settings.customGatewayUrl) }
  var customApiKey by remember { mutableStateOf(settings.customApiKey) }
  var systemPrompt by remember { mutableStateOf(settings.systemPrompt) }
  var showKey by remember { mutableStateOf(false) }

  LaunchedEffect(settings) {
    mode = settings.gatewayModeEnum
    fccUrl = settings.fccBaseUrl
    providerId = settings.customProviderId
    providerName = settings.customProviderName
    customUrl = settings.customGatewayUrl
    customApiKey = settings.customApiKey
    systemPrompt = settings.systemPrompt
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        SectionHeader(
          title = "OpenCode Config",
          subtitle = "Live opencode.json builder & gateway routing",
          trailing = {
            StatusPill(
              text = "$enabledModelCount MODELS",
              containerColor = cs.primaryContainer,
              contentColor = cs.onPrimaryContainer,
            )
          },
        )
      }

      // Live opencode.json Export Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = cs.surfaceContainer,
          border = BorderStroke(1.dp, studio.hairline),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "opencode.json",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = "~/.config/opencode/",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  copyToClipboard(context, "opencode.json", generatedJson)
                  onNotify("Copied opencode.json")
                },
                modifier = Modifier.weight(1f).testTag("config_copy_json_button"),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy JSON")
              }
              OutlinedButton(
                onClick = { shareText(context, "opencode.json", generatedJson) },
                modifier = Modifier.weight(1f).testTag("config_share_json_button"),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share to PC")
              }
            }
            CodeBlockCard(
              label = "application/json",
              code = generatedJson,
              isJson = true,
              onCopied = { onNotify("Copied opencode.json") },
              copyTag = "config_code_copy_button",
            )
          }
        }
      }

      // Gateway & FCC Routing Form
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = cs.surfaceContainer,
          border = BorderStroke(1.dp, studio.hairline),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Gateway & FCC Connection",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Chat Mode",
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              GatewayMode.entries.forEach { entry ->
                FilterChip(
                  selected = mode == entry,
                  onClick = { mode = entry },
                  label = { Text(entry.shortLabel, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }

            OutlinedTextField(
              value = fccUrl,
              onValueChange = { fccUrl = it },
              label = { Text("FCC Server URL") },
              supportingText = { Text("Use http://127.0.0.1:8082 on PC or your LAN IP from Android") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("config_fcc_url_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = providerId,
                onValueChange = { providerId = it },
                label = { Text("custom_provider_id") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("config_provider_id_input"),
              )
              OutlinedTextField(
                value = providerName,
                onValueChange = { providerName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }

            if (mode == GatewayMode.CUSTOM) {
              OutlinedTextField(
                value = customUrl,
                onValueChange = { customUrl = it },
                label = { Text("Custom OpenAI-Compatible Base URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = customApiKey,
                onValueChange = { customApiKey = it },
                label = { Text("Optional API Key") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                  IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                      imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                      contentDescription = "Toggle key visibility",
                    )
                  }
                },
                modifier = Modifier.fillMaxWidth(),
              )
            }

            OutlinedTextField(
              value = systemPrompt,
              onValueChange = { systemPrompt = it },
              label = { Text("System Prompt (Chat)") },
              maxLines = 4,
              modifier = Modifier.fillMaxWidth(),
            )

            Button(
              onClick = {
                onSaveConfig(mode, fccUrl, providerId, providerName, customUrl, customApiKey, systemPrompt)
              },
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("config_save_button"),
            ) {
              Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Save Settings")
            }
          }
        }
      }

      // Appearance Selector
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = cs.surfaceContainer,
          border = BorderStroke(1.dp, studio.hairline),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Appearance",
              style = MaterialTheme.typography.titleMedium,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ThemePreference.entries.forEach { pref ->
                val label =
                  when (pref) {
                    ThemePreference.DARK -> "Obsidian"
                    ThemePreference.LIGHT -> "Paper"
                    ThemePreference.SYSTEM -> "System"
                  }
                FilterChip(
                  selected = settings.themePreferenceEnum == pref,
                  onClick = { onSelectTheme(pref) },
                  label = { Text(label) },
                  leadingIcon = {
                    when (pref) {
                      ThemePreference.DARK ->
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                      ThemePreference.LIGHT ->
                        Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
                      ThemePreference.SYSTEM -> Unit
                    }
                  },
                  modifier = Modifier.testTag("theme_chip_${pref.name.lowercase()}"),
                )
              }
            }
          }
        }
      }

      item {
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}
