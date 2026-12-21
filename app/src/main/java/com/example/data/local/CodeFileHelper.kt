package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.util.Locale
import java.util.zip.ZipInputStream

data class AttachedCodeFile(
  val id: String,
  val fileName: String,
  val extension: String,
  val language: String,
  val content: String,
  val sizeBytes: Long,
  val lineCount: Int,
  val unfinishedReason: String?,
  val wasTruncatedForContext: Boolean = false,
)

data class UnfinishedCheckResult(
  val isUnfinished: Boolean,
  val reason: String? = null,
  val tailSnippet: String = "",
)

object CodeFileHelper {
  /**
   * Strict allowlist of code/script/config/archive-code extensions accepted by fAI.lol.
   * Includes .txt, .lua, .luau, .ks, .jar, and common developer languages.
   */
  val ALLOWED_EXTENSIONS: Set<String> =
    setOf(
      "txt", "lua", "luau", "ks", "jar",
      "kt", "kts", "java", "py", "pyw",
      "js", "jsx", "mjs", "cjs", "ts", "tsx",
      "c", "h", "cpp", "cc", "cxx", "hpp", "cs",
      "go", "rs", "swift", "m", "mm", "dart", "scala",
      "rb", "php", "pl", "pm", "r", "groovy", "gradle",
      "sh", "bash", "zsh", "fish", "ps1", "psm1", "bat", "cmd",
      "html", "htm", "css", "scss", "sass", "less",
      "xml", "json", "jsonc", "yaml", "yml", "toml", "ini", "cfg", "conf", "env", "properties",
      "sql", "graphql", "gql", "proto", "md", "csv", "svg", "asm", "s", "zig", "nim", "hx", "gd", "glsl", "hlsl",
    )

  private val EMBEDDED_TEXT_EXTENSIONS =
    (ALLOWED_EXTENSIONS - "jar")

  private const val MAX_TEXT_CHARS = 36_000
  private const val MAX_JAR_ENTRIES_LIST = 120
  private const val MAX_JAR_EXTRACTED_CHARS = 32_000

  fun allowedExtensionsHint(): String =
    ".txt, .lua, .luau, .ks, .jar, .kt, .java, .py, .js, .ts, .json, .xml, .cpp, .cs, .go, .rs, .sh, .ps1 & more"

  fun extensionOf(fileName: String): String =
    fileName.substringAfterLast('.', "").lowercase(Locale.US)

  fun languageForExtension(ext: String): String =
    when (ext.lowercase(Locale.US)) {
      "lua" -> "lua"
      "luau" -> "luau"
      "ks" -> "ks"
      "jar" -> "java"
      "kt", "kts" -> "kotlin"
      "java" -> "java"
      "py", "pyw" -> "python"
      "js", "mjs", "cjs", "jsx" -> "javascript"
      "ts", "tsx" -> "typescript"
      "c", "h" -> "c"
      "cpp", "cc", "cxx", "hpp" -> "cpp"
      "cs" -> "csharp"
      "go" -> "go"
      "rs" -> "rust"
      "swift" -> "swift"
      "dart" -> "dart"
      "rb" -> "ruby"
      "php" -> "php"
      "sh", "bash", "zsh", "fish" -> "bash"
      "ps1", "psm1" -> "powershell"
      "bat", "cmd" -> "bat"
      "html", "htm" -> "html"
      "css", "scss", "sass", "less" -> "css"
      "xml", "svg" -> "xml"
      "json", "jsonc" -> "json"
      "yaml", "yml" -> "yaml"
      "toml", "ini", "cfg", "conf", "properties", "env" -> "ini"
      "sql" -> "sql"
      "md" -> "markdown"
      "gd" -> "gdscript"
      else -> "text"
    }

  fun fileExtensionForLanguage(lang: String): String =
    when (lang.trim().lowercase(Locale.US)) {
      "lua" -> "lua"
      "luau" -> "luau"
      "ks", "kerboscript", "kscript" -> "ks"
      "kotlin", "kt" -> "kt"
      "java" -> "java"
      "python", "py" -> "py"
      "javascript", "js", "jsx" -> "js"
      "typescript", "ts", "tsx" -> "ts"
      "c" -> "c"
      "cpp", "c++" -> "cpp"
      "csharp", "cs", "c#" -> "cs"
      "go", "golang" -> "go"
      "rust", "rs" -> "rs"
      "swift" -> "swift"
      "dart" -> "dart"
      "ruby", "rb" -> "rb"
      "php" -> "php"
      "bash", "sh", "shell", "zsh" -> "sh"
      "powershell", "ps1", "pwsh" -> "ps1"
      "bat", "cmd" -> "bat"
      "html", "htm" -> "html"
      "css", "scss" -> "css"
      "xml", "svg" -> "xml"
      "json" -> "json"
      "yaml", "yml" -> "yaml"
      "toml" -> "toml"
      "sql" -> "sql"
      "markdown", "md" -> "md"
      "gdscript", "gd" -> "gd"
      else -> "txt"
    }

