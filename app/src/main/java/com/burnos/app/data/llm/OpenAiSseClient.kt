package com.burnos.app.data.llm

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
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
private data class ChatMessageDto(
    val role: String,
    val content: String,
)

@Serializable
private data class ChatCompletionRequestDto(
    val model: String,
    val messages: List<ChatMessageDto>,
    val stream: Boolean = true,
)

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
        previousOpenUiSource: String? = null,
    ): Flow<SseEvent> = callbackFlow {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val url = "$cleanBase/chat/completions"

        val messages = buildList {
            add(ChatMessageDto(role = "system", content = systemPrompt))
            if (!previousOpenUiSource.isNullOrBlank()) {
                add(ChatMessageDto(role = "assistant", content = previousOpenUiSource))
            }
            add(ChatMessageDto(role = "user", content = userPrompt))
        }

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
                val cleanBase = baseUrl.trim().trimEnd('/')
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
