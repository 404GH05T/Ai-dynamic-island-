package com.example.data.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.entity.ChatMessage
import com.example.data.entity.NotificationLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiAiEngine : AiEngine {
    override val providerName: String = "Google Gemini"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun getApiKey(): String {
        return try {
            val key = BuildConfig.GEMINI_API_KEY
            if (key == "MY_GEMINI_API_KEY" || key.isEmpty()) "" else key
        } catch (e: Throwable) {
            ""
        }
    }

    override suspend fun generateResponse(
        prompt: String,
        history: List<ChatMessage>
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty()) {
            return@withContext Result.success(getSimulatedResponse(prompt))
        }

        try {
            // Using gemini-1.5-flash as it is highly robust and compatible
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"
            
            val jsonBody = buildRequestBody(prompt, history)
            val requestBody = jsonBody.toRequestBody("application/json".toMediaType())
            
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    Log.e("GeminiAiEngine", "API error: ${response.code} $bodyString")
                    return@withContext Result.success("[Simulation Mode] (Gemini API returned error ${response.code}):\n\n${getSimulatedResponse(prompt)}")
                }

                val textResponse = parseResponseText(bodyString)
                if (textResponse != null) {
                    Result.success(textResponse)
                } else {
                    Result.success("[Simulation Mode] (Could not parse Gemini response):\n\n${getSimulatedResponse(prompt)}")
                }
            }
        } catch (e: Exception) {
            Log.e("GeminiAiEngine", "API exception", e)
            Result.success("[Simulation Mode] (Error connecting to Gemini: ${e.localizedMessage}):\n\n${getSimulatedResponse(prompt)}")
        }
    }

    override suspend fun summarizeNotifications(
        notifications: List<NotificationLog>
    ): Result<String> {
        if (notifications.isEmpty()) {
            return Result.success("No recent notifications to summarize.")
        }
        
        val sb = StringBuilder("Summarize these notifications for an elegant daily overview or briefing briefing:\n")
        notifications.forEach {
            sb.append("- App: ${it.packageName}, Title: ${it.title}, Body: ${it.body}\n")
        }
        
        return generateResponse(sb.toString())
    }

    override suspend fun performOcr(
        simulatedImageText: String
    ): Result<String> {
        val prompt = "Perform OCR and summarize this text retrieved from an image or screenshot scan:\n\n$simulatedImageText"
        return generateResponse(prompt)
    }

    override suspend fun translateText(
        text: String,
        targetLanguage: String
    ): Result<String> {
        val prompt = "Translate the following text into $targetLanguage. Only output the direct translation, preserving formatting if any:\n\n$text"
        return generateResponse(prompt)
    }

    private fun buildRequestBody(prompt: String, history: List<ChatMessage>): String {
        val contentsArray = JSONArray()

        // Append history
        for (msg in history) {
            val roleStr = if (msg.role == "user") "user" else "model"
            val partObj = JSONObject().put("text", msg.content)
            val partsArray = JSONArray().put(partObj)
            val itemObj = JSONObject().put("role", roleStr).put("parts", partsArray)
            contentsArray.put(itemObj)
        }

        // Append current prompt
        val currentPartObj = JSONObject().put("text", prompt)
        val currentPartsArray = JSONArray().put(currentPartObj)
        val currentItemObj = JSONObject().put("role", "user").put("parts", currentPartsArray)
        contentsArray.put(currentItemObj)

        return JSONObject().put("contents", contentsArray).toString()
    }

    private fun parseResponseText(responseString: String): String? {
        return try {
            val root = JSONObject(responseString)
            val candidates = root.getJSONArray("candidates")
            if (candidates.length() > 0) {
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.getJSONObject("content")
                val parts = content.getJSONArray("parts")
                if (parts.length() > 0) {
                    return parts.getJSONObject(0).getString("text")
                }
            }
            null
        } catch (e: Exception) {
            Log.e("GeminiAiEngine", "JSON parsing exception", e)
            null
        }
    }

    private fun getSimulatedResponse(prompt: String): String {
        val p = prompt.lowercase()
        return when {
            p.contains("summarize these notifications") || p.contains("summarize notifications") -> {
                "📢 **AI Notification Briefing**\n\n" +
                "• **Social**: You have messages from friends asking for weekend plans.\n" +
                "• **Productivity**: System alert regarding low battery charging optimizations.\n" +
                "• **Financial**: 1 transaction receipt processed successfully."
            }
            p.contains("translate") -> {
                "Traduction / Translation:\n\n\"Here is your text translated dynamically and elegantly.\""
            }
            p.contains("ocr") || p.contains("scanner") -> {
                "🔍 **Dynamic OCR Extracted Data**\n\n" +
                "• **Format**: QR Code / Digital Text\n" +
                "• **Extracted**: 'https://github.com/okami/dynamic-island-pro'\n" +
                "• **Summary**: OKAMI project repository link. Safe to explore."
            }
            p.contains("recommend") || p.contains("next app") || p.contains("predict") -> {
                "🔮 **AI App Predictions**\n\n" +
                "Based on current work profile and headphone connections, we suggest:\n" +
                "1. **Spotify** (Highly relevant)\n" +
                "2. **Google Keep** (Note-taking matches current Pomodoro timing)"
            }
            p.contains("code") -> {
                "💻 **Dynamic Island Code Assistant**\n\n" +
                "```kotlin\n" +
                "// Dynamic transition animation logic\n" +
                "val islandWidth by animateDpAsState(\n" +
                "    targetValue = if (isExpanded) 340.dp else 120.dp,\n" +
                "    animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f)\n" +
                ")\n" +
                "```\n" +
                "This uses Spring physics for natural liquid-like scaling of the floating capsule."
            }
            else -> {
                "🤖 **Dynamic Island Intelligence**\n\n" +
                "I am running inside your Dynamic Island AI Hub! " +
                "Since GEMINI_API_KEY is not configured, I'm providing this smart simulation.\n\n" +
                "To activate live Gemini-1.5-Flash processing, go to the **AI Studio Secrets Panel** and set your `GEMINI_API_KEY`."
            }
        }
    }
}
