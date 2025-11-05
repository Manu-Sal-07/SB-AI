package com.example.sb_ai.activities

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.sb_ai.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StudyPlanDisplayActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var studyPlanContent: String? = null
    private var studyTopic: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_study_plan_display)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        Log.d("StudyPlanDisplayActivity", "onCreate: Activity created and layout set.")

        studyPlanContent = intent.getStringExtra("STUDY_PLAN_CONTENT")
        studyTopic = intent.getStringExtra("STUDY_TOPIC")

        val savePlanButton = findViewById<Button>(R.id.savePlanButton)

        if (studyPlanContent != null && studyTopic != null) {
            Log.d("StudyPlanDisplayActivity", "Content received, calling displayStudyPlan.")
            try {
                displayStudyPlan(studyPlanContent!!)
                savePlanButton.visibility = View.VISIBLE // Show the save button
            } catch (e: Exception) {
                Log.e("StudyPlanDisplayActivity", "An exception occurred while displaying the plan.", e)
            }
        } else {
            Log.e("StudyPlanDisplayActivity", "Error: studyPlanContent or studyTopic was null.")
            savePlanButton.visibility = View.GONE
        }

        savePlanButton.setOnClickListener {
            if (auth.currentUser != null) {
                saveStudyPlanToFirestore()
            } else {
                Toast.makeText(this, "You must be logged in to save a plan.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveStudyPlanToFirestore() {
        val userId = auth.currentUser!!.uid
        val planTopic = studyTopic ?: "Untitled Plan"
        val planContent = studyPlanContent ?: return

        val planData = hashMapOf(
            "userId" to userId,
            "topic" to planTopic,
            "content" to planContent,
            "timestamp" to System.currentTimeMillis()
        )

        firestore.collection("studyPlans").add(planData)
            .addOnSuccessListener {
                Log.d("StudyPlanDisplayActivity", "Study plan saved successfully to Firestore!")
                Toast.makeText(this, "Plan for '$planTopic' saved!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Log.e("StudyPlanDisplayActivity", "Error saving study plan", it)
                Toast.makeText(this, "Error: Could not save plan.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun displayStudyPlan(content: String) {
        Log.d("StudyPlanDisplayActivity", "displayStudyPlan: Function has been entered.")
        val inflater = LayoutInflater.from(this)
        val mainTitleTextView = findViewById<TextView>(R.id.mainTitleTextView)
        val studyPlanContentLayout = findViewById<LinearLayout>(R.id.studyPlanContentLayout)

        if (mainTitleTextView == null || studyPlanContentLayout == null) {
            Log.e("StudyPlanDisplayActivity", "Critical layout views not found!")
            return
        }

        studyPlanContentLayout.removeAllViews()

        var currentContentLayout: LinearLayout? = null
        val sectionHeadingRegex = Regex("""^#{2,}\s*""")

        val lines = content.split("\n")
        var isFirstHeadingFound = false

        lines.forEach { line ->
            val trimmedLine = line.trim()
            if (trimmedLine.isEmpty()) return@forEach

            if (!isFirstHeadingFound && trimmedLine.startsWith("#")) {
                mainTitleTextView.text = trimmedLine.replace(Regex("""^#+\s*"""), "") // Best practice: raw string
                mainTitleTextView.visibility = View.VISIBLE
                isFirstHeadingFound = true
                Log.d("StudyPlanDisplayActivity", "Main title set to: '${mainTitleTextView.text}'")
                return@forEach
            }

            if (isFirstHeadingFound) {
                // THE BEST FIX IS THIS ONE-LINE CHANGE:
                if (sectionHeadingRegex.containsMatchIn(trimmedLine)) {
                    // This is a section heading, so create a new card.
                    val cardView = inflater.inflate(R.layout.item_expandable_card, studyPlanContentLayout, false) as CardView
                    val headerTextView = cardView.findViewById<TextView>(R.id.cardHeader)
                    val contentLayout = cardView.findViewById<LinearLayout>(R.id.cardContentLayout)

                    headerTextView.text = trimmedLine.replace(sectionHeadingRegex, "")
                    currentContentLayout = contentLayout
                    studyPlanContentLayout.addView(cardView)
                    Log.d("StudyPlanDisplayActivity", "Created card with header: '${headerTextView.text}'")

                    cardView.setOnClickListener {
                        contentLayout.visibility = if (contentLayout.visibility == View.GONE) View.VISIBLE else View.GONE
                    }
                } else if (currentContentLayout != null && trimmedLine != "---") {
                    val textView = TextView(this).apply {
                        text = trimmedLine.replace(Regex("""^[*\-]+\s*"""), "• ") // Best practice: raw string
                                          .replace(Regex("""\*\*(.*?)\*\*"""), "$1") // Best practice: raw string
                        setPadding(16, 8, 16, 8)
                        textSize = 16f
                    }
                    currentContentLayout?.addView(textView)
                } else {
                    Log.d("StudyPlanDisplayActivity", "Ignoring line (not a heading or content for a card): '$trimmedLine'")
                }
            }
        }
        Log.d("StudyPlanDisplayActivity", "displayStudyPlan: Function finished processing.")
    }
}
