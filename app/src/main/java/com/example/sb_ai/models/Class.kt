package com.example.sb_ai.models

import com.google.firebase.firestore.Exclude

data class Class(
    // Use @get:Exclude to tell Firestore to ignore this field when writing back to the database
    @get:Exclude
    var id: String = "",

    // These property names MUST exactly match the field names in your Firestore 'classes' documents
    val className: String = "",
    val section: String = "",
    val studentUids: List<String> = emptyList()
    // You can also add 'teacherId' if you need it elsewhere, but it's not required for this logic
)
