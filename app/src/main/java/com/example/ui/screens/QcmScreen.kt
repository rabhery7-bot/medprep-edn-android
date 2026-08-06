package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QcmItem
import com.example.ui.components.LockedProOverlay
import com.example.ui.components.ProBadge
import com.example.ui.components.RangBadge
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenContainer
import com.example.ui.theme.ProGold
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedContainer
import com.example.ui.viewmodel.QcmViewModel

@Composable
fun QcmScreen(
    viewModel: QcmViewModel,
    isPro: Boolean,
    onOpenPaywall: () -> Unit
) {
    val qcms by viewModel.filteredQcms.collectAsState()
    val selectedSpecialty by viewModel.selectedSpecialty.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedOptions by viewModel.selectedOptionIndices.collectAsState()

    val specialties = listOf("Toutes", "Cardiologie", "Rhumatologie", "Pneumologie", "Neurologie", "Endocrinologie", "Pédiatrie")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Rechercher un Item EDN ou QCM...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Specialty Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(specialties) { spec ->
                val isSelected = spec == selectedSpecialty
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable { viewModel.selectSpecialty(spec) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = spec,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (qcms.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aucun QCM trouvé pour cette recherche.",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(qcms) { qcmItem ->
                    QcmCard(
                        qcmItem = qcmItem,
                        isProUser = isPro,
                        selectedOptions = selectedOptions,
                        onOptionToggle = { idx -> viewModel.toggleOptionSelection(idx) },
                        onValidate = { viewModel.validateAnswer(qcmItem) },
                        onBookmarkToggle = { viewModel.toggleBookmark(qcmItem.id) },
                        onOpenPaywall = onOpenPaywall
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun QcmCard(
    qcmItem: QcmItem,
    isProUser: Boolean,
    selectedOptions: Set<Int>,
    onOptionToggle: (Int) -> Unit,
    onValidate: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onOpenPaywall: () -> Unit
) {
    val isLocked = qcmItem.isProOnly && !isProUser
    val optionsList = qcmItem.optionsJson.split("|")
    val correctIndices = qcmItem.correctIndicesCsv.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .toSet()

    val labels = listOf("A", "B", "C", "D", "E")

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = qcmItem.itemCode,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    RangBadge(rang = qcmItem.rang)

                    if (qcmItem.isProOnly) {
                        Spacer(modifier = Modifier.width(6.dp))
                        ProBadge(text = "PRO")
                    }
                }

                IconButton(onClick = onBookmarkToggle) {
                    Icon(
                        imageVector = if (qcmItem.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Favori",
                        tint = if (qcmItem.isBookmarked) ProGold else Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Title & Specialty
            Text(
                text = qcmItem.title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = qcmItem.specialty,
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Question Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                    .padding(12.dp)
            ) {
                Text(
                    text = qcmItem.question,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isLocked) {
                LockedProOverlay(
                    onUnlockClick = onOpenPaywall,
                    title = "Ce dossier EDN exige l'abonnement MedPrep PRO"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenPaywall,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Débloquer tous les QCMs PRO", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            } else {
                // Options List
                optionsList.forEachIndexed { index, optionText ->
                    val label = labels.getOrElse(index) { "$index" }
                    val isChecked = selectedOptions.contains(index)
                    val isAnswered = qcmItem.isAnswered
                    val isCorrectOption = correctIndices.contains(index)

                    val optionBg = when {
                        !isAnswered && isChecked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        isAnswered && isCorrectOption -> CorrectGreenContainer
                        isAnswered && isChecked && !isCorrectOption -> WrongRedContainer
                        else -> MaterialTheme.colorScheme.surface
                    }

                    val borderColor = when {
                        !isAnswered && isChecked -> MaterialTheme.colorScheme.primary
                        isAnswered && isCorrectOption -> CorrectGreen
                        isAnswered && isChecked && !isCorrectOption -> WrongRed
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(optionBg)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isAnswered) { onOptionToggle(index) }
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isAnswered && isCorrectOption -> CorrectGreen
                                            isAnswered && isChecked && !isCorrectOption -> WrongRed
                                            isChecked -> MaterialTheme.colorScheme.primary
                                            else -> Color.Gray.copy(alpha = 0.2f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isChecked || (isAnswered && isCorrectOption)) Color.White else Color.DarkGray
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = optionText,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (isAnswered) {
                                if (isCorrectOption) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Exact",
                                        tint = CorrectGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (isChecked) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Inexact",
                                        tint = WrongRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!qcmItem.isAnswered) {
                    Button(
                        onClick = onValidate,
                        enabled = selectedOptions.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Valider ma réponse",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    // Answer Explanation Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (qcmItem.isCorrect) CorrectGreenContainer else WrongRedContainer
                            )
                            .border(
                                1.dp,
                                if (qcmItem.isCorrect) CorrectGreen else WrongRed,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (qcmItem.isCorrect) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = if (qcmItem.isCorrect) CorrectGreen else WrongRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (qcmItem.isCorrect) "Résultat : Excellent ! Réponse exacte." else "Résultat : Inexact. Explication détaillée ci-dessous :",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (qcmItem.isCorrect) CorrectGreen else WrongRed
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = qcmItem.explanation,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = Color.DarkGray
                            )
                        }
                    }
                }
            }
        }
    }
}
