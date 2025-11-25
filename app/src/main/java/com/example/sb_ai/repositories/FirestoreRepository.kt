package com.example.sb_ai.repositories

import com.example.sb_ai.models.Class
import com.example.sb_ai.models.Student
import com.example.sb_ai.models.StudyPlan
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirestoreRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    suspend fun getTeacherClasses(): Result<List<Class>> {
        return try {
            val teacherId = auth.currentUser?.uid ?: return Result.failure(Exception("User not logged in"))
            val snapshot = firestore.collection("classes")
                .whereEqualTo("teacherId", teacherId)
                .get()
                .await()
            
            val classes = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Class::class.java)?.copy(id = doc.id)
            }
            Result.success(classes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getStudentsForClass(classId: String): Result<List<Student>> {
        return try {
            val classDoc = firestore.collection("classes").document(classId).get().await()
            val studentUids = classDoc.get("students") as? List<String>

            if (studentUids.isNullOrEmpty()) {
                return Result.success(emptyList())
            }

            val students = mutableListOf<Student>()
            val batches = studentUids.chunked(10)
            for (batch in batches) {
                val snapshot = firestore.collection("users")
                    .whereIn(com.google.firebase.firestore.FieldPath.documentId(), batch)
                    .get().await()
                for (doc in snapshot.documents) {
                    doc.toObject(Student::class.java)?.let { student ->
                        students.add(student.copy(uid = doc.id))
                    }
                }
            }
            Result.success(students)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveStudyPlan(studyPlan: StudyPlan): Result<String> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.failure(Exception("User not logged in"))
            val planToSave = studyPlan.copy(userId = userId)
            val docRef = firestore.collection("studyPlans").add(planToSave).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStudyPlan(studyPlan: StudyPlan): Result<Unit> {
        return try {
            firestore.collection("studyPlans").document(studyPlan.id).set(studyPlan).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
