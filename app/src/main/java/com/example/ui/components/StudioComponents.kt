package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.CodeFileHelper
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
import java.util.Locale

private val SyntaxComment = Color(0xFF6B7F6B)
private val SyntaxKeyword = Color(0xFFC29BFF)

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
  collapsible: Boolean = true,
  modifier: Modifier = Modifier,
  onCopied: () -> Unit = {},
  onDownload: ((lang: String, code: String) -> Unit)? = null,
  onContinueCode: ((lang: String, code: String, reason: String?) -> Unit)? = null,
  forceUnfinishedReason: String? = null,
  copyTag: String = "copy_code_button",
) {
  val context = LocalContext.current
  val studio = LocalStudioColors.current
  var copied by remember { mutableStateOf(false) }
  var minimized by remember { mutableStateOf(false) }

  LaunchedEffect(copied) {
    if (copied) {
      delay(1600)
      copied = false
    }
  }

  val langKey = if (isJson) "json" else label.lowercase(Locale.US)
  val lineCount = remember(code) { code.count { it == '\n' } + 1 }
  val unfinishedCheck =
    remember(code, langKey, onContinueCode, forceUnfinishedReason) {
      if (onContinueCode == null) null
      else {
        val detected = CodeFileHelper.detectUnfinishedCode(code, langKey)
        when {
          detected.isUnfinished -> detected
          !forceUnfinishedReason.isNullOrBlank() ->
            com.example.data.local.UnfinishedCheckResult(
              isUnfinished = true,
              reason = forceUnfinishedReason,
              tailSnippet = code.takeLast(140),
            )
          else -> detected
        }
      }
    }
  val annotated =
    remember(code, langKey, isJson) {
      if (isJson) highlightJson(code) else highlightCode(code, langKey)
    }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape((studio.cornerRadius.value * 0.85f).dp),
    color = studio.codeSurface,
    border = if (studio.borderWidth > 0.dp) BorderStroke(studio.borderWidth, studio.hairline) else null,
  ) {
    Column {
      // Header toolbar
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.04f))
            .padding(start = 10.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label.uppercase(Locale.US),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = SyntaxKey,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "${lineCount}L",
          style = MaterialTheme.typography.labelSmall,
          color = SyntaxText.copy(alpha = 0.45f),
          maxLines = 1,
        )
        if (unfinishedCheck?.isUnfinished == true) {
          Spacer(Modifier.width(6.dp))
          StatusPill(
            text = "UNFINISHED",
            containerColor = studio.amberContainer,
            contentColor = studio.amber,
          )
        }
        Spacer(Modifier.weight(1f))

        if (collapsible) {
          IconButton(
            onClick = { minimized = !minimized },
            modifier = Modifier.testTag("toggle_code_minimize_button"),
          ) {
            Icon(
              imageVector = if (minimized) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
              contentDescription = if (minimized) "Expand code" else "Minimize code",
              tint = SyntaxText.copy(alpha = 0.78f),
              modifier = Modifier.size(18.dp),
            )
          }
        }
        if (onDownload != null) {
          IconButton(
            onClick = { onDownload(langKey, code) },
            modifier = Modifier.testTag("download_code_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Download,
              contentDescription = "Download code file",
              tint = SyntaxString.copy(alpha = 0.88f),
              modifier = Modifier.size(18.dp),
            )
          }
        }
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
            modifier = Modifier.size(17.dp),
          )
        }
      }

      AnimatedVisibility(
        visible = !minimized,
        enter = expandVertically(),
        exit = shrinkVertically(),
      ) {
        Column {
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
          if (unfinishedCheck?.isUnfinished == true && onContinueCode != null) {
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .background(studio.amberContainer.copy(alpha = 0.3f))
                  .padding(horizontal = 10.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = unfinishedCheck.reason ?: "Looks incomplete",
                style = MaterialTheme.typography.labelSmall,
                color = studio.amber,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = { onContinueCode(langKey, code, unfinishedCheck.reason) },
                modifier = Modifier.testTag("continue_unfinished_code_button"),
              ) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(15.dp), tint = SyntaxString)
                Spacer(Modifier.width(3.dp))
                Text("Continue", color = SyntaxString, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
              }
            }
          }
        }
      }

      if (minimized) {
        val preview = remember(code) { code.lineSequence().firstOrNull()?.trim().orEmpty().take(60) }
        Text(
          text = preview.ifBlank { "(minimized code block)" },
          style = buildCodeStyle((studio.codeFontSizeSp - 1f).coerceAtLeast(10f)),
          color = SyntaxText.copy(alpha = 0.45f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

private fun highlightCode(code: String, language: String): AnnotatedString {
  val keywords =
    when (language) {
      "lua", "luau" ->
        "\\b(local|function|end|if|then|else|elseif|for|in|do|while|repeat|until|return|break|continue|and|or|not|nil|true|false|export|type|typeof)\\b"
      "ks", "kerboscript", "kscript" ->
        "\\b(set|to|lock|unlock|declare|parameter|function|if|else|until|when|then|on|for|in|print|wait|preserve|return|local|global|true|false)\\b"
      "kotlin", "kt", "java" ->
        "\\b(fun|val|var|class|object|interface|data|sealed|enum|return|if|else|when|for|while|in|is|as|override|private|public|protected|suspend|import|package|null|true|false|new|void|static|final|this|super|try|catch|finally)\\b"
      "python", "py" ->
        "\\b(def|class|return|if|elif|else|for|while|in|import|from|as|try|except|finally|with|lambda|yield|pass|break|continue|and|or|not|None|True|False|async|await)\\b"
      "javascript", "js", "jsx", "typescript", "ts", "tsx" ->
        "\\b(const|let|var|function|return|if|else|for|while|switch|case|break|continue|import|export|from|default|class|extends|new|async|await|try|catch|finally|interface|type|null|undefined|true|false)\\b"
      "sql" ->
        "\\b(SELECT|FROM|WHERE|INSERT|INTO|VALUES|UPDATE|SET|DELETE|CREATE|TABLE|DROP|ALTER|JOIN|LEFT|RIGHT|INNER|ON|GROUP|BY|ORDER|LIMIT|AND|OR|NOT|NULL|AS|DISTINCT)\\b"
      else ->
        "\\b(func|fn|def|fun|local|function|end|const|let|var|val|class|struct|enum|return|if|else|elif|for|while|do|try|catch|import|from|package|true|false|null|nil|None)\\b"
    }
  return buildAnnotatedString {
    append(code)
    // Numbers
    Regex("\\b\\d+(?:\\.\\d+)?\\b").findAll(code).forEach {
      addStyle(SpanStyle(color = SyntaxNumber), it.range.first, it.range.last + 1)
    }
    // Keywords
    Regex(keywords, RegexOption.IGNORE_CASE.takeIf { language == "sql" || language == "ks" }?.let { setOf(it) } ?: emptySet())
      .findAll(code)
      .forEach {
        addStyle(SpanStyle(color = SyntaxKeyword, fontWeight = FontWeight.Medium), it.range.first, it.range.last + 1)
      }
    // Strings
    Regex("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'").findAll(code).forEach {
      addStyle(SpanStyle(color = SyntaxString), it.range.first, it.range.last + 1)
    }
    // Comments (//, --, #)
    Regex("//[^\\n]*|--[^\\n]*|#[^\\n]*").findAll(code).forEach {
      addStyle(SpanStyle(color = SyntaxComment), it.range.first, it.range.last + 1)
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
