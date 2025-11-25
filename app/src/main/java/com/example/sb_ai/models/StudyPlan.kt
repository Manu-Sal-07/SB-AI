package com.example.sb_ai.models

import android.os.Parcelable
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.parcelize.Parcelize
import java.util.Date

@IgnoreExtraProperties
@Parcelize
data class StudyPlan(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val topic: String = "",
    // This field is critical for displaying the plan content
    val generatedContent: String = "",
    val tasks: List<MicroTask> = emptyList(),
    @ServerTimestamp
    val createdAt: Date? = null,
    var progress: Int = 0
) : Parcelable