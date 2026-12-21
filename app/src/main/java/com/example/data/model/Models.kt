package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ui.theme.AnimationMode
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.UiDensity
import org.json.JSONArray
import org.json.JSONObject

enum class GatewayMode(val label: String, val shortLabel: String) {
  KILO_DIRECT("Kilo Free Gateway (Zero Key)", "Kilo Direct"),
  FCC_LOCAL("Local / LAN FCC Proxy", "FCC Proxy"),
  CUSTOM("Custom OpenAI-Compatible URL", "Custom"),
}

enum class ModelFamily(val displayName: String, val badge: String) {
  ALL("All", "ALL"),
  CLAUDE("Claude", "CLD"),
  GPT("ChatGPT", "GPT"),
  GEMINI("Gemini", "GEM"),
  KIMI("Kimi", "KMI"),
  GROK("Grok", "GRK"),
  DEEPSEEK("DeepSeek", "DSK"),
  QWEN("Qwen", "QWN"),
  NEMOTRON("Nemotron", "NV"),
  GLM("GLM", "GLM"),
  OTHER("Other", "MOD"),
}

enum class ModelSource(val label: String) {
  CURATED("Curated"),
  LIVE_KILO("Kilo Live"),
  CUSTOM("Custom"),
}

@Entity(tableName = "models")
data class ModelItem(
  @PrimaryKey val id: String,
  val displayName: String,
  val family: String,
  val providerLabel: String,
  val source: String,
  val contextLimit: Int = 200000,
  val outputLimit: Int = 64000,
  val supportsTools: Boolean = true,
  val supportsVision: Boolean = false,
  val isFree: Boolean = false,
  val isEnabledInConfig: Boolean = false,
  val isFavorite: Boolean = false,
  val description: String = "",
  val fccRouteHint: String = "",
) {
  val familyEnum: ModelFamily
    get() = runCatching { ModelFamily.valueOf(family) }.getOrDefault(ModelFamily.OTHER)

  val sourceEnum: ModelSource
    get() = runCatching { ModelSource.valueOf(source) }.getOrDefault(ModelSource.CURATED)
}

@Entity(tableName = "chat_sessions")
data class ChatSession(
  @PrimaryKey val id: String,
  val title: String,
  val modelId: String,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
  @PrimaryKey val id: String,
  val sessionId: String,
  val role: String,
  val content: String,
  val modelId: String,
  val latencyMs: Long = 0L,
  val createdAt: Long = System.currentTimeMillis(),
  val isError: Boolean = false,
)

