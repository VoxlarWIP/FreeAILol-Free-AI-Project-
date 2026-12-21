package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ModelFamily
import com.example.data.model.ModelItem
import com.example.data.model.ModelSource
import com.example.ui.SyncBannerState
import com.example.ui.components.FamilyBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalStudioColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(
  allModels: List<ModelItem>,
  filteredModels: List<ModelItem>,
  activeModelId: String,
  searchQuery: String,
  selectedFamily: ModelFamily,
  freeOnly: Boolean,
  enabledOnly: Boolean,
  syncState: SyncBannerState,
  onSearchChange: (String) -> Unit,
  onSelectFamily: (ModelFamily) -> Unit,
  onFreeOnlyChange: (Boolean) -> Unit,
  onEnabledOnlyChange: (Boolean) -> Unit,
  onSyncLiveCatalog: () -> Unit,
  onDismissSyncBanner: () -> Unit,
  onToggleEnabled: (ModelItem, Boolean) -> Unit,
  onToggleFavorite: (ModelItem) -> Unit,
  onUseInChat: (ModelItem) -> Unit,
  onDeleteModel: (String) -> Unit,
  onAddCustomModel: (
    id: String,
    displayName: String,
    providerLabel: String,
    contextLimit: Int,
    outputLimit: Int,
    isFree: Boolean,
    supportsTools: Boolean,
    supportsVision: Boolean,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  var showAddSheet by remember { mutableStateOf(false) }

  val enabledCount = remember(allModels) { allModels.count { it.isEnabledInConfig } }
  val freeCount = remember(allModels) { allModels.count { it.isFree } }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          SectionHeader(
            title = "Model Hub",
            subtitle = "Zero-trash roster synced for OpenCode & FCC",
            trailing = {
              OutlinedButton(
                onClick = onSyncLiveCatalog,
                enabled = !syncState.isSyncing,
                modifier = Modifier.testTag("sync_kilo_models_button"),
              ) {
                if (syncState.isSyncing) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                  )
                } else {
                  Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(if (syncState.isSyncing) "Syncing" else "Sync Kilo")
              }
            },
          )
        }

        // Metric Summary Strip
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MetricTile(
              label = "CURATED",
              value = "${allModels.size}",
              accentColor = cs.onSurface,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "FREE TIER",
              value = "$freeCount",
              accentColor = cs.primary,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              label = "IN CONFIG",
              value = "$enabledCount",
              accentColor = cs.secondary,
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Sync Feedback Banner
        item {
          AnimatedVisibility(visible = syncState.message != null) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = if (syncState.isError) cs.errorContainer else cs.primaryContainer.copy(alpha = 0.55f),
              border =
                BorderStroke(
                  1.dp,
                  if (syncState.isError) cs.error.copy(alpha = 0.4f) else cs.primary.copy(alpha = 0.4f),
                ),
            ) {
              Row(
                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = syncState.message.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = if (syncState.isError) cs.onErrorContainer else cs.onPrimaryContainer,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismissSyncBanner) {
                  Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    modifier = Modifier.size(16.dp),
                    tint = if (syncState.isError) cs.onErrorContainer else cs.onPrimaryContainer,
                  )
                }
              }
            }
          }
        }

        // Search Bar
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth().testTag("models_search_input"),
            placeholder = { Text("Search GPT, Gemini, Kimi, Grok, DeepSeek…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
          )
        }

        // Family Filter Chips + Free Only toggle
        item {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = enabledOnly,
              onClick = { onEnabledOnlyChange(!enabledOnly) },
              label = { Text("Enabled ($enabledCount)") },
              modifier = Modifier.testTag("filter_enabled_only_chip"),
            )
            FilterChip(
              selected = freeOnly,
              onClick = { onFreeOnlyChange(!freeOnly) },
              label = { Text("Free Only") },
              leadingIcon = {
                Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              modifier = Modifier.testTag("filter_free_only_chip"),
            )
            ModelFamily.entries.forEach { family ->
              FilterChip(
                selected = selectedFamily == family,
                onClick = { onSelectFamily(family) },
                label = { Text(family.displayName) },
              )
            }
          }
        }

        if (filteredModels.isEmpty()) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
              shape = RoundedCornerShape(16.dp),
              color = cs.surfaceContainer,
              border = BorderStroke(1.dp, studio.hairline),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "No matching models",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Try clearing your filter or add a custom model ID from your FCC provider.",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(filteredModels, key = { it.id }) { model ->
            ModelCard(
              model = model,
              isActiveInChat = model.id == activeModelId,
              onToggleEnabled = { onToggleEnabled(model, it) },
              onToggleFavorite = { onToggleFavorite(model) },
              onUseInChat = { onUseInChat(model) },
              onDelete =
                if (model.sourceEnum == ModelSource.CUSTOM) {
                  { onDeleteModel(model.id) }
                } else {
                  null
                },
            )
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showAddSheet = true },
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("add_custom_model_fab"),
      containerColor = cs.primary,
      contentColor = cs.onPrimary,
    ) {
      Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_model))
    }
  }

  if (showAddSheet) {
    AddModelBottomSheet(
      onDismiss = { showAddSheet = false },
      onSave = { id, name, provider, ctx, out, isFree, tools, vision ->
        onAddCustomModel(id, name, provider, ctx, out, isFree, tools, vision)
        showAddSheet = false
      },
    )
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  accentColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = cs.surfaceContainer,
    border = BorderStroke(1.dp, studio.hairline),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = accentColor,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ModelCard(
  model: ModelItem,
  isActiveInChat: Boolean,
  onToggleEnabled: (Boolean) -> Unit,
  onToggleFavorite: () -> Unit,
  onUseInChat: () -> Unit,
  onDelete: (() -> Unit)?,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = cs.surfaceContainer,
    border = BorderStroke(1.dp, if (isActiveInChat) cs.primary else studio.hairline),
  ) {
    Column(
      modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FamilyBadge(model.familyEnum)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = model.displayName,
            style = MaterialTheme.typography.titleMedium,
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
        IconButton(onClick = onToggleFavorite) {
          Icon(
            imageVector = if (model.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = stringResource(R.string.cd_favorite),
            tint = if (model.isFavorite) studio.amber else cs.onSurfaceVariant,
          )
        }
      }

      if (model.description.isNotBlank()) {
        Text(
          text = model.description,
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurfaceVariant,
          modifier = Modifier.padding(end = 6.dp),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (model.isFree) {
          StatusPill(
            text = "FREE",
            containerColor = cs.primaryContainer,
            contentColor = cs.onPrimaryContainer,
          )
        }
        StatusPill(
          text = "${model.contextLimit / 1000}K CTX",
          containerColor = cs.surfaceContainerHigh,
          contentColor = cs.onSurfaceVariant,
        )
        if (model.supportsTools) {
          StatusPill(
            text = "TOOLS",
            containerColor = cs.secondaryContainer,
            contentColor = cs.onSecondaryContainer,
          )
        }
        if (model.supportsVision) {
          StatusPill(
            text = "VISION",
            containerColor = cs.tertiaryContainer,
            contentColor = cs.onTertiaryContainer,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (isActiveInChat) {
            StatusPill(
              text = "ACTIVE IN CHAT",
              containerColor = cs.primaryContainer,
              contentColor = cs.onPrimaryContainer,
              showDot = true,
            )
          } else {
            OutlinedButton(
              onClick = onUseInChat,
              modifier = Modifier.testTag("use_model_${model.id}"),
            ) {
              Icon(
                Icons.Rounded.ChatBubbleOutline,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("Chat")
            }
          }
          if (onDelete != null) {
            IconButton(onClick = onDelete) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete),
                tint = cs.error,
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "opencode",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
          )
          Switch(
            checked = model.isEnabledInConfig,
            onCheckedChange = onToggleEnabled,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddModelBottomSheet(
  onDismiss: () -> Unit,
  onSave: (
    id: String,
    displayName: String,
    providerLabel: String,
    contextLimit: Int,
    outputLimit: Int,
    isFree: Boolean,
    supportsTools: Boolean,
    supportsVision: Boolean,
  ) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  var modelId by remember { mutableStateOf("") }
  var displayName by remember { mutableStateOf("") }
  var provider by remember { mutableStateOf("FCC Custom") }
  var ctxText by remember { mutableStateOf("200000") }
  var outText by remember { mutableStateOf("64000") }
  var isFree by remember { mutableStateOf(true) }
  var supportsTools by remember { mutableStateOf(true) }
  var supportsVision by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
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
      Text(
        text = "Add Custom Model",
        style = MaterialTheme.typography.titleLarge,
      )
      OutlinedTextField(
        value = modelId,
        onValueChange = { modelId = it },
        label = { Text("Model ID (e.g. moonshotai/kimi-k2.5)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("custom_model_id_input"),
      )
      OutlinedTextField(
        value = displayName,
        onValueChange = { displayName = it },
        label = { Text("Display Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = provider,
        onValueChange = { provider = it },
        label = { Text("Provider Label") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = ctxText,
          onValueChange = { ctxText = it.filter(Char::isDigit) },
          label = { Text("Context Limit") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = outText,
          onValueChange = { outText = it.filter(Char::isDigit) },
          label = { Text("Output Limit") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = isFree, onClick = { isFree = !isFree }, label = { Text("Free") })
        FilterChip(selected = supportsTools, onClick = { supportsTools = !supportsTools }, label = { Text("Tools") })
        FilterChip(selected = supportsVision, onClick = { supportsVision = !supportsVision }, label = { Text("Vision") })
      }
      Button(
        onClick = {
          onSave(
            modelId,
            displayName,
            provider,
            ctxText.toIntOrNull() ?: 200000,
            outText.toIntOrNull() ?: 64000,
            isFree,
            supportsTools,
            supportsVision,
          )
        },
        enabled = modelId.isNotBlank(),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_custom_model_button"),
      ) {
        Text("Add to Hub & opencode.json")
      }
    }
  }
}
