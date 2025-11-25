package com.example.sb_ai.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sb_ai.models.StudyPlan
import com.example.sb_ai.repositories.FirestoreRepository
import com.example.sb_ai.utils.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class StudyPlanViewModel : ViewModel() {

    private val repository = FirestoreRepository()
    private val apiService = ApiClient.instance

    private val _saveResult = MutableLiveData<Result<String>>()
    val saveResult: LiveData<Result<String>> = _saveResult

    private val _updateResult = MutableLiveData<Result<Unit>>()
    val updateResult: LiveData<Result<Unit>> = _updateResult

    fun saveStudyPlan(studyPlan: StudyPlan) {
        viewModelScope.launch {
            val result = repository.saveStudyPlan(studyPlan)
            _saveResult.value = result
            result.onSuccess { newPlanId ->
                prepareRagContext(studyPlan.copy(id = newPlanId))
            }
        }
    }

    fun updateStudyPlan(studyPlan: StudyPlan) {
        viewModelScope.launch {
            val result = repository.updateStudyPlan(studyPlan)
            _updateResult.value = result
        }
    }

    private fun prepareRagContext(plan: StudyPlan) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                apiService.prepareRagContext(plan)
            } catch (e: Exception) {
                // Log error, but don't notify user as it's a background task
                e.printStackTrace()
            }
        }
    }
}