@Entity(tableName = "app_settings")
data class AppSettings(
  @PrimaryKey val id: Int = 1,
  // Gateway & Routing
  val gatewayMode: String = GatewayMode.KILO_DIRECT.name,
  val fccBaseUrl: String = "http://127.0.0.1:8082",
  val customProviderId: String = "kilo-free",
  val customProviderName: String = "Kilo Free",
  val customGatewayUrl: String = "https://api.kilo.ai/api/gateway/v1",
  val customApiKey: String = "",
  val activeModelId: String = CuratedCatalog.CLAUDE_OPUS_55_ID,
  val completedSetupStepsCsv: String = "",
  val systemPrompt: String =
    "You are a concise, high-signal coding and architecture assistant. Provide clean code and direct answers.",
  // Theme & Visual Engine
  val themePreset: String = ThemePreset.NEON_LIME.name,
  val customAccentHex: String = "",
  val fontChoice: String = AppFontChoice.PLUS_JAKARTA.name,
  val fontScale: Float = 1.0f,
  val codeFontSizeSp: Float = 12f,
  val cornerRadiusDp: Float = 14f,
  val uiDensity: String = UiDensity.COZY.name,
  val glowIntensity: Float = 0.75f,
  val showBorderHighlight: Boolean = true,
  val animationMode: String = AnimationMode.FULL.name,
  // Intro & Warnings
  val hasCompletedIntro: Boolean = false,
  val hasDismissedLocalWarning: Boolean = false,
  // AI Generation Parameters
  val temperature: Float = 0.7f,
  val maxTokens: Int = 2048,
  val topP: Float = 0.95f,
  val historyWindow: Int = 14,
  // Chat UX Toggles
  val autoScroll: Boolean = true,
  val showTimestamps: Boolean = true,
  val showLatency: Boolean = true,
  val showModelSlug: Boolean = true,
  val enableHaptics: Boolean = true,
  val enableMarkdownCode: Boolean = true,
  val sendOnEnter: Boolean = false,
) {
  val gatewayModeEnum: GatewayMode
    get() = runCatching { GatewayMode.valueOf(gatewayMode) }.getOrDefault(GatewayMode.KILO_DIRECT)

  val themePresetEnum: ThemePreset
    get() = runCatching { ThemePreset.valueOf(themePreset) }.getOrDefault(ThemePreset.NEON_LIME)

  val fontChoiceEnum: AppFontChoice
    get() = runCatching { AppFontChoice.valueOf(fontChoice) }.getOrDefault(AppFontChoice.PLUS_JAKARTA)

  val densityEnum: UiDensity
    get() = runCatching { UiDensity.valueOf(uiDensity) }.getOrDefault(UiDensity.COZY)

  val animationModeEnum: AnimationMode
    get() = runCatching { AnimationMode.valueOf(animationMode) }.getOrDefault(AnimationMode.FULL)

  val completedStepsSet: Set<Int>
    get() =
      completedSetupStepsCsv
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .toSet()

  fun effectiveChatBaseUrl(): String =
    when (gatewayModeEnum) {
      GatewayMode.KILO_DIRECT -> "https://api.kilo.ai/api/gateway/v1"
      GatewayMode.FCC_LOCAL -> fccBaseUrl.trimEnd('/') + "/v1"
      GatewayMode.CUSTOM -> customGatewayUrl.trimEnd('/')
    }

  fun effectiveChatApiKey(): String =
    when (gatewayModeEnum) {
      GatewayMode.KILO_DIRECT -> ""
      GatewayMode.FCC_LOCAL -> "fcc-local"
      GatewayMode.CUSTOM -> customApiKey.trim()
    }

  fun resolvedModelIdForChat(modelId: String): String {
    if (gatewayModeEnum == GatewayMode.KILO_DIRECT) {
      if (modelId.startsWith("claude-")) return CuratedCatalog.KILO_AUTO_FREE_ID
      val prefix = "$customProviderId/"
      if (modelId.startsWith(prefix)) return modelId.removePrefix(prefix)
    }
    return modelId
  }
}

@Entity(tableName = "ai_preferences")
data class AiPreferences(
  @PrimaryKey val id: Int = 1,
  val isEnabled: Boolean = true,
  val preferredName: String = "",
  val userRole: String = "Developer",
  val primaryStack: String = "",
  val responseTone: String = "Direct",
  val responseLength: String = "Balanced",
  val codeCommentStyle: String = "Minimal",
  val outputLanguage: String = "English",
  val activeRulesCsv: String = "no_fluff,clean_code",
  val customInstructions: String = "",
) {
  val activeRulesSet: Set<String>
    get() = activeRulesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

  fun buildSystemContext(basePrompt: String): String {
    if (!isEnabled) return basePrompt
    val parts = mutableListOf<String>()
    if (basePrompt.isNotBlank()) parts.add(basePrompt.trim())

    val profileLines = mutableListOf<String>()
    if (preferredName.isNotBlank()) profileLines.add("Address user as: ${preferredName.trim()}.")
    if (userRole.isNotBlank()) profileLines.add("User role: ${userRole.trim()}.")
    if (primaryStack.isNotBlank()) profileLines.add("Primary stack / tools: ${primaryStack.trim()}.")
    profileLines.add("Tone: $responseTone. Length: $responseLength. Code comments: $codeCommentStyle. Language: $outputLanguage.")

    val rules = activeRulesSet
    val ruleLabels =
      rules.mapNotNull { key ->
        AiPreferenceRules.firstOrNull { it.key == key }?.instruction
      }
    if (ruleLabels.isNotEmpty()) {
      profileLines.add("Rules: " + ruleLabels.joinToString(" "))
    }
    if (customInstructions.isNotBlank()) {
      profileLines.add("Additional preferences: ${customInstructions.trim()}")
    }

    parts.add("[User AI Preferences]\n" + profileLines.joinToString("\n"))
    return parts.joinToString("\n\n")
  }
}

