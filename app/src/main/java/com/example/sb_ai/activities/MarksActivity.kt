package com.example.sb_ai.activities

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.adapters.MarksAdapter
import com.example.sb_ai.databinding.ActivityMarksBinding
import com.example.sb_ai.models.FirestoreMark // Your raw data model from Firestore
import com.example.sb_ai.models.Subject       // The data model your UI Adapter needs
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MarksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMarksBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var marksAdapter: MarksAdapter
    // This list should hold the data type that your adapter understands: Subject
    private val subjectList = mutableListOf<Subject>()

    companion object {
        private const val TAG = "MarksActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMarksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        fetchStudentMarks()
    }

    private fun setupRecyclerView() {
        // FIX 1: Initialize the adapter with the correct list type (subjectList)
        marksAdapter = MarksAdapter(subjectList)
        binding.marksRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MarksActivity)
            adapter = marksAdapter
        }
    }

    private fun fetchStudentMarks() {
        val studentId = auth.currentUser?.uid
        if (studentId == null) {
            Toast.makeText(this, "You must be logged in to view marks.", Toast.LENGTH_SHORT).show()
            Log.e(TAG, "Cannot fetch marks: User is not logged in.")
            return
        }

        Log.d(TAG, "Fetching marks for student ID: $studentId")

        firestore.collection("marks")
            .whereEqualTo("studentId", studentId)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Log.d(TAG, "No marks found for this student.")
                    Toast.makeText(this, "Your marks have not been updated yet.", Toast.LENGTH_LONG).show()
                } else {
                    subjectList.clear() // Clear the list to avoid duplicates

                    for (document in documents) {
                        // Step A: Get the raw data from Firestore
                        val firestoreMark = document.toObject(FirestoreMark::class.java)

                        // Step B: Convert the raw data into the Subject data your adapter needs
                        // NOTE: You need to decide how to calculate overallGrade and rank.
                        // For now, we will use placeholders.
                        val subject = Subject(
                            name = firestoreMark.subjectName,
                            code = "", // You might need to add a 'subjectCode' field to your Firestore document
                            overallGrade = "A", // You would calculate this based on assessment scores
                            rank = "N/A", // You would calculate this based on class performance
                            assessments = firestoreMark.assessments
                        )

                        subjectList.add(subject)
                        Log.d(TAG, "Fetched and converted subject: ${firestoreMark.subjectName}")
                    }

                    // FIX 2: Instead of an 'updateMarks' function, just notify the adapter that its data source has changed.
                    marksAdapter.notifyDataSetChanged()
                }
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Error getting documents: ", exception)
                Toast.makeText(this, "Error fetching marks: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }
}