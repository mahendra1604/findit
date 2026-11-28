package com.example.android_project2.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object QwenClient {

    data class MessagePayload(
        val role: String,
        val content: String
    )

    /**
     * Executes multi-turn LLM inference using standard OpenAI-compatible API format.
     */
    suspend fun chatCompletionWithHistory(
        context: Context,
        systemPrompt: String,
        history: List<MessagePayload>,
        userMessage: String,
        temperature: Double = 0.5
    ): String? = withContext(Dispatchers.IO) {
        if (!QwenConfig.isEnabled(context)) {
            return@withContext null
        }

        val endpoint = QwenConfig.getEndpoint(context)
        val model = QwenConfig.getModel(context)
        val apiKey = QwenConfig.getApiKey(context)

        try {
            val url = URL(endpoint)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12000
                readTimeout = 20000
                doOutput = true
                doInput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                if (apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }
            }

            // Construct payload with system prompt, history, and latest user query
            val messagesArray = JSONArray().apply {
                if (systemPrompt.isNotBlank()) {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                }
                for (msg in history) {
                    put(JSONObject().apply {
                        put("role", msg.role)
                        put("content", msg.content)
                    })
                }
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", userMessage)
                })
            }

            val payload = JSONObject().apply {
                put("model", model)
                put("messages", messagesArray)
                put("temperature", temperature)
            }

            OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseStr = BufferedReader(InputStreamReader(connection.inputStream, "UTF-8")).use {
                    it.readText()
                }
                val jsonResponse = JSONObject(responseStr)
                val choices = jsonResponse.optJSONArray("choices")
                if (choices != null && choices.length() > 0) {
                    val firstChoice = choices.getJSONObject(0)
                    val messageObj = firstChoice.optJSONObject("message")
                    val content = messageObj?.optString("content")
                    return@withContext content?.trim()
                }
            }
            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun chatCompletion(
        context: Context,
        systemPrompt: String,
        userMessage: String,
        temperature: Double = 0.3
    ): String? = chatCompletionWithHistory(context, systemPrompt, emptyList(), userMessage, temperature)
}
