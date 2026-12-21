package com.example.data.local

import android.content.Context
import com.example.data.model.AiPreferences
import com.example.data.model.AppSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.CuratedCatalog
import com.example.data.model.ModelItem
import com.example.data.model.WorkflowItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ParsedBackup(
  val appId: String,
  val schemaVersion: Int,
  val exportedAt: Long,
  val settings: AppSettings?,
  val aiPreferences: AiPreferences?,
  val models: List<ModelItem>,
  val workflows: List<WorkflowItem>,
  val sessions: List<ChatSession>,
  val messages: List<ChatMessage>,
) {
  fun formattedDate(): String =
    SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(exportedAt))
}

data class LocalSnapshotInfo(
  val folderPath: String,
  val fileCount: Int,
  val lastSnapshotName: String?,
  val lastSnapshotTime: Long,
)

object BackupManager {
  const val SCHEMA_VERSION = 2

  fun backupDirectory(context: Context): File {
    val root = context.getExternalFilesDir(null) ?: context.filesDir
    return File(root, "com.fai.lol/backups").apply { mkdirs() }
  }

  fun suggestFileName(): String {
    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
    return "fai-lol-backup-$stamp.json"
  }

  fun getLocalSnapshotInfo(context: Context): LocalSnapshotInfo {
    val dir = backupDirectory(context)
    val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty()
    val latest = files.maxByOrNull { it.lastModified() }
    return LocalSnapshotInfo(
      folderPath = "com.fai.lol/backups",
      fileCount = files.size,
      lastSnapshotName = latest?.name,
      lastSnapshotTime = latest?.lastModified() ?: 0L,
    )
  }

  fun writeLocalSnapshot(context: Context, jsonContent: String): File {
    val dir = backupDirectory(context)
    val file = File(dir, suggestFileName())
    file.writeText(jsonContent, Charsets.UTF_8)
    return file
  }

  fun encodeBackup(
    settings: AppSettings,
    aiPreferences: AiPreferences,
    models: List<ModelItem>,
    workflows: List<WorkflowItem>,
    sessions: List<ChatSession>,
    messages: List<ChatMessage>,
  ): String {
    val root = JSONObject()
    root.put("app", CuratedCatalog.BACKUP_APP_ID)
    root.put("schemaVersion", SCHEMA_VERSION)
    root.put("exportedAt", System.currentTimeMillis())

    root.put(
      "settings",
      JSONObject()
        .put("gatewayMode", settings.gatewayMode)
        .put("fccBaseUrl", settings.fccBaseUrl)
        .put("customProviderId", settings.customProviderId)
        .put("customProviderName", settings.customProviderName)
        .put("customGatewayUrl", settings.customGatewayUrl)
        .put("customApiKey", settings.customApiKey)
        .put("activeModelId", settings.activeModelId)
        .put("completedSetupStepsCsv", settings.completedSetupStepsCsv)
        .put("systemPrompt", settings.systemPrompt)
        .put("themePreset", settings.themePreset)
        .put("customAccentHex", settings.customAccentHex)
        .put("fontChoice", settings.fontChoice)
        .put("fontScale", settings.fontScale.toDouble())
        .put("codeFontSizeSp", settings.codeFontSizeSp.toDouble())
        .put("cornerRadiusDp", settings.cornerRadiusDp.toDouble())
        .put("uiDensity", settings.uiDensity)
        .put("glowIntensity", settings.glowIntensity.toDouble())
        .put("showBorderHighlight", settings.showBorderHighlight)
        .put("animationMode", settings.animationMode)
        .put("hasCompletedIntro", settings.hasCompletedIntro)
        .put("temperature", settings.temperature.toDouble())
        .put("maxTokens", settings.maxTokens)
        .put("topP", settings.topP.toDouble())
        .put("historyWindow", settings.historyWindow)
        .put("autoScroll", settings.autoScroll)
        .put("showTimestamps", settings.showTimestamps)
        .put("showLatency", settings.showLatency)
        .put("showModelSlug", settings.showModelSlug)
        .put("enableHaptics", settings.enableHaptics)
        .put("enableMarkdownCode", settings.enableMarkdownCode)
        .put("sendOnEnter", settings.sendOnEnter),
    )

    root.put(
      "aiPreferences",
      JSONObject()
        .put("isEnabled", aiPreferences.isEnabled)
        .put("preferredName", aiPreferences.preferredName)
        .put("userRole", aiPreferences.userRole)
        .put("primaryStack", aiPreferences.primaryStack)
        .put("responseTone", aiPreferences.responseTone)
        .put("responseLength", aiPreferences.responseLength)
        .put("codeCommentStyle", aiPreferences.codeCommentStyle)
        .put("outputLanguage", aiPreferences.outputLanguage)
        .put("activeRulesCsv", aiPreferences.activeRulesCsv)
        .put("customInstructions", aiPreferences.customInstructions),
    )

    root.put(
      "models",
      JSONArray().apply {
        models.forEach { m ->
          put(
            JSONObject()
              .put("id", m.id)
              .put("displayName", m.displayName)
              .put("family", m.family)
              .put("providerLabel", m.providerLabel)
              .put("source", m.source)
              .put("contextLimit", m.contextLimit)
              .put("outputLimit", m.outputLimit)
              .put("supportsTools", m.supportsTools)
              .put("supportsVision", m.supportsVision)
              .put("isFree", m.isFree)
              .put("isEnabledInConfig", m.isEnabledInConfig)
              .put("isFavorite", m.isFavorite)
              .put("description", m.description)
              .put("fccRouteHint", m.fccRouteHint)
          )
        }
      },
    )

    root.put(
      "workflows",
      JSONArray().apply {
        workflows.forEach { w ->
          put(
            JSONObject()
              .put("id", w.id)
              .put("title", w.title)
              .put("description", w.description)
              .put("category", w.category)
              .put("stepsJson", w.stepsJson)
              .put("isBuiltIn", w.isBuiltIn)
              .put("lastRunAt", w.lastRunAt)
              .put("createdAt", w.createdAt)
          )
        }
      },
    )

    root.put(
      "sessions",
      JSONArray().apply {
        sessions.forEach { s ->
          put(
            JSONObject()
              .put("id", s.id)
              .put("title", s.title)
              .put("modelId", s.modelId)
              .put("createdAt", s.createdAt)
              .put("updatedAt", s.updatedAt)
          )
        }
      },
    )

    root.put(
      "messages",
      JSONArray().apply {
        messages.forEach { msg ->
          put(
            JSONObject()
              .put("id", msg.id)
              .put("sessionId", msg.sessionId)
              .put("role", msg.role)
              .put("content", msg.content)
              .put("modelId", msg.modelId)
              .put("latencyMs", msg.latencyMs)
              .put("createdAt", msg.createdAt)
              .put("isError", msg.isError)
          )
        }
      },
    )

    return root.toString(2)
  }

