package com.example.sb_ai.services

import com.example.sb_ai.models.MicroTask
import com.example.sb_ai.models.QuizQuestion
import com.example.sb_ai.models.StudyPlan
import com.example.sb_ai.utils.ApiClient
import com.example.sb_ai.utils.ChatRequest
import com.example.sb_ai.utils.ChatResponse
import com.example.sb_ai.utils.StudyPlanRequest
import com.example.sb_ai.utils.QuizRequest

class GroqLLMService {

    private val apiService = ApiClient.instance

    suspend fun generateStudyPlan(prompt: String): Result<List<MicroTask>> {
        return try {
            val request = StudyPlanRequest(prompt)
            val response = apiService.generateStructuredStudyPlan(request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error: ${response.errorBody()?.string()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateQuiz(taskTitle: String, taskDescription: String): Result<List<QuizQuestion>> {
        return try {
            val request = QuizRequest(taskTitle, taskDescription)
            val response = apiService.generateQuiz(request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error: ${response.errorBody()?.string()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRAGResponse(planId: String, query: String): Result<String> {
        return try {
            val request = ChatRequest(planId = planId, query = query)
            val response = apiService.getChatResponse(request)

            if (response.isSuccessful && response.body() != null) {
                // The property in ChatResponse is 'answer', not 'response'
                val text = response.body()!!.answer

                // Fix nullability just in case
                return Result.success(text ?: "")
            } else {
                Result.failure(Exception("Error: ${response.errorBody()?.string()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun prepareRagContext(plan: StudyPlan): Result<Unit> {
        return try {
            val response = apiService.prepareRagContext(plan)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error: ${response.errorBody()?.string()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
