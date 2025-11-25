package com.example.sb_ai.activities

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.databinding.ActivityUpdateMarksBinding
import com.example.sb_ai.models.Assessment
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class UpdateMarksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUpdateMarksBinding
    private lateinit var firestore: FirebaseFirestore
    private var studentId: String? = null
    private var studentName: String? = null
    private var studentEmail: String? = null


    companion object {
        private const val TAG = "UpdateMarksActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUpdateMarksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()

        // Get student info from the intent
        studentId = intent.getStringExtra("student_uid")
        studentName = intent.getStringExtra("student_name")
        studentEmail = intent.getStringExtra("student_email")


        if (studentId == null) {
            Log.e(TAG, "Student ID is null. Cannot proceed.")
            Toast.makeText(this, "Error: Student not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Set the student's name on the screen
        binding.studentNameTextView.text = "Updating marks for: $studentName"
        binding.studentEmailTextView.text = studentEmail


        binding.saveMarksButton.setOnClickListener {
            saveMarksToFirestore()
        }
    }

    private fun saveMarksToFirestore() {
        val subjectName = binding.subjectNameEditText.text.toString().trim()
        val assignmentScore = binding.assignmentScoreEditText.text.toString().toIntOrNull()
        val quizScore = binding.quizScoreEditText.text.toString().toIntOrNull()
        val midtermScore = binding.midtermScoreEditText.text.toString().toIntOrNull()

        // Validate input
        if (subjectName.isEmpty() || assignmentScore == null || quizScore == null || midtermScore == null) {
            Toast.makeText(this, "Please fill all fields correctly.", Toast.LENGTH_SHORT).show()
            return
        }

        // Create a list of assessment objects
        val assessments = listOf(
            Assessment("Assignment", assignmentScore),
            Assessment("Quiz", quizScore),
            Assessment("Midterm", midtermScore)
        )

        // Create the main marks data object
        val marksData = hashMapOf(
            "studentId" to studentId,
            "subjectName" to subjectName,
            "assessments" to assessments,
            "timestamp" to FieldValue.serverTimestamp() // Firestore server time
        )

        // Save to a new 'marks' collection
        // We can create a unique document ID or let Firestore do it. Let's let Firestore do it.
        firestore.collection("marks")
            .add(marksData)
            .addOnSuccessListener {
                Log.d(TAG, "Marks saved successfully for student: $studentId")
                Toast.makeText(this, "Marks for $subjectName saved successfully!", Toast.LENGTH_LONG).show()
                finish() // Close this screen and go back to the student list
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error saving marks", e)
                Toast.makeText(this, "Error: Could not save marks.", Toast.LENGTH_SHORT).show()
            }
    }
}