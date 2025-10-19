package cc.wecando.cft.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cc.wecando.cft.data.db.entity.TestRunEntity
import cc.wecando.cft.data.db.entity.TestRunWithResults
import cc.wecando.cft.data.repository.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for the History screen.
 * It retrieves and exposes the list of past test runs from the HistoryRepository.
 */
class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {

    // Expose the list of test runs as a StateFlow for the UI to observe.
    val allTestRuns: StateFlow<List<TestRunEntity>> = repository.allTestRuns.stateIn(
        scope = viewModelScope,
        // Keep the data alive for 5 seconds after the last observer disappears.
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList() // Start with an empty list.
    )

    /**
     * Clears all history from the database.
     */
    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
        }
    }

    /**
     * Gets the details of a single test run for the detail screen.
     */
    fun getTestRunDetails(runId: Long): StateFlow<TestRunWithResults?> {
        return repository.getTestRunWithResults(runId).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    }
}

/**
 * Factory for creating a HistoryViewModel with a constructor that takes a HistoryRepository.
 */
class HistoryViewModelFactory(private val repository: HistoryRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HistoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
