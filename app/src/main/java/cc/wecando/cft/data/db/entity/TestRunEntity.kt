package cc.wecando.cft.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a single test run session.
 */
@Entity(tableName = "test_runs")
data class TestRunEntity(
    @PrimaryKey(autoGenerate = true)
    val runId: Long = 0,
    val timestamp: Long = System.currentTimeMillis()
)
