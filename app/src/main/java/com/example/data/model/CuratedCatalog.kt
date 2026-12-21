package com.example.data.model

object CuratedCatalog {
  const val KILO_AUTO_FREE_ID = "kilo-auto/free"
  const val CLAUDE_OPUS_55_ID = "claude-opus-5-5"
  const val FCC_GITHUB_URL = "https://github.com/Alishahryar1/free-claude-code"
  const val KILO_MODELS_URL = "https://api.kilo.ai/api/gateway/v1/models"
  const val BACKUP_APP_ID = "com.fai.lol"

  /**
   * Default seeded model roster:
   * ONLY Claude Opus 5.5 is enabled and starred by default.
   * Every other AI starts disabled so the model picker & opencode.json stay ultra-clean.
   */
  fun defaultModels(customProviderId: String = "kilo-free"): List<ModelItem> {
    return listOf(
      // Default ENABLED model: Claude Opus 5.5
      ModelItem(
        id = CLAUDE_OPUS_55_ID,
        displayName = "Claude Opus 5.5",
        family = ModelFamily.CLAUDE.name,
        providerLabel = "FCC Default",
        source = ModelSource.CURATED.name,
        contextLimit = 200000,
        outputLimit = 64000,
        supportsTools = true,
        supportsVision = true,
        isFree = true,
        isEnabledInConfig = true,
        isFavorite = true,
        description = "Default active model. Routed via FCC proxy or directly bridged over Kilo Free.",
        fccRouteHint = "MODEL_OPUS",
      ),
      // Remaining Claude labels (OFF by default)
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
        isEnabledInConfig = false,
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
        isEnabledInConfig = false,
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Creative & long-horizon alias routed through your FCC proxy.",
        fccRouteHint = "FCC alias",
      ),
      // Kilo Auto Free Router (OFF by default per user choice)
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Direct keyless auto-router picking the strongest active free coding model.",
        fccRouteHint = "$customProviderId/kilo-auto/free",
      ),
      // NVIDIA Nemotron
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
        isEnabledInConfig = false,
        isFavorite = false,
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Multimodal vision-language free tier model.",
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "High-speed free-tier model suited for rapid tool calls.",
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
        isEnabledInConfig = false,
        isFavorite = false,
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Dedicated chain-of-thought reasoning specialist.",
        fccRouteHint = "deepseek / nvidia_nim",
      ),
      // Kimi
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Flagship Moonshot coding agent model featured in FCC configs.",
        fccRouteHint = "nvidia_nim/moonshotai/kimi-k2.5",
      ),
      // Gemini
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
        isEnabledInConfig = false,
        isFavorite = false,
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Ultra-fast multimodal model with free AI Studio quota.",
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
        isEnabledInConfig = false,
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Long-context coding and instruction-following staple.",
        fccRouteHint = "open_router / openai",
      ),
      // Grok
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
        isEnabledInConfig = false,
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
        isEnabledInConfig = false,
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Heavyweight MoE coding model for repository-scale edits.",
        fccRouteHint = "nvidia_nim / open_router",
      ),
      // GLM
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
        isEnabledInConfig = false,
        isFavorite = false,
        description = "Open-weight full-stack & coding favorite often rotated free.",
        fccRouteHint = "kilo / open_router",
      ),
    )
  }

  fun defaultWorkflows(): List<WorkflowItem> =
    listOf(
      WorkflowItem(
        id = "wf_arch_code_review",
        title = "Architect → Code → Review",
        description = "Plans the structure, writes clean implementation code, then audits edge cases.",
        category = WorkflowCategory.AI_CHAIN.name,
        isBuiltIn = true,
        stepsJson =
          WorkflowItem.encodeSteps(
            listOf(
              WorkflowStepDef(
                id = "s1",
                title = "Design Plan",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Create a concise, structured technical plan for:\n{{input}}\nList key components, data flow, and edge cases.",
              ),
              WorkflowStepDef(
                id = "s2",
                title = "Write Code",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Implement the clean, complete code based on this plan:\n{{previous}}\nOriginal request: {{input}}",
              ),
              WorkflowStepDef(
                id = "s3",
                title = "Review & Polish",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Review this implementation for bugs, performance issues, and missing edge cases. Output concise fixes:\n{{previous}}",
              ),
            )
          ),
      ),
      WorkflowItem(
        id = "wf_bug_hunt",
        title = "Bug Hunt → Root Cause → Patch",
        description = "Isolates symptoms, finds the root cause, and outputs a minimal surgical fix.",
        category = WorkflowCategory.AI_CHAIN.name,
        isBuiltIn = true,
        stepsJson =
          WorkflowItem.encodeSteps(
            listOf(
              WorkflowStepDef(
                id = "s1",
                title = "Isolate Root Cause",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Analyze this bug report or error log and pinpoint the top 1-2 likely root causes:\n{{input}}",
              ),
              WorkflowStepDef(
                id = "s2",
                title = "Generate Patch",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Provide a minimal, drop-in fix addressing the root cause below:\n{{previous}}\nContext:\n{{input}}",
              ),
              WorkflowStepDef(
                id = "s3",
                title = "Verify Checklist",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Write a 4-bullet verification checklist to test this patch safely:\n{{previous}}",
              ),
            )
          ),
      ),
      WorkflowItem(
        id = "wf_spec_docs",
        title = "Spec → Docs → Ship List",
        description = "Turns rough notes into crisp documentation and an actionable launch checklist.",
        category = WorkflowCategory.AI_CHAIN.name,
        isBuiltIn = true,
        stepsJson =
          WorkflowItem.encodeSteps(
            listOf(
              WorkflowStepDef(
                id = "s1",
                title = "Draft Clean Spec",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Turn these rough notes into a crisp minimalist spec:\n{{input}}",
              ),
              WorkflowStepDef(
                id = "s2",
                title = "Write Ship Checklist",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Convert this spec into a short prioritized shipping checklist:\n{{previous}}",
              ),
            )
          ),
      ),
      WorkflowItem(
        id = "wf_fcc_bootstrap",
        title = "FCC Full Bootstrap",
        description = "Automates /health check, keyless Kilo Free setup, default MODEL assignment, and /v1/messages test.",
        category = WorkflowCategory.FCC_AUTO.name,
        isBuiltIn = true,
        stepsJson =
          WorkflowItem.encodeSteps(
            listOf(
              WorkflowStepDef("f1", "Check FCC /health", WorkflowStepKind.FCC_PROBE, probeAction = ProbeAction.HEALTH),
              WorkflowStepDef("f2", "Create Keyless Kilo Provider", WorkflowStepKind.FCC_PROBE, probeAction = ProbeAction.CREATE_PROVIDER),
              WorkflowStepDef("f3", "Set Default MODEL", WorkflowStepKind.FCC_PROBE, probeAction = ProbeAction.SET_DEFAULT_MODEL),
              WorkflowStepDef("f4", "Verify /v1/messages Proxy", WorkflowStepKind.FCC_PROBE, probeAction = ProbeAction.VERIFY_MESSAGES),
            )
          ),
      ),
      WorkflowItem(
        id = "wf_idea_to_mvp",
        title = "Idea → MVP → Tasks → Starter Code",
        description = "Turns any rough app idea into a focused MVP spec, build checklist, and starter implementation.",
        category = WorkflowCategory.AI_CHAIN.name,
        isBuiltIn = true,
        stepsJson =
          WorkflowItem.encodeSteps(
            listOf(
              WorkflowStepDef(
                id = "m1",
                title = "Scope MVP",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Define a tight, shippable MVP for this idea (core goal, 3-5 must-have features, what to skip):\n{{input}}",
              ),
              WorkflowStepDef(
                id = "m2",
                title = "Build Task List",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Break this MVP into an ordered, actionable task list for a solo developer:\n{{previous}}",
              ),
              WorkflowStepDef(
                id = "m3",
                title = "Starter Implementation",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Write the cleanest first core file or prototype snippet to kick off this MVP:\n{{previous}}\nOriginal idea: {{input}}",
              ),
            )
          ),
      ),
      WorkflowItem(
        id = "wf_refactor_opt_test",
        title = "Refactor → Optimize → Unit Tests",
        description = "Cleans up pasted code, removes redundant complexity, and generates targeted unit tests.",
        category = WorkflowCategory.AI_CHAIN.name,
        isBuiltIn = true,
        stepsJson =
          WorkflowItem.encodeSteps(
            listOf(
              WorkflowStepDef(
                id = "r1",
                title = "Clean Refactor",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Refactor this code for clarity, naming, and maintainability without changing behavior:\n{{input}}",
              ),
              WorkflowStepDef(
                id = "r2",
                title = "Optimize Hot Paths",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Identify and fix any performance, allocation, or edge-case flaws in this code:\n{{previous}}",
              ),
              WorkflowStepDef(
                id = "r3",
                title = "Generate Unit Tests",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Write concise unit tests covering happy path and edge cases for this final code:\n{{previous}}",
              ),
            )
          ),
      ),
      WorkflowItem(
        id = "wf_prompt_studio",
        title = "Prompt → Stress Test → Final Rule",
        description = "Crafts a crisp system prompt or AI Memory instruction, audits weak spots, and outputs the final version.",
        category = WorkflowCategory.AI_CHAIN.name,
        isBuiltIn = true,
        stepsJson =
          WorkflowItem.encodeSteps(
            listOf(
              WorkflowStepDef(
                id = "p1",
                title = "Rewrite Prompt",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Turn this rough instruction into a sharp, unambiguous AI system prompt:\n{{input}}",
              ),
              WorkflowStepDef(
                id = "p2",
                title = "Spot Ambiguities",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Critique this prompt for vague wording, missing constraints, or likely failure modes:\n{{previous}}",
              ),
              WorkflowStepDef(
                id = "p3",
                title = "Tight Final Prompt",
                kind = WorkflowStepKind.AI_PROMPT,
                instruction = "Output ONLY the final, polished prompt incorporating these fixes so it can be pasted straight into AI Memory:\n{{previous}}\nOriginal rough instruction: {{input}}",
              ),
            )
          ),
      ),
      WorkflowItem(
        id = "wf_zero_key_check",
        title = "Zero-Key Health Check",
        description = "One-tap diagnostic checking both online Kilo Free gateway and your local FCC /health endpoint.",
        category = WorkflowCategory.FCC_AUTO.name,
        isBuiltIn = true,
        stepsJson =
          WorkflowItem.encodeSteps(
            listOf(
              WorkflowStepDef("z1", "Ping Kilo Free Gateway", WorkflowStepKind.FCC_PROBE, probeAction = ProbeAction.KILO_PING),
              WorkflowStepDef("z2", "Check Local FCC /health", WorkflowStepKind.FCC_PROBE, probeAction = ProbeAction.HEALTH),
            )
          ),
      ),
    )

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
