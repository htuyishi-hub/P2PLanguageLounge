package tech.isano.language.feature.canvas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import tech.isano.language.feature.canvas.CanvasViewModel
import tech.isano.language.feature.canvas.model.DrawPath
import tech.isano.language.feature.canvas.model.DrawPoint

sealed class CanvasEvent {
    data class MoveTo(val x: Float, val y: Float) : CanvasEvent()
    data class LineTo(val x: Float, val y: Float) : CanvasEvent()
    data object Clear : CanvasEvent()

    fun toJson(): String = when (this) {
        is MoveTo -> """{"type":"MOVE","x":$x,"y":$y}"""
        is LineTo -> """{"type":"LINE","x":$x,"y":$y}"""
        Clear -> """{"type":"CLEAR"}"""
    }

    companion object {
        private val typePattern = Regex("\\\"type\\\"\\s*:\\s*\\\"(MOVE|LINE|CLEAR)\\\"")
        private val xPattern = Regex("\\\"x\\\"\\s*:\\s*([-+]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][-+]?\\d+)?)")
        private val yPattern = Regex("\\\"y\\\"\\s*:\\s*([-+]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][-+]?\\d+)?)")

        fun fromJson(jsonStr: String): CanvasEvent? {
            val type = typePattern.find(jsonStr)?.groupValues?.getOrNull(1) ?: return null
            return when (type) {
                "CLEAR" -> CanvasEvent.Clear
                "MOVE", "LINE" -> {
                    val x = xPattern.find(jsonStr)?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: return null
                    val y = yPattern.find(jsonStr)?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: return null
                    if (type == "MOVE") CanvasEvent.MoveTo(x, y) else CanvasEvent.LineTo(x, y)
                }
                else -> null
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasScreen(
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel = remember { CanvasViewModel() }
    val state by viewModel.uiState.collectAsState()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Practice whiteboard") },
                actions = { TextButton(onClick = onEndCall) { Text("Close") } }
            )
        },
        containerColor = Color.White
    ) { padding ->
        Box(Modifier.fillMaxSize().background(Color.White)) {
            Canvas(
                modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { viewModel.startStroke(DrawPoint(it.x, it.y)) },
                        onDrag = { change, _ ->
                            change.consume()
                            viewModel.appendPoint(DrawPoint(change.position.x, change.position.y))
                        },
                        onDragEnd = { viewModel.endStroke() },
                        onDragCancel = { viewModel.endStroke() }
                    )
                }
            ) {
                (state.paths + listOfNotNull(state.currentPath)).forEach { path ->
                    renderPracticePath(path)
                }
            }
            CanvasToolbar(
                selectedColor = state.currentColor,
                onColorSelected = viewModel::selectColor,
                onUndoClick = viewModel::undo,
                onClearClick = viewModel::clearCanvas,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.renderPracticePath(pathData: DrawPath) {
    if (pathData.points.size < 2) return
    val path = Path().apply {
        moveTo(pathData.points.first().x, pathData.points.first().y)
        pathData.points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(
        path = path,
        color = pathData.color,
        style = Stroke(
            width = pathData.strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}
