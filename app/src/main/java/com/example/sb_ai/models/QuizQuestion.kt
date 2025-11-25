package com.example.sb_ai.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class QuizQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    // API responses may use different keys for the correct answer.
    // Accept common variations and prefer the first non-empty value.
    val answer: String = "",
    val correctAnswer: String = "",
    val correct_answer: String = "",
    val explanation: String = ""
) : Parcelable