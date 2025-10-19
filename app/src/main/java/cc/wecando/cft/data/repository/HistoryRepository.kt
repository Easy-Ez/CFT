package cc.wecando.cft.data.repository

import androidx.annotation.WorkerThread
import cc.wecando.cft.data.db.dao.HistoryDao
import cc.wecando.cft.data.db.entity.TestResultEntity
import cc.wecando.cft.data.db.entity.TestRunEntity
import cc.wecando.cft.data.db.entity.TestRunWithResults
import kotlinx.coroutines.flow.Flow

/**
 * Repository that provides an abstract API for data operations on the history database.
 */
class HistoryRepository(private val historyDao: HistoryDao) {

    /**
     * Retrieves all test runs from the database, ordered by the most recent.
     */
    val allTestRuns: Flow<List<TestRunEntity>> = historyDao.getAllTestRuns()

    /**
     * Retrieves a single test run with its results.
     */
    fun getTestRunWithResults(runId: Long): Flow<TestRunWithResults> {
        return historyDao.getTestRunWithResults(runId)
    }

    /**
     * Inserts a new test run and its associated results into the database.
     * This should be called after a test is completed.
     *
     * @param testRun The summary of the test run.
     * @param results The list of detailed results from the run.
     */
    @WorkerThread
    suspend fun insertTestRun(testRun: TestRunEntity, results: List<TestResultEntity>) {
        val runId = historyDao.insertTestRun(testRun)
        // Associate all results with the newly inserted runId
        val resultsWithRunId = results.map { it.copy(runOwnerId = runId) }
        historyDao.insertAllTestResults(resultsWithRunId)
    }

    /**
     * Deletes all data from the history database.
     */
    @WorkerThread
    suspend fun clearAllHistory() {
        historyDao.clearAllHistory()
    }
}