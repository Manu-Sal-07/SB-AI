package com.example.sb_ai.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.databinding.ActivityClassStudentsBinding
import com.example.sb_ai.adapters.StudentAdapter
import com.example.sb_ai.models.Student
import com.google.firebase.firestore.FirebaseFirestore

class ClassStudentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityClassStudentsBinding
    private lateinit var studentAdapter: StudentAdapter
    private val studentList = mutableListOf<Student>()
    private lateinit var firestore: FirebaseFirestore
    private val TAG = "ClassStudentsActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: started")
        binding = ActivityClassStudentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()

        val studentUids = intent.getStringArrayListExtra("student_uids")

        // --- THIS IS THE ROBUSTNESS CHECK ---
        if (studentUids.isNullOrEmpty()) {
            Log.e(TAG, "onCreate: No student UIDs were provided in the intent. Finishing activity.")
            Toast.makeText(this, "This class has no students assigned.", Toast.LENGTH_LONG).show()
            finish() // Gracefully close the activity instead of crashing
            return   // Stop executing the rest of the function
        }
        // -------------------------------------

        Log.d(TAG, "onCreate: Received studentUids: $studentUids")

        binding.studentsRecyclerView.layoutManager = LinearLayoutManager(this)
        studentAdapter = StudentAdapter(studentList) { student ->
            val intent = Intent(this, UpdateMarksActivity::class.java).apply {
                putExtra("student_uid", student.uid)
                putExtra("student_name", student.name)
                putExtra("student_email", student.email)
            }
            startActivity(intent)
        }
        binding.studentsRecyclerView.adapter = studentAdapter

        // This will now only run if studentUids is not null or empty
        Log.d(TAG, "onCreate: fetching student details")
        fetchStudentDetails(studentUids)

        Log.d(TAG, "onCreate: finished")
    }
    private fun fetchStudentDetails(studentUids: List<String>) {
        studentList.clear()
        for (uid in studentUids) {
            firestore.collection("users").document(uid).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val student = document.toObject(Student::class.java)?.copy(uid = document.id)
                        if (student != null) {
                            studentList.add(student)
                            studentAdapter.notifyDataSetChanged()
                        }
                    }
                }
        }
    }
}
