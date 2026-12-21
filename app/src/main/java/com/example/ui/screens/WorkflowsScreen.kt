package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProbeAction
import com.example.data.model.WorkflowCategory
import com.example.data.model.WorkflowItem
import com.example.data.model.WorkflowRunStatus
import com.example.data.model.WorkflowStepDef
import com.example.data.model.WorkflowStepKind
import com.example.ui.WorkflowRunState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.LocalStudioColors
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowsScreen(
  workflows: List<WorkflowItem>,
  runState: WorkflowRunState,
  onRunWorkflow: (WorkflowItem, String) -> Unit,
  onCancelRun: () -> Unit,
  onSaveWorkflow: (String?, String, String, WorkflowCategory, List<WorkflowStepDef>) -> Unit,
  onDeleteWorkflow: (String) -> Unit,
  onDuplicateWorkflow: (WorkflowItem) -> Unit,
  onSendOutputToChat: (String, String) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val context = LocalContext.current

  var filterCategory by remember { mutableStateOf<WorkflowCategory?>(null) }
  var selectedWorkflow by remember { mutableStateOf<WorkflowItem?>(null) }
  var editingWorkflow by remember { mutableStateOf<WorkflowItem?>(null) }
  var showBuilder by remember { mutableStateOf(false) }

  val visible =
    remember(workflows, filterCategory) {
      if (filterCategory == null) workflows
      else workflows.filter { it.categoryEnum == filterCategory }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(studio.density.listGap),
    ) {
      item {
        SectionHeader(
          title = "Workflows",
          subtitle = "Chained AI prompt pipelines & FCC automation",
        )
      }

      // Filter chips
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = filterCategory == null,
            onClick = { filterCategory = null },
            label = { Text("All (${workflows.size})") },
          )
          FilterChip(
            selected = filterCategory == WorkflowCategory.AI_CHAIN,
            onClick = { filterCategory = WorkflowCategory.AI_CHAIN },
            label = { Text("AI Chains") },
            leadingIcon = { Icon(Icons.Rounded.AccountTree, null, Modifier.size(16.dp)) },
          )
          FilterChip(
            selected = filterCategory == WorkflowCategory.FCC_AUTO,
            onClick = { filterCategory = WorkflowCategory.FCC_AUTO },
            label = { Text("FCC Auto") },
            leadingIcon = { Icon(Icons.Rounded.Router, null, Modifier.size(16.dp)) },
          )
        }
      }

      // Live Run Status Banner if running or just finished
      item {
        val activeWf = workflows.firstOrNull { it.id == runState.workflowId }
        AnimatedVisibility(visible = activeWf != null && runState.stepStates.isNotEmpty()) {
          if (activeWf != null) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(studio.cornerRadius),
              color = cs.surfaceContainer,
              border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
            ) {
              Column(
                modifier = Modifier.padding(studio.density.cardPad),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (runState.isRunning) "Running: ${activeWf.title}" else "Last Run: ${activeWf.title}",
                      style = MaterialTheme.typography.titleSmall,
                      color = cs.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${runState.stepStates.count { it.status == WorkflowRunStatus.DONE }} / ${runState.stepStates.size} steps completed",
                      style = MaterialTheme.typography.labelSmall,
                      color = cs.onSurfaceVariant,
                    )
                  }
                  if (runState.isRunning) {
                    OutlinedButton(onClick = onCancelRun) {
                      Icon(Icons.Rounded.Stop, null, Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Stop")
                    }
                  } else {
                    Text(
                      text = "Open",
                      style = MaterialTheme.typography.labelMedium,
                      color = cs.primary,
                      modifier =
                        Modifier
                          .clickable { selectedWorkflow = activeWf }
                          .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                  }
                }
                runState.stepStates.forEach { st ->
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    when (st.status) {
                      WorkflowRunStatus.RUNNING ->
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = cs.primary)
                      WorkflowRunStatus.DONE ->
                        Icon(Icons.Rounded.CheckCircle, null, Modifier.size(15.dp), tint = cs.primary)
                      WorkflowRunStatus.ERROR ->
                        Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(15.dp), tint = cs.error)
                      WorkflowRunStatus.IDLE ->
                        Box(Modifier.size(10.dp).padding(start = 2.dp))
                    }
                    Text(
                      text = st.title,
                      style = MaterialTheme.typography.bodySmall,
                      color = if (st.status == WorkflowRunStatus.ERROR) cs.error else cs.onSurface,
                      modifier = Modifier.weight(1f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (st.latencyMs > 0) {
                      Text(
                        text = if (st.latencyMs >= 1000) String.format("%.1fs", st.latencyMs / 1000f) else "${st.latencyMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      items(visible, key = { it.id }) { wf ->
        val steps = remember(wf.stepsJson) { wf.parsedSteps() }
        val isFcc = wf.categoryEnum == WorkflowCategory.FCC_AUTO
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("workflow_card_${wf.id}"),
          shape = RoundedCornerShape(studio.cornerRadius),
          color = cs.surfaceContainer,
          border = if (studio.borderWidth > 0.dp) BorderStroke(studio.borderWidth, studio.hairline) else null,
        ) {
          Column(
            modifier = Modifier.padding(studio.density.cardPad),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatusPill(
                text = if (isFcc) "FCC AUTO" else "AI CHAIN",
                containerColor = if (isFcc) cs.tertiaryContainer else cs.primaryContainer,
                contentColor = if (isFcc) cs.onTertiaryContainer else cs.primary,
              )
              StatusPill(
                text = "${steps.size} STEPS",
                containerColor = cs.surfaceContainerHigh,
                contentColor = cs.onSurfaceVariant,
              )
              Spacer(Modifier.weight(1f))
              if (!wf.isBuiltIn) {
                IconButton(
                  onClick = {
                    editingWorkflow = wf
                    showBuilder = true
                  }
                ) {
                  Icon(Icons.Rounded.Edit, contentDescription = "Edit workflow", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onDeleteWorkflow(wf.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = cs.error, modifier = Modifier.size(18.dp))
                }
              } else {
                IconButton(onClick = { onDuplicateWorkflow(wf) }) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = cs.onSurfaceVariant, modifier = Modifier.size(17.dp))
                }
              }
            }

            Column {
              Text(wf.title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
              if (wf.description.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(wf.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
              }
            }

            // Compact Step Pipeline Preview
            Text(
              text = steps.joinToString("  →  ") { it.title },
              style = MaterialTheme.typography.labelSmall,
              color = cs.primary.copy(alpha = 0.9f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { selectedWorkflow = wf },
                modifier = Modifier.weight(1f).testTag("open_workflow_${wf.id}"),
              ) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open & Run")
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = {
        editingWorkflow = null
        showBuilder = true
      },
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("create_workflow_fab"),
      containerColor = cs.primary,
      contentColor = cs.onPrimary,
    ) {
      Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_workflow))
    }
  }

  // Interactive Runner Sheet
  selectedWorkflow?.let { wf ->
    WorkflowRunnerSheet(
      workflow = wf,
      runState = runState,
      onDismiss = { selectedWorkflow = null },
      onRun = { input -> onRunWorkflow(wf, input) },
      onStop = onCancelRun,
      onCopy = { text ->
        copyToClipboard(context, wf.title, text)
        onNotify("Copied output")
      },
      onSendToChat = { out ->
        onSendOutputToChat(wf.title, out)
        selectedWorkflow = null
      },
    )
  }

  // Custom Workflow Builder Sheet
  if (showBuilder) {
    WorkflowBuilderSheet(
      existing = editingWorkflow,
      onDismiss = { showBuilder = false },
      onSave = { id, title, desc, cat, steps ->
        onSaveWorkflow(id, title, desc, cat, steps)
        showBuilder = false
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowRunnerSheet(
  workflow: WorkflowItem,
  runState: WorkflowRunState,
  onDismiss: () -> Unit,
  onRun: (String) -> Unit,
  onStop: () -> Unit,
  onCopy: (String) -> Unit,
  onSendToChat: (String) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val isFcc = workflow.categoryEnum == WorkflowCategory.FCC_AUTO
  var inputText by remember(workflow.id) { mutableStateOf(if (runState.workflowId == workflow.id) runState.inputText else "") }
  val activeSteps =
    if (runState.workflowId == workflow.id) runState.stepStates
    else workflow.parsedSteps().map {
      com.example.data.model.WorkflowStepRuntime(it.id, it.title, it.kind, WorkflowRunStatus.IDLE)
    }
  val isRunningHere = runState.workflowId == workflow.id && runState.isRunning
  val finalOutput = activeSteps.lastOrNull { it.status == WorkflowRunStatus.DONE && it.output.isNotBlank() }?.output

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = cs.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(workflow.title, style = MaterialTheme.typography.titleLarge)
          Text(workflow.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
      }

      if (!isFcc) {
        OutlinedTextField(
          value = inputText,
          onValueChange = { inputText = it },
          label = { Text("Starting input ({{input}})") },
          placeholder = { Text("Describe a feature, paste an error log, or rough notes…") },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth().testTag("workflow_input_field"),
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isRunningHere) {
          OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Icon(Icons.Rounded.Stop, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Stop Workflow")
          }
        } else {
          Button(
            onClick = { onRun(inputText) },
            enabled = isFcc || inputText.isNotBlank(),
            modifier = Modifier.weight(1f).height(48.dp).testTag("workflow_run_button"),
          ) {
            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isFcc) "Run FCC Automation" else "Run ${activeSteps.size}-Step Flow")
          }
        }
      }

      // Step Results Timeline
      activeSteps.forEachIndexed { idx, step ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(studio.cornerRadius),
          color = cs.surfaceContainer,
          border =
            BorderStroke(
              1.dp,
              when (step.status) {
                WorkflowRunStatus.RUNNING -> cs.primary
                WorkflowRunStatus.DONE -> cs.primary.copy(alpha = 0.45f)
                WorkflowRunStatus.ERROR -> cs.error
                WorkflowRunStatus.IDLE -> studio.hairline
              },
            ),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "${idx + 1}. ${step.title}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
              )
              if (step.status == WorkflowRunStatus.RUNNING) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = cs.primary)
              } else if (step.status == WorkflowRunStatus.DONE) {
                Text(
                  text = if (step.latencyMs >= 1000) String.format("%.1fs", step.latencyMs / 1000f) else "${step.latencyMs}ms",
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.primary,
                )
              } else if (step.status == WorkflowRunStatus.ERROR) {
                Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(16.dp), tint = cs.error)
              }
            }
            if (step.output.isNotBlank()) {
              Text(
                text = step.output,
                style = MaterialTheme.typography.bodySmall,
                color = if (step.status == WorkflowRunStatus.ERROR) cs.error else cs.onSurfaceVariant,
                maxLines = 12,
                overflow = TextOverflow.Ellipsis,
              )
              Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { onCopy(step.output) }) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.cd_copy), modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }
      }

      if (!finalOutput.isNullOrBlank() && !isFcc && !isRunningHere) {
        OutlinedButton(
          onClick = { onSendToChat(finalOutput) },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Icon(Icons.Rounded.ChatBubbleOutline, null, Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Continue Output in Chat")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowBuilderSheet(
  existing: WorkflowItem?,
  onDismiss: () -> Unit,
  onSave: (String?, String, String, WorkflowCategory, List<WorkflowStepDef>) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  var title by remember { mutableStateOf(existing?.title.orEmpty()) }
  var description by remember { mutableStateOf(existing?.description.orEmpty()) }
  var category by remember { mutableStateOf(existing?.categoryEnum ?: WorkflowCategory.AI_CHAIN) }
  val steps =
    remember {
      mutableStateListOf<WorkflowStepDef>().apply {
        val loaded = existing?.parsedSteps().orEmpty()
        if (loaded.isNotEmpty()) addAll(loaded)
        else {
          add(
            WorkflowStepDef(
              id = UUID.randomUUID().toString().take(6),
              title = "Draft",
              kind = WorkflowStepKind.AI_PROMPT,
              instruction = "Draft a clear answer for: {{input}}",
            )
          )
          add(
            WorkflowStepDef(
              id = UUID.randomUUID().toString().take(6),
              title = "Refine",
              kind = WorkflowStepKind.AI_PROMPT,
              instruction = "Tighten and improve this result:\n{{previous}}",
            )
          )
        }
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = cs.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(if (existing == null) "New Workflow" else "Edit Workflow", style = MaterialTheme.typography.titleLarge)
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Workflow Title") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("wf_builder_title"),
      )
      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Description") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WorkflowCategory.entries.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat.label) },
          )
        }
      }

      Text(
        text = "Use {{input}} for starting prompt and {{previous}} for the prior step output.",
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
      )

      steps.forEachIndexed { index, step ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(studio.cornerRadius),
          color = cs.surfaceContainer,
          border = BorderStroke(1.dp, studio.hairline),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Step ${index + 1}", style = MaterialTheme.typography.labelMedium, color = cs.primary, modifier = Modifier.weight(1f))
              if (steps.size > 1) {
                IconButton(onClick = { steps.removeAt(index) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove step", modifier = Modifier.size(18.dp))
                }
              }
            }
            OutlinedTextField(
              value = step.title,
              onValueChange = { steps[index] = step.copy(title = it) },
              label = { Text("Step Title") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              FilterChip(
                selected = step.kind == WorkflowStepKind.AI_PROMPT,
                onClick = { steps[index] = step.copy(kind = WorkflowStepKind.AI_PROMPT) },
                label = { Text("AI Prompt") },
              )
              FilterChip(
                selected = step.kind == WorkflowStepKind.FCC_PROBE,
                onClick = { steps[index] = step.copy(kind = WorkflowStepKind.FCC_PROBE, probeAction = step.probeAction ?: ProbeAction.HEALTH) },
                label = { Text("FCC Probe") },
              )
            }
            if (step.kind == WorkflowStepKind.AI_PROMPT) {
              OutlinedTextField(
                value = step.instruction,
                onValueChange = { steps[index] = step.copy(instruction = it) },
                label = { Text("Prompt Template") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
              )
            } else {
              Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProbeAction.entries.forEach { action ->
                  FilterChip(
                    selected = step.probeAction == action,
                    onClick = { steps[index] = step.copy(probeAction = action) },
                    label = { Text(action.name.replace('_', ' '), style = MaterialTheme.typography.labelSmall) },
                  )
                }
              }
            }
          }
        }
      }

      OutlinedButton(
        onClick = {
          steps.add(
            WorkflowStepDef(
              id = UUID.randomUUID().toString().take(6),
              title = "Step ${steps.size + 1}",
              kind = if (category == WorkflowCategory.FCC_AUTO) WorkflowStepKind.FCC_PROBE else WorkflowStepKind.AI_PROMPT,
              instruction = "Continue from:\n{{previous}}",
              probeAction = if (category == WorkflowCategory.FCC_AUTO) ProbeAction.HEALTH else null,
            )
          )
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Add Step")
      }

      Button(
        onClick = { onSave(existing?.id, title, description, category, steps.toList()) },
        enabled = title.isNotBlank() && steps.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("wf_builder_save"),
      ) {
        Text("Save Workflow")
      }
    }
  }
}
