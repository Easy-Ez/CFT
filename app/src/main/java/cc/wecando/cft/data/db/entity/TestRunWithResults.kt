package cc.wecando.cft.data.db.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * A data class that represents a parent TestRunEntity and its list of child TestResultEntity objects.
 * This is used for fetching a complete test run with all its results in a single query.
 */
data class TestRunWithResults(
    @Embedded val testRun: TestRunEntity,
    @Relation(
        parentColumn = "runId",
        entityColumn = "runOwnerId"
    )
    val results: List<TestResultEntity>
)
