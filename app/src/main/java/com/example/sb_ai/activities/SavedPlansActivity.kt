package com.example.sb_ai.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.adapters.SavedPlanAdapter
import com.example.sb_ai.databinding.ActivitySavedPlansBinding
import com.example.sb_ai.models.StudyPlan
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class SavedPlansActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySavedPlansBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var plansAdapter: SavedPlanAdapter
    private val plansList = mutableListOf<StudyPlan>()
    
    companion object {
        const val TAG = "SavedPlansActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySavedPlansBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        fetchSavedPlans()
    }

    private fun setupRecyclerView() {
        plansAdapter = SavedPlanAdapter(plansList) { plan ->
            val intent = Intent(this, StudyPlanDisplayActivity::class.java).apply {
                putExtra("PLAN_ID", plan.id)
            }
            startActivity(intent)
        }
        binding.savedPlansRecyclerView.adapter = plansAdapter
        binding.savedPlansRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun fetchSavedPlans() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "Please log in to see saved plans.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        firestore.collection("studyPlans")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Log.d(TAG, "No saved plans found")
                    Toast.makeText(this, "You have no saved plans.", Toast.LENGTH_SHORT).show()
                } else {
                    Log.d(TAG, "Fetched ${documents.size()} plans")
                    val fetchedPlans = mutableListOf<StudyPlan>()
                    for (document in documents) {
                        try {
                            Log.d(TAG, "Document data: ${document.data}")
                            
                            // Manual deserialization to handle nested Timestamp objects
                            val id = document.id
                            val planUserId = document.getString("userId") ?: ""
                            // Ensure we only include plans that belong to the signed-in user
                            if (planUserId != userId) {
                                Log.w(TAG, "Skipping plan not owned by current user: docId=$id owner=$planUserId")
                                continue
                            }
                            val topic = document.getString("topic") ?: ""
                            val createdAtData = document.get("createdAt")
                            val createdAt = if (createdAtData is com.google.firebase.Timestamp) {
                                createdAtData.toDate()
                            } else if (createdAtData is java.util.Date) {
                                createdAtData
                            } else {
                                null
                            }
                            val progress = (document.get("progress") as? Number)?.toInt() ?: 0
                            
                            // Manually deserialize tasks list
                            val tasksData = document.get("tasks") as? List<*> ?: emptyList<Any>()
                            Log.d(TAG, "tasksData type: ${tasksData.javaClass}, size: ${tasksData.size}")
                            
                            val tasks = tasksData.mapNotNull { taskData ->
                                if (taskData is Map<*, *>) {
                                    try {
                                        val taskMap = taskData as Map<String, *>
                                        Log.d(TAG, "Task map keys: ${taskMap.keys}")
                                        val completedAtData = taskMap["completedAt"]
                                        val completedAtTimestamp = if (completedAtData is com.google.firebase.Timestamp) {
                                            completedAtData
                                        } else {
                                            null
                                        }
                                        
                                        com.example.sb_ai.models.MicroTask(
                                            taskId = (taskMap["taskId"] as? String) ?: "",
                                            taskTitle = (taskMap["taskTitle"] as? String) ?: "",
                                            description = (taskMap["description"] as? String) ?: "",
                                            isCompleted = (taskMap["isCompleted"] as? Boolean) ?: false,
                                            completedAt = completedAtTimestamp,
                                            order = ((taskMap["order"] as? Number)?.toInt()) ?: 0,
                                            day = ((taskMap["day"] as? Number)?.toInt()) ?: 0
                                        )
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Error deserializing task: ${e.message}", e)
                                        null
                                    }
                                } else {
                                    Log.w(TAG, "taskData is not a Map, it's: ${taskData?.javaClass}")
                                    null
                                }
                            }
                            
                            // If tasks ended up empty, skip this plan (was likely saved with broken serialization)
                            if (tasks.isEmpty()) {
                                Log.w(TAG, "Skipping plan (empty tasks): docId=$id topic=$topic data=${document.data}")
                                continue
                            }

                            val plan = StudyPlan(
                                id = id,
                                userId = planUserId,
                                topic = topic,
                                tasks = tasks,
                                createdAt = createdAt,
                                progress = progress
                            )
                            
                            Log.d(TAG, "Plan: Topic=${plan.topic}, ID=${plan.id}, Tasks=${plan.tasks.size}")
                            fetchedPlans.add(plan)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error deserializing plan: ${e.message}", e)
                        }
                    }
                    fetchedPlans.sortByDescending { it.createdAt }
                    plansList.clear()
                    plansList.addAll(fetchedPlans)
                    plansAdapter.notifyDataSetChanged()
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching plans: ${e.message}", e)
                Toast.makeText(this, "Failed to load plans: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}