package com.choom.app.core.model

/**
 * Explicit UI state contract supporting loading, empty, content, partial failure, and fatal failure.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Empty(val reason: String? = null) : UiState<Nothing>
    data class Content<T>(val data: T) : UiState<T>
    data class PartialError<T>(val data: T, val message: String) : UiState<T>
    data class FatalError(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}
