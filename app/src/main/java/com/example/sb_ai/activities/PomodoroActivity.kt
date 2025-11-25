package com.example.sb_ai.activities

import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.databinding.ActivityPomodoroBinding
import com.example.sb_ai.managers.StudyStreakManager
import com.google.firebase.auth.FirebaseAuth
import com.example.sb_ai.utils.FirestoreHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PomodoroActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPomodoroBinding
    private lateinit var countDownTimer: CountDownTimer
    private var timeLeftInMillis: Long = START_TIME_IN_MILLIS
    private var timerRunning: Boolean = false
    private var sessionsCompleted: Int = 0
    private var isBreakTime: Boolean = false

    private lateinit var auth: FirebaseAuth
    private lateinit var firestoreHelper: FirestoreHelper

    companion object {
        private const val START_TIME_IN_MILLIS: Long = 25 * 60 * 1000 // 25 minutes
        private const val BREAK_TIME_IN_MILLIS: Long = 5 * 60 * 1000 // 5 minutes
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPomodoroBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestoreHelper = FirestoreHelper()

        updateCountDownText()

        binding.startButton.setOnClickListener {
            if (timerRunning) {
                pauseTimer()
            } else {
                startTimer()
            }
        }

        binding.resetButton.setOnClickListener {
            resetTimer()
        }
    }

    private fun startTimer() {
        countDownTimer = object : CountDownTimer(timeLeftInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeftInMillis = millisUntilFinished
                updateCountDownText()
            }

            override fun onFinish() {
                timerRunning = false
                binding.startButton.text = "Start"
                
                if (!isBreakTime) {
                    // Study session completed
                    sessionsCompleted++
                    binding.sessionsCompletedTextView.text = "Sessions Completed: $sessionsCompleted"
                    Toast.makeText(this@PomodoroActivity, "Study Session Complete! Take a break.", Toast.LENGTH_SHORT).show()
                    
                    val userId = auth.currentUser?.uid
                    if (userId != null) {
                        CoroutineScope(Dispatchers.IO).launch {
                            // Update streak
                            StudyStreakManager.updateStreak(userId)
                            // TODO: Update sessionsCompleted in Firestore
                            // firestoreHelper.updateSessionsCompleted(userId, sessionsCompleted)
                        }
                    }
                    
                    // Switch to break
                    timeLeftInMillis = BREAK_TIME_IN_MILLIS
                    isBreakTime = true
                    binding.countdownTextView.setTextColor(getColor(android.R.color.holo_green_dark))
                } else {
                    // Break session completed
                    Toast.makeText(this@PomodoroActivity, "Break Over! Ready to study?", Toast.LENGTH_SHORT).show()
                    
                    // Switch to study
                    timeLeftInMillis = START_TIME_IN_MILLIS
                    isBreakTime = false
                    binding.countdownTextView.setTextColor(getColor(android.R.color.black))
                }
                
                updateCountDownText()
            }
        }.start()

        timerRunning = true
        binding.startButton.text = "Pause"
    }

    private fun pauseTimer() {
        countDownTimer.cancel()
        timerRunning = false
        binding.startButton.text = "Start"
    }

    private fun resetTimer() {
        if (::countDownTimer.isInitialized) {
            countDownTimer.cancel()
        }
        
        isBreakTime = false
        timeLeftInMillis = START_TIME_IN_MILLIS
        timerRunning = false
        binding.startButton.text = "Start"
        binding.countdownTextView.setTextColor(getColor(android.R.color.black))
        updateCountDownText()
    }

    private fun updateCountDownText() {
        val minutes = (timeLeftInMillis / 1000) / 60
        val seconds = (timeLeftInMillis / 1000) % 60
        val timeLeftFormatted = String.format("%02d:%02d", minutes, seconds)
        binding.countdownTextView.text = timeLeftFormatted
    }
}
