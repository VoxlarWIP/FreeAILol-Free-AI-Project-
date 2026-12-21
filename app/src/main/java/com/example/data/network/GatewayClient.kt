package com.example.data.network

import com.example.data.model.ChatMessage
import com.example.data.model.CuratedCatalog
import com.example.data.model.ModelItem
import com.example.data.model.ModelSource
import com.example.data.model.ProbeAction
import com.example.data.model.ProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ChatCompletionResult(
  val reply: String,
  val latencyMs: Long,
  val resolvedModel: String,
  val wasCutOff: Boolean = false,
)

data class CatalogSyncResult(
  val addedOrUpdated: List<ModelItem>,
  val totalScanned: Int,
  val filteredOutTrash: Int,
)

class GatewayClient {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  private val chatHttp =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .writeTimeout(18, TimeUnit.SECONDS)
      .build()

  private val probeHttp =
    OkHttpClient.Builder()
      .connectTimeout(6, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .writeTimeout(10, TimeUnit.SECONDS)
      .build()

  private suspend fun Call.awaitResponse(): Response =
    suspendCancellableCoroutine { cont ->
      cont.invokeOnCancellation { cancel() }
      enqueue(
        object : Callback {
          override fun onFailure(call: Call, e: IOException) {
            if (!cont.isCancelled) cont.resumeWithException(e)
          }

          override fun onResponse(call: Call, response: Response) {
            cont.resume(response)
          }
        }
      )
    }

  suspend fun sendChatCompletion(
    baseUrl: String,
    apiKey: String,
    modelId: String,
    systemPrompt: String,
    history: List<ChatMessage>,
    userPrompt: String,
    tryAnthropicFallback: Boolean = false,
    temperature: Float = 0.7f,
    maxTokens: Int = 2048,
    topP: Float = 0.95f,
    historyWindow: Int = 14,
  ): Result<ChatCompletionResult> = withContext(Dispatchers.IO) {
    val cleanBase = baseUrl.trimEnd('/')
    val startNs = System.nanoTime()

    val openAiResult = runCatching {
      val messages = JSONArray()
      if (systemPrompt.isNotBlank()) {
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
      }
      history.takeLast(historyWindow.coerceIn(2, 40)).forEach { msg ->
        if (msg.role == "user" || msg.role == "assistant") {
          messages.put(JSONObject().put("role", msg.role).put("content", msg.content))
        }
      }
      messages.put(JSONObject().put("role", "user").put("content", userPrompt))

      val payload =
        JSONObject()
          .put("model", modelId)
          .put("messages", messages)
          .put("max_tokens", maxTokens.coerceIn(128, 8192))
          .put("temperature", temperature.coerceIn(0f, 1.5f).toDouble())
          .put("top_p", topP.coerceIn(0.1f, 1f).toDouble())

      val reqBuilder =
        Request.Builder()
          .url("$cleanBase/chat/completions")
          .post(payload.toString().toRequestBody(jsonMediaType))
          .header("Content-Type", "application/json")
          .header("Accept", "application/json")

      if (apiKey.isNotBlank()) {
        reqBuilder.header("Authorization", "Bearer $apiKey")
      }

      chatHttp.newCall(reqBuilder.build()).awaitResponse().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException(extractErrorMessage(resp.code, bodyStr))
        }
        val json = JSONObject(bodyStr)
        val choice = json.optJSONArray("choices")?.optJSONObject(0)
        val finishReason = choice?.optString("finish_reason").orEmpty()
        val content =
          choice
            ?.optJSONObject("message")
            ?.let { msgObj ->
              val rawContent = msgObj.opt("content")
              when (rawContent) {
                is String -> rawContent
                is JSONArray -> {
                  buildString {
                    for (i in 0 until rawContent.length()) {
                      val part = rawContent.optJSONObject(i)
                      append(part?.optString("text").orEmpty())
                    }
                  }
                }
                else -> ""
              }
            }
            .orEmpty()
            .trim()
        val returnedModel = json.optString("model").ifBlank { modelId }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        if (content.isBlank()) {
          throw IOException("Gateway responded HTTP ${resp.code} with an empty reply.")
        }
        ChatCompletionResult(
          reply = content,
          latencyMs = elapsedMs,
          resolvedModel = returnedModel,
          wasCutOff = finishReason.equals("length", ignoreCase = true),
        )
      }
    }

    if (openAiResult.isSuccess || !tryAnthropicFallback) {
      return@withContext openAiResult
    }

