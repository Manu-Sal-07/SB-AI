package com.example.sb_ai.activities

import android.content.Intent
import android.graphics.drawable.AnimationDrawable
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.databinding.ActivityAiStudyPlanBinding
import com.example.sb_ai.models.StudyPlan
import com.example.sb_ai.models.MicroTask
import com.example.sb_ai.utils.ApiClient
import com.example.sb_ai.utils.StudyPlanRequest
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AIStudyPlanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiStudyPlanBinding
    private val apiService = ApiClient.instance
    private lateinit var auth: FirebaseAuth
    
    companion object {
        const val TAG = "AIStudyPlanActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiStudyPlanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        startBackgroundAnimation()
        runEntranceAnimations()

        binding.generatePlanButton.setOnClickListener {
            generateStudyPlan()
        }
    }

    private fun generateStudyPlan() {
        val subject = binding.subjectEditText.text.toString().trim()
        val syllabus = binding.syllabusEditText.text.toString().trim()
        val days = binding.daysEditText.text.toString().trim()

        if (subject.isEmpty() || syllabus.isEmpty() || days.isEmpty()) {
            Toast.makeText(this, "Please fill all fields.", Toast.LENGTH_SHORT).show()
            return
        }

        showLoading(true)

        val prompt = "Generate a study plan for the subject '$subject' covering the following topics: '$syllabus' over a period of $days days."
        val request = StudyPlanRequest(prompt)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = apiService.generateStructuredStudyPlan(request)
                withContext(Dispatchers.Main) {
                    showLoading(false)
                    if (response.isSuccessful && response.body() != null) {
                        val microTasks = response.body()!!
                        handleSuccessfulResponse(subject, microTasks)
                    } else {
                        handleErrorResponse(response.errorBody()?.string())
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showLoading(false)
                    handleErrorResponse(e.message)
                }
            }
        }
    }

    private fun handleSuccessfulResponse(topic: String, tasks: List<MicroTask>) {
        Log.d(TAG, "handleSuccessfulResponse: Received ${tasks.size} tasks for topic: $topic")
        tasks.forEachIndexed { index, task ->
            Log.d(TAG, "Task $index: ${task.taskTitle} - ${task.description}")
        }
        
        val userId = auth.currentUser?.uid ?: ""
        val studyPlan = StudyPlan(
            userId = userId,
            topic = topic,
            tasks = tasks
        )

        Log.d(TAG, "Created StudyPlan with ID: ${studyPlan.id}, UserId: $userId, Topic: $topic, Tasks: ${studyPlan.tasks.size}")

        val intent = Intent(this, StudyPlanDisplayActivity::class.java).apply {
            putExtra("STUDY_PLAN", studyPlan)
        }
        startActivity(intent)
    }

    private fun handleErrorResponse(errorMessage: String?) {
        Toast.makeText(this, "Failed to generate plan: ${errorMessage ?: "Unknown error"}", Toast.LENGTH_LONG).show()
    }
    
    private fun showLoading(isLoading: Boolean) {
        if (isLoading) {
            binding.loadingProgressBar.visibility = View.VISIBLE
            binding.generatePlanButton.text = ""
            binding.generatePlanButton.isEnabled = false
        } else {
            binding.loadingProgressBar.visibility = View.GONE
            binding.generatePlanButton.text = "Generate Plan"
            binding.generatePlanButton.isEnabled = true
        }
    }

    private fun startBackgroundAnimation() {
        val animationDrawable = binding.rootLayout.background as AnimationDrawable
        animationDrawable.setEnterFadeDuration(10)
        animationDrawable.setExitFadeDuration(5000)
        animationDrawable.start()
    }

    private fun runEntranceAnimations() {
        binding.aiAnimationView.alpha = 0f
        binding.titleTextView.alpha = 0f
        binding.subtitleTextView.alpha = 0f
        binding.inputCard.alpha = 0f
        binding.generatePlanButton.alpha = 0f
        
        binding.aiAnimationView.scaleX = 0.5f
        binding.aiAnimationView.scaleY = 0.5f
        binding.inputCard.translationY = 150f
        binding.generatePlanButton.translationY = 150f

        binding.aiAnimationView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(800).setStartDelay(300).start()
        binding.titleTextView.animate().alpha(1f).setDuration(800).setStartDelay(600).start()
        binding.subtitleTextView.animate().alpha(1f).setDuration(800).setStartDelay(700).start()
        binding.inputCard.animate().alpha(1f).translationY(0f).setDuration(1000).setStartDelay(900).start()
        binding.generatePlanButton.animate().alpha(1f).translationY(0f).setDuration(1000).setStartDelay(1100).start()
    }
}