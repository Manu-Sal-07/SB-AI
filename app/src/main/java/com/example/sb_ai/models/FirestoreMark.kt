package com.example.sb_ai.models

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

// This data class is a mirror of your 'marks' document in Firestore
data class FirestoreMark(
    val studentId: String = "",
    val subjectName: String = "",
    val assessments: List<Assessment> = emptyList(),
    @ServerTimestamp
    val timestamp: Date? = null
)
