package com.example.sb_ai.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.sb_ai.R
import com.example.sb_ai.activities.LoginActivity
import com.example.sb_ai.databinding.FragmentDashboardBinding
import com.google.firebase.auth.FirebaseAuth

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()

        val currentUser = auth.currentUser
        currentUser?.let {
            binding.welcomeTextView.text = "Welcome, Student!"
        }

        binding.aiStudyPlanButton.setOnClickListener {
            findNavController().navigate(R.id.navigation_study_plan)
        }

        binding.mySavedPlansButton.setOnClickListener {
            // TODO: Navigate to SavedPlansFragment when created
            // findNavController().navigate(R.id.navigation_saved_plans)
        }

        binding.pomodoroFocusButton.setOnClickListener {
            // TODO: Navigate to PomodoroFragment when created
            // findNavController().navigate(R.id.navigation_pomodoro)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}