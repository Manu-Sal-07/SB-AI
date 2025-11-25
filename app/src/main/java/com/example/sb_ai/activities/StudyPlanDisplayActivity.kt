package com.example.sb_ai.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.adapters.StudyPlanAdapter
import com.example.sb_ai.databinding.ActivityStudyPlanDisplayBinding
import com.example.sb_ai.models.MicroTask
import com.example.sb_ai.models.StudyPlan
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.sb_ai.utils.ApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StudyPlanDisplayActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudyPlanDisplayBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var studyPlan: StudyPlan? = null
    private lateinit var adapter: StudyPlanAdapter
    
    companion object {
        const val TAG = "StudyPlanDisplayActivity"
    }

    private val quizLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val completedTaskId = result.data?.getStringExtra("COMPLETED_TASK_ID")
            val score = result.data?.getDoubleExtra("QUIZ_SCORE", -1.0) ?: -1.0
            Log.d(TAG, "Quiz finished: taskId=$completedTaskId score=$score")
            if (!completedTaskId.isNullOrEmpty()) {
                // If you want to require >=80 to mark completion:
                if (score >= 0) {
                    if (score >= 80.0) updateTaskAsCompletedById(completedTaskId)
                    else {
                        Toast.makeText(this, "You scored %.1f%% — need >=80% to unlock next activity".format(score), Toast.LENGTH_LONG).show()
                    }
                } else {
                    // if no score provided, fall back to marking completed
                    updateTaskAsCompletedById(completedTaskId)
                }
                return@registerForActivityResult
            }
            val completedTaskTitle = result.data?.getStringExtra("COMPLETED_TASK_TITLE")
            if (completedTaskTitle != null) {
                val score = result.data?.getDoubleExtra("QUIZ_SCORE", -1.0) ?: -1.0
                if (score >= 0) {
                    if (score >= 80.0) updateTaskAsCompleted(completedTaskTitle)
                    else {
                        Toast.makeText(this, "You scored %.1f%% — need >=80% to unlock next activity".format(score), Toast.LENGTH_LONG).show()
                    }
                } else {
                    updateTaskAsCompleted(completedTaskTitle)
                }
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudyPlanDisplayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val planId = intent.getStringExtra("PLAN_ID")
        val receivedPlan = intent.getParcelableExtra<StudyPlan>("STUDY_PLAN")
        
        if (planId != null && planId.isNotEmpty()) {
            // Fetch plan from Firestore using ID (more reliable)
            Log.d(TAG, "Fetching plan from Firestore with ID: $planId")
            fetchPlanFromFirestore(planId)
        } else if (receivedPlan != null) {
            // Fallback: use plan passed directly (from newly generated plans)
            Log.d(TAG, "Using plan from intent: ${receivedPlan.topic}")
            studyPlan = receivedPlan
            setupUI()
            setupRecyclerView()
        } else {
            Toast.makeText(this, "Error: Study plan not found.", Toast.LENGTH_LONG).show()
            Log.e(TAG, "No plan ID or StudyPlan object provided")
            finish()
            return
        }

        binding.savePlanButton.setOnClickListener {
            saveStudyPlanToFirestore()
        }

        binding.startChatButton.setOnClickListener {
            if (studyPlan?.id?.isNotEmpty() == true) {
                val intent = Intent(this, ChatActivity::class.java).apply {
                    putExtra("PLAN_ID", studyPlan?.id)
                }
                try {
                    Log.d(TAG, "Starting ChatActivity with PLAN_ID=${studyPlan?.id}")
                startActivity(intent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start ChatActivity", e)
                    Toast.makeText(this, "Unable to open chat: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } else {
                // Auto-save the plan first, then open chat
                Toast.makeText(this, "Saving plan before starting chat...", Toast.LENGTH_SHORT).show()
                saveStudyPlanToFirestore(onSaved = {
                    val intent = Intent(this, ChatActivity::class.java).apply {
                        putExtra("PLAN_ID", studyPlan?.id)
                    }
                    try {
                        Log.d(TAG, "Auto-starting ChatActivity after save with PLAN_ID=${studyPlan?.id}")
                    startActivity(intent)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to auto-start ChatActivity", e)
                        runOnUiThread {
                            Toast.makeText(this, "Unable to open chat after save: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume: studyPlan id=${studyPlan?.id} topic=${studyPlan?.topic} tasks=${studyPlan?.tasks?.size}")
    }

    private fun setupUI() {
        binding.mainTitleTextView.text = studyPlan?.topic
    }

    private fun setupRecyclerView() {
        val tasks = studyPlan?.tasks ?: emptyList()
        Log.d(TAG, "setupRecyclerView: Tasks count = ${tasks.size}")
        tasks.forEachIndexed { index, task ->
            Log.d(TAG, "Task $index: ${task.taskTitle}")
        }
        
        adapter = StudyPlanAdapter(tasks.toMutableList()) { task ->
            if (task.taskTitle.isEmpty()) {
                Toast.makeText(this, "Task title missing, cannot start quiz.", Toast.LENGTH_SHORT).show()
            } else {
                Log.d(TAG, "Launching QuizActivity for task: ${task.taskTitle}")
                val intent = Intent(this, QuizActivity::class.java).apply {
                    putExtra("TASK_TITLE", task.taskTitle)
                    putExtra("TASK_DESCRIPTION", task.description)
                    putExtra("PLAN_ID", studyPlan?.id)
                    putExtra("TASK_ID", task.taskId)
                }
                try {
                    quizLauncher.launch(intent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to launch QuizActivity for task=${task.taskTitle}", e)
                    Toast.makeText(this, "Unable to start quiz: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
        binding.studyPlanRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.studyPlanRecyclerView.adapter = adapter
    }

    private fun fetchPlanFromFirestore(planId: String) {
        firestore.collection("studyPlans").document(planId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    try {
                        // Manual deserialization to handle nested Timestamp objects
                        val id = document.id
                        val userId = document.getString("userId") ?: ""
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
                        val tasks = tasksData.mapNotNull { taskData ->
                            if (taskData is Map<*, *>) {
                                try {
                                    val taskMap = taskData as Map<String, *>
                                    val completedAtData = taskMap["completedAt"]
                                    val completedAtTimestamp = if (completedAtData is com.google.firebase.Timestamp) {
                                        completedAtData
                                    } else {
                                        null
                                    }
                                    
                                    MicroTask(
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
                                null
                            }
                        }
                        
                        studyPlan = StudyPlan(
                            id = id,
                            userId = userId,
                            topic = topic,
                            tasks = tasks,
                            createdAt = createdAt,
                            progress = progress
                        )
                        
                        Log.d(TAG, "Fetched plan: Topic=${studyPlan?.topic}, ID=${studyPlan?.id}, Tasks=${studyPlan?.tasks?.size}")
                        setupUI()
                        setupRecyclerView()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error deserializing plan: ${e.message}", e)
                        Toast.makeText(this, "Error loading plan: ${e.message}", Toast.LENGTH_LONG).show()
                        finish()
                    }
                } else {
                    Log.e(TAG, "Plan document not found: $planId")
                    Toast.makeText(this, "Plan not found.", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching plan: ${e.message}", e)
                Toast.makeText(this, "Error loading plan: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
    }

    private fun updateTaskAsCompleted(taskTitle: String) {
        studyPlan?.let { plan ->
            val taskIndex = plan.tasks.indexOfFirst { it.taskTitle == taskTitle }
            if (taskIndex != -1) {
                val updatedTasks = plan.tasks.toMutableList()
                val task = updatedTasks[taskIndex]
                if (!task.isCompleted) {
                    updatedTasks[taskIndex] = task.copy(isCompleted = true, completedAt = Timestamp.now())

                    val completedCount = updatedTasks.count { it.isCompleted }
                    val progress = (completedCount.toDouble() / updatedTasks.size * 100).toInt()

                    studyPlan = plan.copy(tasks = updatedTasks, progress = progress)

                    // Update adapter data so lock state recalculates correctly
                    adapter.updateTasks(studyPlan!!.tasks)

                    updateStudyPlanInFirestore()
                }
            }
        }
    }

    private fun updateTaskAsCompletedById(taskId: String) {
        studyPlan?.let { plan ->
            val taskIndex = plan.tasks.indexOfFirst { it.taskId == taskId }
            if (taskIndex != -1) {
                val updatedTasks = plan.tasks.toMutableList()
                val task = updatedTasks[taskIndex]
                if (!task.isCompleted) {
                    updatedTasks[taskIndex] = task.copy(isCompleted = true, completedAt = Timestamp.now())

                    val completedCount = updatedTasks.count { it.isCompleted }
                    val progress = (completedCount.toDouble() / updatedTasks.size * 100).toInt()

                    studyPlan = plan.copy(tasks = updatedTasks, progress = progress)

                    // Update adapter data so lock state recalculates correctly
                    adapter.updateTasks(studyPlan!!.tasks)

                    updateStudyPlanInFirestore()
                }
            }
        }
    }

    private fun saveStudyPlanToFirestore(onSaved: (() -> Unit)? = null) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "You must be logged in to save a plan.", Toast.LENGTH_SHORT).show()
            return
        }

        studyPlan?.let { plan ->
            Log.d(TAG, "Saving plan: Topic=${plan.topic}, UserId=$userId, Tasks=${plan.tasks.size}")
            
            // Convert tasks to list of maps for proper Firestore serialization
            val tasksAsMaps = plan.tasks.map { task ->
                mapOf(
                    "taskId" to task.taskId,
                    "taskTitle" to task.taskTitle,
                    "description" to task.description,
                    "isCompleted" to task.isCompleted,
                    "completedAt" to task.completedAt,
                    "order" to task.order,
                    "day" to task.day
                )
            }
            
            // Convert plan to map for proper Firestore serialization
            val planData = mapOf(
                "userId" to userId,
                "topic" to plan.topic,
                "tasks" to tasksAsMaps,
                "createdAt" to com.google.firebase.Timestamp.now(),
                "progress" to plan.progress
            )
            
            Log.d(TAG, "Plan data to save: tasks count = ${tasksAsMaps.size}")
            tasksAsMaps.forEachIndexed { index, task ->
                Log.d(TAG, "Task $index in map: ${task["taskTitle"]}")
            }
            
            firestore.collection("studyPlans").add(planData)
                .addOnSuccessListener { documentReference ->
                    val newPlanId = documentReference.id
                    Log.d(TAG, "Plan saved successfully with ID: $newPlanId")
                    studyPlan = plan.copy(id = newPlanId) // Update plan with the new ID
                    Toast.makeText(this, "Plan '${plan.topic}' saved successfully!", Toast.LENGTH_SHORT).show()
                    prepareRagContextForNewPlan(studyPlan!!)
                    binding.savePlanButton.isEnabled = false // Prevent re-saving
                    binding.savePlanButton.text = "Saved"
                    // Invoke callback if provided (e.g., to continue to chat)
                    onSaved?.invoke()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error saving plan: ${e.message}", e)
                    Toast.makeText(this, "Error saving plan: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }
    }

    private fun prepareRagContextForNewPlan(plan: StudyPlan) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ApiClient.instance.prepareRagContext(plan)
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    // Log the error, but don't block the user.
                    // The chat will fail later, but saving the plan is more critical.
                    e.printStackTrace()
                }
            }
        }
    }
    
    private fun updateStudyPlanInFirestore() {
        studyPlan?.let { plan ->
            if (plan.id.isNotEmpty()) {
                firestore.collection("studyPlans").document(plan.id)
                    .set(plan)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Progress saved!", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to save progress: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

}
