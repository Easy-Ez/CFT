package cc.wecando.cft.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import cc.wecando.cft.model.TestStatus

/**
 * Represents a single test result item within a test run.
 * It is linked to a TestRunEntity by a foreign key.
 */
@Entity(
    tableName = "test_results",
    primaryKeys = ["ip", "runOwnerId"], // Composite primary key
    foreignKeys = [
        ForeignKey(
            entity = TestRunEntity::class,
            parentColumns = ["runId"],
            childColumns = ["runOwnerId"],
            onDelete = ForeignKey.CASCADE // If a run is deleted, its results are also deleted.
        )
    ]
)
data class TestResultEntity(
    // Fields from TestResult model
    val ip: String,
    val respondTime: Long = 0,
    val packetLossRate: Int = 0,
    val downloadSpeed: Double = 0.0,
    val region: String = "N/A",
    val latencyStatus: TestStatus = TestStatus.UNINITIALIZED,
    val speedStatus: TestStatus = TestStatus.UNINITIALIZED,

    // Foreign key to link to the parent TestRunEntity
    val runOwnerId: Long
)
