package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

object OpenCodeConfigGenerator {

  fun generateOpenCodeJson(
    settings: AppSettings,
    models: List<ModelItem>,
  ): String {
    val providerId = settings.customProviderId.ifBlank { "kilo-free" }
    val enabledModels = models.filter { it.isEnabledInConfig }

    val root = JSONObject()
    root.put("\$schema", "https://opencode.ai/config.json")

    val providersObj = JSONObject()
    val fccObj = JSONObject()
    fccObj.put("name", "Free Claude Code")
    fccObj.put("package", "@opencode/ai/providers/openai/responses")

    val settingsObj = JSONObject()
    settingsObj.put("baseURL", "${settings.fccBaseUrl.trimEnd('/')}/v1")
    settingsObj.put("apiKey", "fcc-local")
    settingsObj.put("headerTimeout", false)
    settingsObj.put("chunkTimeout", false)
    settingsObj.put("timeout", false)
    fccObj.put("settings", settingsObj)

    val modelsObj = JSONObject()
    enabledModels.forEach { model ->
      val key =
        if (model.id == CuratedCatalog.KILO_AUTO_FREE_ID) {
          "$providerId/${model.id}"
        } else {
          model.id
        }
      val modelEntry = JSONObject()
      modelEntry.put("name", model.displayName)

      val caps = JSONObject()
      caps.put("tools", model.supportsTools)
      val inputs = JSONArray().apply {
        put("text")
        if (model.supportsVision) put("image")
      }
      caps.put("input", inputs)
      caps.put("output", JSONArray().apply { put("text") })
      modelEntry.put("capabilities", caps)

      val limit = JSONObject()
      limit.put("context", model.contextLimit)
      limit.put("output", model.outputLimit)
      modelEntry.put("limit", limit)

      modelsObj.put(key, modelEntry)
    }

    fccObj.put("models", modelsObj)
    providersObj.put("free-claude-code", fccObj)
    root.put("providers", providersObj)

    return root.toString(2)
  }

