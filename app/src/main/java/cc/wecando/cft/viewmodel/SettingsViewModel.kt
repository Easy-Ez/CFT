package cc.wecando.cft.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cc.wecando.cft.data.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for the Settings screen.
 * It retrieves, exposes, and updates user settings by interacting with the SettingsRepository.
 */
class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    // Expose settings as StateFlows for the UI to observe
    val theme: StateFlow<String> = repository.themeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "SYSTEM" // Provide an initial value
    )

    val defaultMaxLatency: StateFlow<Int> = repository.defaultMaxLatencyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 400
    )

    val defaultTakeCount: StateFlow<Int> = repository.defaultTakeCountFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 20
    )

    /**
     * Updates the application theme preference.
     */
    fun updateTheme(theme: String) {
        viewModelScope.launch {
            repository.saveTheme(theme)
        }
    }

    /**
     * Updates the default max latency value.
     */
    fun updateDefaultMaxLatency(latency: Int) {
        viewModelScope.launch {
            repository.saveDefaultMaxLatency(latency)
        }
    }

    /**
     * Updates the default take count value.
     */
    fun updateDefaultTakeCount(count: Int) {
        viewModelScope.launch {
            repository.saveDefaultTakeCount(count)
        }
    }
}

/**
 * Factory for creating a SettingsViewModel with a constructor that takes a SettingsRepository.
 */
class SettingsViewModelFactory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
