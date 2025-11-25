package com.example.sb_ai.utils

import com.example.sb_ai.models.MicroTask
import com.example.sb_ai.models.QuizQuestion
import com.example.sb_ai.models.StudyPlan
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

// --- 1. REQUEST/RESPONSE DATA CLASSES ---

data class StudyPlanRequest(val prompt: String)
data class QuizRequest(val task_title: String, val task_description: String)
data class ChatRequest(val planId: String, val query: String, val planContext: String? = null)
data class ChatResponse(val answer: String? = null,val sources: List<String>? = null)



// --- 2. RETROFIT API INTERFACE ---

interface GroqApiService {

    @POST("/generate-structured-study-plan")
    suspend fun generateStructuredStudyPlan(@Body request: StudyPlanRequest): Response<List<MicroTask>>

    @POST("/generate-quiz")
    suspend fun generateQuiz(@Body request: QuizRequest): Response<List<QuizQuestion>>

    @POST("/chat-rag")
    suspend fun getChatResponse(@Body request: ChatRequest): retrofit2.Response<ChatResponse>

    @POST("/prepare-rag-context")
    suspend fun prepareRagContext(@Body plan: StudyPlan): Response<Unit>
}

// --- 3. RETROFIT CLIENT ---

object ApiClient {
    // Replace with your computer's local IP address.
    // Android emulator: 10.0.2.2
    // Physical device on same Wi-Fi: Your computer's network IP (e.g., 192.168.1.10)
    // IMPORTANT: baseUrl must end with a trailing '/'
    private const val BASE_URL = "http://10.0.2.2:5000/"

    val instance: GroqApiService by lazy {
        val okHttpClient = okhttp3.OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        val retrofit = Retrofit.Builder()
            .client(okHttpClient)
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        retrofit.create(GroqApiService::class.java)
    }
}