    // Fallback for Anthropic-only FCC endpoints (/v1/messages)
    val anthropicResult = runCatching {
      val messages = JSONArray()
      history.takeLast(historyWindow.coerceIn(2, 40)).forEach { msg ->
        if (msg.role == "user" || msg.role == "assistant") {
          messages.put(JSONObject().put("role", msg.role).put("content", msg.content))
        }
      }
      messages.put(JSONObject().put("role", "user").put("content", userPrompt))
      val payload =
        JSONObject()
          .put("model", modelId)
          .put("max_tokens", maxTokens.coerceIn(128, 8192))
          .put("messages", messages)
      if (systemPrompt.isNotBlank()) {
        payload.put("system", systemPrompt)
      }
      val url = if (cleanBase.endsWith("/v1")) "$cleanBase/messages" else "$cleanBase/v1/messages"
      val req =
        Request.Builder()
          .url(url)
          .post(payload.toString().toRequestBody(jsonMediaType))
          .header("Content-Type", "application/json")
          .header("anthropic-version", "2023-06-01")
          .build()
      chatHttp.newCall(req).awaitResponse().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException(extractErrorMessage(resp.code, bodyStr))
        }
        val json = JSONObject(bodyStr)
        val stopReason = json.optString("stop_reason")
        val contentArr = json.optJSONArray("content")
        val text =
          buildString {
            if (contentArr != null) {
              for (i in 0 until contentArr.length()) {
                val block = contentArr.optJSONObject(i)
                if (block?.optString("type") == "text") {
                  append(block.optString("text"))
                }
              }
            }
          }.trim()
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        if (text.isBlank()) throw IOException("FCC /v1/messages returned empty content.")
        ChatCompletionResult(
          reply = text,
          latencyMs = elapsedMs,
          resolvedModel = json.optString("model").ifBlank { modelId },
          wasCutOff = stopReason.equals("max_tokens", ignoreCase = true),
        )
      }
    }

    if (anthropicResult.isSuccess) anthropicResult else openAiResult
  }

  suspend fun fetchKiloLiveModels(customProviderId: String): Result<CatalogSyncResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val req =
          Request.Builder()
            .url(CuratedCatalog.KILO_MODELS_URL)
            .get()
            .header("Accept", "application/json")
            .build()

        probeHttp.newCall(req).awaitResponse().use { resp ->
          val bodyStr = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            throw IOException(extractErrorMessage(resp.code, bodyStr))
          }
          val root = JSONObject(bodyStr)
          val dataArr = root.optJSONArray("data") ?: JSONArray()
          val parsed = mutableListOf<ModelItem>()
          var filteredOut = 0

          for (i in 0 until dataArr.length()) {
            val obj = dataArr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            if (id.isBlank()) continue
            val rawName = obj.optString("name").ifBlank { prettifyModelId(id) }
            val ctx = obj.optInt("context_length", obj.optJSONObject("top_provider")?.optInt("context_length", 128000) ?: 128000)
            val maxOut = obj.optJSONObject("top_provider")?.optInt("max_completion_tokens", 16384)?.takeIf { it > 0 } ?: 16384
            val pricing = obj.optJSONObject("pricing")
            val promptCost = pricing?.optString("prompt")?.toDoubleOrNull() ?: -1.0
            val compCost = pricing?.optString("completion")?.toDoubleOrNull() ?: -1.0
            val isFree =
              id.endsWith(":free", ignoreCase = true) ||
                id == CuratedCatalog.KILO_AUTO_FREE_ID ||
                (promptCost == 0.0 && compCost == 0.0)

            if (!CuratedCatalog.isQualityModel(id, rawName, ctx, isFree)) {
              filteredOut++
              continue
            }

            val family = CuratedCatalog.classifyFamily(id)
            val modality = obj.optJSONObject("architecture")?.optString("modality").orEmpty()
            val supportsVision = "image" in modality.lowercase() || "vl" in id.lowercase()
            val desc =
              obj.optString("description").trim().take(180).ifBlank {
                if (isFree) "Synced live zero-cost model from Kilo Gateway."
                else "Synced live model from Kilo Gateway catalog."
              }

            parsed.add(
              ModelItem(
                id = id,
                displayName = rawName.removeSuffix(" (free)").trim().ifBlank { prettifyModelId(id) },
                family = family.name,
                providerLabel = if (isFree) "Kilo Free" else "Kilo Gateway",
                source = ModelSource.LIVE_KILO.name,
                contextLimit = ctx.coerceAtLeast(32000),
                outputLimit = maxOut.coerceAtLeast(4096),
                supportsTools = true,
                supportsVision = supportsVision,
                isFree = isFree,
                isEnabledInConfig = false,
                isFavorite = false,
                description = desc,
                fccRouteHint = if (id == CuratedCatalog.KILO_AUTO_FREE_ID) "$customProviderId/$id" else "Kilo Gateway",
              )
            )
          }

          val prioritized =
            parsed
              .sortedWith(
                compareByDescending<ModelItem> { it.id == CuratedCatalog.KILO_AUTO_FREE_ID }
                  .thenByDescending { it.isFree }
                  .thenByDescending { it.contextLimit }
                  .thenBy { it.displayName }
              )
              .take(60)

          CatalogSyncResult(
            addedOrUpdated = prioritized,
            totalScanned = dataArr.length(),
            filteredOutTrash = filteredOut,
          )
        }
      }
    }

  suspend fun checkFccHealth(fccBaseUrl: String): ProbeResult = withContext(Dispatchers.IO) {
    val startNs = System.nanoTime()
    val url = "${fccBaseUrl.trimEnd('/')}/health"
    try {
      val req = Request.Builder().url(url).get().build()
      probeHttp.newCall(req).awaitResponse().use { resp ->
        val body = resp.body?.string().orEmpty()
        val ms = (System.nanoTime() - startNs) / 1_000_000L
        ProbeResult(
          action = ProbeAction.HEALTH,
          success = resp.isSuccessful,
          statusCode = resp.code,
          latencyMs = ms,
          summary = if (resp.isSuccessful) "FCC Server Online (HTTP ${resp.code})" else "Unexpected HTTP ${resp.code}",
          rawPayload = body.take(400),
        )
      }
    } catch (e: Exception) {
      val ms = (System.nanoTime() - startNs) / 1_000_000L
      ProbeResult(
        action = ProbeAction.HEALTH,
        success = false,
        latencyMs = ms,
        summary = "Cannot reach $url — ${e.message ?: "connection failed"}",
      )
    }
  }

  suspend fun createFccKiloProvider(
    fccBaseUrl: String,
    displayName: String,
  ): ProbeResult = withContext(Dispatchers.IO) {
    val startNs = System.nanoTime()
    val url = "${fccBaseUrl.trimEnd('/')}/admin/api/config/apply"
    val bodyJson =
      JSONObject()
        .put("values", JSONObject())
        .put(
          "custom_provider",
          JSONObject()
            .put("action", "create")
            .put(
              "values",
              JSONObject()
                .put("display_name", displayName.ifBlank { "Kilo Free" })
                .put("base_url", "https://api.kilo.ai/api/gateway/v1")
                .put("api_format", "openai_chat")
                .put("model_ids", JSONArray().put(CuratedCatalog.KILO_AUTO_FREE_ID)),
            ),
        )
    try {
      val req =
        Request.Builder()
          .url(url)
          .post(bodyJson.toString().toRequestBody(jsonMediaType))
          .header("Content-Type", "application/json")
          .build()
      probeHttp.newCall(req).awaitResponse().use { resp ->
        val body = resp.body?.string().orEmpty()
        val ms = (System.nanoTime() - startNs) / 1_000_000L
        val providerId =
          runCatching {
            val json = JSONObject(body)
            json.optString("custom_provider_id").ifBlank {
              json.optJSONObject("custom_provider")?.optString("id").orEmpty()
            }.ifBlank { null }
          }.getOrNull()
        ProbeResult(
          action = ProbeAction.CREATE_PROVIDER,
          success = resp.isSuccessful,
          statusCode = resp.code,
          latencyMs = ms,
          summary =
            if (resp.isSuccessful) {
              if (providerId != null) "Created keyless provider: $providerId"
              else "Provider applied (HTTP ${resp.code})"
            } else {
              extractErrorMessage(resp.code, body)
            },
          rawPayload = body.take(500),
          discoveredProviderId = providerId,
        )
      }
    } catch (e: Exception) {
      ProbeResult(
        action = ProbeAction.CREATE_PROVIDER,
        success = false,
        latencyMs = (System.nanoTime() - startNs) / 1_000_000L,
        summary = "Failed calling $url — ${e.message ?: "network error"}",
      )
    }
  }

  suspend fun setFccDefaultModel(
    fccBaseUrl: String,
    customProviderId: String,
  ): ProbeResult = withContext(Dispatchers.IO) {
    val startNs = System.nanoTime()
    val url = "${fccBaseUrl.trimEnd('/')}/admin/api/config/apply"
    val modelSlug = "${customProviderId.ifBlank { "kilo-free" }}/${CuratedCatalog.KILO_AUTO_FREE_ID}"
    val bodyJson = JSONObject().put("values", JSONObject().put("MODEL", modelSlug))
    try {
      val req =
        Request.Builder()
          .url(url)
          .post(bodyJson.toString().toRequestBody(jsonMediaType))
          .header("Content-Type", "application/json")
          .build()
      probeHttp.newCall(req).awaitResponse().use { resp ->
        val body = resp.body?.string().orEmpty()
        val ms = (System.nanoTime() - startNs) / 1_000_000L
        ProbeResult(
          action = ProbeAction.SET_DEFAULT_MODEL,
          success = resp.isSuccessful,
          statusCode = resp.code,
          latencyMs = ms,
          summary = if (resp.isSuccessful) "Default MODEL set to $modelSlug" else extractErrorMessage(resp.code, body),
          rawPayload = body.take(500),
        )
      }
    } catch (e: Exception) {
      ProbeResult(
        action = ProbeAction.SET_DEFAULT_MODEL,
        success = false,
        latencyMs = (System.nanoTime() - startNs) / 1_000_000L,
        summary = "Failed calling $url — ${e.message ?: "network error"}",
      )
    }
  }

  suspend fun verifyFccMessages(
    fccBaseUrl: String,
    customProviderId: String,
  ): ProbeResult = withContext(Dispatchers.IO) {
    val startNs = System.nanoTime()
    val url = "${fccBaseUrl.trimEnd('/')}/v1/messages"
    val modelSlug = "${customProviderId.ifBlank { "kilo-free" }}/${CuratedCatalog.KILO_AUTO_FREE_ID}"
    val payload =
      JSONObject()
        .put("model", modelSlug)
        .put("max_tokens", 64)
        .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "say ok")))
    try {
      val req =
        Request.Builder()
          .url(url)
          .post(payload.toString().toRequestBody(jsonMediaType))
          .header("Content-Type", "application/json")
          .header("anthropic-version", "2023-06-01")
          .build()
      probeHttp.newCall(req).awaitResponse().use { resp ->
        val body = resp.body?.string().orEmpty()
        val ms = (System.nanoTime() - startNs) / 1_000_000L
        ProbeResult(
          action = ProbeAction.VERIFY_MESSAGES,
          success = resp.isSuccessful,
          statusCode = resp.code,
          latencyMs = ms,
          summary =
            if (resp.isSuccessful) "Proxy OK in ${ms}ms (HTTP ${resp.code})"
            else extractErrorMessage(resp.code, body),
          rawPayload = body.take(500),
        )
      }
    } catch (e: Exception) {
      ProbeResult(
        action = ProbeAction.VERIFY_MESSAGES,
        success = false,
        latencyMs = (System.nanoTime() - startNs) / 1_000_000L,
        summary = "Failed calling $url — ${e.message ?: "network error"}",
      )
    }
  }

  suspend fun pingKiloDirect(): ProbeResult = withContext(Dispatchers.IO) {
    val res =
      sendChatCompletion(
        baseUrl = "https://api.kilo.ai/api/gateway/v1",
        apiKey = "",
        modelId = CuratedCatalog.KILO_AUTO_FREE_ID,
        systemPrompt = "Reply very concisely.",
        history = emptyList(),
        userPrompt = "say ok",
      )
    res.fold(
      onSuccess = {
        ProbeResult(
          action = ProbeAction.KILO_PING,
          success = true,
          statusCode = 200,
          latencyMs = it.latencyMs,
          summary = "Kilo Free replied \"${it.reply.take(60)}\" in ${it.latencyMs}ms",
          rawPayload = "model: ${it.resolvedModel}\nreply: ${it.reply}",
        )
      },
      onFailure = {
        ProbeResult(
          action = ProbeAction.KILO_PING,
          success = false,
          summary = it.message ?: "Kilo Free ping failed",
        )
      },
    )
  }

  private fun extractErrorMessage(code: Int, body: String): String {
    val parsed =
      runCatching {
        val json = JSONObject(body)
        json.optJSONObject("error")?.optString("message").orEmpty()
          .ifBlank { json.optString("detail") }
          .ifBlank { json.optString("message") }
      }.getOrNull().orEmpty()
    return if (parsed.isNotBlank()) "HTTP $code: $parsed" else "HTTP $code from gateway"
  }

  private fun prettifyModelId(id: String): String {
    val base = id.substringAfter('/').substringBefore(':')
    return base
      .split('-', '_')
      .filter { it.isNotBlank() }
      .joinToString(" ") { part -> part.replaceFirstChar { it.uppercaseChar() } }
  }
}
