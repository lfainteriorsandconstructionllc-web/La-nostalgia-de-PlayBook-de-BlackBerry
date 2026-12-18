package com.lfa.bbplaybook.launcher

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlin.math.abs
import kotlin.math.sign

/**
 * Critically-damped Apple iOS spring curves:
 * - Zero abrupt cuts, zero overshoot jitter, honors finger release velocity naturally.
 */
internal object PlayBookIosPhysics {
    val SheetSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.92f,
        stiffness = 380f
    )

    val WindowMorphSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.91f,
        stiffness = 265f
    )

    val SnapBackSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.89f,
        stiffness = 390f
    )
}

/**
 * Tracks vertical finger movement 1:1 in ANY zone not consumed by an actively scrolling child:
 * - Uses stable pointerInput(Unit) + rememberUpdatedState so the gesture NEVER resets mid-flight.
 * - Taps (< touchSlop) and horizontal swipes pass through untouched.
 * - Forgiving vertical angle (verticalBiasRatio = 0.72f) so natural curved thumb swipes engage effortlessly.
 */
internal fun Modifier.iosUnconsumedVerticalDrag(
    enabled: Boolean = true,
    verticalBiasRatio: Float = 0.72f,
    canEngage: (startY: Float, dyFromStart: Float) -> Boolean = { _, _ -> true },
    onDragStart: () -> Unit = {},
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onDragEnd: (velocityX: Float, velocityY: Float) -> Unit,
    onDragCancel: () -> Unit = {}
): Modifier = composed {
    if (!enabled) return@composed Modifier

    val currentBias by rememberUpdatedState(verticalBiasRatio)
    val currentCanEngage by rememberUpdatedState(canEngage)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    Modifier.pointerInput(Unit) {
        val slop = viewConfiguration.touchSlop * 0.82f
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val pointerId = down.id
            val startY = down.position.y
            val velocityTracker = VelocityTracker()
            velocityTracker.addPosition(down.uptimeMillis, down.position)

            var totalDx = 0f
            var totalDy = 0f
            var lockedHorizontal = false
            var draggingVertically = false

            while (true) {
                val pass = if (draggingVertically) PointerEventPass.Initial else PointerEventPass.Main
                val event = awaitPointerEvent(pass)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                if (change == null || !change.pressed) {
                    if (draggingVertically) {
                        change?.consume()
                        val vel = velocityTracker.calculateVelocity()
                        currentOnDragEnd(vel.x, vel.y)
                    }
                    break
                }

                velocityTracker.addPosition(change.uptimeMillis, change.position)
                val delta = change.positionChange()

                if (!draggingVertically) {
                    if (change.isConsumed) {
                        break
                    }
                    totalDx += delta.x
                    totalDy += delta.y

                    if (!lockedHorizontal && abs(totalDx) > slop * 1.25f && abs(totalDx) > abs(totalDy) * 1.38f) {
                        lockedHorizontal = true
                        break
                    }

                    if (!lockedHorizontal && abs(totalDy) > slop && abs(totalDy) >= abs(totalDx) * currentBias) {
                        if (currentCanEngage(startY, totalDy)) {
                            draggingVertically = true
                            currentOnDragStart()
                            val initialDy = totalDy - (slop * sign(totalDy))
                            change.consume()
                            if (abs(initialDy) > 0.1f) {
                                currentOnDragDelta(totalDx * 0.4f, initialDy)
                            }
                        } else {
                            break
                        }
                    }
                } else {
                    change.consume()
                    if (abs(delta.x) > 0.01f || abs(delta.y) > 0.01f) {
                        currentOnDragDelta(delta.x, delta.y)
                    }
                }
            }
        }
    }
}
