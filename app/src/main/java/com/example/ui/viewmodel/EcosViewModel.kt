package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.EcosChecklistItem
import com.example.data.model.EcosStation
import com.example.data.repository.MedRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EcosViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = MedRepository(db.medDao())

    val allEcos: StateFlow<List<EcosStation>> = repository.allEcos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _activeStation = MutableStateFlow<EcosStation?>(null)
    val activeStation: StateFlow<EcosStation?> = _activeStation.asStateFlow()

    private val _timerSeconds = MutableStateFlow(420) // 7 minutes
    val timerSeconds: StateFlow<Int> = _timerSeconds.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private val _checklists = MutableStateFlow<List<EcosChecklistItem>>(emptyList())
    val checklists: StateFlow<List<EcosChecklistItem>> = _checklists.asStateFlow()

    private var timerJob: Job? = null

    fun selectStation(station: EcosStation) {
        _activeStation.value = station
        _timerSeconds.value = station.timeMinutes * 60
        _isTimerRunning.value = false
        timerJob?.cancel()

        // Parse checklist items
        val parsed = station.checklistJson.split("|").mapIndexed { idx, label ->
            EcosChecklistItem(id = idx, label = label, maxPoints = 3, awardedPoints = 0)
        }
        _checklists.value = parsed
    }

    fun startTimer() {
        if (_isTimerRunning.value) return
        _isTimerRunning.value = true
        timerJob = viewModelScope.launch {
            while (_timerSeconds.value > 0 && _isTimerRunning.value) {
                delay(1000)
                _timerSeconds.value -= 1
            }
            if (_timerSeconds.value <= 0) {
                _isTimerRunning.value = false
            }
        }
    }

    fun pauseTimer() {
        _isTimerRunning.value = false
        timerJob?.cancel()
    }

    fun toggleChecklistItem(itemId: Int) {
        val current = _checklists.value.map { item ->
            if (item.id == itemId) {
                val newPoints = if (item.awardedPoints == 0) item.maxPoints else 0
                item.copy(awardedPoints = newPoints)
            } else item
        }
        _checklists.value = current
    }

    fun calculateAndSaveScore() {
        val station = _activeStation.value ?: return
        val totalScore = _checklists.value.sumOf { it.awardedPoints }
        viewModelScope.launch {
            repository.completeEcosStation(station.id, totalScore)
            _activeStation.value = station.copy(userScore = totalScore, isCompleted = true)
        }
    }
}
