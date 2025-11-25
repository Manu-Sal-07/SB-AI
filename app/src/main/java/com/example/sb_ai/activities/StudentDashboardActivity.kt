package com.example.sb_ai.activities

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.graphics.drawable.AnimationDrawable
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.animation.AnticipateOvershootInterpolator
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.sb_ai.R
import com.example.sb_ai.databinding.ActivityStudentDashboardBinding
import com.example.sb_ai.managers.StudyStreakManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StudentDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentDashboardBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    companion object {
        private const val TAG = "StudentDashboard"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Hide the system status bar for a full-screen, immersive experience
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            WindowInsetsCompat.CONSUMED
        }

        // --- 1. START THE ELEGANT BACKGROUND ANIMATION ---
        startBackgroundAnimation()

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Check for user and load data
        auth.currentUser?.let {
            setupClickListeners()
            setupBottomNavigation()
            loadUserData(it.uid)
        } ?: run {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        // --- 2. RUN THE ENTRANCE ANIMATIONS ---
        runEntranceAnimations()
    }

    override fun onResume() {
        super.onResume()
        // Check and update streak display when returning to dashboard
        auth.currentUser?.let { user ->
            CoroutineScope(Dispatchers.Main).launch {
                val streak = withContext(Dispatchers.IO) {
                    StudyStreakManager.checkAndResetStreak(user.uid)
                }
                updateStreakUI(streak)
            }
        }
    }

    private fun startBackgroundAnimation() {
        val animationDrawable = binding.rootLayout.background as AnimationDrawable
        animationDrawable.setEnterFadeDuration(10)
        animationDrawable.setExitFadeDuration(5000)
        animationDrawable.start()
    }

    private fun runEntranceAnimations() {
        // Prepare views for animation (start them off-screen or invisible)
        binding.welcomeTextView.alpha = 0f
        binding.streakCard.alpha = 0f
        binding.interestLabel.alpha = 0f
        binding.studyCard.alpha = 0f
        binding.topicCard.alpha = 0f
        binding.pomodoroCard.alpha = 0f
        binding.reminderCard.alpha = 0f

        binding.interestLabel.translationY = 100f
        binding.streakCard.translationY = 100f
        binding.studyCard.translationY = 100f
        binding.topicCard.translationY = 100f
        binding.pomodoroCard.translationY = 100f
        binding.reminderCard.translationY = 100f

        // Staggered fade-in and slide-up animations
        binding.welcomeTextView.animate().alpha(1f).setDuration(800).setStartDelay(300).start()
        binding.streakCard.animate().alpha(1f).translationY(0f).setDuration(800).setStartDelay(400).start()
        binding.interestLabel.animate().alpha(1f).translationY(0f).setDuration(800).setStartDelay(500).start()
        binding.studyCard.animate().alpha(1f).translationY(0f).setDuration(800).setStartDelay(700).start()
        binding.topicCard.animate().alpha(1f).translationY(0f).setDuration(800).setStartDelay(900).start()
        binding.pomodoroCard.animate().alpha(1f).translationY(0f).setDuration(800).setStartDelay(1000).start()
        binding.reminderCard.animate().alpha(1f).translationY(0f).setDuration(800).setStartDelay(1100).start()
    }
    
    private fun loadUserData(userId: String) {
        firestore.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                val studentName = document.getString("name") ?: "Student"
                // --- 3. ENHANCED TYPEWRITER ANIMATION ---
                animateWelcomeMessage(studentName)
                
                // Initial streak load
                val streak = document.getLong("streak")?.toInt() ?: 0
                updateStreakUI(streak)
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to fetch user name", it)
                binding.welcomeTextView.text = "Welcome, Student 👋"
            }

        firestore.collection("studyPlans")
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val lastPlan = documents.first()
                    val lastTopic = lastPlan.getString("topic")
                    if (lastTopic != null) {
                        binding.reminderCard.visibility = View.VISIBLE
                        binding.reminderText.text = "Yesterday, you were studying '$lastTopic'. Would you like to continue?"
                    } else {
                        binding.reminderCard.visibility = View.GONE
                    }
                } else {
                    binding.reminderCard.visibility = View.GONE
                }
            }
            .addOnFailureListener { 
                Log.e(TAG, "Failed to fetch last study plan", it) 
                binding.reminderCard.visibility = View.GONE
            }
    }

    private fun updateStreakUI(streak: Int) {
        if (streak > 0) {
            binding.streakValue.text = "🔥 $streak day streak!"
            binding.streakValue.setTextColor(getColor(R.color.primary_blue)) // Or a specific fire color
        } else {
            binding.streakValue.text = "Start your streak! 🚀"
            binding.streakValue.setTextColor(getColor(android.R.color.darker_gray))
        }
    }
    
    private fun animateWelcomeMessage(name: String) {
        val welcomeText = "Welcome, $name 👋"
        val textView = binding.welcomeTextView

        // Set initial text to blank
        textView.text = ""

        CoroutineScope(Dispatchers.Main).launch {
            welcomeText.forEach { char ->
                textView.append(char.toString())
                delay(60) // Slightly longer delay for a more deliberate feel
            }
        }
    }

    private fun setupClickListeners() {
        // --- 4. ADD HOVER/CLICK ANIMATIONS ---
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

        binding.studyCard.setOnClickListener {
            clickAnimation(it)
            startActivity(Intent(this, AIStudyPlanActivity::class.java))
        }

        binding.topicCard.setOnClickListener {
            clickAnimation(it)
            startActivity(Intent(this, SavedPlansActivity::class.java))
        }
        
        binding.pomodoroCard.setOnClickListener {
            clickAnimation(it)
            startActivity(Intent(this, PomodoroActivity::class.java))
        }

        binding.continueButton.setOnClickListener {
            Toast.makeText(this, "Continuing study...", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, SavedPlansActivity::class.java))
        }

        binding.startNewButton.setOnClickListener {
            Toast.makeText(this, "Let's start something new!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, AIStudyPlanActivity::class.java))
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_dashboard -> true
                R.id.navigation_study_plan -> {
                    startActivity(Intent(this, AIStudyPlanActivity::class.java))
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
        binding.bottomNavigationView.selectedItemId = R.id.navigation_dashboard
    }
}
