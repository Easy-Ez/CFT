package cc.wecando.cft.model

enum class TestScale(
    val divisor: Int,
    val shortDisplayName: String,
    val fullDisplayName: String
) {
    SMALL(8, "小", "Small (≈750 IPs)"),
    MEDIUM(2, "中", "Medium (≈3000 IPs)"),
    LARGE(1, "大", "Large (≈6000 IPs)")
}