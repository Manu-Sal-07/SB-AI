package com.example.sb_ai.managers

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.Date

object StudyStreakManager {

    private const val TAG = "StudyStreakManager"
    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Updates the user's study streak logic.
     *
     * Logic:
     * - If no previous study date: streak = 1
     * - If studied today: do nothing
     * - If studied yesterday: streak + 1
     * - If studied before yesterday: streak = 1 (streak broken)
     */
    suspend fun updateStreak(userId: String) {
        try {
            val userRef = firestore.collection("users").document(userId)
            val document = userRef.get().await()

            val today = getStartOfDay(Date())
            val lastStudyTimestamp = document.getTimestamp("lastStudyDate")
            val currentStreak = document.getLong("streak")?.toInt() ?: 0

            val lastStudyDate = lastStudyTimestamp?.toDate()?.let { getStartOfDay(it) }

            var newStreak = currentStreak

            if (lastStudyDate == null) {
                // First time studying
                newStreak = 1
            } else if (lastStudyDate == today) {
                // Already studied today, streak remains same
                Log.d(TAG, "Streak already updated for today.")
                return
            } else if (isYesterday(lastStudyDate)) {
                // Studied yesterday, increment streak
                newStreak += 1
            } else {
                // Missed a day or more, reset streak
                newStreak = 1
            }

            userRef.update(
                mapOf(
                    "streak" to newStreak,
                    "lastStudyDate" to FieldValue.serverTimestamp()
                )
            ).await()

            Log.d(TAG, "Streak updated to $newStreak")

        } catch (e: Exception) {
            Log.e(TAG, "Error updating streak", e)
        }
    }

    /**
     * Checks and resets the streak if the user missed a day.
     * Should be called on app/dashboard open.
     */
    suspend fun checkAndResetStreak(userId: String): Int {
        return try {
            val userRef = firestore.collection("users").document(userId)
            val document = userRef.get().await()

            val lastStudyTimestamp = document.getTimestamp("lastStudyDate")
            var currentStreak = document.getLong("streak")?.toInt() ?: 0

            if (lastStudyTimestamp != null) {
                val lastStudyDate = getStartOfDay(lastStudyTimestamp.toDate())
                val today = getStartOfDay(Date())

                // If last study was before yesterday, streak is broken
                if (!isToday(lastStudyDate) && !isYesterday(lastStudyDate)) {
                    currentStreak = 0
                    userRef.update("streak", 0).await()
                    Log.d(TAG, "Streak reset to 0 (missed a day)")
                }
            }
            currentStreak
        } catch (e: Exception) {
            Log.e(TAG, "Error checking streak", e)
            0
        }
    }

    private fun getStartOfDay(date: Date): Date {
        val calendar = Calendar.getInstance()
        calendar.time = date
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.time
    }

    private fun isYesterday(date: Date): Boolean {
        val yesterday = Calendar.getInstance()
        yesterday.add(Calendar.DAY_OF_YEAR, -1)
        return getStartOfDay(date) == getStartOfDay(yesterday.time)
    }

    private fun isToday(date: Date): Boolean {
        return getStartOfDay(date) == getStartOfDay(Date())
    }
}
