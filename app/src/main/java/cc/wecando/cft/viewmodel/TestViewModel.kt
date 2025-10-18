
package cc.wecando.cft.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.wecando.cft.model.TestResult
import cc.wecando.cft.model.TestScale
import cc.wecando.cft.model.TestStatus
import cc.wecando.cft.network.SpeedTestRepository
import cc.wecando.cft.util.IpUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

enum class SortColumn {
    IP, REGION, LATENCY, SPEED
}

enum class SortDirection {
    ASC, DESC
}

enum class TestRunState {
    IDLE, RUNNING, FINISHED, CANCELED
}

data class SortConfig(val column: SortColumn, val direction: SortDirection)

class TestViewModel : ViewModel() {

    private val repository = SpeedTestRepository()
    private var testingJob: Job? = null

    private val _runState = MutableStateFlow(TestRunState.IDLE)
    val runState: StateFlow<TestRunState> = _runState.asStateFlow()

    private val _latencyTotal = MutableStateFlow(0)
    val latencyTotal: StateFlow<Int> = _latencyTotal.asStateFlow()

    private val _latencyProgress = MutableStateFlow(0)
    val latencyProgress: StateFlow<Int> = _latencyProgress.asStateFlow()

    private val _speedTestTotal = MutableStateFlow(0)
    val speedTestTotal: StateFlow<Int> = _speedTestTotal.asStateFlow()

    private val _speedTestProgress = MutableStateFlow(0)
    val speedTestProgress: StateFlow<Int> = _speedTestProgress.asStateFlow()

    private val _validIpsFound = MutableStateFlow(0)
    val validIpsFound: StateFlow<Int> = _validIpsFound.asStateFlow()

    private val _results = MutableStateFlow<Map<String, TestResult>>(emptyMap())
    private val _sortConfig = MutableStateFlow(SortConfig(SortColumn.LATENCY, SortDirection.ASC))
    val sortConfig: StateFlow<SortConfig> = _sortConfig.asStateFlow()

