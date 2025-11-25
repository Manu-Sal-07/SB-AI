package com.example.sb_ai.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sb_ai.models.Class
import com.example.sb_ai.repositories.FirestoreRepository
import kotlinx.coroutines.launch

class ClassListViewModel : ViewModel() {

    private val repository = FirestoreRepository()

    private val _classes = MutableLiveData<List<Class>>()
    val classes: LiveData<List<Class>> = _classes

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    fun fetchTeacherClasses() {
        viewModelScope.launch {
            val result = repository.getTeacherClasses()
            result.onSuccess {
                _classes.value = it
            }.onFailure {
                _error.value = "Failed to fetch classes: ${it.message}"
            }
        }
    }
}
