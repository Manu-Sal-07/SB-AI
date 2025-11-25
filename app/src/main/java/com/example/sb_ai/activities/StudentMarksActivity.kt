package com.example.sb_ai.activities

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.adapters.MarksAdapter
import com.example.sb_ai.databinding.ActivityStudentMarksBinding
import com.example.sb_ai.models.FirestoreMark
import com.example.sb_ai.models.Subject
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class StudentMarksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentMarksBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var marksAdapter: MarksAdapter
    private val subjectList = mutableListOf<Subject>()

    companion object {
        private const val TAG = "StudentMarksActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentMarksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        fetchStudentMarks()
    }

    private fun setupRecyclerView() {
        marksAdapter = MarksAdapter(subjectList)
        binding.marksRecyclerView.adapter = marksAdapter
    }

    private fun fetchStudentMarks() {
        val studentId = auth.currentUser?.uid
        if (studentId == null) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show()
            return
        }

        firestore.collection("marks")
            .whereEqualTo("studentId", studentId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Toast.makeText(this, "Your marks have not been updated yet.", Toast.LENGTH_LONG).show()
                } else {
                    subjectList.clear()
                    val subjects = documents.mapNotNull { doc ->
                        doc.toObject(FirestoreMark::class.java).let { mark ->
                            val average = mark.assessments.map { it.score }.average()
                            val grade = when {
                                average >= 90 -> "A"
                                average >= 80 -> "B"
                                average >= 70 -> "C"
                                average >= 60 -> "D"
                                else -> "F"
                            }
                            Subject(
                                name = mark.subjectName,
                                code = "", // Add subjectCode to your Firestore 'marks' document if needed
                                overallGrade = grade,
                                rank = "N/A", // Rank calculation is complex, use placeholder for now
                                assessments = mark.assessments
                            )
                        }
                    }
                    subjectList.addAll(subjects)
                    marksAdapter.notifyDataSetChanged()
                }
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Error fetching marks: ", exception)
                Toast.makeText(this, "Failed to load marks.", Toast.LENGTH_SHORT).show()
            }
    }
}