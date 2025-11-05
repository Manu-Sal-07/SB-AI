package com.example.sb_ai.utils

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.Response

// Data class for the request to the Flask server
data class StudyPlanRequest(
    val prompt: String
)

// Data class for the response from the Flask server
data class StudyPlanResponse(
    val study_plan: String
)

interface GroqApiService {
    @POST("/generate-study-plan")
    suspend fun generatePlan(@Body request: StudyPlanRequest): Response<StudyPlanResponse>
}