data class AiRuleOption(val key: String, val label: String, val instruction: String)

val AiPreferenceRules: List<AiRuleOption> =
  listOf(
    AiRuleOption("no_fluff", "No fluff", "Skip pleasantries and get straight to the answer."),
    AiRuleOption("clean_code", "Clean code", "Prefer idiomatic, production-ready code with clear naming."),
    AiRuleOption("trade_offs", "Explain trade-offs", "Briefly call out pros, cons, and edge cases."),
    AiRuleOption("markdown_tables", "Tables", "Use compact Markdown tables for comparisons."),
    AiRuleOption("step_by_step", "Step-by-step", "Break multi-part fixes into numbered steps."),
    AiRuleOption("kotlin_first", "Kotlin-first", "Default code examples to Kotlin and Jetpack Compose when ambiguous."),
  )

enum class WorkflowCategory(val label: String) {
  AI_CHAIN("AI Chain"),
  FCC_AUTO("FCC Auto"),
}

enum class WorkflowStepKind(val label: String) {
  AI_PROMPT("AI Step"),
  FCC_PROBE("FCC Probe"),
}

data class WorkflowStepDef(
  val id: String,
  val title: String,
  val kind: WorkflowStepKind,
  val instruction: String = "",
  val probeAction: ProbeAction? = null,
)

@Entity(tableName = "workflows")
data class WorkflowItem(
  @PrimaryKey val id: String,
  val title: String,
  val description: String,
  val category: String,
  val stepsJson: String,
  val isBuiltIn: Boolean = false,
  val lastRunAt: Long = 0L,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val categoryEnum: WorkflowCategory
    get() = runCatching { WorkflowCategory.valueOf(category) }.getOrDefault(WorkflowCategory.AI_CHAIN)

  fun parsedSteps(): List<WorkflowStepDef> =
    runCatching {
      val arr = JSONArray(stepsJson)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.optJSONObject(i) ?: continue
          val kind =
            runCatching { WorkflowStepKind.valueOf(o.optString("kind", WorkflowStepKind.AI_PROMPT.name)) }
              .getOrDefault(WorkflowStepKind.AI_PROMPT)
          val probeName = o.optString("probeAction")
          val probe =
            if (probeName.isNotBlank()) runCatching { ProbeAction.valueOf(probeName) }.getOrNull()
            else null
          add(
            WorkflowStepDef(
              id = o.optString("id", "step_$i"),
              title = o.optString("title", "Step ${i + 1}"),
              kind = kind,
              instruction = o.optString("instruction"),
              probeAction = probe,
            )
          )
        }
      }
    }.getOrDefault(emptyList())

  companion object {
    fun encodeSteps(steps: List<WorkflowStepDef>): String {
      val arr = JSONArray()
      steps.forEach { s ->
        arr.put(
          JSONObject()
            .put("id", s.id)
            .put("title", s.title)
            .put("kind", s.kind.name)
            .put("instruction", s.instruction)
            .put("probeAction", s.probeAction?.name.orEmpty())
        )
      }
      return arr.toString()
    }
  }
}

enum class WorkflowRunStatus {
  IDLE,
  RUNNING,
  DONE,
  ERROR,
}

data class WorkflowStepRuntime(
  val stepId: String,
  val title: String,
  val kind: WorkflowStepKind,
  val status: WorkflowRunStatus = WorkflowRunStatus.IDLE,
  val output: String = "",
  val latencyMs: Long = 0L,
)

enum class ProbeAction {
  HEALTH,
  CREATE_PROVIDER,
  SET_DEFAULT_MODEL,
  VERIFY_MESSAGES,
  KILO_PING,
}

data class ProbeResult(
  val action: ProbeAction,
  val success: Boolean,
  val statusCode: Int = 0,
  val latencyMs: Long = 0L,
  val summary: String,
  val rawPayload: String = "",
  val discoveredProviderId: String? = null,
)

data class SetupStep(
  val stepNumber: Int,
  val title: String,
  val subtitle: String,
  val codeLabel: String,
  val codeContent: String,
  val note: String? = null,
  val probeAction: ProbeAction? = null,
  val externalUrl: String? = null,
  val externalUrlLabel: String? = null,
)
