package com.example.sb_ai.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sb_ai.adapters.MarksAdapter
import com.example.sb_ai.databinding.FragmentMarksBinding
import com.example.sb_ai.models.Assessment
import com.example.sb_ai.models.Subject

class MarksFragment : Fragment() {

    private var _binding: FragmentMarksBinding? = null
    private val binding get() = _binding!!

    private lateinit var marksAdapter: MarksAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMarksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupStaticData()
    }

    private fun setupRecyclerView() {
        marksAdapter = MarksAdapter(emptyList()) // Initialize with empty list
        binding.marksRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = marksAdapter
        }
    }

    private fun setupStaticData() {
        val mathAssessments = listOf(
            Assessment("ASSIGNMENT", 90),
            Assessment("QUIZ", 80),
            Assessment("MIDTERM", 85)
        )
        val physicsAssessments = listOf(
            Assessment("ASSIGNMENT", 75),
            Assessment("QUIZ", 70),
            Assessment("MIDTERM", 72)
        )
        val chemistryAssessments = listOf(
            Assessment("ASSIGNMENT", 88),
            Assessment("QUIZ", 92),
            Assessment("MIDTERM", 85)
        )
        val biologyAssessments = listOf(
            Assessment("ASSIGNMENT", 78),
            Assessment("QUIZ", 81),
            Assessment("MIDTERM", 79)
        )

        val subjects = listOf(
            Subject("Mathematics 101", "MATH101", "A", mathAssessments, "Rank: 3/50"),
            Subject("Physics 101", "PHY101", "B", physicsAssessments, "Rank: 15/50"),
            Subject("Chemistry 101", "CHEM101", "A", chemistryAssessments, "Rank: 5/50"),
            Subject("Biology 101", "BIO101", "B", biologyAssessments, "Rank: 12/50")
        )

        marksAdapter.subjects = subjects
        marksAdapter.notifyDataSetChanged()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}