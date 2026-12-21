package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ui.theme.ThemePreference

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
  val isEnabledInConfig: Boolean = true,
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
  val gatewayMode: String = GatewayMode.KILO_DIRECT.name,
  val fccBaseUrl: String = "http://127.0.0.1:8082",
  val customProviderId: String = "kilo-free",
  val customProviderName: String = "Kilo Free",
  val customGatewayUrl: String = "https://api.kilo.ai/api/gateway/v1",
  val customApiKey: String = "",
  val activeModelId: String = "kilo-auto/free",
  val themePreference: String = ThemePreference.DARK.name,
  val completedSetupStepsCsv: String = "",
  val systemPrompt: String =
    "You are a concise, high-signal coding and architecture assistant. Provide clean code and direct answers.",
) {
  val gatewayModeEnum: GatewayMode
    get() = runCatching { GatewayMode.valueOf(gatewayMode) }.getOrDefault(GatewayMode.KILO_DIRECT)

  val themePreferenceEnum: ThemePreference
    get() = runCatching { ThemePreference.valueOf(themePreference) }.getOrDefault(ThemePreference.DARK)

  val completedStepsSet: Set<Int>
    get() =
      completedSetupStepsCsv
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .toSet()

  fun effectiveChatBaseUrl(): String {
    return when (gatewayModeEnum) {
      GatewayMode.KILO_DIRECT -> "https://api.kilo.ai/api/gateway/v1"
      GatewayMode.FCC_LOCAL -> fccBaseUrl.trimEnd('/') + "/v1"
      GatewayMode.CUSTOM -> customGatewayUrl.trimEnd('/')
    }
  }

  fun effectiveChatApiKey(): String {
    return when (gatewayModeEnum) {
      GatewayMode.KILO_DIRECT -> ""
      GatewayMode.FCC_LOCAL -> "fcc-local"
      GatewayMode.CUSTOM -> customApiKey.trim()
    }
  }

  fun resolvedModelIdForChat(modelId: String): String {
    if (gatewayModeEnum == GatewayMode.KILO_DIRECT) {
      // Claude FCC labels map to kilo-auto/free when calling Kilo directly without FCC
      if (modelId.startsWith("claude-")) return "kilo-auto/free"
      val prefix = "$customProviderId/"
      if (modelId.startsWith(prefix)) return modelId.removePrefix(prefix)
    }
    return modelId
  }
}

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
