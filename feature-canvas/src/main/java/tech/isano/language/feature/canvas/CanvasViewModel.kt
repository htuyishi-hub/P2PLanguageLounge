package tech.isano.language.feature.canvas

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import tech.isano.language.feature.canvas.model.DrawPath
import tech.isano.language.feature.canvas.model.DrawPoint
import java.util.UUID

data class CanvasUiState(
    val paths: List<DrawPath> = emptyList(),
    val currentPath: DrawPath? = null,
    val currentColor: Color = Color(0xFF4F46E5),
    val strokeWidth: Float = 6f,
    val connectedPeerCount: Int = 0
)

/** Local practice whiteboard. Live collaboration will use the authenticated room data channel. */
class CanvasViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CanvasUiState())
    val uiState: StateFlow<CanvasUiState> = _uiState.asStateFlow()

    fun startStroke(startPoint: DrawPoint) {
        _uiState.update {
            it.copy(currentPath = DrawPath(
                id = UUID.randomUUID().toString(),
                peerId = "local",
                points = listOf(startPoint),
                color = it.currentColor,
                strokeWidth = it.strokeWidth
            ))
        }
    }

    fun appendPoint(point: DrawPoint) {
        _uiState.update { state ->
            val current = state.currentPath ?: return@update state
            state.copy(currentPath = current.copy(points = current.points + point))
        }
    }

    fun endStroke() {
        _uiState.update { state ->
            val completed = state.currentPath ?: return@update state
            state.copy(paths = state.paths + completed, currentPath = null)
        }
    }

    fun undo() {
        _uiState.update { state ->
            if (state.paths.isEmpty()) state else state.copy(paths = state.paths.dropLast(1))
        }
    }

    fun clearCanvas() {
        _uiState.update { it.copy(paths = emptyList(), currentPath = null) }
    }

    fun selectColor(color: Color) {
        _uiState.update { it.copy(currentColor = color) }
    }

    fun selectStrokeWidth(width: Float) {
        _uiState.update { it.copy(strokeWidth = width.coerceIn(1f, 40f)) }
    }
}
