package com.example.sb_ai.utils

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FirestoreHelper {

    private val db = FirebaseFirestore.getInstance()
    private val usersCollection = db.collection("users")

    companion object {
        private const val TAG = "FirestoreHelper"
    }

    suspend fun saveUserData(userId: String, name: String, email: String, role: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val user = hashMapOf(
                    "name" to name,
                    "email" to email,
                    "role" to role
                )
                usersCollection.document(userId).set(user).await()
                Log.d(TAG, "User data saved successfully for userId: $userId")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error saving user data for userId: $userId", e)
                false
            }
        }

    suspend fun getUserRole(userId: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val document = usersCollection.document(userId).get().await()
                val role = document.getString("role")
                Log.d(TAG, "User role for userId: $userId is $role")
                role
            } catch (e: Exception) {
                Log.e(TAG, "Error getting user role for userId: $userId", e)
                null
            }
        }

    suspend fun updateMarks(studentId: String, marks: Map<String, Int>): Boolean =
        withContext(Dispatchers.IO) {
            try {
                usersCollection.document(studentId).collection("marks").document("subjects")
                    .set(marks).await()
                Log.d(TAG, "Marks updated successfully for studentId: $studentId")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error updating marks for studentId: $studentId", e)
                false
            }
        }

    suspend fun getMarks(studentId: String): Map<String, Int>? =
        withContext(Dispatchers.IO) {
            try {
                val document = usersCollection.document(studentId).collection("marks").document("subjects").get().await()
                @Suppress("UNCHECKED_CAST")
                val marks = document.data as? Map<String, Int>
                Log.d(TAG, "Marks for studentId: $studentId are $marks")
                marks
            } catch (e: Exception) {
                Log.e(TAG, "Error getting marks for studentId: $studentId", e)
                null
            }
        }

    suspend fun updateProgress(studentId: String, subject: String, progress: Int): Boolean =
        withContext(Dispatchers.IO) {
            try {
                usersCollection.document(studentId).collection("progress").document("subjects")
                    .update(subject, progress).await()
                Log.d(TAG, "Progress updated successfully for studentId: $studentId, subject: $subject, progress: $progress")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error updating progress for studentId: $studentId, subject: $subject", e)
                false
            }
        }
}