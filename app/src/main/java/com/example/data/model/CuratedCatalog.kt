package com.example.data.model

object CuratedCatalog {
  const val KILO_AUTO_FREE_ID = "kilo-auto/free"
  const val FCC_GITHUB_URL = "https://github.com/Alishahryar1/free-claude-code"
  const val KILO_MODELS_URL = "https://api.kilo.ai/api/gateway/v1/models"
  const val KILO_DOCS_URL = "https://kilo.ai/docs"
  const val OPENROUTER_FREE_URL = "https://openrouter.ai/collections/free-models"

  fun defaultModels(customProviderId: String = "kilo-free"): List<ModelItem> {
    return listOf(
      // Default zero-key Kilo Auto Free router
      ModelItem(
        id = KILO_AUTO_FREE_ID,
        displayName = "Kilo Free (Auto Router)",
        family = ModelFamily.NEMOTRON.name,
        providerLabel = "Kilo Gateway",
        source = ModelSource.CURATED.name,
        contextLimit = 200000,
        outputLimit = 64000,
        supportsTools = true,
        supportsVision = false,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = true,
        description = "Keyless auto-router picking the strongest active free coding model.",
        fccRouteHint = "$customProviderId/kilo-auto/free",
      ),
      // Claude labels routed by FCC (exact IDs from Prompt Setup Fcc)
      ModelItem(
        id = "claude-opus-5-5",
        displayName = "Claude Opus 5.5",
        family = ModelFamily.CLAUDE.name,
        providerLabel = "FCC Label",
        source = ModelSource.CURATED.name,
        contextLimit = 200000,
        outputLimit = 64000,
        supportsTools = true,
        supportsVision = true,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = true,
        description = "Heavy reasoning alias routed by FCC to your active free gateway.",
        fccRouteHint = "MODEL_OPUS",
      ),
      ModelItem(
        id = "claude-sonnet-5-5",
        displayName = "Claude Sonnet 5.5",
        family = ModelFamily.CLAUDE.name,
        providerLabel = "FCC Label",
        source = ModelSource.CURATED.name,
        contextLimit = 200000,
        outputLimit = 64000,
        supportsTools = true,
        supportsVision = true,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Balanced coding & agentic loop alias mapped by FCC.",
        fccRouteHint = "MODEL_SONNET",
      ),
      ModelItem(
        id = "claude-haiku-5-5",
        displayName = "Claude Haiku 5.5",
        family = ModelFamily.CLAUDE.name,
        providerLabel = "FCC Label",
        source = ModelSource.CURATED.name,
        contextLimit = 200000,
        outputLimit = 64000,
        supportsTools = true,
        supportsVision = true,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Fast low-latency probe and background subtask alias mapped by FCC.",
        fccRouteHint = "MODEL_HAIKU",
      ),
      ModelItem(
        id = "claude-fable-5-2",
        displayName = "Claude Fable 5.2",
        family = ModelFamily.CLAUDE.name,
        providerLabel = "FCC Label",
        source = ModelSource.CURATED.name,
        contextLimit = 200000,
        outputLimit = 64000,
        supportsTools = true,
        supportsVision = true,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Creative & long-horizon alias routed through your FCC proxy.",
        fccRouteHint = "FCC alias",
      ),
      // NVIDIA Nemotron Free Champions
      ModelItem(
        id = "nvidia/nemotron-3-ultra-550b-a55b:free",
        displayName = "Nemotron 3 Ultra 550B",
        family = ModelFamily.NEMOTRON.name,
        providerLabel = "OpenRouter / NIM",
        source = ModelSource.CURATED.name,
        contextLimit = 131072,
        outputLimit = 32768,
        supportsTools = true,
        supportsVision = false,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = true,
        description = "Flagship open-weight MoE model featured on free gateway tiers.",
        fccRouteHint = "nvidia_nim / open_router",
      ),
      ModelItem(
        id = "nvidia/nemotron-3.5-super-vl:free",
        displayName = "Nemotron 3.5 Super VL",
        family = ModelFamily.NEMOTRON.name,
        providerLabel = "OpenRouter / NIM",
        source = ModelSource.CURATED.name,
        contextLimit = 131072,
        outputLimit = 16384,
        supportsTools = true,
        supportsVision = true,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Multimodal vision-language free tier model for UI screenshots & diagrams.",
        fccRouteHint = "open_router",
      ),
      ModelItem(
        id = "nvidia/nemotron-3.5-lightning:free",
        displayName = "Nemotron 3.5 Lightning",
        family = ModelFamily.NEMOTRON.name,
        providerLabel = "OpenRouter / NIM",
        source = ModelSource.CURATED.name,
        contextLimit = 131072,
        outputLimit = 16384,
        supportsTools = true,
        supportsVision = false,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "High-speed free-tier model suited for rapid tool calls and edits.",
        fccRouteHint = "open_router",
      ),
      ModelItem(
        id = "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free",
        displayName = "Nemotron 3 Nano Reasoning",
        family = ModelFamily.NEMOTRON.name,
        providerLabel = "OpenRouter / NIM",
        source = ModelSource.CURATED.name,
        contextLimit = 131072,
        outputLimit = 16384,
        supportsTools = true,
        supportsVision = false,
        isFree = true,
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Compact 30B-A3B reasoning model for fast step-by-step analysis.",
        fccRouteHint = "open_router",
      ),
      // DeepSeek
      ModelItem(
        id = "deepseek/deepseek-v3.2",
        displayName = "DeepSeek V3.2",
        family = ModelFamily.DEEPSEEK.name,
        providerLabel = "DeepSeek / FCC",
        source = ModelSource.CURATED.name,
        contextLimit = 128000,
        outputLimit = 32768,
        supportsTools = true,
        supportsVision = false,
        isFree = false,
        isEnabledInConfig = true,
        isFavorite = true,
        description = "Top-tier open coding & general reasoning flagship.",
        fccRouteHint = "deepseek / open_router",
      ),
      ModelItem(
        id = "deepseek/deepseek-r1-0528",
        displayName = "DeepSeek R1",
        family = ModelFamily.DEEPSEEK.name,
        providerLabel = "DeepSeek / FCC",
        source = ModelSource.CURATED.name,
        contextLimit = 128000,
        outputLimit = 32768,
        supportsTools = false,
        supportsVision = false,
        isFree = false,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Dedicated chain-of-thought reasoning specialist for hard bugs.",
        fccRouteHint = "deepseek / nvidia_nim",
      ),
      // Kimi (Moonshot AI)
      ModelItem(
        id = "moonshotai/kimi-k2.5",
        displayName = "Kimi K2.5",
        family = ModelFamily.KIMI.name,
        providerLabel = "NVIDIA NIM / FCC",
        source = ModelSource.CURATED.name,
        contextLimit = 256000,
        outputLimit = 32768,
        supportsTools = true,
        supportsVision = true,
        isFree = false,
        isEnabledInConfig = true,
        isFavorite = true,
        description = "Flagship Moonshot coding agent model featured in FCC configs.",
        fccRouteHint = "nvidia_nim/moonshotai/kimi-k2.5",
      ),
      // Gemini (Google)
      ModelItem(
        id = "google/gemini-2.5-pro",
        displayName = "Gemini 2.5 Pro",
        family = ModelFamily.GEMINI.name,
        providerLabel = "AI Studio / FCC",
        source = ModelSource.CURATED.name,
        contextLimit = 1000000,
        outputLimit = 65536,
        supportsTools = true,
        supportsVision = true,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = true,
        description = "Massive 1M-token context powerhouse for whole-repo reasoning.",
        fccRouteHint = "gemini",
      ),
      ModelItem(
        id = "google/gemini-2.5-flash",
        displayName = "Gemini 2.5 Flash",
        family = ModelFamily.GEMINI.name,
        providerLabel = "AI Studio / FCC",
        source = ModelSource.CURATED.name,
        contextLimit = 1000000,
        outputLimit = 65536,
        supportsTools = true,
        supportsVision = true,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Ultra-fast multimodal model with generous free AI Studio quota.",
        fccRouteHint = "gemini",
      ),
      // ChatGPT / OpenAI
      ModelItem(
        id = "openai/gpt-5.1-codex",
        displayName = "GPT-5.1 Codex",
        family = ModelFamily.GPT.name,
        providerLabel = "OpenAI / Gateway",
        source = ModelSource.CURATED.name,
        contextLimit = 400000,
        outputLimit = 64000,
        supportsTools = true,
        supportsVision = true,
        isFree = false,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Frontier software engineering model tuned for agentic diffs.",
        fccRouteHint = "open_router / openai",
      ),
      ModelItem(
        id = "openai/gpt-4.1",
        displayName = "GPT-4.1",
        family = ModelFamily.GPT.name,
        providerLabel = "OpenAI / Gateway",
        source = ModelSource.CURATED.name,
        contextLimit = 1000000,
        outputLimit = 32768,
        supportsTools = true,
        supportsVision = true,
        isFree = false,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Long-context coding and instruction-following staple.",
        fccRouteHint = "open_router / openai",
      ),
      // Grok (xAI)
      ModelItem(
        id = "x-ai/grok-code-fast-1",
        displayName = "Grok Code Fast 1",
        family = ModelFamily.GROK.name,
        providerLabel = "xAI / Gateway",
        source = ModelSource.CURATED.name,
        contextLimit = 256000,
        outputLimit = 32768,
        supportsTools = true,
        supportsVision = false,
        isFree = false,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Speed-optimized agentic coding model from xAI.",
        fccRouteHint = "open_router / xai",
      ),
      ModelItem(
        id = "x-ai/grok-4",
        displayName = "Grok 4",
        family = ModelFamily.GROK.name,
        providerLabel = "xAI / Gateway",
        source = ModelSource.CURATED.name,
        contextLimit = 256000,
        outputLimit = 32768,
        supportsTools = true,
        supportsVision = true,
        isFree = false,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Frontier reasoning and research flagship from xAI.",
        fccRouteHint = "open_router / xai",
      ),
      // Qwen
      ModelItem(
        id = "qwen/qwen3-coder-480b-a35b-instruct",
        displayName = "Qwen3 Coder 480B",
        family = ModelFamily.QWEN.name,
        providerLabel = "Alibaba / FCC",
        source = ModelSource.CURATED.name,
        contextLimit = 262144,
        outputLimit = 65536,
        supportsTools = true,
        supportsVision = false,
        isFree = false,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Heavyweight MoE coding model built for repository-scale edits.",
        fccRouteHint = "nvidia_nim / open_router",
      ),
      // GLM (Z.ai)
      ModelItem(
        id = "z-ai/glm-5:free",
        displayName = "GLM-5 Free",
        family = ModelFamily.GLM.name,
        providerLabel = "Z.ai / Kilo",
        source = ModelSource.CURATED.name,
        contextLimit = 128000,
        outputLimit = 32768,
        supportsTools = true,
        supportsVision = false,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = false,
        description = "Open-weight full-stack & coding favorite often rotated onto free tiers.",
        fccRouteHint = "kilo / open_router",
      ),
    )
  }