  fun suggestedDownloadName(lang: String): String {
    val ext = fileExtensionForLanguage(lang)
    return "fai-code.$ext"
  }

  fun mimeTypeForExtension(ext: String): String =
    when (ext.lowercase(Locale.US)) {
      "json" -> "application/json"
      "html", "htm" -> "text/html"
      "xml", "svg" -> "text/xml"
      else -> "text/plain"
    }

  fun readCodeFile(context: Context, uri: Uri, id: String): Result<AttachedCodeFile> = runCatching {
    val fileName = resolveDisplayName(context, uri)
    val ext = extensionOf(fileName)
    if (ext.isBlank() || ext !in ALLOWED_EXTENSIONS) {
      throw IllegalArgumentException(
        "Unsupported file \"$fileName\". Only code files are allowed (${allowedExtensionsHint()})."
      )
    }

    val rawContent: String
    val fileSizeBytes: Long

    if (ext == "jar") {
      val jarRead = readJarSummary(context, uri, fileName)
      rawContent = jarRead.first
      fileSizeBytes = jarRead.second
    } else {
      val bytes =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
          ?: throw IllegalStateException("Could not open $fileName.")
      fileSizeBytes = bytes.size.toLong()
      rawContent = bytes.toString(Charsets.UTF_8)
    }

    val truncated = rawContent.length > MAX_TEXT_CHARS
    val safeContent = if (truncated) rawContent.take(MAX_TEXT_CHARS) else rawContent
    val lineCount = safeContent.count { it == '\n' } + 1
    val lang = languageForExtension(ext)
    val unfinishedCheck = detectUnfinishedCode(safeContent, lang)

    AttachedCodeFile(
      id = id,
      fileName = fileName,
      extension = ext,
      language = lang,
      content = safeContent,
      sizeBytes = fileSizeBytes,
      lineCount = lineCount,
      unfinishedReason = if (unfinishedCheck.isUnfinished) unfinishedCheck.reason else null,
      wasTruncatedForContext = truncated,
    )
  }

