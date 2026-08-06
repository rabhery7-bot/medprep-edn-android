package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.FicheRevision
import com.example.data.repository.MedRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FichesViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = MedRepository(db.medDao())

    val allFiches: StateFlow<List<FicheRevision>> = repository.allFiches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSpecialty = MutableStateFlow("Toutes")
    val selectedSpecialty: StateFlow<String> = _selectedSpecialty.asStateFlow()

    val filteredFiches: StateFlow<List<FicheRevision>> = combine(
        allFiches,
        searchQuery,
        selectedSpecialty
    ) { fiches, query, specialty ->
        fiches.filter { item ->
            val matchSpecialty = (specialty == "Toutes" || item.specialty.contains(specialty, ignoreCase = true))
            val matchQuery = query.isBlank() || item.title.contains(query, ignoreCase = true) || item.itemCode.contains(query, ignoreCase = true)
            matchSpecialty && matchQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSpecialty(specialty: String) {
        _selectedSpecialty.value = specialty
    }

    fun toggleBookmark(ficheId: String) {
        viewModelScope.launch {
            repository.toggleFicheBookmark(ficheId)
        }
    }
}