  /** Smart family classifier for models fetched dynamically from live gateway catalogs. */
  fun classifyFamily(modelId: String): ModelFamily {
    val lower = modelId.lowercase()
    return when {
      "claude" in lower || "anthropic" in lower -> ModelFamily.CLAUDE
      "gpt" in lower || "openai" in lower || "o3" in lower || "o4" in lower -> ModelFamily.GPT
      "gemini" in lower || "google/" in lower -> ModelFamily.GEMINI
      "kimi" in lower || "moonshot" in lower -> ModelFamily.KIMI
      "grok" in lower || "x-ai/" in lower -> ModelFamily.GROK
      "deepseek" in lower -> ModelFamily.DEEPSEEK
      "qwen" in lower -> ModelFamily.QWEN
      "nemotron" in lower || "nvidia/" in lower || "kilo-auto" in lower -> ModelFamily.NEMOTRON
      "glm" in lower || "z-ai/" in lower || "chatglm" in lower -> ModelFamily.GLM
      else -> ModelFamily.OTHER
    }
  }

  /**
   * Filters out low-quality, non-chat, tiny, or deprecated entries so the user never sees
   * "trash models" when syncing the live Kilo / OpenRouter catalog.
   */
  fun isQualityModel(modelId: String, displayName: String, contextLength: Int, isFree: Boolean): Boolean {
    val idLower = modelId.lowercase()
    val nameLower = displayName.lowercase()
    val junkKeywords =
      listOf(
        "embed",
        "rerank",
        "moderation",
        "guard",
        "whisper",
        "tts",
        "audio-preview",
        "safeguard",
        "tiny",
        "1b",
        "2b",
        "3b",
        "0.5b",
        "deprecated",
        "legacy",
        "davinci",
        "babbage",
        "curie",
        "instruct-0",
      )
    if (junkKeywords.any { it in idLower || it in nameLower }) return false

    val family = classifyFamily(modelId)
    val isTrustedFamily = family != ModelFamily.OTHER
    val hasGoodContext = contextLength == 0 || contextLength >= 32000

    return (isFree && hasGoodContext) || (isTrustedFamily && hasGoodContext)
  }
}