    val results: StateFlow<List<TestResult>> = combine(_results, _sortConfig, _runState) { resultsMap, sortConfig, runState ->
        val resultsList = resultsMap.values.toList()
        if (runState == TestRunState.RUNNING) {
            resultsList
        } else {
            when (sortConfig.column) {
                SortColumn.IP -> if (sortConfig.direction == SortDirection.ASC) resultsList.sortedBy { it.ip } else resultsList.sortedByDescending { it.ip }
                SortColumn.REGION -> if (sortConfig.direction == SortDirection.ASC) resultsList.sortedBy { it.region } else resultsList.sortedByDescending { it.region }
                SortColumn.LATENCY -> if (sortConfig.direction == SortDirection.ASC) resultsList.sortedBy { it.respondTime } else resultsList.sortedByDescending { it.respondTime }
                SortColumn.SPEED -> if (sortConfig.direction == SortDirection.ASC) resultsList.sortedByDescending { it.downloadSpeed } else resultsList.sortedBy { it.downloadSpeed }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun changeSort(column: SortColumn) {
        _sortConfig.update {
            if (it.column == column) {
                it.copy(direction = if (it.direction == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC)
            } else {
                val defaultDirection = if (column == SortColumn.SPEED) SortDirection.DESC else SortDirection.ASC
                SortConfig(column, defaultDirection)
            }
        }
    }

    fun startTesting(
        testUrl: String,
        maxLatency: Int = 1000,
        takeCount: Int = 20,
        minSpeed: Double = 0.0,
        selectedRegions: Set<String> = emptySet(),
        scale: TestScale = TestScale.LARGE
    ) {
        if (_runState.value == TestRunState.RUNNING) return

        _runState.value = TestRunState.RUNNING
        _results.value = emptyMap()
        _latencyProgress.value = 0
        _latencyTotal.value = 0
        _speedTestProgress.value = 0
        _speedTestTotal.value = 0
        _validIpsFound.value = 0

        testingJob = viewModelScope.launch {
            // --- IP List Generation ---
            val ipList = withContext(Dispatchers.Default) {
                val cidrBlocks = """
                    173.245.48.0/20
                    103.21.244.0/22
                    103.22.200.0/22
                    103.31.4.0/22
                    141.101.64.0/18
                    108.162.192.0/18
                    190.93.240.0/20
                    188.114.96.0/20
                    197.234.240.0/22
                    198.41.128.0/17
                    162.158.0.0/15
                    104.16.0.0/13
                    104.24.0.0/14
                    172.64.0.0/13
                    131.0.72.0/22
                """.trimIndent().lines().filter { it.isNotBlank() }

                cidrBlocks.flatMap { IpUtil.cidrToIpList(it, testAll = false, scale = scale) }
            }
            _latencyTotal.value = ipList.size
            val latencyProgressCounter = AtomicInteger(0)

            // --- Stage 1: Latency Probing ---
            val latencySemaphore = Semaphore(permits = 64)
            val successfulLatencyResults = mutableListOf<TestResult>()
            val mutex = Mutex()

            coroutineScope {
                ipList.forEach { ip ->
                    launch(Dispatchers.IO) {
                        latencySemaphore.withPermit {
                            val region = repository.probeRegion(ip)
                            if (selectedRegions.isNotEmpty() && !selectedRegions.contains(region)) {
                                _latencyProgress.value = latencyProgressCounter.incrementAndGet()
                                return@withPermit
                            }

                            val latencyResult = repository.testLatency(ip, 443, testUrl, cc.wecando.cft.network.LatencyTestMode.TCP)
                            _latencyProgress.value = latencyProgressCounter.incrementAndGet()

                            if (latencyResult.latencyStatus != TestStatus.SUCCESS || latencyResult.respondTime > maxLatency) {
                                return@withPermit
                            }

                            val finalResult = latencyResult.copy(region = region, speedStatus = TestStatus.UNINITIALIZED)

                            mutex.withLock {
                                successfulLatencyResults.add(finalResult)
                            }
                            _results.update { currentResults ->
                                currentResults + (finalResult.ip to finalResult)
                            }
                        }
                    }
                }
            }

            // --- Stage 2 & 3 Combined: Iterative Speed Testing ---
            val latencySortedCandidates = successfulLatencyResults.sortedBy { it.respondTime }
            _speedTestTotal.value = latencySortedCandidates.size // Total is all possible candidates
            val speedTestProgressCounter = AtomicInteger(0)
            _speedTestProgress.value = 0

            val downloadSemaphore = Semaphore(permits = 4)

            coroutineScope {
                for (candidate in latencySortedCandidates) {
                    if (_validIpsFound.value >= takeCount) {
                        currentCoroutineContext().cancel()
                    }

                    launch(Dispatchers.IO) {
                        downloadSemaphore.withPermit {
                            // Set status to PENDING right before the test
                            _results.update { currentResults ->
                                currentResults[candidate.ip]?.copy(
                                    speedStatus = TestStatus.PENDING
                                )?.let { currentResults + (candidate.ip to it) } ?: currentResults
                            }

                            val downloadResult = repository.testDownloadSpeed(candidate.ip, testUrl, 10)
                            var finalStatus = downloadResult.speedStatus

                            if (finalStatus == TestStatus.SUCCESS) {
                                if (downloadResult.downloadSpeed >= minSpeed) {
                                    _validIpsFound.update { it + 1 }
                                } else {
                                    finalStatus = TestStatus.BELOW_MIN_SPEED
                                }
                            }

                            _results.update { currentResults ->
                                currentResults[candidate.ip]?.copy(
                                    downloadSpeed = downloadResult.downloadSpeed,
                                    speedStatus = finalStatus
                                )?.let { currentResults + (candidate.ip to it) } ?: currentResults
                            }
                            _speedTestProgress.value = speedTestProgressCounter.incrementAndGet()
                        }
                    }
                }
            }
        }

        testingJob?.invokeOnCompletion {
            if (_runState.value == TestRunState.RUNNING) {
                _runState.value = TestRunState.FINISHED
            }
            // Clean up any items that were not completed
            _results.update { currentResults ->
                currentResults.mapValues { entry ->
                    if (entry.value.speedStatus == TestStatus.PENDING || entry.value.speedStatus == TestStatus.UNINITIALIZED) {
                        entry.value.copy(speedStatus = TestStatus.CANCELED)
                    } else {
                        entry.value
                    }
                }
            }
        }
    }

    fun stopTesting() {
        _runState.value = TestRunState.CANCELED
        testingJob?.cancel()
    }
}
