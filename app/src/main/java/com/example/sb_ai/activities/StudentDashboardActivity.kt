package com.example.sb_ai.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.R
import com.example.sb_ai.databinding.ActivityStudentDashboardBinding
import com.google.firebase.auth.FirebaseAuth

class StudentDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentDashboardBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        val currentUser = auth.currentUser
        currentUser?.let {
            // Fetch username from Firestore using FirestoreHelper if needed
            // For now, just display a generic welcome message
            binding.welcomeTextView.text = "Welcome, Student!"
        }

        binding.aiStudyPlanButton.setOnClickListener {
            startActivity(Intent(this, AIStudyPlanActivity::class.java))
        }

        binding.mySavedPlansButton.setOnClickListener {
            startActivity(Intent(this, SavedPlansActivity::class.java))
        }

        binding.pomodoroFocusButton.setOnClickListener {
            startActivity(Intent(this, PomodoroActivity::class.java))
        }

        binding.logoutButton.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        // TODO: Implement RecyclerView for progress overview

        binding.bottomNavigationView.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.navigation_dashboard -> {
                    // Already on home, do nothing or refresh
                    true
                }
                R.id.navigation_marks -> {
                    startActivity(Intent(this, StudentMarksActivity::class.java))
                    true
                }
                R.id.navigation_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }
}