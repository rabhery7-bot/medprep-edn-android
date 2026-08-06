package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSender
import com.example.data.repository.MedRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AiTutorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = MedRepository(db.medDao())

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = ChatSender.AI,
                message = "Bonjour ! Je suis votre Tuteur IA Médical certifié EDN. Posez-moi vos questions cliniques, demandez une explication de physiopathologie, ou demandez un cas clinique interactif !"
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun sendMessage(userText: String, contextItem: String = "") {
        if (userText.isBlank() || _isLoading.value) return

        val userMsg = ChatMessage(sender = ChatSender.USER, message = userText)
        _messages.value = _messages.value + userMsg
        _isLoading.value = true

        viewModelScope.launch {
            val response = repository.queryGeminiTutor(userText, contextItem)
            val aiMsg = ChatMessage(sender = ChatSender.AI, message = response)
            _messages.value = _messages.value + aiMsg
            _isLoading.value = false
        }
    }

    fun sendQuickPrompt(prompt: String) {
        sendMessage(prompt)
    }

    fun clearChat() {
        _messages.value = listOf(
            ChatMessage(
                sender = ChatSender.AI,
                message = "Discussion réinitialisée. Comment puis-je vous aider pour vos révisions ?"
            )
        )
    }
}
