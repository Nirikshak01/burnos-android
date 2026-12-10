package com.burnos.app.data.llm

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Cache
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Serializable
data class ChatRequestMessage(
    val role: String,
    val content: String,
)

@Serializable
private data class ChatCompletionRequestDto(
    val model: String,
    val messages: List<ChatRequestMessage>,
    val stream: Boolean = true,
)

/**
 * Pure helpers for OpenAI-compatible request construction. Kept outside OpenAiSseClient
 * so request message ordering and base URL validation can be unit-tested without network access.
 */
object OpenAiRequestPlanner {
    /**
     * Builds Chat Completions messages while preserving useful refinement context:
     * the original prompt is not duplicated when the refinement text equals it, and the previous
     * OpenUI Lang program is returned as the assistant turn immediately before the new user turn.
     */
    fun buildMessages(
        systemPrompt: String,
        userPrompt: String,
        previousPrompt: String? = null,
        previousOpenUiSource: String? = null,
    ): List<ChatRequestMessage> {
        val currentPrompt = userPrompt.trim()
        val originalPrompt = previousPrompt?.trim().orEmpty()
        val previousSource = previousOpenUiSource?.trim().orEmpty()

        require(currentPrompt.isNotEmpty()) { "User prompt cannot be empty." }
        require(systemPrompt.isNotBlank()) { "System prompt cannot be empty." }

        return buildList {
            add(ChatRequestMessage(role = "system", content = systemPrompt.trim()))
            if (previousSource.isNotEmpty()) {
                if (originalPrompt.isNotEmpty() && !originalPrompt.equals(currentPrompt, ignoreCase = true)) {
                    add(ChatRequestMessage(role = "user", content = originalPrompt))
                }
                add(ChatRequestMessage(role = "assistant", content = previousSource))
            } else if (originalPrompt.isNotEmpty() && !originalPrompt.equals(currentPrompt, ignoreCase = true)) {
                add(ChatRequestMessage(role = "user", content = originalPrompt))
            }
            add(ChatRequestMessage(role = "user", content = currentPrompt))
        }
    }

    /**
     * Validates and normalizes an OpenAI-compatible base URL. HTTPS is required because API keys
     * must never transit cleartext HTTP on a production device.
     */
    fun normalizeBaseUrl(rawBaseUrl: String): Result<String> {
        val trimmed = rawBaseUrl.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a valid provider base URL."))
        }
        if (trimmed.any { it.isWhitespace() }) {
            return Result.failure(IllegalArgumentException("Provider base URL cannot contain spaces."))
        }

        val withoutTrailingSlash = trimmed.trimEnd('/')
        val uri = runCatching { URI(withoutTrailingSlash) }.getOrElse {
            return Result.failure(IllegalArgumentException("Enter a valid provider base URL."))
        }
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Provider base URL must be an absolute HTTPS URL."))
        }
        if (uri.userInfo != null) {
            return Result.failure(IllegalArgumentException("Provider base URL must not contain user information."))
        }
        if (!uri.rawQuery.isNullOrEmpty()) {
            return Result.failure(IllegalArgumentException("Provider base URL must not contain a query string."))
        }

        return Result.success(withoutTrailingSlash)
    }
}

class OpenAiSseClient(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(context.cacheDir, HTTP_CACHE_DIR), HTTP_CACHE_MAX_BYTES))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun streamCompletion(
        baseUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        previousPrompt: String? = null,
        previousOpenUiSource: String? = null,
    ): Flow<SseEvent> = callbackFlow {
        val normalizedBase = OpenAiRequestPlanner.normalizeBaseUrl(baseUrl).getOrElse { error ->
            trySend(SseEvent.Failure(message = error.message ?: "Invalid provider base URL."))
            close()
            return@callbackFlow
        }
        val messages = runCatching {
            OpenAiRequestPlanner.buildMessages(
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                previousPrompt = previousPrompt,
                previousOpenUiSource = previousOpenUiSource,
            )
        }.getOrElse { error ->
            trySend(SseEvent.Failure(message = error.message ?: "Invalid request."))
            close()
            return@callbackFlow
        }

        val url = "$normalizedBase/chat/completions"

        val payload = json.encodeToString(
            ChatCompletionRequestDto(
                model = model,
                messages = messages,
                stream = true,
            )
        )

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call: Call = httpClient.newCall(request)
        val ioJob = launch(Dispatchers.IO) {
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        trySend(SseParser.parseHttpErrorBody(response.code, errBody))
                        return@use
                    }

                    val contentType = response.header("Content-Type").orEmpty()
                    if (contentType.contains("application/json", ignoreCase = true) &&
                        !contentType.contains("text/event-stream", ignoreCase = true)
                    ) {
                        val rawJson = response.body?.string().orEmpty()
                        when (val parsed = SseParser.parseNonStreamingJson(rawJson)) {
                            is SseEvent.Delta -> {
                                trySend(parsed)
                                trySend(SseEvent.Done)
                            }
                            else -> trySend(parsed)
                        }
                        return@use
                    }

                    val source = response.body?.source()
                    if (source == null) {
                        trySend(SseEvent.Failure("Empty response stream from provider."))
                        return@use
                    }

                    while (!call.isCanceled()) {
                        val line = source.readUtf8Line() ?: break
                        when (val event = SseParser.parseLine(line)) {
                            is SseEvent.Delta -> trySend(event)
                            is SseEvent.Done -> {
                                trySend(SseEvent.Done)
                                break
                            }
                            is SseEvent.Failure -> {
                                trySend(event)
                                break
                            }
                            SseEvent.Ignore -> Unit
                        }
                    }
                }
            } catch (e: IOException) {
                if (!call.isCanceled()) {
                    trySend(
                        SseEvent.Failure(
                            message = formatNetworkError(e),
                        )
                    )
                }
            } catch (e: Exception) {
                if (!call.isCanceled()) {
                    trySend(SseEvent.Failure(message = e.message ?: "Unexpected streaming error."))
                }
            } finally {
                close()
            }
        }

        awaitClose {
            call.cancel()
            ioJob.cancel()
        }
    }

    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanBase = OpenAiRequestPlanner.normalizeBaseUrl(baseUrl).getOrElse { error(it.message ?: "Invalid provider base URL.") }
                val request = Request.Builder()
                    .url("$cleanBase/models")
                    .header("Authorization", "Bearer $apiKey")
                    .get()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val fail = SseParser.parseHttpErrorBody(response.code, body)
                        error(fail.message)
                    }
                    val root = json.parseToJsonElement(body).jsonObject
                    val data = root["data"]?.jsonArray
                        ?: root["models"]?.jsonArray
                        ?: error("Unexpected /models response.")
                    data.mapNotNull { el ->
                        val obj = el.jsonObject
                        obj["id"]?.jsonPrimitive?.contentOrNull
                            ?: obj["name"]?.jsonPrimitive?.contentOrNull?.removePrefix("models/")
                    }.distinct().sorted()
                }
            }.recoverCatching { err ->
                if (err is IOException) error(formatNetworkError(err)) else throw err
            }
        }

    private fun formatNetworkError(e: IOException): String = when (e) {
        is UnknownHostException -> "No internet connection or unreachable host."
        is SocketTimeoutException -> "Connection timed out. Check your network and retry."
        is SSLException -> "TLS/SSL handshake failed with provider endpoint."
        else -> "Network unavailable or connection interrupted: ${e.message ?: "offline"}"
    }

    companion object {
        const val HTTP_CACHE_DIR = "http_cache"
        const val HTTP_CACHE_MAX_BYTES = 5L * 1024L * 1024L
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