  fun decodeBackup(rawJson: String): Result<ParsedBackup> = runCatching {
    val root = JSONObject(rawJson)
    val appId = root.optString("app").ifBlank { throw IllegalArgumentException("Missing 'app' field in backup file.") }
    val schema = root.optInt("schemaVersion", 1)
    val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

    val settings =
      root.optJSONObject("settings")?.let { s ->
        val def = AppSettings()
        AppSettings(
          id = 1,
          gatewayMode = s.optString("gatewayMode", def.gatewayMode),
          fccBaseUrl = s.optString("fccBaseUrl", def.fccBaseUrl),
          customProviderId = s.optString("customProviderId", def.customProviderId),
          customProviderName = s.optString("customProviderName", def.customProviderName),
          customGatewayUrl = s.optString("customGatewayUrl", def.customGatewayUrl),
          customApiKey = s.optString("customApiKey", def.customApiKey),
          activeModelId = s.optString("activeModelId", def.activeModelId),
          completedSetupStepsCsv = s.optString("completedSetupStepsCsv", def.completedSetupStepsCsv),
          systemPrompt = s.optString("systemPrompt", def.systemPrompt),
          themePreset = s.optString("themePreset", def.themePreset),
          customAccentHex = s.optString("customAccentHex", def.customAccentHex),
          fontChoice = s.optString("fontChoice", def.fontChoice),
          fontScale = s.optDouble("fontScale", def.fontScale.toDouble()).toFloat(),
          codeFontSizeSp = s.optDouble("codeFontSizeSp", def.codeFontSizeSp.toDouble()).toFloat(),
          cornerRadiusDp = s.optDouble("cornerRadiusDp", def.cornerRadiusDp.toDouble()).toFloat(),
          uiDensity = s.optString("uiDensity", def.uiDensity),
          glowIntensity = s.optDouble("glowIntensity", def.glowIntensity.toDouble()).toFloat(),
          showBorderHighlight = s.optBoolean("showBorderHighlight", def.showBorderHighlight),
          animationMode = s.optString("animationMode", def.animationMode),
          hasCompletedIntro = s.optBoolean("hasCompletedIntro", true),
          temperature = s.optDouble("temperature", def.temperature.toDouble()).toFloat(),
          maxTokens = s.optInt("maxTokens", def.maxTokens),
          topP = s.optDouble("topP", def.topP.toDouble()).toFloat(),
          historyWindow = s.optInt("historyWindow", def.historyWindow),
          autoScroll = s.optBoolean("autoScroll", def.autoScroll),
          showTimestamps = s.optBoolean("showTimestamps", def.showTimestamps),
          showLatency = s.optBoolean("showLatency", def.showLatency),
          showModelSlug = s.optBoolean("showModelSlug", def.showModelSlug),
          enableHaptics = s.optBoolean("enableHaptics", def.enableHaptics),
          enableMarkdownCode = s.optBoolean("enableMarkdownCode", def.enableMarkdownCode),
          sendOnEnter = s.optBoolean("sendOnEnter", def.sendOnEnter),
        )
      }

    val aiPrefs =
      root.optJSONObject("aiPreferences")?.let { p ->
        val def = AiPreferences()
        AiPreferences(
          id = 1,
          isEnabled = p.optBoolean("isEnabled", def.isEnabled),
          preferredName = p.optString("preferredName", def.preferredName),
          userRole = p.optString("userRole", def.userRole),
          primaryStack = p.optString("primaryStack", def.primaryStack),
          responseTone = p.optString("responseTone", def.responseTone),
          responseLength = p.optString("responseLength", def.responseLength),
          codeCommentStyle = p.optString("codeCommentStyle", def.codeCommentStyle),
          outputLanguage = p.optString("outputLanguage", def.outputLanguage),
          activeRulesCsv = p.optString("activeRulesCsv", def.activeRulesCsv),
          customInstructions = p.optString("customInstructions", def.customInstructions),
        )
      }

    val models =
      root.optJSONArray("models")?.let { arr ->
        buildList {
          for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val id = m.optString("id")
            if (id.isBlank()) continue
            add(
              ModelItem(
                id = id,
                displayName = m.optString("displayName", id),
                family = m.optString("family", "OTHER"),
                providerLabel = m.optString("providerLabel", "Restored"),
                source = m.optString("source", "CUSTOM"),
                contextLimit = m.optInt("contextLimit", 200000),
                outputLimit = m.optInt("outputLimit", 64000),
                supportsTools = m.optBoolean("supportsTools", true),
                supportsVision = m.optBoolean("supportsVision", false),
                isFree = m.optBoolean("isFree", false),
                isEnabledInConfig = m.optBoolean("isEnabledInConfig", false),
                isFavorite = m.optBoolean("isFavorite", false),
                description = m.optString("description"),
                fccRouteHint = m.optString("fccRouteHint"),
              )
            )
          }
        }
      }.orEmpty()

