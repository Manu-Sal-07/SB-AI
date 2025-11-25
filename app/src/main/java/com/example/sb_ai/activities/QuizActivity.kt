package com.example.sb_ai.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RadioButton
import android.widget.Toast
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.children
import com.example.sb_ai.databinding.ActivityQuizBinding
import com.example.sb_ai.models.QuizQuestion
import com.example.sb_ai.utils.ApiClient
import com.example.sb_ai.utils.QuizRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import java.io.IOException
import java.net.SocketTimeoutException

class QuizActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuizBinding
    private val apiService = ApiClient.instance

    private var questions: List<QuizQuestion> = emptyList()
    private var currentQuestionIndex = 0
    private var score = 0

    private lateinit var taskTitle: String
    private lateinit var taskDescription: String
    private var planId: String? = null
    private var taskId: String? = null
    private val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)

        taskTitle = intent.getStringExtra("TASK_TITLE") ?: ""
        taskDescription = intent.getStringExtra("TASK_DESCRIPTION") ?: ""
        planId = intent.getStringExtra("PLAN_ID")
        taskId = intent.getStringExtra("TASK_ID")

        Log.d("QuizActivity", "onCreate: TASK_TITLE='$taskTitle' TASK_DESCRIPTION='${taskDescription.take(60)}'")

        if (taskTitle.isEmpty()) {
            Toast.makeText(this, "Error: Task not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        fetchQuiz()

        binding.submitButton.setOnClickListener {
            handleSubmit()
        }
    }

    private fun fetchQuiz() {
        showLoading(true)
        val request = QuizRequest(taskTitle, taskDescription)
        // Retry logic for transient network issues
        val maxRetries = 2
        CoroutineScope(Dispatchers.IO).launch {
            var attempt = 0
            var lastError: Exception? = null
            while (attempt <= maxRetries) {
                try {
                    val response = apiService.generateQuiz(request)
                    withContext(Dispatchers.Main) {
                        if (response.isSuccessful && response.body() != null) {
                            questions = response.body()!!
                            if (questions.isNotEmpty()) {
                                showLoading(false)
                                displayQuestion()
                            } else {
                                handleError("No questions were generated.")
                            }
                        } else {
                            handleError(response.errorBody()?.string())
                        }
                    }
                    return@launch
                } catch (e: Exception) {
                    lastError = e
                    Log.e("QuizActivity", "fetchQuiz attempt=$attempt failed", e)
                    if (e is SocketTimeoutException || e is IOException) {
                        // Server not reachable or network issue
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@QuizActivity, "Server not reachable", Toast.LENGTH_LONG).show()
                        }
                        // retry after a short delay if attempts remain
                        if (attempt < maxRetries) {
                            delay(1000L * (attempt + 1))
                            attempt++
                            continue
                        } else {
                            withContext(Dispatchers.Main) {
                                handleError(e.message)
                            }
                            return@launch
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            handleError(e.message)
                        }
                        return@launch
                    }
                }
            }
            // If we exit loop without success
            Log.e("QuizActivity", "fetchQuiz failed after retries", lastError)
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d("QuizActivity", "onResume: taskTitle='$taskTitle' currentQuestionIndex=$currentQuestionIndex questionsSize=${questions.size}")
    }

    private fun displayQuestion() {
        val question = questions[currentQuestionIndex]
        binding.questionTextView.text = question.question
        binding.optionsRadioGroup.clearCheck()

        val radioButtons = binding.optionsRadioGroup.children.toList().filterIsInstance<RadioButton>()
        for (i in radioButtons.indices) {
            if (i < question.options.size) {
                radioButtons[i].text = question.options[i]
                radioButtons[i].visibility = View.VISIBLE
            } else {
                radioButtons[i].visibility = View.GONE
            }
        }
    }

    private fun handleSubmit() {
        val selectedOptionId = binding.optionsRadioGroup.checkedRadioButtonId
        if (selectedOptionId == -1) {
            Toast.makeText(this, "Please select an answer.", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedRadioButton = findViewById<RadioButton>(selectedOptionId)
        val selectedAnswer = selectedRadioButton.text.toString().trim()

        val q = questions[currentQuestionIndex]

        // Get correct answer robustly (null-safe)
        val rawCorrect = (q.answer ?: "").ifEmpty {
            (q.correctAnswer ?: "").ifEmpty {
                (q.correct_answer ?: "")
            }
        }.trim()

        // debug log so you can paste logs here
        Log.d("QuizActivity", "Q#$currentQuestionIndex rawCorrect='$rawCorrect' selected='$selectedAnswer'")

        fun normalize(s: String) = s.replace(Regex("[^A-Za-z0-9]"), "").lowercase()

        var matched = false

        // Helper: try to extract single-letter or numeric index from rawCorrect
        fun extractLetterOrIndex(s: String): Pair<Char?, Int?> {
            val trimmed = s.trim()
            // letter formats: "A", "A.", "A)", "Option A", "Answer: A", "A - Ian..."
            val letterMatch = Regex("""(?i)\b([A-Z])\b""").find(trimmed)
            if (letterMatch != null) {
                return Pair(letterMatch.groupValues[1].first().uppercaseChar(), null)
            }
            // number formats: "1", "1.", "Option 1", "Answer: 1"
            val numMatch = Regex("""\b([0-9]+)\b""").find(trimmed)
            if (numMatch != null) {
                return Pair(null, numMatch.groupValues[1].toInt())
            }
            return Pair(null, null)
        }

        // 0) If rawCorrect is empty, look for "(correct)" markers in options
        if (rawCorrect.isEmpty()) {
            for (opt in q.options) {
                if (opt.contains("(correct)", ignoreCase = true) ||
                    opt.contains("[correct]", ignoreCase = true) ||
                    opt.startsWith("*") ||
                    opt.contains("(✓)") ||
                    opt.contains("correct answer", ignoreCase = true)
                ) {
                    if (normalize(selectedAnswer) == normalize(opt)) {
                        matched = true
                        break
                    }
                }
            }
        }

        // 1) Direct string match (case-insensitive)
        if (!matched && rawCorrect.isNotEmpty() && selectedAnswer.equals(rawCorrect, ignoreCase = true)) {
            matched = true
        }

        // 2) Normalized text match (strip punctuation, case)
        if (!matched && rawCorrect.isNotEmpty()) {
            val ns = normalize(selectedAnswer)
            val nc = normalize(rawCorrect)
            if (nc.isNotEmpty() && ns == nc) matched = true
        }

        // 3) Extract letter/index from rawCorrect (handles "A.", "1", "Option A", "Answer: 2", etc.)
        if (!matched && rawCorrect.isNotEmpty()) {
            val (letter, idxNum) = extractLetterOrIndex(rawCorrect)
            val opts = q.options
            if (letter != null) {
                val idx = letter - 'A'
                if (idx in opts.indices) {
                    if (selectedAnswer.equals(opts[idx], ignoreCase = true) || normalize(selectedAnswer) == normalize(opts[idx])) {
                        matched = true
                    }
                }
            }
            if (!matched && idxNum != null) {
                // try 0-based and 1-based
                val idx0 = idxNum
                val idx1 = idxNum - 1
                if (idx0 in opts.indices) {
                    if (selectedAnswer.equals(opts[idx0], ignoreCase = true) || normalize(selectedAnswer) == normalize(opts[idx0])) matched = true
                }
                if (!matched && idx1 in opts.indices) {
                    if (selectedAnswer.equals(opts[idx1], ignoreCase = true) || normalize(selectedAnswer) == normalize(opts[idx1])) matched = true
                }
            }
        }

        // 4) Fallback: check if any option normalized equals rawCorrect normalized, then compare selected to that
        if (!matched && rawCorrect.isNotEmpty()) {
            val nc = normalize(rawCorrect)
            for (opt in q.options) {
                if (nc.isNotEmpty() && normalize(opt) == nc) {
                    if (normalize(selectedAnswer) == nc) {
                        matched = true
                        break
                    }
                }
            }
        }

        if (matched) {
            score++
            Log.d("QuizActivity", "Answer matched for question #$currentQuestionIndex: selected='$selectedAnswer' rawCorrect='$rawCorrect'")
        } else {
            Log.d("QuizActivity", "Answer NOT matched for question #$currentQuestionIndex: selected='$selectedAnswer' rawCorrect='$rawCorrect'")
        }

        currentQuestionIndex++
        if (currentQuestionIndex < questions.size) {
            displayQuestion()
        } else {
            showResults()
        }
    }

    private fun showResults() {
        binding.quizContentGroup.visibility = View.GONE
        val finalScore = (score.toDouble() / questions.size) * 100
        binding.scoreTextView.text = "Score: %.1f%%".format(finalScore)
        binding.scoreTextView.visibility = View.VISIBLE

        if (finalScore >= 80) {
            binding.submitButton.text = "Finish"
            binding.submitButton.setOnClickListener {
                // Persist quiz result and mark task completed in Firestore
                val resultIntent = android.content.Intent()
                // Return task id to the caller so StudyPlanDisplayActivity can reliably unlock the next task
                if (!taskId.isNullOrEmpty()) {
                    resultIntent.putExtra("COMPLETED_TASK_ID", taskId)
                } else {
                    resultIntent.putExtra("COMPLETED_TASK_TITLE", taskTitle)
                }

                // Firestore update: try tasks subcollection first
                val pid = planId
                val tid = taskId
                if (!pid.isNullOrEmpty() && !tid.isNullOrEmpty()) {
                    CoroutineScope(Dispatchers.IO).launch {
                        val quizResultData = mapOf(
                            "score" to finalScore,
                            "timestamp" to com.google.firebase.Timestamp.now()
                        )
                        try {
                            // Update task doc under subcollection
                            val taskDocRef = firestore.collection("studyPlans").document(pid)
                                .collection("tasks").document(tid)

                            // merge quiz result and completion flag
                            val updateMap = mapOf(
                                "isCompleted" to true,
                                "completedAt" to com.google.firebase.Timestamp.now(),
                                "quizResult" to quizResultData
                            )
                            taskDocRef.set(updateMap, com.google.firebase.firestore.SetOptions.merge()).await()

                            // Notify UI on main thread
                            withContext(Dispatchers.Main) {
                                Log.d("QuizActivity", "Quiz result persisted to tasks subcollection for taskId=$tid score=$finalScore")
                                setResult(android.app.Activity.RESULT_OK, resultIntent)
                                finish()
                            }
                        } catch (e: Exception) {
                            // If subcollection path doesn't exist, fallback to updating tasks array in parent doc
                            try {
                                val planRef = firestore.collection("studyPlans").document(pid)
                                val planSnapshot = planRef.get().await()
                                val tasksList = planSnapshot.get("tasks") as? List<Map<String, Any>> ?: emptyList()
                                val updatedTasks = tasksList.map { t ->
                                    if ((t["taskId"] as? String) == tid) {
                                        val mutable = t.toMutableMap()
                                        mutable["isCompleted"] = true
                                        mutable["completedAt"] = com.google.firebase.Timestamp.now()
                                        mutable["quizResult"] = quizResultData
                                        mutable
                                    } else t
                                }
                                planRef.update("tasks", updatedTasks).await()
                                withContext(Dispatchers.Main) {
                                    Log.d("QuizActivity", "Quiz result persisted to tasks array fallback for taskId=$tid score=$finalScore")
                                    setResult(android.app.Activity.RESULT_OK, resultIntent)
                                    finish()
                                }
                            } catch (e2: Exception) {
                                // final fallback: just return with result so UI updates locally
                                Log.e("QuizActivity", "Failed to persist quiz result", e2)
                                withContext(Dispatchers.Main) {
                                    // Even if persistence fails, return RESULT_OK so UI can update optimistically
                                    setResult(android.app.Activity.RESULT_OK, resultIntent)
                                    finish()
                                }
                            }
                        }
                    }
                } else {
                    // No plan/task id provided; just return to update UI locally
                    Log.w("QuizActivity", "No planId/taskId provided; returning RESULT_OK for local UI update")
                    setResult(android.app.Activity.RESULT_OK, resultIntent)
                    finish()
                }
            }
        } else {
            binding.submitButton.text = "Retry Quiz"
            binding.submitButton.setOnClickListener {
                retryQuiz()
            }
        }
    }

    private fun retryQuiz() {
        currentQuestionIndex = 0
        score = 0
        binding.scoreTextView.visibility = View.GONE
        binding.quizContentGroup.visibility = View.VISIBLE
        binding.submitButton.text = "Submit"
        binding.submitButton.setOnClickListener { handleSubmit() }
        displayQuestion()
    }

    private fun showLoading(isLoading: Boolean) {
        binding.quizLoadingProgressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.quizContentGroup.visibility = if (isLoading) View.GONE else View.VISIBLE
    }

    private fun handleError(message: String?) {
        showLoading(false)
        binding.questionTextView.text = "Failed to load quiz."
        Toast.makeText(this, "Error: ${message ?: "Unknown error"}", Toast.LENGTH_LONG).show()
        binding.submitButton.text = "Go Back"
        binding.submitButton.setOnClickListener { finish() }
    }
}
