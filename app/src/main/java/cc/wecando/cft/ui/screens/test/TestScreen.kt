package cc.wecando.cft.ui.screens.test

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cc.wecando.cft.constants.AllAirports
import cc.wecando.cft.model.TestResult
import cc.wecando.cft.model.TestScale
import cc.wecando.cft.model.TestStatus
import cc.wecando.cft.ui.components.TestResultRow
import cc.wecando.cft.ui.theme.colorError
import cc.wecando.cft.ui.theme.colorSuccess
import cc.wecando.cft.ui.theme.colorWarning
import cc.wecando.cft.viewmodel.SortColumn
import cc.wecando.cft.viewmodel.SortConfig
import cc.wecando.cft.viewmodel.SortDirection
import cc.wecando.cft.viewmodel.TestRunState
import cc.wecando.cft.viewmodel.TestViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestScreen(
    viewModel: TestViewModel,
    isSheetShown: Boolean,
    sheetState: SheetState,
    onSheetDismiss: () -> Unit,
    // Hoisted state and events
    maxLatency: String,
    onMaxLatencyChange: (String) -> Unit,
    takeCount: String,
    onTakeCountChange: (String) -> Unit,
    minSpeed: String,
    onMinSpeedChange: (String) -> Unit,
    selectedScale: TestScale,
    onScaleChange: (TestScale) -> Unit
) {
    val results by viewModel.results.collectAsState()
    val sortConfig by viewModel.sortConfig.collectAsState()
    val runState by viewModel.runState.collectAsState()
    val latencyTotal by viewModel.latencyTotal.collectAsState()
    val latencyProgress by viewModel.latencyProgress.collectAsState()
    val speedTestTotal by viewModel.speedTestTotal.collectAsState()
    val speedTestProgress by viewModel.speedTestProgress.collectAsState()
    val validIpsFound by viewModel.validIpsFound.collectAsState()

    // Region selection state is complex and can remain in TestScreen for now
    val selectedRegions = remember { mutableStateOf(AllAirports.map { it.code }.toSet()) }
    var showRegionDialog by remember { mutableStateOf(false) }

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

    if (isSheetShown) {
        ModalBottomSheet(
            onDismissRequest = onSheetDismiss,
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                FilterPanel(
                    maxLatency = maxLatency,
                    onMaxLatencyChange = onMaxLatencyChange,
                    takeCount = takeCount,
                    onTakeCountChange = onTakeCountChange,
                    minSpeed = minSpeed,
                    onMinSpeedChange = onMinSpeedChange,
                    selectedRegions = selectedRegions.value,
                    onRegionClick = { showRegionDialog = true },
                    selectedScale = selectedScale,
                    onScaleChange = onScaleChange
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        if (runState == TestRunState.RUNNING || runState == TestRunState.FINISHED || runState == TestRunState.CANCELED) {
            val stageText: String
            val progress: Float
            val progressText: String
            val progressColor: Color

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


