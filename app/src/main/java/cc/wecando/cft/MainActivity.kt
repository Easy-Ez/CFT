package cc.wecando.cft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cc.wecando.cft.data.db.AppDatabase
import cc.wecando.cft.data.repository.HistoryRepository
import cc.wecando.cft.data.repository.SettingsRepository
import cc.wecando.cft.model.TestScale
import cc.wecando.cft.ui.navigation.Screen
import cc.wecando.cft.ui.screens.history.HistoryDetailScreen
import cc.wecando.cft.ui.screens.history.HistoryScreen
import cc.wecando.cft.ui.screens.settings.SettingsScreen
import cc.wecando.cft.ui.screens.test.TestScreen
import cc.wecando.cft.ui.theme.CFTTheme
import cc.wecando.cft.viewmodel.SettingsViewModel
import cc.wecando.cft.viewmodel.SettingsViewModelFactory
import cc.wecando.cft.viewmodel.HistoryViewModel
import cc.wecando.cft.viewmodel.HistoryViewModelFactory
import cc.wecando.cft.viewmodel.TestRunState
import cc.wecando.cft.viewmodel.TestViewModel
import cc.wecando.cft.viewmodel.TestViewModelFactory

class MainActivity : ComponentActivity() {

    private val testViewModel: TestViewModel by viewModels { // Updated to use factory
        val database = AppDatabase.getDatabase(applicationContext)
        val historyRepository = HistoryRepository(database.historyDao())
        TestViewModelFactory(historyRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CftApp(testViewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CftApp(testViewModel: TestViewModel) {
    val navController = rememberNavController()

    val settingsRepository = remember { SettingsRepository(navController.context) }
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(settingsRepository)
    )

    val database = remember { AppDatabase.getDatabase(navController.context) }
    val historyRepository = remember { HistoryRepository(database.historyDao()) }
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModelFactory(historyRepository)
    )

    val theme by settingsViewModel.theme.collectAsState()

    CFTTheme(
        darkTheme = when (theme) {
            "LIGHT" -> false
            "DARK" -> true
            else -> isSystemInDarkTheme()
        }
    ) {
        val currentBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = currentBackStackEntry?.destination?.route

        val isTopLevelDestination = currentRoute == Screen.Test.route || currentRoute == Screen.History.route

        // Hoisted states for Filter Panel and FAB
        val sheetState = rememberModalBottomSheetState()
        var showBottomSheet by remember { mutableStateOf(false) }

        val defaultMaxLatency by settingsViewModel.defaultMaxLatency.collectAsState()
        val defaultTakeCount by settingsViewModel.defaultTakeCount.collectAsState()

        var maxLatency by rememberSaveable { mutableStateOf(defaultMaxLatency.toString()) }
        var takeCount by rememberSaveable { mutableStateOf(defaultTakeCount.toString()) }
        var minSpeed by rememberSaveable { mutableStateOf("5.0") } // Assuming default
        var selectedScale by remember { mutableStateOf(TestScale.LARGE) } // Assuming default

        // Update local state when default value from datastore changes, but only on first load.
        LaunchedEffect(defaultMaxLatency) { maxLatency = defaultMaxLatency.toString() }
        LaunchedEffect(defaultTakeCount) { takeCount = defaultTakeCount.toString() }

        Scaffold(
            topBar = {
                CftTopAppBar(
                    navController = navController,
                    isTopLevelDestination = isTopLevelDestination,
                    onFilterClick = { showBottomSheet = true }
                )
            },
            bottomBar = {
                if (isTopLevelDestination) {
                    CftBottomNavBar(navController = navController)
                }
            },
            floatingActionButton = {
                CftFloatingActionButton(
                    viewModel = testViewModel,
                    currentRoute = currentRoute,
                    maxLatency = maxLatency.toIntOrNull() ?: 1000,
                    takeCount = takeCount.toIntOrNull() ?: 20,
                    minSpeed = minSpeed.toDoubleOrNull() ?: 0.0,
                    scale = selectedScale
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Test.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Test.route) {
                    TestScreen(
                        viewModel = testViewModel,
                        isSheetShown = showBottomSheet,
                        sheetState = sheetState,
                        onSheetDismiss = { showBottomSheet = false },
                        // Pass hoisted state and events down
                        maxLatency = maxLatency,
                        onMaxLatencyChange = { maxLatency = it },
                        takeCount = takeCount,
                        onTakeCountChange = { takeCount = it },
                        minSpeed = minSpeed,
                        onMinSpeedChange = { minSpeed = it },
                        selectedScale = selectedScale,
                        onScaleChange = { selectedScale = it }
                    )
                }
                composable(Screen.History.route) {
                    HistoryScreen(
                        navController = navController,
                        viewModel = historyViewModel
                    )
                }
                composable(
                    route = Screen.HistoryDetail.route,
                    arguments = listOf(navArgument("runId") { type = NavType.LongType })
                ) { backStackEntry ->
                    val runId = backStackEntry.arguments?.getLong("runId")
                    if (runId != null) {
                        HistoryDetailScreen(
                            runId = runId,
                            viewModel = historyViewModel
                        )
                    }
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        navController = navController,
                        viewModel = settingsViewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CftTopAppBar(
    navController: NavHostController,
    isTopLevelDestination: Boolean,
    onFilterClick: () -> Unit
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    var showMenu by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Text(
                when (currentRoute) {
                    Screen.Test.route -> "Cloudflare Speed Tester"
                    Screen.History.route -> "History"
                    Screen.Settings.route -> "Settings"
                    else -> ""
                }
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        navigationIcon = {
            if (!isTopLevelDestination) {
                IconButton(onClick = { navController.navigateUp() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            }
        },
        actions = {
            if (currentRoute == Screen.Test.route) {
                IconButton(onClick = onFilterClick) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filter"
                    )
                }
            }
            if (isTopLevelDestination) {
                IconButton(onClick = { showMenu = true }) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More")
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        onClick = {
                            showMenu = false
                            navController.navigate(Screen.Settings.route)
                        }
                    )
                }
            }
        }
    )
}

@Composable
fun CftFloatingActionButton(
    viewModel: TestViewModel,
    currentRoute: String?,
    maxLatency: Int,
    takeCount: Int,
    minSpeed: Double,
    scale: TestScale
) {
    val runState by viewModel.runState.collectAsState()

    if (currentRoute == Screen.Test.route) {
        FloatingActionButton(
            onClick = {
                if (runState == TestRunState.RUNNING) {
                    viewModel.stopTesting()
                } else {
                    viewModel.startTesting(
                        testUrl = "https://speed.cloudflare.com/__down?bytes=20000000",
                        maxLatency = maxLatency,
                        takeCount = takeCount,
                        minSpeed = minSpeed,
                        // TODO: selectedRegions state also needs to be hoisted
                        selectedRegions = emptySet(),
                        scale = scale
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            if (runState == TestRunState.RUNNING) {
                Icon(Icons.Default.Stop, contentDescription = "Stop Test")
            } else {
                Icon(Icons.Default.PlayArrow, contentDescription = "Start Smart Test")
            }
        }
    }
}

data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun CftBottomNavBar(navController: NavHostController) {
    val items = listOf(
        BottomNavItem("Test", Icons.Outlined.Speed, Screen.Test.route),
        BottomNavItem("History", Icons.Outlined.History, Screen.History.route)
    )

    NavigationBar {
        val currentBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = currentBackStackEntry?.destination?.route

        items.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) }
            )
        }
    }
}
