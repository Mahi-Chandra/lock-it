package com.lockit.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import kotlin.math.hypot

private const val GRID_DIMENSION = 3
private const val NODE_COUNT = 9
private val GridSize = 264.dp
private val HitRadius = 36.dp
private val SelectedNodeRadius = 10.dp
private val UnselectedNodeRadius = 8.dp
private val HaloRadius = 22.dp
private val LineStrokeWidth = 6.dp
private const val HALO_ALPHA = 0.7f

@Composable
fun PatternLockGrid(onPatternComplete: (List<Int>) -> Unit, modifier: Modifier = Modifier, isError: Boolean = false) {
    val selectedNodes = remember { mutableStateListOf<Int>() }
    var activePointer by remember { mutableStateOf<Offset?>(null) }
    val latestOnComplete by rememberUpdatedState(onPatternComplete)
    val haptics = LocalHapticFeedback.current

    val activeColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val haloColor =
        if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = HALO_ALPHA)
        }
    val inactiveColor = MaterialTheme.colorScheme.outline

    Surface(
        modifier =
        modifier
            .size(GridSize)
            .semantics { contentDescription = "3 by 3 pattern lock grid" },
        shape = LockItShapeTokens.ExtraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(LockItSpacing.GutterXl),
        ) {
            Canvas(
                modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val centers = computeNodeCenters(size.width.toFloat(), size.height.toFloat())
                        val hitPx = HitRadius.toPx()

                        fun findHitNode(point: Offset): Int? = (0 until NODE_COUNT).firstOrNull { idx ->
                            val c = centers[idx]
                            hypot(point.x - c.x, point.y - c.y) <= hitPx
                        }

                        detectDragGestures(
                            onDragStart = { start ->
                                selectedNodes.clear()
                                activePointer = start
                                findHitNode(start)?.let { node ->
                                    selectedNodes.add(node)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDrag = { change, _ ->
                                val pos = change.position
                                activePointer = pos
                                findHitNode(pos)?.let { node ->
                                    if (node !in selectedNodes) {
                                        selectedNodes.add(node)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onDragEnd = {
                                val completed = selectedNodes.toList()
                                activePointer = null
                                selectedNodes.clear()
                                if (completed.isNotEmpty()) {
                                    latestOnComplete(completed)
                                }
                            },
                            onDragCancel = {
                                activePointer = null
                                selectedNodes.clear()
                            },
                        )
                    },
            ) {
                val centers = computeNodeCenters(size.width, size.height)
                val strokePx = LineStrokeWidth.toPx()

                for (i in 0 until selectedNodes.size - 1) {
                    drawLine(
                        color = activeColor,
                        start = centers[selectedNodes[i]],
                        end = centers[selectedNodes[i + 1]],
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }

                val pointer = activePointer
                if (pointer != null && selectedNodes.isNotEmpty()) {
                    drawLine(
                        color = activeColor,
                        start = centers[selectedNodes.last()],
                        end = pointer,
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }

                for (idx in 0 until NODE_COUNT) {
                    val center = centers[idx]
                    val isSelected = idx in selectedNodes
                    if (isSelected) {
                        drawCircle(
                            color = haloColor,
                            radius = HaloRadius.toPx(),
                            center = center,
                        )
                        drawCircle(
                            color = activeColor,
                            radius = SelectedNodeRadius.toPx(),
                            center = center,
                        )
                    } else {
                        drawCircle(
                            color = inactiveColor,
                            radius = UnselectedNodeRadius.toPx(),
                            center = center,
                        )
                    }
                }
            }
        }
    }
}

private fun computeNodeCenters(width: Float, height: Float): List<Offset> {
    val stepX = width / GRID_DIMENSION
    val stepY = height / GRID_DIMENSION
    return buildList(NODE_COUNT) {
        for (row in 0 until GRID_DIMENSION) {
            for (col in 0 until GRID_DIMENSION) {
                add(Offset(x = (col + 0.5f) * stepX, y = (row + 0.5f) * stepY))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PatternLockGridPreview() {
    LockItTheme(dynamicColor = false) {
        Surface {
            Box(modifier = Modifier.padding(LockItSpacing.GutterLg)) {
                PatternLockGrid(onPatternComplete = {})
            }
        }
    }
}
