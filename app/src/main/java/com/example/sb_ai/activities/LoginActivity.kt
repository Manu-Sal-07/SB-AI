package com.example.sb_ai.activities

import android.content.Intent
import android.graphics.drawable.AnimationDrawable
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import com.example.sb_ai.R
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

        auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) {
            // User is already logged in, redirect to appropriate dashboard
            val user = auth.currentUser!!
            firestoreHelper = FirestoreHelper()
            CoroutineScope(Dispatchers.Main).launch {
                val role = firestoreHelper.getUserRole(user.uid)
                if (role == "student") {
                    startActivity(Intent(this@LoginActivity, StudentDashboardActivity::class.java))
                } else if (role == "teacher") {
                    startActivity(Intent(this@LoginActivity, TeacherDashboardActivity::class.java))
                }
                finish()
            }
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        startBackgroundAnimation()

        firestoreHelper = FirestoreHelper()

        binding.loginButton.setOnClickListener {
            val email = binding.emailEditText.text.toString()
            val password = binding.passwordEditText.text.toString()
            val selectedRoleId = binding.roleRadioGroup.checkedRadioButtonId
            val role = if (selectedRoleId == binding.studentRadioButton.id) "student" else "teacher"

            if (email.isNotEmpty() && password.isNotEmpty()) {
                auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this) { task ->
                        if (task.isSuccessful) {
                            Log.d(TAG, "signInWithEmail:success")
                            val user = auth.currentUser
                            user?.let {
                                CoroutineScope(Dispatchers.Main).launch {
                                    val firestoreRole = firestoreHelper.getUserRole(it.uid)
                                    Log.d(TAG, "User role from Firestore: $firestoreRole")
                                    withContext(Dispatchers.Main) {
                                        if (firestoreRole == role) {
                                            if (role == "student") {
                                                Log.d(TAG, "Navigating to StudentDashboardActivity")
                                                startActivity(Intent(this@LoginActivity, StudentDashboardActivity::class.java))
                                                finish()
                                            } else {
                                                Log.d(TAG, "Navigating to TeacherDashboardActivity")
                                                startActivity(Intent(this@LoginActivity, TeacherDashboardActivity::class.java))
                                                finish()
                                            }
                                        } else {
                                            Log.d(TAG, "Role mismatch. Selected: $role, Firestore: $firestoreRole")
                                            Toast.makeText(this@LoginActivity, "You are not registered as a $role.", Toast.LENGTH_SHORT).show()
                                            auth.signOut() // Sign out the user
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

    private fun startBackgroundAnimation() {
        val animationDrawable = findViewById<ConstraintLayout>(R.id.root_layout).background as AnimationDrawable
        animationDrawable.setEnterFadeDuration(10)
        animationDrawable.setExitFadeDuration(5000)
        animationDrawable.start()
    }
}