package com.example.sb_ai.activities

data class StudyPlan(
    val id: String = "", // To store the Firestore document ID
    val topic: String = "",
    val content: String = "",
    val timestamp: Long = 0)