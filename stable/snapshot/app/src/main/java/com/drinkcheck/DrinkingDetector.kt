package com.drinkcheck

import com.drinkcheck.models.FrameState
import java.util.ArrayDeque

class DrinkingDetector(
    private val distanceThreshold: Float = 0.16f,
    private val angleThreshold: Float = 95f,
    private val velocityThreshold: Float = 0.01f,
    private val minFrames: Int = 3,
    private val maxBuffer: Int = 12
) {
    private val frameBuffer = ArrayDeque<FrameState>(maxBuffer)

    data class Decision(
        val isDrinking: Boolean,
        val validFrames: Int
    )

    fun reset() {
        frameBuffer.clear()
    }

    fun update(state: FrameState): Decision {
        if (frameBuffer.size >= maxBuffer) {
            frameBuffer.removeFirst()
        }
        frameBuffer.addLast(state)

        val validFrames = frameBuffer.count {
            it.dist < distanceThreshold &&
                it.angle < angleThreshold &&
                it.velocity > velocityThreshold
        }

        return Decision(
            isDrinking = validFrames >= minFrames,
            validFrames = validFrames
        )
    }
}
