package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.SubscriptionPlan
import com.example.ui.components.PaywallBottomSheet
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.EcosScreen
import com.example.ui.screens.FichesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PaywallScreen
import com.example.ui.screens.QcmScreen
import com.example.ui.theme.MedPrepTheme
import com.example.ui.theme.ProGold
import com.example.ui.viewmodel.AiTutorViewModel
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.EcosViewModel
import com.example.ui.viewmodel.FichesViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.QcmViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MedPrepTheme {
                MedPrepApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedPrepApp(
    mainViewModel: MainViewModel = viewModel(),
    qcmViewModel: QcmViewModel = viewModel(),
    ecosViewModel: EcosViewModel = viewModel(),
    fichesViewModel: FichesViewModel = viewModel(),
    aiTutorViewModel: AiTutorViewModel = viewModel()
) {
    val currentTab by mainViewModel.currentTab.collectAsState()
    val userStats by mainViewModel.userStats.collectAsState()
    val showPaywallSheet by mainViewModel.showPaywallSheet.collectAsState()

    val isPro = userStats?.isProUser == true
    val planName = userStats?.currentPlan ?: "FREE"

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                val navItems = listOf(
                    NavItemData("Accueil", Icons.Default.Home, AppTab.HOME),
                    NavItemData("QCMs", Icons.Default.Quiz, AppTab.QCM),
                    NavItemData("ECOS", Icons.Default.MedicalServices, AppTab.ECOS),
                    NavItemData("Fiches", Icons.Default.MenuBook, AppTab.FICHES),
                    NavItemData("Tuteur IA", Icons.Default.AutoAwesome, AppTab.AI_TUTOR),
                    NavItemData("Pass PRO", Icons.Default.Star, AppTab.PAYWALL)
                )

                navItems.forEach { item ->
                    val isSelected = currentTab == item.tab

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { mainViewModel.selectTab(item.tab) },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (item.tab == AppTab.PAYWALL) ProGold else if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        label = {
                            Text(
                                text = item.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (item.tab == AppTab.PAYWALL) ProGold else if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.HOME -> HomeScreen(
                    userStats = userStats,
                    isPro = isPro,
                    onNavigateTab = { tab -> mainViewModel.selectTab(tab) },
                    onOpenPaywall = { mainViewModel.setPaywallVisible(true) }
                )
                AppTab.QCM -> QcmScreen(
                    viewModel = qcmViewModel,
                    isPro = isPro,
                    onOpenPaywall = { mainViewModel.setPaywallVisible(true) }
                )
                AppTab.ECOS -> EcosScreen(
                    viewModel = ecosViewModel,
                    isPro = isPro,
                    onOpenPaywall = { mainViewModel.setPaywallVisible(true) }
                )
                AppTab.FICHES -> FichesScreen(
                    viewModel = fichesViewModel,
                    isPro = isPro,
                    onOpenPaywall = { mainViewModel.setPaywallVisible(true) }
                )
                AppTab.AI_TUTOR -> AiTutorScreen(
                    viewModel = aiTutorViewModel,
                    isPro = isPro,
                    onOpenPaywall = { mainViewModel.setPaywallVisible(true) }
                )
                AppTab.PAYWALL -> PaywallScreen(
                    isPro = isPro,
                    currentPlanName = planName,
                    onActivatePlan = { plan -> mainViewModel.toggleSubscriptionSimulation(true, plan) },
                    onDeactivate = { mainViewModel.toggleSubscriptionSimulation(false, SubscriptionPlan.FREE) }
                )
            }
        }

        if (showPaywallSheet) {
            PaywallBottomSheet(
                sheetState = sheetState,
                isCurrentlyPro = isPro,
                onDismiss = { mainViewModel.setPaywallVisible(false) },
                onActivatePlan = { plan -> mainViewModel.toggleSubscriptionSimulation(true, plan) },
                onDeactivate = { mainViewModel.toggleSubscriptionSimulation(false, SubscriptionPlan.FREE) }
            )
        }
    }
}

private data class NavItemData(
    val label: String,
    val icon: ImageVector,
    val tab: AppTab
)
