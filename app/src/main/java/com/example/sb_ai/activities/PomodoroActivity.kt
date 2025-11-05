package com.example.sb_ai.activities

import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.databinding.ActivityPomodoroBinding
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
                Toast.makeText(this@PomodoroActivity, "Session Complete!", Toast.LENGTH_SHORT).show()
                sessionsCompleted++
                binding.sessionsCompletedTextView.text = "Sessions Completed: $sessionsCompleted"

                val userId = auth.currentUser?.uid
                if (userId != null) {
                    CoroutineScope(Dispatchers.IO).launch {
                        // TODO: Update sessionsCompleted in Firestore
                        // firestoreHelper.updateSessionsCompleted(userId, sessionsCompleted)
                    }
                }

                // Start break timer or reset
                timeLeftInMillis = BREAK_TIME_IN_MILLIS // For break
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
        countDownTimer.cancel()
        timeLeftInMillis = START_TIME_IN_MILLIS
        timerRunning = false
        binding.startButton.text = "Start"
        updateCountDownText()
    }

    private fun updateCountDownText() {
        val minutes = (timeLeftInMillis / 1000) / 60
        val seconds = (timeLeftInMillis / 1000) % 60
        val timeLeftFormatted = String.format("%02d:%02d", minutes, seconds)
        binding.countdownTextView.text = timeLeftFormatted
    }
}