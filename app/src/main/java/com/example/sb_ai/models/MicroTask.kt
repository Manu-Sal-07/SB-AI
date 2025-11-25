package com.example.sb_ai.models

import android.os.Parcelable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.parcelize.Parcelize

@IgnoreExtraProperties
@Parcelize
data class MicroTask(
    val taskId: String = "",
    val taskTitle: String = "",
    val description: String = "",
    var isCompleted: Boolean = false,
    var completedAt: Timestamp? = null,
    val order: Int = 0,
    val day: Int = 0
) : Parcelable