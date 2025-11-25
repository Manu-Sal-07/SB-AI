package com.example.sb_ai.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Quiz(
    val questions: List<QuizQuestion> = emptyList()
) : Parcelable