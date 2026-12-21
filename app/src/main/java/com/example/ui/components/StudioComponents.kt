package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.R
import com.example.data.model.ModelFamily
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.SyntaxBool
import com.example.ui.theme.SyntaxKey
import com.example.ui.theme.SyntaxNumber
import com.example.ui.theme.SyntaxPunct
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.SyntaxText
import com.example.ui.theme.buildCodeStyle
import kotlinx.coroutines.delay

fun copyToClipboard(context: Context, label: String, text: String) {
  val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
  cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun shareText(context: Context, title: String, text: String) {
  val intent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, title)
      putExtra(Intent.EXTRA_TEXT, text)
    }
  context.startActivity(Intent.createChooser(intent, title))
}

fun openExternalUrl(context: Context, url: String) {
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    context.startActivity(intent)
  }
}

@Composable
fun Modifier.ambientStudioBackdrop(): Modifier {
  val bg = MaterialTheme.colorScheme.background
  val studio = LocalStudioColors.current
  return this.drawBehind {
    drawRect(color = bg)
    if (studio.showGlow) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(studio.glowPrimary, Color.Transparent),
            center = Offset(size.width * 0.90f, size.height * 0.03f),
            radius = size.width * 0.85f,
          ),
        center = Offset(size.width * 0.90f, size.height * 0.03f),
        radius = size.width * 0.85f,
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(studio.glowSecondary, Color.Transparent),
            center = Offset(size.width * 0.08f, size.height * 0.88f),
            radius = size.width * 0.72f,
          ),
        center = Offset(size.width * 0.08f, size.height * 0.88f),
        radius = size.width * 0.72f,
      )
    }
  }
}

@Composable
fun FamilyBadge(family: ModelFamily, modifier: Modifier = Modifier) {
  val cs = MaterialTheme.colorScheme
  val studio = LocalStudioColors.current
  val (bg, fg) =
    when (family) {
      ModelFamily.CLAUDE -> cs.primaryContainer to cs.primary
      ModelFamily.NEMOTRON, ModelFamily.GEMINI -> cs.secondaryContainer to cs.onSecondaryContainer
      ModelFamily.DEEPSEEK, ModelFamily.GPT, ModelFamily.KIMI -> cs.tertiaryContainer to cs.onTertiaryContainer
      ModelFamily.GROK, ModelFamily.GLM -> studio.amberContainer to studio.amber
      else -> cs.surfaceContainerHighest to cs.onSurfaceVariant
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = bg,
  ) {
    Text(
      text = family.badge,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color = fg,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun StatusPill(
  text: String,
  containerColor: Color,
  contentColor: Color,
  showDot: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (showDot) {
        Box(
          modifier =
            Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(contentColor)
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun CodeBlockCard(
  label: String,
  code: String,
  isJson: Boolean = false,
  modifier: Modifier = Modifier,
  onCopied: () -> Unit = {},
  copyTag: String = "copy_code_button",
) {
  val context = LocalContext.current
  val studio = LocalStudioColors.current
  var copied by remember { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(1600)
      copied = false
    }
  }

  val annotated =
    remember(code, isJson) {
      if (isJson) highlightJson(code) else AnnotatedString(code)
    }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape((studio.cornerRadius.value * 0.85f).dp),
    color = studio.codeSurface,
    border = if (studio.borderWidth > 0.dp) BorderStroke(studio.borderWidth, studio.hairline) else null,
  ) {
    Column {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.03f))
            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = SyntaxKey,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        IconButton(
          onClick = {
            copyToClipboard(context, label, code)
            copied = true
            onCopied()
          },
          modifier = Modifier.testTag(copyTag),
        ) {
          Icon(
            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            contentDescription = stringResource(R.string.cd_copy),
            tint = if (copied) SyntaxString else SyntaxText.copy(alpha = 0.78f),
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
      ) {
        Text(
          text = annotated,
          style = buildCodeStyle(studio.codeFontSizeSp),
          color = SyntaxText,
        )
      }
    }
  }
}

private fun highlightJson(json: String): AnnotatedString {
  return buildAnnotatedString {
    append(json)
    val stringKeyRegex = Regex("\"(\\\\.|[^\"\\\\])*\"(?=\\s*:)")
    val stringValRegex = Regex(":\\s*(\"(?:\\\\.|[^\"\\\\])*\")")
    val numberRegex = Regex(":\\s*(-?\\d+(?:\\.\\d+)?)")
    val boolNullRegex = Regex(":\\s*(true|false|null)")
    val punctRegex = Regex("[{}\\[\\],:]")

    punctRegex.findAll(json).forEach {
      addStyle(SpanStyle(color = SyntaxPunct), it.range.first, it.range.last + 1)
    }
    numberRegex.findAll(json).forEach { m ->
      m.groups[1]?.range?.let { addStyle(SpanStyle(color = SyntaxNumber), it.first, it.last + 1) }
    }
    boolNullRegex.findAll(json).forEach { m ->
      m.groups[1]?.range?.let { addStyle(SpanStyle(color = SyntaxBool), it.first, it.last + 1) }
    }
    stringValRegex.findAll(json).forEach { m ->
      m.groups[1]?.range?.let { addStyle(SpanStyle(color = SyntaxString), it.first, it.last + 1) }
    }
    stringKeyRegex.findAll(json).forEach {
      addStyle(SpanStyle(color = SyntaxKey), it.range.first, it.range.last + 1)
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  trailing: (@Composable () -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(Modifier.size(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (trailing != null) {
      Spacer(Modifier.width(8.dp))
      trailing()
    }
  }
}
