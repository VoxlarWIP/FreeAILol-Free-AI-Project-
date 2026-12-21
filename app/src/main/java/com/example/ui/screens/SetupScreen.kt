package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.CuratedCatalog
import com.example.data.model.ModelItem
import com.example.data.model.OpenCodeConfigGenerator
import com.example.data.model.ProbeAction
import com.example.data.model.ProbeResult
import com.example.data.model.SetupStep
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalUrl
import com.example.ui.components.shareText
import com.example.ui.theme.LocalStudioColors

@Composable
fun SetupScreen(
  settings: AppSettings,
  models: List<ModelItem>,
  activeProbe: ProbeAction?,
  probeResults: Map<ProbeAction, ProbeResult>,
  onToggleStepComplete: (Int) -> Unit,
  onRunProbe: (ProbeAction) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val context = LocalContext.current

  val steps =
    remember(settings, models) {
      OpenCodeConfigGenerator.buildSetupSteps(settings, models)
    }
  val completed = settings.completedStepsSet
  val progress = if (steps.isEmpty()) 0f else completed.size.toFloat() / steps.size.toFloat()

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        SectionHeader(
          title = "FCC Setup Wizard",
          subtitle = "Zero-API-key Free Claude Code + OpenCode guide",
          trailing = {
            IconButton(
              onClick = {
                val guideText =
                  steps.joinToString("\n\n") { step ->
                    "### ${step.stepNumber}. ${step.title}\n${step.subtitle}\n```\n${step.codeContent}\n```"
                  }
                shareText(context, "Free Claude Code Setup Guide", guideText)
              },
              modifier = Modifier.testTag("share_setup_guide_button"),
            ) {
              Icon(
                Icons.Rounded.Share,
                contentDescription = stringResource(R.string.cd_share),
                tint = cs.primary,
              )
            }
          },
        )
      }

      // Progress Summary Hero Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = cs.surfaceContainer,
          border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = "${completed.size} of ${steps.size} steps checked",
                  style = MaterialTheme.typography.titleMedium,
                  color = cs.onSurface,
                )
                Text(
                  text = "Target FCC: ${settings.fccBaseUrl}",
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.primary,
                )
              }
              StatusPill(
                text = "PROVIDER: ${settings.customProviderId.ifBlank { "UNSET" }}",
                containerColor = cs.secondaryContainer,
                contentColor = cs.onSecondaryContainer,
              )
            }

            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
              color = cs.primary,
              trackColor = cs.surfaceContainerHighest,
              strokeCap = StrokeCap.Round,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { onRunProbe(ProbeAction.KILO_PING) },
                enabled = activeProbe == null,
                modifier = Modifier.weight(1f).testTag("setup_quick_ping_kilo"),
              ) {
                if (activeProbe == ProbeAction.KILO_PING) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(4.dp))
                Text("Ping Kilo Free")
              }
              OutlinedButton(
                onClick = { openExternalUrl(context, CuratedCatalog.FCC_GITHUB_URL) },
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("FCC GitHub")
              }
            }

            val kiloResult = probeResults[ProbeAction.KILO_PING]
            AnimatedVisibility(visible = kiloResult != null) {
              if (kiloResult != null) {
                ProbeResultStrip(result = kiloResult)
              }
            }
          }
        }
      }

      items(steps, key = { it.stepNumber }) { step ->
        SetupStepCard(
          step = step,
          isCompleted = step.stepNumber in completed,
          isRunningProbe = activeProbe != null && activeProbe == step.probeAction,
          anyProbeRunning = activeProbe != null,
          probeResult = step.probeAction?.let { probeResults[it] },
          onToggleComplete = { onToggleStepComplete(step.stepNumber) },
          onRunProbe = { step.probeAction?.let(onRunProbe) },
          onOpenLink = { step.externalUrl?.let { openExternalUrl(context, it) } },
          onCopied = { onNotify("Copied step ${step.stepNumber}") },
        )
      }

      item {
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun SetupStepCard(
  step: SetupStep,
  isCompleted: Boolean,
  isRunningProbe: Boolean,
  anyProbeRunning: Boolean,
  probeResult: ProbeResult?,
  onToggleComplete: () -> Unit,
  onRunProbe: () -> Unit,
  onOpenLink: () -> Unit,
  onCopied: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = cs.surfaceContainer,
    border =
      BorderStroke(
        1.dp,
        if (isCompleted) cs.primary.copy(alpha = 0.55f) else studio.hairline,
      ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Step Check Circle (48dp touch target)
        Box(
          modifier =
            Modifier
              .size(48.dp)
              .clip(CircleShape)
              .clickable(onClick = onToggleComplete)
              .testTag("setup_step_toggle_${step.stepNumber}"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (isCompleted) cs.primary else cs.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
          ) {
            if (isCompleted) {
              Icon(
                Icons.Rounded.Check,
                contentDescription = "Step completed",
                tint = cs.onPrimary,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Text(
                text = "${step.stepNumber}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
          Text(
            text = step.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isCompleted) cs.primary else cs.onSurface,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = step.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
          )
        }
      }

      CodeBlockCard(
        label = step.codeLabel,
        code = step.codeContent,
        isJson = step.codeLabel.startsWith("opencode.json"),
        onCopied = onCopied,
        copyTag = "copy_step_${step.stepNumber}",
      )

      if (!step.note.isNullOrBlank()) {
        Text(
          text = step.note,
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 2.dp),
        )
      }

      if (step.probeAction != null || step.externalUrl != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (step.probeAction != null) {
            val btnLabel =
              when (step.probeAction) {
                ProbeAction.HEALTH -> "Check /health"
                ProbeAction.CREATE_PROVIDER -> "Create Provider"
                ProbeAction.SET_DEFAULT_MODEL -> "Apply Default"
                ProbeAction.VERIFY_MESSAGES -> "Verify /v1/messages"
                ProbeAction.KILO_PING -> "Ping Kilo Free"
              }
            Button(
              onClick = onRunProbe,
              enabled = !anyProbeRunning,
              modifier = Modifier.testTag("probe_step_${step.stepNumber}"),
            ) {
              if (isRunningProbe) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = cs.onPrimary,
                )
              } else {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              }
              Spacer(Modifier.width(4.dp))
              Text(btnLabel)
            }
          }
          if (step.externalUrl != null) {
            OutlinedButton(onClick = onOpenLink) {
              Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(step.externalUrlLabel ?: "Open Link")
            }
          }
        }
      }

      if (probeResult != null) {
        ProbeResultStrip(result = probeResult)
      }
    }
  }
}

@Composable
private fun ProbeResultStrip(result: ProbeResult) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(10.dp),
    color = if (result.success) cs.primaryContainer.copy(alpha = 0.55f) else cs.errorContainer,
    border =
      BorderStroke(
        1.dp,
        if (result.success) cs.primary.copy(alpha = 0.45f) else cs.error.copy(alpha = 0.45f),
      ),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = if (result.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
          contentDescription = null,
          tint = if (result.success) cs.primary else cs.error,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = result.summary,
          style = MaterialTheme.typography.labelMedium,
          color = if (result.success) cs.onPrimaryContainer else cs.onErrorContainer,
          modifier = Modifier.weight(1f),
        )
        if (result.latencyMs > 0) {
          Text(
            text = "${result.latencyMs}ms",
            style = MaterialTheme.typography.labelSmall,
            color = if (result.success) cs.primary else cs.error,
          )
        }
      }
      if (result.rawPayload.isNotBlank()) {
        Text(
          text = result.rawPayload,
          style = MaterialTheme.typography.labelSmall,
          color = (if (result.success) cs.onPrimaryContainer else cs.onErrorContainer).copy(alpha = 0.8f),
          maxLines = 4,
        )
      }
    }
  }
}
