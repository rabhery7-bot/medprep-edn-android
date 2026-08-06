package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.QcmItem
import com.example.data.repository.MedRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QcmViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = MedRepository(db.medDao())

    val allQcms: StateFlow<List<QcmItem>> = repository.allQcms.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _selectedSpecialty = MutableStateFlow("Toutes")
    val selectedSpecialty: StateFlow<String> = _selectedSpecialty.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedOptionIndices = MutableStateFlow<Set<Int>>(emptySet())
    val selectedOptionIndices: StateFlow<Set<Int>> = _selectedOptionIndices.asStateFlow()

    val filteredQcms: StateFlow<List<QcmItem>> = combine(
        allQcms,
        selectedSpecialty,
        searchQuery
    ) { qcms, specialty, query ->
        qcms.filter { item ->
            val matchSpecialty = (specialty == "Toutes" || item.specialty.contains(specialty, ignoreCase = true))
            val matchQuery = query.isBlank() || item.title.contains(query, ignoreCase = true) || item.itemCode.contains(query, ignoreCase = true) || item.question.contains(query, ignoreCase = true)
            matchSpecialty && matchQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun selectSpecialty(specialty: String) {
        _selectedSpecialty.value = specialty
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleOptionSelection(index: Int) {
        val current = _selectedOptionIndices.value.toMutableSet()
        if (current.contains(index)) {
            current.remove(index)
        } else {
            current.add(index)
        }
        _selectedOptionIndices.value = current
    }

    fun clearSelections() {
        _selectedOptionIndices.value = emptySet()
    }

    fun validateAnswer(qcmItem: QcmItem) {
        val selected = _selectedOptionIndices.value
        val correctIndices = qcmItem.correctIndicesCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

        val isCorrect = selected == correctIndices
        val selectedCsv = selected.joinToString(",")

        viewModelScope.launch {
            repository.updateQcmAnswer(qcmItem.id, selectedCsv, isCorrect)
        }
    }

    fun toggleBookmark(qcmId: String) {
        viewModelScope.launch {
            repository.toggleQcmBookmark(qcmId)
        }
    }
}
