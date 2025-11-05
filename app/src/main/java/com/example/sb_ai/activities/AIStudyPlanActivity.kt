package com.example.sb_ai.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.BuildConfig
import com.example.sb_ai.databinding.ActivityAiStudyPlanBinding
import com.example.sb_ai.utils.GroqApiService
import com.example.sb_ai.utils.StudyPlanRequest
import com.example.sb_ai.utils.StudyPlanResponse
import com.google.gson.GsonBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class AIStudyPlanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiStudyPlanBinding
    private lateinit var groqApiService: GroqApiService

    companion object {
        private const val TAG = "AIStudyPlanActivity"
        // BASE_URL is now set in setupGroqApi() to point to the Flask server
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiStudyPlanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupGroqApi()

        binding.generatePlanButton.setOnClickListener {
            generateStudyPlan()
        }
    }

    private fun setupGroqApi() {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val httpClient = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        val gson = GsonBuilder().setLenient().create() // Use setLenient() for potentially malformed JSON

        val retrofit = Retrofit.Builder()
            .baseUrl("http://10.0.2.2:5000/") // Pointing to your local Flask server
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(httpClient)
            .build()

        groqApiService = retrofit.create(GroqApiService::class.java)
    }

    private fun generateStudyPlan() {
        val subject = binding.subjectEditText.text.toString()
        val syllabus = binding.syllabusEditText.text.toString()

        if (subject.isEmpty() || syllabus.isEmpty()) {
            Toast.makeText(this, "Please enter subject and syllabus", Toast.LENGTH_SHORT).show()
            return
        }

        binding.studyPlanOutputLayout.removeAllViews() // Clear previous results
        binding.generatePlanButton.isEnabled = false
        binding.generatePlanButton.text = "Generating..."

        Log.d(TAG, "GROQ_API_KEY: ${BuildConfig.GROQ_API_KEY}") // Add this line for debugging

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prompt = "Act as a study planner for engineering students. Generate a study plan for subject $subject with the following syllabus: $syllabus. Categorize topics into Very Important, Medium Important, and Less Important (cover if you have time). Also create short flashcards for quick revision. Format the output clearly with headings for each category and flashcards."
                val request = StudyPlanRequest(prompt = prompt)

                val response = groqApiService.generatePlan(request)

                withContext(Dispatchers.Main) {
                    binding.generatePlanButton.isEnabled = true
                    binding.generatePlanButton.text = "Generate Study Plan"

                    if (response.isSuccessful && response.body() != null) {
                        val studyPlanResponse = response.body()
                        val generatedContent = studyPlanResponse?.study_plan

                        if (!generatedContent.isNullOrEmpty()) {
                            val intent = Intent(this@AIStudyPlanActivity, StudyPlanDisplayActivity::class.java)
                            intent.putExtra("STUDY_PLAN_CONTENT", generatedContent)
                            val topic = binding.subjectEditText.text.toString().trim() // Get the topic from the EditText
                            intent.putExtra("STUDY_TOPIC", topic) // ADD THIS LINE
                            startActivity(intent)
                        } else {
                            Toast.makeText(this@AIStudyPlanActivity, "Failed to generate study plan: Empty response", Toast.LENGTH_LONG).show()
                            Log.e(TAG, "Empty response from Flask API: ${response.errorBody()?.string()}")
                        }
                    } else {
                        Toast.makeText(this@AIStudyPlanActivity, "Failed to generate study plan: ${response.code()}", Toast.LENGTH_LONG).show()
                        Log.e(TAG, "Flask API error: ${response.code()} - ${response.errorBody()?.string()}")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.generatePlanButton.isEnabled = true
                    binding.generatePlanButton.text = "Generate Study Plan"
                    Toast.makeText(this@AIStudyPlanActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    Log.e(TAG, "Exception during Flask API call", e)
                }
            }
        }
    }
}
