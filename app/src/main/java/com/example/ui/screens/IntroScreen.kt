package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnimationMode
import com.example.ui.theme.LocalStudioColors
import kotlinx.coroutines.launch

@Composable
fun IntroScreen(
  onFinish: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val pagerState = rememberPagerState(pageCount = { 4 })
  val scope = rememberCoroutineScope()

  val animateEffects = studio.animationMode != AnimationMode.OFF
  val infinite = rememberInfiniteTransition(label = "intro_glow")
  val pulse by
    infinite.animateFloat(
      initialValue = 0.94f,
      targetValue = 1.08f,
      animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "pulse",
    )
  val effectiveScale = if (animateEffects && studio.showGlow) pulse else 1f

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(cs.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    // Ambient pulsing radial aura behind intro hero
    if (studio.showGlow) {
      Box(
        modifier =
          Modifier
            .size(340.dp)
            .scale(effectiveScale)
            .background(
              Brush.radialGradient(
                colors = listOf(cs.primary.copy(alpha = 0.18f), Color.Transparent)
              ),
              shape = CircleShape,
            )
      )
    }

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .widthIn(max = 560.dp)
          .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Skip Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusPill(
          text = "com.fai.lol",
          containerColor = cs.surfaceContainerHigh,
          contentColor = cs.primary,
          showDot = true,
        )
        TextButton(
          onClick = onFinish,
          modifier = Modifier.testTag("intro_skip_button"),
        ) {
          Text("Skip", color = cs.onSurfaceVariant)
        }
      }

      HorizontalPager(
        state = pagerState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
      ) { page ->
        when (page) {
          0 -> IntroBrandSlide(scale = effectiveScale)
          1 -> IntroClaudeSlide()
          2 -> IntroWorkflowsMemorySlide()
          else -> IntroLocalWarningSlide()
        }
      }

      // Page Indicator Dots
      Row(
        modifier = Modifier.padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(4) { index ->
          val active = pagerState.currentPage == index
          val width by
            animateDpAsState(
              targetValue = if (active) 28.dp else 8.dp,
              animationSpec = spring(stiffness = 500f),
              label = "dot_w",
            )
          Box(
            modifier =
              Modifier
                .height(8.dp)
                .width(width)
                .clip(CircleShape)
                .background(if (active) cs.primary else cs.surfaceContainerHighest)
          )
        }
      }

      // Primary Action Button
      val isLast = pagerState.currentPage == 3
      Button(
        onClick = {
          if (isLast) onFinish()
          else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        },
        modifier =
          Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("intro_next_button"),
        shape = RoundedCornerShape(studio.cornerRadius),
        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
      ) {
        AnimatedContent(
          targetState = isLast,
          transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
          label = "cta_label",
        ) { last ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = if (last) "I Understand — Enter fAI.lol" else "Continue",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
              imageVector = if (last) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
      Spacer(Modifier.height(8.dp))
    }
  }
}

@Composable
private fun IntroBrandSlide(scale: Float) {
  val cs = MaterialTheme.colorScheme
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Surface(
      modifier = Modifier.size(132.dp).scale(if (scale > 1.04f) 1.03f else 1f),
      shape = RoundedCornerShape(30.dp),
      border = BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.55f)),
      color = Color.Black,
    ) {
      Image(
        painter = painterResource(R.drawable.fai_logo),
        contentDescription = stringResource(R.string.cd_app_logo),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Spacer(Modifier.height(28.dp))
    Text(
      text = "fAI.lol",
      style = MaterialTheme.typography.displaySmall,
      color = cs.onBackground,
    )
    Spacer(Modifier.height(10.dp))
    Text(
      text = "Minimalist, zero-key AI workspace.\nBuilt for speed, total customization, and local control.",
      style = MaterialTheme.typography.bodyLarge,
      color = cs.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun IntroClaudeSlide() {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Surface(
      modifier = Modifier.size(84.dp),
      shape = RoundedCornerShape(24.dp),
      color = cs.primaryContainer,
      border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(40.dp))
      }
    }
    Spacer(Modifier.height(24.dp))
    Text(
      text = "Claude Opus 5.5 Default",
      style = MaterialTheme.typography.headlineMedium,
      color = cs.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(10.dp))
    Text(
      text = "Clean noise-free startup. Every other AI model starts switched OFF until you decide to turn it on in Models.",
      style = MaterialTheme.typography.bodyMedium,
      color = cs.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(22.dp))
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(studio.cornerRadius),
      color = cs.surfaceContainer,
      border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("claude-opus-5-5", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
          StatusPill("ACTIVE", cs.primaryContainer, cs.primary, showDot = true)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Other models (GPT, Gemini, Kimi…)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
          StatusPill("OFF", cs.surfaceContainerHighest, cs.onSurfaceVariant)
        }
      }
    }
  }
}

@Composable
private fun IntroWorkflowsMemorySlide() {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = "Workflows & AI Memory",
      style = MaterialTheme.typography.headlineMedium,
      color = cs.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(10.dp))
    Text(
      text = "Chain multi-step prompts, automate FCC probes, and teach the AI your exact style preferences.",
      style = MaterialTheme.typography.bodyMedium,
      color = cs.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(22.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      IntroFeatureRow(
        icon = Icons.Rounded.AccountTree,
        title = "Chained Flows + FCC Auto",
        subtitle = "Plan → Code → Review pipelines plus one-tap /health & proxy bootstrap.",
        accent = cs.primary,
        cornerRadius = studio.cornerRadius,
      )
      IntroFeatureRow(
        icon = Icons.Rounded.Psychology,
        title = "AI Preferences Profile",
        subtitle = "Your stack, tone, language, and rules are automatically read on every reply.",
        accent = cs.tertiary,
        cornerRadius = studio.cornerRadius,
      )
    }
  }
}

@Composable
private fun IntroLocalWarningSlide() {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Surface(
      modifier = Modifier.size(84.dp),
      shape = RoundedCornerShape(24.dp),
      color = studio.amberContainer,
      border = BorderStroke(1.dp, studio.amber.copy(alpha = 0.6f)),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = studio.amber, modifier = Modifier.size(42.dp))
      }
    }
    Spacer(Modifier.height(22.dp))
    Text(
      text = "Everything Lives On Device",
      style = MaterialTheme.typography.headlineMedium,
      color = cs.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(14.dp))
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(studio.cornerRadius),
      color = studio.amberContainer.copy(alpha = 0.5f),
      border = BorderStroke(1.dp, studio.amber.copy(alpha = 0.55f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.local_storage_warning_title),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = studio.amber,
        )
        Text(
          text = stringResource(R.string.local_storage_warning_body),
          style = MaterialTheme.typography.bodyMedium,
          color = cs.onSurface,
        )
      }
    }
    Spacer(Modifier.height(12.dp))
    Text(
      text = "Tip: Open Settings → Backup anytime to download a full .json backup or upload one to restore everything.",
      style = MaterialTheme.typography.bodySmall,
      color = cs.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun IntroFeatureRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  cornerRadius: androidx.compose.ui.unit.Dp,
) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(cornerRadius),
    color = cs.surfaceContainer,
    border = BorderStroke(1.dp, studio.hairline),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
      }
    }
  }
}
