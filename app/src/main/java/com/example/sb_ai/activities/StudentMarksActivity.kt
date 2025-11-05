package com.example.sb_ai.activities

import android.content.Intent
import android.os.Bundle
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.R
import com.example.sb_ai.adapters.MarksAdapter
import com.example.sb_ai.databinding.ActivityStudentMarksBinding
import com.example.sb_ai.models.Assessment
import com.example.sb_ai.models.Subject
import com.example.sb_ai.utils.FirestoreHelper
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.random.Random

class StudentMarksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentMarksBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestoreHelper: FirestoreHelper
    private lateinit var marksAdapter: MarksAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentMarksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestoreHelper = FirestoreHelper()

        if (auth.currentUser == null) {
            // Not logged in, redirect to LoginActivity
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setupRecyclerView()
        setupStaticData() // Use dummy data for now
        // fetchStudentMarks() // Commented out to use dummy data
    }

    private fun setupRecyclerView() {
        marksAdapter = MarksAdapter(emptyList()) // Initialize with empty list
        binding.marksRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@StudentMarksActivity)
            adapter = marksAdapter
        }
    }

    private fun setupStaticData() {
        val subjects = listOf(
            Subject("Data Structures", "CS201", "A", listOf(
                Assessment("Assignment", 85),
                Assessment("Quiz", 90),
                Assessment("AAT", 88)
            ), "Rank: 5/50"),
            Subject("Algorithms", "CS301", "B", listOf(
                Assessment("Assignment", 75),
                Assessment("Quiz", 80),
                Assessment("AAT", 78)
            ), "Rank: 12/50"),
            Subject("Operating Systems", "CS302", "A", listOf(
                Assessment("Assignment", 92),
                Assessment("Quiz", 88),
                Assessment(
                    "AAT", 95
                )
            ), "Rank: 2/50"),
            Subject("Database Systems", "CS303", "C", listOf(
                Assessment("Assignment", 65),
                Assessment("Quiz", 70),
                Assessment("AAT", 68)
            ), "Rank: 25/50")
        )

        marksAdapter.subjects = subjects
        marksAdapter.notifyDataSetChanged()

        // Update overall performance
        binding.overallAverage.text = "82%\nAverage"
        binding.subjectsCount.text = "4\nSubjects"
        binding.classRank.text = "Top 18%\nClass Rank"

        // Update grade distribution
        val gradeCounts = subjects.groupingBy { it.overallGrade }.eachCount()
        val totalSubjects = subjects.size

        val gradeACount = gradeCounts["A"] ?: 0
        val gradeBCount = gradeCounts["B"] ?: 0
        val gradeCCount = gradeCounts["C"] ?: 0

        binding.gradeACount.text = gradeACount.toString()
        binding.gradeBCount.text = gradeBCount.toString()
        binding.gradeCCount.text = gradeCCount.toString()

        updateProgressBar(binding.gradeAProgressBar, gradeACount, totalSubjects)
        updateProgressBar(binding.gradeBProgressBar, gradeBCount, totalSubjects)
        updateProgressBar(binding.gradeCProgressBar, gradeCCount, totalSubjects)
    }

    private fun updateProgressBar(progressBar: ProgressBar, count: Int, total: Int) {
        val progress = if (total > 0) (count * 100 / total) else 0
        progressBar.progress = progress
    }

    private fun fetchStudentMarks() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            CoroutineScope(Dispatchers.Main).launch {
                val marksMap = firestoreHelper.getMarks(userId)
                marksMap?.let {
                    val subjects = it.map { (subjectName, score) ->
                        val assessments = listOf(
                            Assessment("Assignment", score),
                            Assessment("Quiz", score - Random.nextInt(5, 10)),
                            Assessment("AAT", score + Random.nextInt(1, 5))
                        )
                        Subject(subjectName, "", score.toString(), assessments, "Rank: N/A")
                    }
                    marksAdapter.subjects = subjects
                    marksAdapter.notifyDataSetChanged()
                    // You would also update overall performance and grade distribution here
                }
            }
        }
    }
}