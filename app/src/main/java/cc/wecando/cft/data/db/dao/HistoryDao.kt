package cc.wecando.cft.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import cc.wecando.cft.data.db.entity.TestRunEntity
import cc.wecando.cft.data.db.entity.TestResultEntity
import cc.wecando.cft.data.db.entity.TestRunWithResults
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestRun(testRun: TestRunEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTestResults(results: List<TestResultEntity>)

    /**
     * Gets all test runs, ordered by the most recent first.
     */
    @Query("SELECT * FROM test_runs ORDER BY timestamp DESC")
    fun getAllTestRuns(): Flow<List<TestRunEntity>>

    /**
     * Gets a single test run with all its results.
     */
    @Transaction
    @Query("SELECT * FROM test_runs WHERE runId = :runId")
    fun getTestRunWithResults(runId: Long): Flow<TestRunWithResults>

    /**
     * Deletes all entries from the database. For cleanup purposes.
     */
    @Query("DELETE FROM test_runs")
    suspend fun clearAllHistory()
}
