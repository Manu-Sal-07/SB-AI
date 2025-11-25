package com.example.sb_ai.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.databinding.ActivityMarksEntryBinding // Create this layout
import com.example.sb_ai.models.Marks
import com.google.firebase.firestore.FirebaseFirestore

class MarksEntryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMarksEntryBinding
    private lateinit var firestore: FirebaseFirestore
    private var studentId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMarksEntryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        studentId = intent.getStringExtra("STUDENT_ID")

        if (studentId.isNullOrEmpty()) {
            Toast.makeText(this, "Error: Student ID not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadCurrentMarks()

        binding.saveMarksButton.setOnClickListener {
            saveMarks()
        }
    }

    private fun loadCurrentMarks() {
        firestore.collection("students").document(studentId!!)
            .get()
            .addOnSuccessListener { document ->
                val studentName = document.getString("name") ?: "Student"
                binding.studentNameTextView.text = "Updating marks for: $studentName"
                
                val marks = document.get("marks") as? Map<*, *>
                if (marks != null) {
                    binding.assignmentEditText.setText(marks["assignment"]?.toString() ?: "")
                    binding.aatEditText.setText(marks["aat"]?.toString() ?: "")
                    binding.quizEditText.setText(marks["quiz"]?.toString() ?: "")
                }
            }
    }

    private fun saveMarks() {
        val assignment = binding.assignmentEditText.text.toString().toIntOrNull()
        val aat = binding.aatEditText.text.toString().toIntOrNull()
        val quiz = binding.quizEditText.text.toString().toIntOrNull()

        if (assignment == null || aat == null || quiz == null) {
            Toast.makeText(this, "Please enter valid numeric marks for all fields.", Toast.LENGTH_SHORT).show()
            return
        }

        val marksData = mapOf(
            "assignment" to assignment,
            "aat" to aat,
            "quiz" to quiz
        )

        firestore.collection("students").document(studentId!!)
            .update("marks", marksData)
            .addOnSuccessListener {
                Toast.makeText(this, "Marks Updated Successfully ✅", Toast.LENGTH_SHORT).show()
                finish() // Go back to the student list
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to update marks: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}