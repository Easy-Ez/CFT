package cc.wecando.cft.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.wecando.cft.model.TestResult
import cc.wecando.cft.model.TestStatus
import cc.wecando.cft.ui.theme.colorError
import cc.wecando.cft.ui.theme.colorSuccess
import cc.wecando.cft.ui.theme.colorWarning

// Note: This is a stateless version of the original TestResultRow.
// It takes a TestResult object and displays it.
@Composable
fun TestResultRow(result: TestResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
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
        else -> MaterialTheme.colorScheme.outline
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
                color = MaterialTheme.colorScheme.outline,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = TextDecoration.LineThrough,
                fontSize = 12.sp
            )
            TestStatus.CANCELED -> Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cancelled",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.outline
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
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
