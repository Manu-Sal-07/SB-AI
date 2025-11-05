package com.example.sb_ai.activities

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class SavedPlansActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var savedPlansRecyclerView: RecyclerView
    private lateinit var plansAdapter: SavedPlansAdapter
    private val plansList = mutableListOf<StudyPlan>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_saved_plans)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        savedPlansRecyclerView = findViewById(R.id.savedPlansRecyclerView)
        savedPlansRecyclerView.layoutManager = LinearLayoutManager(this)

        // Set up the adapter with an initially empty list
        plansAdapter = SavedPlansAdapter(plansList)
        savedPlansRecyclerView.adapter = plansAdapter

        // Fetch the plans from Firestore
        fetchSavedPlans()
    }

    private fun fetchSavedPlans() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Please log in to see your saved plans.", Toast.LENGTH_SHORT).show()
            finish() // Close this activity if user is not logged in
            return
        }

        val userId = currentUser.uid

        firestore.collection("studyPlans")
            .whereEqualTo("userId", userId) // Query to get plans for the current user only
            .orderBy("timestamp", Query.Direction.DESCENDING) // Show newest plans first
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Log.d("SavedPlansActivity", "No saved plans found for this user.")
                    Toast.makeText(this, "You have no saved plans yet.", Toast.LENGTH_SHORT).show()
                } else {
                    plansList.clear() // Clear the list before adding new data
                    for (document in documents) {
                        val plan = StudyPlan(
                            id = document.id,
                            topic = document.getString("topic") ?: "No Topic",
                            content = document.getString("content") ?: "",
                            timestamp = document.getLong("timestamp") ?: 0
                        )
                        plansList.add(plan)
                    }
                    plansAdapter.notifyDataSetChanged() // Refresh the RecyclerView
                    Log.d("SavedPlansActivity", "Successfully fetched ${plansList.size} plans.")
                }
            }
            .addOnFailureListener { exception ->
                Log.e("SavedPlansActivity", "Error getting documents: ", exception)
                Toast.makeText(this, "Error fetching saved plans.", Toast.LENGTH_SHORT).show()
            }
    }
}