package com.example.sb_ai.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.sb_ai.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.example.sb_ai.utils.FirestoreHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestoreHelper: FirestoreHelper
    private val TAG = "LoginActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestoreHelper = FirestoreHelper()

        binding.loginButton.setOnClickListener {
            val email = binding.emailEditText.text.toString()
            val password = binding.passwordEditText.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this) { task ->
                        if (task.isSuccessful) {
                            Log.d(TAG, "signInWithEmail:success")
                            val user = auth.currentUser
                            user?.let {
                                CoroutineScope(Dispatchers.Main).launch {
                                    val role = firestoreHelper.getUserRole(it.uid)
                                    Log.d(TAG, "User role: $role")
                                    withContext(Dispatchers.Main) {
                                        if (role == "student") {
                                            Log.d(TAG, "Navigating to StudentDashboardActivity")
                                            startActivity(Intent(this@LoginActivity, StudentDashboardActivity::class.java))
                                            finish()
                                        } else if (role == "teacher") {
                                            Log.d(TAG, "Navigating to TeacherDashboardActivity")
                                            startActivity(Intent(this@LoginActivity, TeacherDashboardActivity::class.java))
                                            finish()
                                        } else {
                                            Log.d(TAG, "Unknown user role")
                                            Toast.makeText(this@LoginActivity, "Unknown user role", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        } else {
                            Log.w(TAG, "signInWithEmail:failure", task.exception)
                            Toast.makeText(this, "Authentication failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
            } else {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
            }
        }

        binding.signUpTextView.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}