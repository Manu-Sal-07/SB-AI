package com.example.sb_ai.models

import com.google.firebase.firestore.Exclude

data class Student(
    @get:Exclude var uid: String = "",
    var name: String = "",
    var email: String = "",
    var role: String = ""
)