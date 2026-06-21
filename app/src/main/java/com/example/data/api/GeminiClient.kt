package com.example.data.api

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: GeminiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
    @Json(name = "temperature") val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>?
)

interface GeminiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    val service: GeminiService = retrofit.create(GeminiService::class.java)

    /**
     * Converts a bitmap into static BASE64 format
     */
    fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        this.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Call the actual Gemini API to extract invoice metadata or answer assistant chat questions.
     * Fallback to structured offline logic automatically in case of failures.
     */
    suspend fun generateResponse(
        prompt: String,
        systemInstruction: String? = null,
        bitmap: Bitmap? = null,
        jsonMode: Boolean = false,
        apiKey: String
    ): String {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "No valid Gemini API key supplied. Falling back to local synthesis.")
            return ""
        }

        try {
            val parts = mutableListOf<GeminiPart>()
            parts.add(GeminiPart(text = prompt))

            if (bitmap != null) {
                val base64Data = bitmap.toBase64()
                parts.add(GeminiPart(inlineData = GeminiInlineData("image/jpeg", base64Data)))
            }

            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = parts)),
                systemInstruction = systemInstruction?.let { GeminiContent(parts = listOf(GeminiPart(text = it))) },
                generationConfig = if (jsonMode) GeminiGenerationConfig(responseMimeType = "application/json") else null
            )

            val response = service.generateContent(apiKey, request)
            val extractedText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (extractedText != null) {
                return extractedText
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API request failed: ${e.message}", e)
        }
        return ""
    }
}
