package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SubscriptionPlan(val title: String, val price: String, val duration: String, val savings: String?) {
    FREE("Offre Découverte", "0,00 €", "Accès Limité", null),
    MONTHLY("Pass Mensuel PRO", "9,99 €", "/ mois", "Sans engagement"),
    YEARLY("Pass Annuel PRO", "59,99 €", "/ an", "Économisez 50%"),
    LIFETIME("Pass Intégral EDN", "129,99 €", "Accès à vie", "Meilleure offre")
}

data class QcmOption(
    val index: Int,
    val label: String, // "A", "B", "C", "D", "E"
    val text: String
)

@Entity(tableName = "qcm_items")
data class QcmItem(
    @PrimaryKey val id: String,
    val itemCode: String, // e.g. "Item 228"
    val title: String, // e.g. "Lombalgie aiguë et chronique"
    val specialty: String, // "Rhumatologie", "Cardiologie", etc.
    val question: String,
    val optionsJson: String, // Pipe or JSON delimited options
    val correctIndicesCsv: String, // e.g. "0,2,3" for A, C, D
    val explanation: String,
    val rang: String, // "Rang A" or "Rang B"
    val isProOnly: Boolean = false,
    val isBookmarked: Boolean = false,
    val userLastAnswerCsv: String = "", // e.g. "0,1"
    val isAnswered: Boolean = false,
    val isCorrect: Boolean = false
)

@Entity(tableName = "ecos_stations")
data class EcosStation(
    @PrimaryKey val id: String,
    val title: String,
    val specialty: String,
    val timeMinutes: Int = 7,
    val clinicalVignette: String,
    val patientRoleInfo: String,
    val checklistJson: String, // List of criteria with points
    val maxScore: Int = 20,
    val userScore: Int = 0,
    val isCompleted: Boolean = false,
    val isProOnly: Boolean = true
)

@Entity(tableName = "fiche_items")
data class FicheRevision(
    @PrimaryKey val id: String,
    val itemCode: String, // "Item 330"
    val title: String, // "Purpuras chez l'adulte et l'enfant"
    val specialty: String, // "Hématologie"
    val rangAContent: String, // Key points Rang A
    val rangBContent: String, // Key points Rang B
    val keyTakeawaysJson: String, // High yield bullet points
    val treatment1stLine: String,
    val isProOnly: Boolean = false,
    val isBookmarked: Boolean = false
)

@Entity(tableName = "user_stats")
data class UserStats(
    @PrimaryKey val id: Int = 1,
    val totalQcmAnswered: Int = 24,
    val totalCorrect: Int = 18,
    val streakDays: Int = 5,
    val isProUser: Boolean = false,
    val currentPlan: String = SubscriptionPlan.FREE.name,
    val daysUntilExam: Int = 142
)

data class EcosChecklistItem(
    val id: Int,
    val label: String,
    val maxPoints: Int,
    var awardedPoints: Int = 0
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: ChatSender,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isClinicalCase: Boolean = false
)

enum class ChatSender { USER, AI }
