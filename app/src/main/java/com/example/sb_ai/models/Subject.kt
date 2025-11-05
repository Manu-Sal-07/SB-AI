package com.example.sb_ai.models

data class Subject(
    val name: String,
    val code: String,
    val overallGrade: String,
    val assessments: List<Assessment>,
    val rank: String
)
