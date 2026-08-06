package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserStats
import com.example.data.repository.MedRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val title: String) {
    HOME("Accueil"),
    QCM("QCMs & Dossiers"),
    ECOS("ECOS Cliniques"),
    FICHES("Fiches EDN"),
    AI_TUTOR("Tuteur IA"),
    PAYWALL("Pass Premium")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = MedRepository(db.medDao())

    val userStats: StateFlow<UserStats?> = repository.userStats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _showPaywallSheet = MutableStateFlow(false)
    val showPaywallSheet: StateFlow<Boolean> = _showPaywallSheet.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDatabaseIfEmpty()
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun setPaywallVisible(visible: Boolean) {
        _showPaywallSheet.value = visible
    }

    fun toggleSubscriptionSimulation(toPro: Boolean, plan: SubscriptionPlan = SubscriptionPlan.YEARLY) {
        viewModelScope.launch {
            repository.updateUserSubscription(toPro, plan)
            _showPaywallSheet.value = false
        }
    }
}
