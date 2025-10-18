package cc.wecando.cft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cc.wecando.cft.constants.AllAirports
import cc.wecando.cft.model.TestScale
import cc.wecando.cft.model.TestResult
import cc.wecando.cft.model.TestStatus
import cc.wecando.cft.ui.theme.CFTTheme
import cc.wecando.cft.ui.theme.colorError
import cc.wecando.cft.ui.theme.colorSuccess
import cc.wecando.cft.ui.theme.colorWarning
import cc.wecando.cft.viewmodel.SortColumn
import cc.wecando.cft.viewmodel.SortConfig
import cc.wecando.cft.viewmodel.SortDirection
import cc.wecando.cft.viewmodel.TestRunState
import cc.wecando.cft.viewmodel.TestViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TestViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CFTTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: TestViewModel) {
    val results by viewModel.results.collectAsState()
    val sortConfig by viewModel.sortConfig.collectAsState()
    val runState by viewModel.runState.collectAsState()
    val latencyTotal by viewModel.latencyTotal.collectAsState()
    val latencyProgress by viewModel.latencyProgress.collectAsState()
    val speedTestTotal by viewModel.speedTestTotal.collectAsState()
    val speedTestProgress by viewModel.speedTestProgress.collectAsState()
    val validIpsFound by viewModel.validIpsFound.collectAsState()

    // Filter States
    var maxLatency by rememberSaveable { mutableStateOf("400") }
    var takeCount by rememberSaveable { mutableStateOf("20") }
    var minSpeed by rememberSaveable { mutableStateOf("5.0") }
    val selectedRegions = remember { mutableStateOf(AllAirports.map { it.code }.toSet()) }
    var showRegionDialog by remember { mutableStateOf(false) }
    var selectedScale by remember { mutableStateOf(TestScale.LARGE) }

    // Bottom Sheet State
    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()


    val testUrl = "https://speed.cloudflare.com/__down?bytes=20000000" // 20MB test file

    if (showRegionDialog) {
        RegionSelectorDialog(
            onDismissRequest = { showRegionDialog = false },
            onConfirmation = {
                selectedRegions.value = it
                showRegionDialog = false
            },
            initialSelection = selectedRegions.value
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cloudflare Speed Tester") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { showBottomSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (runState == TestRunState.RUNNING) {
                        viewModel.stopTesting()
                    } else {
                        if (selectedRegions.value.isNotEmpty()) {
                            viewModel.startTesting(
                                testUrl = testUrl,
                                maxLatency = maxLatency.toIntOrNull() ?: 1000,
                                takeCount = takeCount.toIntOrNull() ?: 20,
                                minSpeed = minSpeed.toDoubleOrNull() ?: 0.0,
                                selectedRegions = selectedRegions.value,
                                scale = selectedScale
                            )
                        }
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
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

                                                if (runState == TestRunState.RUNNING || runState == TestRunState.FINISHED || runState == TestRunState.CANCELED) {

                                                    val stageText: String

                                                    val progress: Float

                                                    val progressText: String

                                                    val progressColor: Color

                                    

                                                    // Determine current stage based on progress, even for CANCELED and FINISHED

                                                    val inLatencyTest = latencyProgress < latencyTotal || (latencyTotal > 0 && speedTestProgress == 0)

                                    

                                                    when (runState) {

                                                        TestRunState.FINISHED -> {

                                                            stageText = "Test Completed"

                                                            progress = 1.0f

                                                            val takeCountInt = takeCount.toIntOrNull() ?: 0

                                                            progressText = "Found: $validIpsFound / $takeCountInt"

                                                            progressColor = MaterialTheme.colorScheme.primary

                                                        }

                                                        TestRunState.CANCELED -> {

                                                            stageText = "Test Cancelled"

                                                            // Freeze progress at its last known state

                                                            progress = if (inLatencyTest) {

                                                                if (latencyTotal > 0) latencyProgress.toFloat() / latencyTotal.toFloat() else 0f

                                                            } else {

                                                                if (speedTestTotal > 0) speedTestProgress.toFloat() / speedTestTotal.toFloat() else 0f

                                                            }

                                                            val takeCountInt = takeCount.toIntOrNull() ?: 0

                                                            progressText = "Found: $validIpsFound / $takeCountInt"

                                                            progressColor = Color.Gray

                                                        }

                                                        TestRunState.RUNNING -> {

                                                            stageText = if (inLatencyTest) "Step 1/2: Finding low-latency nodes..." else "Step 2/2: Testing download speeds..."

                                                            progress = if (inLatencyTest) {

                                                                if (latencyTotal > 0) latencyProgress.toFloat() / latencyTotal.toFloat() else 0f

                                                            } else {

                                                                if (speedTestTotal > 0) speedTestProgress.toFloat() / speedTestTotal.toFloat() else 0f

                                                            }

                                                            progressText = if (inLatencyTest) {

                                                                "$latencyProgress / $latencyTotal"

                                                            } else {

                                                                val takeCountInt = takeCount.toIntOrNull() ?: 0

                                                                "Testing: $speedTestProgress / $speedTestTotal | Found: $validIpsFound / $takeCountInt"

                                                            }

                                                            progressColor = MaterialTheme.colorScheme.primary

                                                        }

                                                        TestRunState.IDLE -> {

                                                            // Should not happen due to outer if, but exhaustive when requires it

                                                            stageText = ""

                                                            progress = 0f

                                                            progressText = ""

                                                            progressColor = Color.Transparent

                                                        }

                                                    }

                                    

                                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {

                                                        Text(

                                                            text = stageText,

                                                            style = MaterialTheme.typography.bodyMedium,

                                                            fontWeight = FontWeight.Medium

                                                        )

                                                        Spacer(modifier = Modifier.height(4.dp))

                                                        LinearProgressIndicator(

                                                            progress = { progress },

                                                            modifier = Modifier.fillMaxWidth(),

                                                            color = progressColor

                                                        )

                                                        Spacer(modifier = Modifier.height(2.dp))

                                                        Text(

                                                            text = progressText,

                                                            style = MaterialTheme.typography.bodySmall,

                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

                                                        )

                                                    }

                                                }

            SortableHeader(sortConfig = sortConfig, onSortChange = { viewModel.changeSort(it) })
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(results, key = { it.ip }) { result ->
                    TestResultRow(result = result)
                }
            }
        }

        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                sheetState = sheetState
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    FilterPanel(
                        maxLatency = maxLatency,
                        onMaxLatencyChange = { maxLatency = it },
                        takeCount = takeCount,
                        onTakeCountChange = { takeCount = it },
                        minSpeed = minSpeed,
                        onMinSpeedChange = { minSpeed = it },
                        selectedRegions = selectedRegions.value,
                        onRegionClick = { showRegionDialog = true },
                        selectedScale = selectedScale,
                        onScaleChange = { selectedScale = it }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterPanel(
    maxLatency: String,
    onMaxLatencyChange: (String) -> Unit,
    takeCount: String,
    onTakeCountChange: (String) -> Unit,
    minSpeed: String,
    onMinSpeedChange: (String) -> Unit,
    selectedRegions: Set<String>,
    onRegionClick: () -> Unit,
    selectedScale: TestScale,
    onScaleChange: (TestScale) -> Unit
) {
    var isScaleExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = maxLatency,
                onValueChange = onMaxLatencyChange,
                label = { Text("Max Latency (ms)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = takeCount,
                onValueChange = onTakeCountChange,
                label = { Text("Take Count") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = minSpeed,
                onValueChange = onMinSpeedChange,
                label = { Text("Min Speed (MB/s)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            ExposedDropdownMenuBox(
                expanded = isScaleExpanded,
                onExpandedChange = { isScaleExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = selectedScale.shortDisplayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Test Scale") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isScaleExpanded) },
                    modifier = Modifier.menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = isScaleExpanded,
                    onDismissRequest = { isScaleExpanded = false }
                ) {
                    TestScale.entries.forEach { scale ->
                        DropdownMenuItem(
                            text = { Text(scale.fullDisplayName) },
                            onClick = {
                                onScaleChange(scale)
                                isScaleExpanded = false
                            }
                        )
                    }
                }
            }
        }
        Button(onClick = onRegionClick, modifier = Modifier.fillMaxWidth()) {
            val text = when {
                selectedRegions.size == AllAirports.size -> "Regions: All"
                selectedRegions.isEmpty() -> "Regions: None (Tap to select)"
                else -> "Regions: ${selectedRegions.size} selected"
            }
            Text(text)
        }
    }
}

@Composable
fun RegionSelectorDialog(
    onDismissRequest: () -> Unit,
    onConfirmation: (Set<String>) -> Unit,
    initialSelection: Set<String>
) {
    val groupedAirports = remember { AllAirports.groupBy { it.region } }
    val selected = remember { mutableStateOf(initialSelection) }
    val expandedStates = remember { mutableStateMapOf<String, Boolean>() }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(modifier = Modifier.fillMaxSize()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val allCodes = remember { AllAirports.map { it.code }.toSet() }
                    val selectionState = when {
                        selected.value.size == allCodes.size -> ToggleableState.On
                        selected.value.isEmpty() -> ToggleableState.Off
                        else -> ToggleableState.Indeterminate
                    }
                    TriStateCheckbox(
                        state = selectionState,
                        onClick = {
                            if (selectionState == ToggleableState.On) {
                                selected.value = emptySet()
                            } else {
                                selected.value = allCodes
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Filter Regions", style = MaterialTheme.typography.titleLarge)
                }

                LazyColumn(modifier = Modifier.weight(1f)) {
                    groupedAirports.forEach { (region, countries) ->
                        val countriesInRegion = countries.groupBy { it.country }
                        item {
                            RegionHeader(
                                region = region,
                                isExpanded = expandedStates[region] ?: false,
                                onToggle = {
                                    expandedStates[region] = !(expandedStates[region] ?: false)
                                },
                                regionCodes = countriesInRegion.values.flatten().map { it.code }
                                    .toSet(),
                                selected = selected
                            )
                            Divider()
                        }
                        if (expandedStates[region] == true) {
                            countriesInRegion.forEach { (country, airports) ->
                                item {
                                    CountryHeader(
                                        country = country,
                                        isExpanded = expandedStates[country] ?: false,
                                        onToggle = {
                                            expandedStates[country] =
                                                !(expandedStates[country] ?: false)
                                        },
                                        countryCodes = airports.map { it.code }.toSet(),
                                        selected = selected
                                    )
                                }
                                if (expandedStates[country] == true) {
                                    items(airports) {
                                        AirportCheckbox(it.code, it.name, selected)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { onConfirmation(selected.value) }) {
                        Text("Confirm")
                    }
                }
            }
        }
    }
}

@Composable
fun RegionHeader(
    region: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    regionCodes: Set<String>,
    selected: MutableState<Set<String>>
) {
    val selectionState = when {
        selected.value.containsAll(regionCodes) -> ToggleableState.On
        regionCodes.any { it in selected.value } -> ToggleableState.Indeterminate
        else -> ToggleableState.Off
    }

    val onHeaderClick = {
        val current = selected.value
        if (selectionState == ToggleableState.On) {
            selected.value = current - regionCodes
        } else {
            selected.value = current + regionCodes
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
    ) {
        TriStateCheckbox(state = selectionState, onClick = onHeaderClick)
        Spacer(modifier = Modifier.width(8.dp))
        Text(region, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = "Toggle expand",
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onToggle)
                .rotate(if (isExpanded) 180f else 0f)
        )
    }
}

@Composable
fun CountryHeader(
    country: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    countryCodes: Set<String>,
    selected: MutableState<Set<String>>
) {
    val selectionState = when {
        selected.value.containsAll(countryCodes) -> ToggleableState.On
        countryCodes.any { it in selected.value } -> ToggleableState.Indeterminate
        else -> ToggleableState.Off
    }
    val onHeaderClick = {
        val current = selected.value
        if (selectionState == ToggleableState.On) {
            selected.value = current - countryCodes
        } else {
            selected.value = current + countryCodes
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically, modifier = Modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 16.dp, top = 2.dp, bottom = 2.dp)
    ) {
        TriStateCheckbox(state = selectionState, onClick = onHeaderClick)
        Spacer(modifier = Modifier.width(8.dp))
        Text(country, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = "Toggle expand",
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onToggle)
                .rotate(if (isExpanded) 180f else 0f)
        )
    }
}

@Composable
fun AirportCheckbox(code: String, name: String, selected: MutableState<Set<String>>) {
    val isChecked = selected.value.contains(code)
    Row(
        verticalAlignment = Alignment.CenterVertically, modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val current = selected.value
                if (isChecked) {
                    selected.value = current - code
                } else {
                    selected.value = current + code
                }
            }
            .padding(start = 64.dp, end = 16.dp)
    ) {
        Checkbox(checked = isChecked, onCheckedChange = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "$code - $name",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
fun SortableHeader(sortConfig: SortConfig, onSortChange: (SortColumn) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeaderItem(
            text = "IP Address",
            isSorted = sortConfig.column == SortColumn.IP,
            direction = sortConfig.direction,
            modifier = Modifier
                .weight(1f)
                .clickable { onSortChange(SortColumn.IP) }
        )
        HeaderItem(
            text = "Region",
            isSorted = sortConfig.column == SortColumn.REGION,
            direction = sortConfig.direction,
            modifier = Modifier
                .width(50.dp)
                .clickable { onSortChange(SortColumn.REGION) }
        )
        // Use a Box to right-align the content within the fixed-width cell
        Box(modifier = Modifier.width(70.dp)) {
            HeaderItem(
                text = "Latency",
                isSorted = sortConfig.column == SortColumn.LATENCY,
                direction = sortConfig.direction,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clickable { onSortChange(SortColumn.LATENCY) }
            )
        }
        Box(modifier = Modifier.width(90.dp)) {
            HeaderItem(
                text = "Speed",
                isSorted = sortConfig.column == SortColumn.SPEED,
                direction = sortConfig.direction,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clickable { onSortChange(SortColumn.SPEED) }
            )
        }
    }
}

@Composable
fun HeaderItem(
    text: String,
    isSorted: Boolean,
    direction: SortDirection,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(text = text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
        if (isSorted) {
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = "Sort direction",
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (direction == SortDirection.ASC) 180f else 0f)
            )
        }
    }
}

@Composable
fun TestResultRow(result: TestResult) {
    val cardColor =
        if (isSystemInDarkTheme()) MaterialTheme.colorScheme.surface else Color(0xFFF8F9FA)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                StatusIndicator(result.latencyStatus, result.speedStatus)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = result.ip, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }

            Text(
                text = result.region,
                modifier = Modifier.width(50.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp
            )
            ResultColumn(
                modifier = Modifier.width(70.dp),
                title = "LATENCY",
                value = "${result.respondTime} ms",
                status = result.latencyStatus
            ) { value ->
                val latencyColor = when {
                    result.respondTime <= 100 -> colorSuccess
                    result.respondTime <= 300 -> colorWarning
                    else -> colorError
                }
                Text(
                    text = value,
                    color = latencyColor,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
            }
            ResultColumn(
                modifier = Modifier.width(90.dp),
                title = "SPEED",
                value = "${String.format("%.2f", result.downloadSpeed)} MB/s",
                status = result.speedStatus
            ) { value ->
                Text(
                    text = value,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun StatusIndicator(latencyStatus: TestStatus, speedStatus: TestStatus) {
    val color = when {
        latencyStatus == TestStatus.PENDING || speedStatus == TestStatus.PENDING -> colorWarning
        latencyStatus == TestStatus.SUCCESS && speedStatus == TestStatus.SUCCESS -> colorSuccess
        latencyStatus == TestStatus.ERROR || speedStatus == TestStatus.ERROR -> colorError
        else -> Color.Gray
    }
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun ResultColumn(
    title: String,
    value: String,
    status: TestStatus,
    modifier: Modifier = Modifier,
    content: @Composable (String) -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        when (status) {
            TestStatus.PENDING -> CircularProgressIndicator(modifier = Modifier.size(16.dp))
            TestStatus.SUCCESS -> content(value)
            TestStatus.ERROR -> Text(
                "Error",
                color = colorError,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp
            )
            TestStatus.BELOW_MIN_SPEED -> Text(
                text = value,
                color = Color.Gray,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = TextDecoration.LineThrough,
                fontSize = 12.sp
            )
            TestStatus.CANCELED -> Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cancelled",
                modifier = Modifier.size(16.dp),
                tint = Color.Gray
            )
            TestStatus.UNINITIALIZED -> {
                val infiniteTransition = rememberInfiniteTransition(label = "hourglass-rotation")
                val rotation by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "rotation"
                )
                Icon(
                    imageVector = Icons.Default.HourglassEmpty,
                    contentDescription = "Queued",
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(rotation),
                    tint = Color.Gray
                )
            }
        }
    }
}