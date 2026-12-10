package com.boosmap.controlviajes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.boosmap.controlviajes.ui.BoosterViewModel
import com.boosmap.controlviajes.ui.screens.AjustesScreen
import com.boosmap.controlviajes.ui.screens.EstadisticasScreen
import com.boosmap.controlviajes.ui.screens.InicioScreen
import com.boosmap.controlviajes.ui.screens.RutasScreen
import com.boosmap.controlviajes.ui.theme.AccentBrand
import com.boosmap.controlviajes.ui.theme.AccentSoft
import com.boosmap.controlviajes.ui.theme.BoosterTheme
import com.boosmap.controlviajes.ui.theme.BorderSubtle
import com.boosmap.controlviajes.ui.theme.CardWhite
import com.boosmap.controlviajes.ui.theme.SlateDark
import com.boosmap.controlviajes.ui.theme.SurfaceBg
import com.boosmap.controlviajes.ui.theme.TextMuted
import com.boosmap.controlviajes.ui.theme.TextPrimary

private enum class DestinoNav(
    val route: String,
    val label: String,
    val title: String,
    val icon: ImageVector
) {
    INICIO("inicio", "Inicio", "Booster Viajes", Icons.Default.Home),
    RUTAS("rutas", "Rutas", "Rutas y Tarifas", Icons.Default.Route),
    ESTADISTICAS("estadisticas", "Estadísticas", "Estadísticas", Icons.Default.BarChart),
    AJUSTES("ajustes", "Ajustes", "Ajustes y Respaldo", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as BoosterApp
        setContent {
            BoosterTheme {
                val viewModel: BoosterViewModel = viewModel(
                    factory = BoosterViewModel.Factory(app.repository)
                )
                BoosterMainScaffold(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoosterMainScaffold(viewModel: BoosterViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DestinoNav.INICIO.route
    val currentDestino = DestinoNav.entries.find { it.route == currentRoute } ?: DestinoNav.INICIO

    fun navegarA(destino: DestinoNav) {
        navController.navigate(destino.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = SurfaceBg,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = currentDestino.title,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CardWhite,
                        titleContentColor = TextPrimary
                    )
                )
                HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SlateDark,
                    contentColor = Color.White,
                    actionColor = Color(0xFFFFB4AB)
                )
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                NavigationBar(
                    containerColor = CardWhite,
                    tonalElevation = 0.dp
                ) {
                    DestinoNav.entries.forEach { destino ->
                        val selected = currentRoute == destino.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navegarA(destino) },
                            icon = { Icon(destino.icon, contentDescription = destino.label) },
                            label = {
                                Text(
                                    text = destino.label,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentBrand,
                                selectedTextColor = TextPrimary,
                                indicatorColor = AccentSoft,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DestinoNav.INICIO.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(DestinoNav.INICIO.route) {
                InicioScreen(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    onIrARutas = { navegarA(DestinoNav.RUTAS) },
                    onIrAAjustes = { navegarA(DestinoNav.AJUSTES) }
                )
            }
            composable(DestinoNav.RUTAS.route) {
                RutasScreen(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState
                )
            }
            composable(DestinoNav.ESTADISTICAS.route) {
                EstadisticasScreen(viewModel = viewModel)
            }
            composable(DestinoNav.AJUSTES.route) {
                AjustesScreen(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }
}
