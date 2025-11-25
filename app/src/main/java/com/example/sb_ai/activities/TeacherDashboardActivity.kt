package com.example.sb_ai.activities

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.graphics.drawable.AnimationDrawable
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.animation.AnticipateOvershootInterpolator
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.R
import com.example.sb_ai.databinding.ActivityTeacherDashboardBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TeacherDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTeacherDashboardBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    companion object {
        private const val TAG = "TeacherDashboard"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTeacherDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        startBackgroundAnimation()

        auth.currentUser?.let { user ->
            loadTeacherName(user.uid)
            setupClickListeners()
            setupBottomNavigation()
        } ?: run {
            // Redirect to login if no user is found
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        runEntranceAnimations()
    }

    private fun loadTeacherName(uid: String) {
        firestore.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val teacherName = document.getString("name") ?: "Teacher"
                animateWelcomeMessage(teacherName)
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to fetch teacher name", it)
                binding.welcomeTextView.text = "Welcome, Teacher 👋"
            }
    }
    
    private fun setupClickListeners() {
        val clickAnimation = { view: View ->
            ObjectAnimator.ofPropertyValuesHolder(
                view,
                PropertyValuesHolder.ofFloat("scaleX", 1f, 0.95f, 1f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 0.95f, 1f)
            ).apply {
                duration = 300
                interpolator = AnticipateOvershootInterpolator()
                start()
            }
        }
        
        // When teacher clicks "Update Marks", navigate to the class list screen
        binding.updateMarksCard.setOnClickListener {
            clickAnimation(it)
            startActivity(Intent(this, ClassListActivity::class.java)) // Corrected to launch ClassListActivity
        }

        binding.updateAttendanceCard.setOnClickListener {
            clickAnimation(it)
            // Navigate to an upcoming AttendanceActivity
            Toast.makeText(this, "Attendance feature coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_teacher_dashboard -> true // Already here
                R.id.navigation_teacher_sections -> {
                    startActivity(Intent(this, ClassListActivity::class.java)) // Corrected to launch ClassListActivity
                    true
                }
                R.id.navigation_teacher_attendance -> {
                    Toast.makeText(this, "Attendance feature coming soon!", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.navigation_teacher_profile -> {
                    // Assuming teachers have a profile page too
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }
                else -> false
            }
        }
        binding.bottomNavigationView.selectedItemId = R.id.navigation_teacher_dashboard
    }
    
    // --- ANIMATION CODE ---

    private fun startBackgroundAnimation() {
        val animationDrawable = binding.root.background as AnimationDrawable
        animationDrawable.setEnterFadeDuration(10)
        animationDrawable.setExitFadeDuration(5000)
        animationDrawable.start()
    }
    
    private fun animateWelcomeMessage(name: String) {
        val welcomeText = "Welcome, $name 👋"
        val textView = binding.welcomeTextView
        textView.text = ""
        CoroutineScope(Dispatchers.Main).launch {
            welcomeText.forEach { char ->
                textView.append(char.toString())
                delay(50)
            }
        }
    }
    
    private fun runEntranceAnimations() {
        // Prepare views for animation
        binding.welcomeTextView.alpha = 0f
        binding.actionPromptTextView.alpha = 0f
        binding.updateMarksCard.alpha = 0f
        binding.updateAttendanceCard.alpha = 0f
        binding.updateMarksCard.translationY = 200f
        binding.updateAttendanceCard.translationY = 200f

        // Staggered animations for a delightful entrance
        binding.welcomeTextView.animate().alpha(1f).setDuration(800).setStartDelay(300).start()
        binding.actionPromptTextView.animate().alpha(1f).setDuration(800).setStartDelay(500).start()
        binding.updateMarksCard.animate().alpha(1f).translationY(0f).setInterpolator(AnticipateOvershootInterpolator()).setDuration(1000).setStartDelay(700).start()
        binding.updateAttendanceCard.animate().alpha(1f).translationY(0f).setInterpolator(AnticipateOvershootInterpolator()).setDuration(1000).setStartDelay(900).start()
    }
}