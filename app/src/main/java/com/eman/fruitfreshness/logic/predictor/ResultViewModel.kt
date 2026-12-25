package com.eman.fruitfreshness.logic.predictor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eman.fruitfreshness.data.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ResultUiState(
    val imagePath: String? = null,
    val loading: Boolean = false,
    val prediction: FruitPrediction? = null,
    val error: String? = null,
    val saved: Boolean = false
)

/**
 * Runs the current FruitPredictor on a captured/picked photo and saves the result locally.
 * [MODEL PLACEHOLDER] Nothing here changes when the real model replaces DemoFruitPredictor:
 * the UI reads FruitPrediction and uses isDemo / isUncertain / confidence to label results.
 */
class ResultViewModel(
    private val predictor: FruitPredictor,
    private val historyRepository: HistoryRepository,
    private val userId: String
) : ViewModel() {
    private val _uiState = MutableStateFlow(ResultUiState())
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    fun analyze(imagePath: String) {
        if (_uiState.value.loading || _uiState.value.prediction != null) return
        _uiState.value = ResultUiState(imagePath = imagePath, loading = true)
        viewModelScope.launch {
            try {
                val prediction = predictor.predict(PredictionInput(imagePath))
                historyRepository.save(userId = userId, imagePath = imagePath, prediction = prediction)
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    prediction = prediction,
                    error = null,
                    saved = true
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    prediction = null,
                    error = "Could not analyze the photo: ${e.message ?: "unknown error"}",
                    saved = false
                )
            }
        }
    }

    class Factory(
        private val predictor: FruitPredictor,
        private val historyRepository: HistoryRepository,
        private val userId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ResultViewModel::class.java)) {
                "Unknown ViewModel class: $modelClass"
            }
            return ResultViewModel(predictor, historyRepository, userId) as T
        }
    }
}