  fun buildSetupSteps(
    settings: AppSettings,
    models: List<ModelItem>,
  ): List<SetupStep> {
    val base = settings.fccBaseUrl.trimEnd('/')
    val providerId = settings.customProviderId.ifBlank { "<custom_provider_id>" }
    val providerName = settings.customProviderName.ifBlank { "Kilo Free" }
    val opencodeJson = generateOpenCodeJson(settings, models)

    return listOf(
      SetupStep(
        stepNumber = 1,
        title = "Install Free Claude Code",
        subtitle = "Run the official FCC installer in PowerShell with zero API keys.",
        codeLabel = "PowerShell",
        codeContent =
          """
          & ([scriptblock]::Create((irm "https://raw.githubusercontent.com/Alishahryar1/free-claude-code/main/scripts/install.ps1")))
          ${'$'}env:PATH += ";${'$'}env:USERPROFILE\.local\bin"
          fcc-server --version
          """.trimIndent(),
        externalUrl = CuratedCatalog.FCC_GITHUB_URL,
        externalUrlLabel = "Open FCC GitHub",
      ),
      SetupStep(
        stepNumber = 2,
        title = "Start FCC Server",
        subtitle = "Launch fcc-server hidden in background and verify /health returns 200.",
        codeLabel = "PowerShell",
        codeContent =
          """
          Start-Process -WindowStyle Hidden fcc-server
          Invoke-RestMethod "$base/health"
          """.trimIndent(),
        note = "To connect from your Android phone, bind FCC on your LAN IP (e.g. http://192.168.1.x:8082) and update the Server URL in Config.",
        probeAction = ProbeAction.HEALTH,
      ),
      SetupStep(
        stepNumber = 3,
        title = "Add Keyless Kilo Free Provider",
        subtitle = "Create a custom provider pointing to Kilo's free gateway with empty api_keys.",
        codeLabel = "POST /admin/api/config/apply",
        codeContent =
          """
          Invoke-RestMethod -Method Post -Uri "$base/admin/api/config/apply" `
            -ContentType "application/json" `
            -Body '{"values":{},"custom_provider":{"action":"create","values":{"display_name":"$providerName","base_url":"https://api.kilo.ai/api/gateway/v1","api_format":"openai_chat","model_ids":["kilo-auto/free"]}}}'
          """.trimIndent(),
        note = "Copy the returned custom_provider_id into Config — leave api_keys completely empty.",
        probeAction = ProbeAction.CREATE_PROVIDER,
      ),
      SetupStep(
        stepNumber = 4,
        title = "Set Default Model",
        subtitle = "Route FCC's default MODEL to your keyless Kilo Free provider.",
        codeLabel = "POST /admin/api/config/apply",
        codeContent =
          """
          Invoke-RestMethod -Method Post -Uri "$base/admin/api/config/apply" `
            -ContentType "application/json" `
            -Body '{"values":{"MODEL":"$providerId/kilo-auto/free"}}'
          """.trimIndent(),
        probeAction = ProbeAction.SET_DEFAULT_MODEL,
      ),
      SetupStep(
        stepNumber = 5,
        title = "Verify Anthropic Proxy",
        subtitle = "Confirm /v1/messages returns HTTP 200 with \"ok\" before opening OpenCode.",
        codeLabel = "POST /v1/messages",
        codeContent =
          """
          Invoke-RestMethod -Method Post -Uri "$base/v1/messages" `
            -Headers @{"anthropic-version"="2023-06-01"} `
            -ContentType "application/json" `
            -Body '{"model":"$providerId/kilo-auto/free","max_tokens":64,"messages":[{"role":"user","content":"say ok"}]}'
          """.trimIndent(),
        probeAction = ProbeAction.VERIFY_MESSAGES,
      ),
      SetupStep(
        stepNumber = 6,
        title = "Write opencode.json",
        subtitle = "Save or merge into %USERPROFILE%\\.config\\opencode\\opencode.json.",
        codeLabel = "opencode.json (${models.count { it.isEnabledInConfig }} enabled models)",
        codeContent = opencodeJson,
        note = "Use the Config tab to copy or share the live JSON after toggling models.",
      ),
      SetupStep(
        stepNumber = 7,
        title = "Reload & Verify Model Picker",
        subtitle = "Confirm OpenCode lists Claude aliases and your curated models.",
        codeLabel = "Terminal",
        codeContent =
          """
          opencode reload
          opencode models
          """.trimIndent(),
        note = "If desktop OpenCode does not refresh immediately, fully quit and reopen it.",
      ),
      SetupStep(
        stepNumber = 8,
        title = "Test a Real Reply",
        subtitle = "Run an end-to-end prompt through free-claude-code/claude-opus-5-5.",
        codeLabel = "Terminal",
        codeContent = """opencode run -m "free-claude-code/claude-opus-5-5" "reply with exactly: ok"""",
        note = "You can also tap Ping Kilo Direct below to verify keyless chat straight from Android.",
        probeAction = ProbeAction.KILO_PING,
      ),
      SetupStep(
        stepNumber = 9,
        title = "Privacy & Reboot Notes",
        subtitle = "Free auto-routing tiers may log prompts. Avoid sending secrets or credentials.",
        codeLabel = "Quick Restart",
        codeContent =
          """
          # If fcc-server stops after reboot:
          fcc-server
          """.trimIndent(),
        note = "Claude model names are local FCC aliases routed to your active free backend.",
      ),
      SetupStep(
        stepNumber = 10,
        title = "Curate More Quality Models",
        subtitle = "Add GPT, Gemini, Kimi, Grok, DeepSeek, Qwen, and Nemotron via FCC GitHub & Kilo sync.",
        codeLabel = "Live Model Catalog Endpoint",
        codeContent =
          """
          # Check live free models on Kilo Gateway:
          Invoke-RestMethod "https://api.kilo.ai/api/gateway/v1/models"
          """.trimIndent(),
        externalUrl = CuratedCatalog.FCC_GITHUB_URL,
        externalUrlLabel = "Browse FCC Providers",
      ),
    )
  }
}
