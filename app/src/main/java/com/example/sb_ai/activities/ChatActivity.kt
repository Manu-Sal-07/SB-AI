package com.example.sb_ai.activities

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.adapters.ChatAdapter
import com.example.sb_ai.databinding.ActivityChatBinding
import com.example.sb_ai.models.ChatMessage
import com.example.sb_ai.models.Sender
import com.example.sb_ai.models.StudyPlan
import com.example.sb_ai.utils.ApiClient
import com.example.sb_ai.utils.ChatRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private lateinit var chatAdapter: ChatAdapter
    private val messages = mutableListOf<ChatMessage>()
    private var studyPlan: StudyPlan? = null
    private val apiService = ApiClient.instance
    private lateinit var firestore: FirebaseFirestore
    private var sessionId: String = UUID.randomUUID().toString()
    private var ragPrepared: Boolean = false
    
    companion object {
        const val TAG = "ChatActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        val planId = intent.getStringExtra("PLAN_ID")
        val receivedPlan = intent.getParcelableExtra<StudyPlan>("STUDY_PLAN")
        
        if (planId != null && planId.isNotEmpty()) {
            // Fetch plan from Firestore using ID
            Log.d(TAG, "Fetching plan with ID: $planId")
            fetchPlanFromFirestore(planId)
        } else if (receivedPlan != null) {
            // Fallback: use plan passed directly
            studyPlan = receivedPlan
            Log.d(TAG, "Using plan from intent: ${studyPlan?.topic}")
            validateAndInitializeChat()
        } else {
            Log.e(TAG, "No plan ID or StudyPlan object provided")
            Toast.makeText(this, "Error: Study plan not found.", Toast.LENGTH_LONG).show()
            finish()
        }
        Log.d(TAG, "onCreate complete: planId=$planId receivedPlan=${receivedPlan != null}")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume: studyPlan id=${studyPlan?.id} topic=${studyPlan?.topic} messages=${messages.size}")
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
                        
                        Log.d(TAG, "Fetched plan: Topic=${studyPlan?.topic}, ID=${studyPlan?.id}")
                        validateAndInitializeChat()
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

    private fun validateAndInitializeChat() {
        if (studyPlan == null) {
            Log.e(TAG, "StudyPlan is null after fetch")
            Toast.makeText(this, "Error: Study plan not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        
        if (studyPlan!!.id.isEmpty()) {
            Log.e(TAG, "StudyPlan ID is empty")
            Toast.makeText(this, "Please save the plan before starting a chat.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        setupRecyclerView()
        prepareRagContext()

        binding.sendButton.setOnClickListener {
            sendMessage()
        }
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(messages)
        binding.chatRecyclerView.adapter = chatAdapter
        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true
        binding.chatRecyclerView.layoutManager = layoutManager
    }

    private fun prepareRagContext() {
        // This should be called to ensure the backend has the context ready.
        CoroutineScope(Dispatchers.IO).launch {
            try {
                apiService.prepareRagContext(studyPlan!!)
                ragPrepared = true
                withContext(Dispatchers.Main) {
                    addMessage(ChatMessage("Hello! I'm ready to answer questions about your study plan.", Sender.BOT))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ChatActivity, "Error preparing chat: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun sendMessage() {
        val query = binding.messageEditText.text.toString().trim()
        if (query.isEmpty()) return

        val userMessage = ChatMessage(query, Sender.USER)
        addMessage(userMessage)
        binding.messageEditText.text?.clear()

        // Show bot is typing
        val typingMessage = ChatMessage("...", Sender.BOT)
        addMessage(typingMessage)

        // Disable send while waiting for response to avoid concurrent requests
        runOnUiThread {
            binding.sendButton.isEnabled = false
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Ensure RAG context is prepared before sending a user query.
                if (!ragPrepared) {
                    try {
                        val prepResp = apiService.prepareRagContext(studyPlan!!)
                        if (prepResp.isSuccessful) {
                            ragPrepared = true
                            Log.d(TAG, "prepareRagContext succeeded before query")
                        } else {
                            val err = try { prepResp.errorBody()?.string() } catch (_: Exception) { null }
                            Log.e(TAG, "prepareRagContext failed: code=${prepResp.code()} body=$err")
                            withContext(Dispatchers.Main) {
                                // remove typing indicator
                                if (messages.isNotEmpty() && messages.last().sender == Sender.BOT && messages.last().text == "...") {
                                    messages.removeAt(messages.size - 1)
                                    chatAdapter.notifyItemRemoved(messages.size)
                                }
                                addMessage(ChatMessage("Sorry, I couldn't prepare the context for this plan.", Sender.BOT))
                                binding.sendButton.isEnabled = true
                            }
                            return@launch
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "prepareRagContext (sync) failed: ${e.message}")
                        withContext(Dispatchers.Main) {
                            if (messages.isNotEmpty() && messages.last().sender == Sender.BOT && messages.last().text == "...") {
                                messages.removeAt(messages.size - 1)
                                chatAdapter.notifyItemRemoved(messages.size)
                            }
                            addMessage(ChatMessage("Sorry, I couldn't prepare the context for this plan.", Sender.BOT))
                            binding.sendButton.isEnabled = true
                        }
                        return@launch
                    }
                }

                // Build plan context: prefer tasks subcollection ordered by 'order', fallback to tasks array
                var planContext: String? = null
                try {
                    val tasksSnapshot = firestore.collection("studyPlans")
                        .document(studyPlan!!.id)
                        .collection("tasks")
                        .orderBy("order")
                        .get()
                        .await()

                    if (!tasksSnapshot.isEmpty) {
                        val sb = StringBuilder()
                        sb.append("You are the study-plan tutor. Use only the following content to answer:\n")
                        for (doc in tasksSnapshot.documents) {
                            val tTitle = doc.getString("taskTitle") ?: ""
                            val tDesc = doc.getString("description") ?: ""
                            sb.append("Task: ").append(tTitle).append("\n")
                            sb.append("Description: ").append(tDesc).append("\n\n")
                        }
                        planContext = sb.toString()
                    }
                } catch (e: Exception) {
                    Log.d(TAG, "No tasks subcollection or failed to read it, will fallback: ${e.message}")
                }

                if (planContext.isNullOrEmpty()) {
                    // Fallback to tasks array in studyPlan
                    val sb = StringBuilder()
                    sb.append("You are the study-plan tutor. Use only the following content to answer:\n")
                    studyPlan?.tasks?.forEach { t ->
                        sb.append("Task: ").append(t.taskTitle).append("\n")
                        sb.append("Description: ").append(t.description).append("\n\n")
                    }
                    planContext = sb.toString()
                }

                val request = ChatRequest(planId = studyPlan!!.id, query = query, planContext = planContext)

                // Retry the chat call once more if it fails (transient server error)
                var attempt = 0
                var chatResp: retrofit2.Response<com.example.sb_ai.utils.ChatResponse>? = null
                while (attempt < 2) {
                    try {
                        chatResp = apiService.getChatResponse(request)
                        if (chatResp.isSuccessful) break
                        else {
                            val err = try { chatResp.errorBody()?.string() } catch (_: Exception) { null }
                            Log.w(TAG, "chat attempt=$attempt failed: code=${chatResp.code()} body=$err")
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "chat attempt=$attempt exception: ${e.message}")
                    }
                    attempt++
                    kotlinx.coroutines.delay(500L * attempt)
                }

                withContext(Dispatchers.Main) {
                    // Remove typing indicator safely
                    if (messages.isNotEmpty() && messages.last().sender == Sender.BOT && messages.last().text == "...") {
                        messages.removeAt(messages.size - 1)
                        chatAdapter.notifyItemRemoved(messages.size)
                    }

                    if (chatResp != null && chatResp.isSuccessful && chatResp.body() != null) {
                        val botText = chatResp.body()!!.answer ?: "No answer received."
                        Log.d(TAG, "Chat response OK, text=${botText.take(120)}")
                        val botResponse = ChatMessage(botText, Sender.BOT)
                        addMessage(botResponse)
                        saveMessageToFirestore(userMessage)
                        saveMessageToFirestore(botResponse)
                    } else {
                        // Log error body for easier debugging
                        try {
                            val err = chatResp?.errorBody()?.string()
                            Log.e(TAG, "Chat API error final: code=${chatResp?.code()} body=$err")
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to read errorBody: ${e.message}")
                        }
                        addMessage(ChatMessage("Sorry, I encountered an error.", Sender.BOT))
                    }

                    binding.sendButton.isEnabled = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (messages.isNotEmpty() && messages.last().sender == Sender.BOT && messages.last().text == "...") {
                        messages.removeAt(messages.size - 1)
                        chatAdapter.notifyItemRemoved(messages.size)
                    }
                    Log.e(TAG, "sendMessage failed", e)
                    addMessage(ChatMessage("Sorry, I couldn't connect to the server.", Sender.BOT))
                }
            }
        }
    }

    private fun addMessage(message: ChatMessage) {
        messages.add(message)
        chatAdapter.notifyItemInserted(messages.size - 1)
        binding.chatRecyclerView.scrollToPosition(messages.size - 1)
    }

    private fun saveMessageToFirestore(message: ChatMessage) {
        val sessionRef = firestore.collection("studyPlans").document(studyPlan!!.id)
            .collection("chatSessions").document(sessionId)

        sessionRef.collection("messages").add(message)
        sessionRef.set(mapOf("lastUpdated" to com.google.firebase.Timestamp.now()), com.google.firebase.firestore.SetOptions.merge())
    }
}