    val workflows =
      root.optJSONArray("workflows")?.let { arr ->
        buildList {
          for (i in 0 until arr.length()) {
            val w = arr.optJSONObject(i) ?: continue
            val id = w.optString("id")
            if (id.isBlank()) continue
            add(
              WorkflowItem(
                id = id,
                title = w.optString("title", "Workflow"),
                description = w.optString("description"),
                category = w.optString("category", "AI_CHAIN"),
                stepsJson = w.optString("stepsJson", "[]"),
                isBuiltIn = w.optBoolean("isBuiltIn", false),
                lastRunAt = w.optLong("lastRunAt", 0L),
                createdAt = w.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
        }
      }.orEmpty()

    val sessions =
      root.optJSONArray("sessions")?.let { arr ->
        buildList {
          for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            val id = s.optString("id")
            if (id.isBlank()) continue
            add(
              ChatSession(
                id = id,
                title = s.optString("title", "Chat"),
                modelId = s.optString("modelId", CuratedCatalog.CLAUDE_OPUS_55_ID),
                createdAt = s.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = s.optLong("updatedAt", System.currentTimeMillis()),
              )
            )
          }
        }
      }.orEmpty()

    val messages =
      root.optJSONArray("messages")?.let { arr ->
        buildList {
          for (i in 0 until arr.length()) {
            val msg = arr.optJSONObject(i) ?: continue
            val id = msg.optString("id")
            val sid = msg.optString("sessionId")
            if (id.isBlank() || sid.isBlank()) continue
            add(
              ChatMessage(
                id = id,
                sessionId = sid,
                role = msg.optString("role", "user"),
                content = msg.optString("content"),
                modelId = msg.optString("modelId", CuratedCatalog.CLAUDE_OPUS_55_ID),
                latencyMs = msg.optLong("latencyMs", 0L),
                createdAt = msg.optLong("createdAt", System.currentTimeMillis()),
                isError = msg.optBoolean("isError", false),
              )
            )
          }
        }
      }.orEmpty()

    ParsedBackup(
      appId = appId,
      schemaVersion = schema,
      exportedAt = exportedAt,
      settings = settings,
      aiPreferences = aiPrefs,
      models = models,
      workflows = workflows,
      sessions = sessions,
      messages = messages,
    )
  }
}
