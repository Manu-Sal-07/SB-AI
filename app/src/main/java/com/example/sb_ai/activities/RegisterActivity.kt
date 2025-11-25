package com.example.sb_ai.activities

import android.content.Intent
import android.graphics.drawable.AnimationDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import com.example.sb_ai.R
import com.example.sb_ai.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.example.sb_ai.utils.FirestoreHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestoreHelper: FirestoreHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        startBackgroundAnimation()

        auth = FirebaseAuth.getInstance()
        firestoreHelper = FirestoreHelper()

        binding.registerButton.setOnClickListener {
            val name = binding.nameEditText.text.toString()
            val email = binding.emailEditText.text.toString()
            val password = binding.passwordEditText.text.toString()
            val role = if (binding.studentRadioButton.isChecked) "student" else "teacher"

            if (name.isNotEmpty() && email.isNotEmpty() && password.isNotEmpty()) {
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this) { task ->
                        if (task.isSuccessful) {
                            val user = auth.currentUser
                            user?.let {
                                CoroutineScope(Dispatchers.Main).launch {
                                    val success = firestoreHelper.saveUserData(it.uid, name, email, role)
                                    withContext(Dispatchers.Main) {
                                        if (success) {
                                            Toast.makeText(this@RegisterActivity, "Registration successful!", Toast.LENGTH_SHORT).show()
                                            startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                                            finish()
                                        } else {
                                            Toast.makeText(this@RegisterActivity, "Failed to save user data.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        } else {
                            Toast.makeText(this, "Registration failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }

        binding.signInTextView.setOnClickListener {
            finish() // Go back to LoginActivity
        }
    }

    private fun startBackgroundAnimation() {
        val animationDrawable = findViewById<ConstraintLayout>(R.id.root_layout).background as AnimationDrawable
        animationDrawable.setEnterFadeDuration(10)
        animationDrawable.setExitFadeDuration(5000)
        animationDrawable.start()
    }
}