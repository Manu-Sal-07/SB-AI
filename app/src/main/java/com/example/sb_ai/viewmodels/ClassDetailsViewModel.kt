package com.example.sb_ai.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sb_ai.models.Student
import com.example.sb_ai.repositories.FirestoreRepository
import kotlinx.coroutines.launch

class ClassDetailsViewModel : ViewModel() {

    private val repository = FirestoreRepository()

    private val _students = MutableLiveData<List<Student>>()
    val students: LiveData<List<Student>> = _students

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    fun fetchStudentsForClass(classId: String) {
        viewModelScope.launch {
            val result = repository.getStudentsForClass(classId)
            result.onSuccess {
                _students.value = it
            }.onFailure {
                _error.value = "Failed to fetch students: ${it.message}"
            }
        }
    }
}
