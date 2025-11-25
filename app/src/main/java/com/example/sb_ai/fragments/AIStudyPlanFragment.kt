/*
package com.example.sb_ai.fragments

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.sb_ai.BuildConfig
import com.example.sb_ai.activities.StudyPlanDisplayActivity
import com.example.sb_ai.databinding.FragmentAiStudyPlanBinding
import com.example.sb_ai.utils.GroqApiService
import com.example.sb_ai.utils.StudyPlanRequest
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

class AIStudyPlanFragment : Fragment() {

    private var _binding: FragmentAiStudyPlanBinding? = null
    private val binding get() = _binding!!

    private lateinit var groqApiService: GroqApiService

    companion object {
        private const val TAG = "AIStudyPlanFragment"
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAiStudyPlanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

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

        val gson = GsonBuilder().setLenient().create()

        val retrofit = Retrofit.Builder()
            .baseUrl("http://10.0.2.2:5000/")
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(httpClient)
            .build()

        groqApiService = retrofit.create(GroqApiService::class.java)
    }

    private fun generateStudyPlan() {
        val subject = binding.subjectEditText.text.toString()
        val syllabus = binding.syllabusEditText.text.toString()

        if (subject.isEmpty() || syllabus.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter subject and syllabus", Toast.LENGTH_SHORT).show()
            return
        }

        binding.studyPlanOutputLayout.removeAllViews() // Clear previous results
        binding.generatePlanButton.isEnabled = false
        binding.generatePlanButton.text = "Generating..."

        Log.d(TAG, "GROQ_API_KEY: ${BuildConfig.GROQ_API_KEY}")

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
                            // TODO: This should be refactored to navigate to a fragment instead of an activity
                            val intent = Intent(requireContext(), StudyPlanDisplayActivity::class.java)
                            intent.putExtra("STUDY_PLAN_CONTENT", generatedContent)
                            val topic = binding.subjectEditText.text.toString().trim()
                            intent.putExtra("STUDY_TOPIC", topic)
                            startActivity(intent)
                        } else {
                            Toast.makeText(requireContext(), "Failed to generate study plan: Empty response", Toast.LENGTH_LONG).show()
                            Log.e(TAG, "Empty response from Flask API: ${response.errorBody()?.string()}")
                        }
                    } else {
                        Toast.makeText(requireContext(), "Failed to generate study plan: ${response.code()}", Toast.LENGTH_LONG).show()
                        Log.e(TAG, "Flask API error: ${response.code()} - ${response.errorBody()?.string()}")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.generatePlanButton.isEnabled = true
                    binding.generatePlanButton.text = "Generate Study Plan"
                    Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    Log.e(TAG, "Exception during Flask API call", e)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
*/
