package com.example.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

interface GeminiRestApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body body: RequestBody
    ): Response<ResponseBody>
}

interface OpenAiRestApi {
    @POST("v1/chat/completions")
    suspend fun createChatCompletion(
        @Header("Authorization") authorization: String,
        @Body body: RequestBody
    ): Response<ResponseBody>
}

object AiNetworkClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    val geminiApi: GeminiRestApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .build()
            .create(GeminiRestApi::class.java)
    }

    val openAiApi: OpenAiRestApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.openai.com/")
            .client(okHttpClient)
            .build()
            .create(OpenAiRestApi::class.java)
    }

    fun buildGeminiRequestBody(systemPrompt: String, userPrompt: String): RequestBody {
        val root = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.95)
                    put("responseMimeType", "application/json")
                }
            )
        }
        return root.toString().toRequestBody(jsonMediaType)
    }

    fun buildOpenAiRequestBody(
        model: String,
        systemPrompt: String,
        userPrompt: String
    ): RequestBody {
        val root = JSONObject().apply {
            put("model", model)
            put("temperature", 0.95)
            put("response_format", JSONObject().put("type", "json_object"))
            put(
                "messages",
                JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("role", "system")
                            put("content", systemPrompt)
                        }
                    )
                    put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", userPrompt)
                        }
                    )
                }
            )
        }
        return root.toString().toRequestBody(jsonMediaType)
    }

    fun extractApiErrorMessage(rawError: String?, statusCode: Int, providerName: String): String {
        val parsed = runCatching {
            if (!rawError.isNullOrBlank()) {
                val json = JSONObject(rawError)
                json.optJSONObject("error")?.optString("message").orEmpty()
            } else ""
        }.getOrDefault("")

        return when {
            statusCode == 401 || statusCode == 403 ->
                "$providerName rejected the API key (HTTP $statusCode). Please verify your key in Settings."
            statusCode == 429 ->
                "$providerName rate limit or quota reached (HTTP 429). Please wait a moment or check billing."
            parsed.isNotBlank() -> "$providerName error ($statusCode): $parsed"
            else -> "$providerName request failed (HTTP $statusCode). Please try again."
        }
    }
}
