package cc.wecando.cft.ui.screens.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cc.wecando.cft.model.TestResult
import cc.wecando.cft.ui.components.TestResultRow
import cc.wecando.cft.viewmodel.HistoryViewModel

@Composable
fun HistoryDetailScreen(
    runId: Long,
    viewModel: HistoryViewModel
) {
    val testRunDetails by viewModel.getTestRunDetails(runId).collectAsState()

    if (testRunDetails == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        val results = testRunDetails!!.results.map { entity ->
            // Convert from database entity to model object for the UI component
            TestResult(
                ip = entity.ip,
                respondTime = entity.respondTime,
                packetLossRate = entity.packetLossRate,
                downloadSpeed = entity.downloadSpeed,
                region = entity.region,
                latencyStatus = entity.latencyStatus,
                speedStatus = entity.speedStatus
            )
        }

        LazyColumn(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(results, key = { it.ip }) { result ->
                TestResultRow(result = result)
            }
        }
    }
}
