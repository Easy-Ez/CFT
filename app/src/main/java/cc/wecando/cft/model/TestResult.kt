
package cc.wecando.cft.model

data class TestResult(
    val ip: String,
    val respondTime: Long = 0,
    val downloadSpeed: Double = 0.0,
    val packetLossRate: Int = 100,
    val latencyStatus: TestStatus = TestStatus.UNINITIALIZED,
    val speedStatus: TestStatus = TestStatus.UNINITIALIZED,
    val region: String = "N/A"
)

enum class TestStatus {
    UNINITIALIZED, PENDING, SUCCESS, ERROR, BELOW_MIN_SPEED, CANCELED
}