  private fun readJarSummary(context: Context, uri: Uri, fileName: String): Pair<String, Long> {
    val entryNames = mutableListOf<String>()
    val extracted = StringBuilder()
    var totalBytes = 0L

    context.contentResolver.openInputStream(uri)?.use { raw ->
      ZipInputStream(raw).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
          if (!entry.isDirectory) {
            if (entryNames.size < MAX_JAR_ENTRIES_LIST) {
              entryNames.add(entry.name)
            }
            val entryExt = extensionOf(entry.name)
            val isReadableSource =
              entry.name.equals("META-INF/MANIFEST.MF", ignoreCase = true) ||
                entryExt in EMBEDDED_TEXT_EXTENSIONS
            if (isReadableSource && extracted.length < MAX_JAR_EXTRACTED_CHARS) {
              val buffer = ByteArray(4096)
              val out = java.io.ByteArrayOutputStream()
              var read = zis.read(buffer)
              var entryBytes = 0
              while (read > 0 && entryBytes < 12_000) {
                out.write(buffer, 0, read)
                entryBytes += read
                totalBytes += read
                read = zis.read(buffer)
              }
              val text = out.toString(Charsets.UTF_8.name())
              if (text.isNotBlank()) {
                val remaining = MAX_JAR_EXTRACTED_CHARS - extracted.length
                extracted.append("\n// --- ${entry.name} ---\n")
                extracted.append(text.take(remaining.coerceAtLeast(0)))
                extracted.append('\n')
              }
            } else {
              totalBytes += entry.size.coerceAtLeast(0L)
            }
          }
          zis.closeEntry()
          entry = zis.nextEntry
        }
      }
    } ?: throw IllegalStateException("Could not open JAR archive $fileName.")

    val summary = buildString {
      append("// JAR Archive: $fileName (${entryNames.size} entries shown)\n")
      append("// Contents:\n")
      entryNames.forEach { append("//   - $it\n") }
      if (extracted.isNotEmpty()) {
        append("\n// Extracted Readable Manifest / Source Files:\n")
        append(extracted)
      } else {
        append("\n// Note: Archive contains compiled .class bytecode only (no embedded text sources).\n")
      }
    }
    return summary to totalBytes
  }

  private fun resolveDisplayName(context: Context, uri: Uri): String {
    runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) {
            val name = cursor.getString(idx)
            if (!name.isNullOrBlank()) return name
          }
        }
      }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "code.txt" } ?: "code.txt"
  }

  /**
   * Heuristic detector for incomplete/truncated code across braces, Lua/Luau/KS blocks,
   * unclosed markdown fences, trailing operators, and TODO/cut-off markers.
   */
  fun detectUnfinishedCode(raw: String, language: String = ""): UnfinishedCheckResult {
    val text = raw.trimEnd()
    if (text.length < 12) return UnfinishedCheckResult(false)

    // 1. Unclosed markdown code fence ```
    val fenceCount = Regex("```").findAll(text).count()
    if (fenceCount % 2 == 1) {
      return UnfinishedCheckResult(
        isUnfinished = true,
        reason = "Unclosed code fence",
        tailSnippet = text.takeLast(140),
      )
    }

    // 2. Unclosed block comment /*
    val openComments = text.split("/*").size - 1
    val closeComments = text.split("*/").size - 1
    if (openComments > closeComments) {
      return UnfinishedCheckResult(
        isUnfinished = true,
        reason = "Unclosed /* comment",
        tailSnippet = text.takeLast(140),
      )
    }

    // 3. Unbalanced brackets/braces (ignoring string literals simply)
    val stripped =
      text
        .replace(Regex("\"(?:\\\\.|[^\"\\\\])*\""), "\"\"")
        .replace(Regex("'(?:\\\\.|[^'\\\\])*'"), "''")
    val bracesDiff = stripped.count { it == '{' } - stripped.count { it == '}' }
    val parensDiff = stripped.count { it == '(' } - stripped.count { it == ')' }
    val bracketsDiff = stripped.count { it == '[' } - stripped.count { it == ']' }

    if (bracesDiff > 0) {
      return UnfinishedCheckResult(true, "Missing $bracesDiff closing '}'", text.takeLast(140))
    }
    if (bracketsDiff > 0) {
      return UnfinishedCheckResult(true, "Missing $bracketsDiff closing ']'", text.takeLast(140))
    }
    if (parensDiff > 0) {
      return UnfinishedCheckResult(true, "Missing $parensDiff closing ')'", text.takeLast(140))
    }

    // 4. Lua / Luau block balance (function/if/for/while/do vs end)
    val langLower = language.lowercase(Locale.US)
    if (langLower == "lua" || langLower == "luau") {
      val noComments = stripped.replace(Regex("--.*"), "")
      val openers =
        Regex("\\b(function|if|for|while|repeat)\\b").findAll(noComments).count()
      val closers =
        Regex("\\b(end|until)\\b").findAll(noComments).count()
      if (openers > closers) {
        return UnfinishedCheckResult(
          true,
          "Missing ${openers - closers} Lua 'end' block(s)",
          text.takeLast(140),
        )
      }
    }

    // 5. Trailing cut-off line signals
    val lastLine = text.lineSequence().lastOrNull()?.trim().orEmpty()
    val trailingCutoff =
      lastLine.endsWith("=") ||
        lastLine.endsWith(",") ||
        lastLine.endsWith("(") ||
        lastLine.endsWith("{") ||
        lastLine.endsWith("[") ||
        lastLine.endsWith("->") ||
        lastLine.endsWith("=>") ||
        lastLine.endsWith("&&") ||
        lastLine.endsWith("||") ||
        lastLine.endsWith("...") ||
        Regex("(todo|fixme|unfinished|to be continued|continue here)", RegexOption.IGNORE_CASE)
          .containsMatchIn(lastLine)
    if (trailingCutoff && lastLine.isNotEmpty()) {
      return UnfinishedCheckResult(
        isUnfinished = true,
        reason = "Ends mid-statement",
        tailSnippet = text.takeLast(140),
      )
    }

    return UnfinishedCheckResult(false)
  }

  fun composePromptWithAttachments(userText: String, files: List<AttachedCodeFile>): String {
    if (files.isEmpty()) return userText
    val sb = StringBuilder()
    val question =
      userText.trim().ifBlank {
        if (files.any { it.unfinishedReason != null }) {
          "Analyze the attached unfinished code and continue seamlessly from where it left off without repeating the earlier lines."
        } else {
          "Read the attached code file(s), explain what they do, and help improve or fix any issues."
        }
      }
    sb.append(question).append("\n\n")
    files.forEach { file ->
      sb.append("### Attached File: `").append(file.fileName).append("`")
      if (file.unfinishedReason != null) {
        sb.append(" [UNFINISHED: ").append(file.unfinishedReason).append("]")
      }
      if (file.wasTruncatedForContext) {
        sb.append(" [Truncated to first ${MAX_TEXT_CHARS} chars]")
      }
      sb.append('\n')
      sb.append("```").append(file.language).append('\n')
      sb.append(file.content).append('\n')
      sb.append("```\n\n")
    }
    if (files.any { it.unfinishedReason != null }) {
      sb.append("Note: One or more attached files appear unfinished. When asked to continue or finish, pick up cleanly from the exact stopping point with valid syntax.")
    }
    return sb.toString().trim()
  }
}
