package com.example.model

import java.text.BreakIterator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class AnimatedLayerTransform(
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val scale: Float = 1f,
    val rotationZ: Float = 0f,
    val tiltX: Float = 0f,
    val tiltY: Float = 0f,
    val alpha: Float = 1f,
    val textRevealFraction: Float = 1f,
    val strokeRevealFraction: Float = 1f,
)

object AnimationMath {

    fun computeTransform(
        config: AnimationConfig,
        progress: Float,
        isTextLayer: Boolean,
    ): AnimatedLayerTransform {
        if (config.type == AnimationType.NONE) return AnimatedLayerTransform()
        val applies = when (config.target) {
            AnimationTarget.BOTH -> true
            AnimationTarget.TEXT_ONLY -> isTextLayer
            AnimationTarget.DRAWING_ONLY -> !isTextLayer
        }
        if (!applies) return AnimatedLayerTransform()

        val p = progress.coerceIn(0f, 1f)
        val rad = p * 2f * PI.toFloat()
        val amp = config.intensity.coerceIn(0.2f, 2f)

        val dirX = when (config.direction) {
            MotionDirection.HORIZONTAL -> 1f
            MotionDirection.ORBIT_3D -> cos(rad)
            else -> 0f
        }
        val dirY = when (config.direction) {
            MotionDirection.VERTICAL -> 1f
            MotionDirection.ORBIT_3D -> sin(rad)
            else -> 0f
        }

        return when (config.type) {
            AnimationType.NONE -> AnimatedLayerTransform()

            AnimationType.HAND_DRAW_REVEAL -> {
                // Draw smoothly from 0..0.78 then hold 0.78..1.0 so viewer can admire finished art
                val reveal = (p / 0.78f).coerceIn(0.02f, 1f)
                AnimatedLayerTransform(
                    scale = 0.96f + 0.04f * reveal,
                    textRevealFraction = reveal,
                    strokeRevealFraction = reveal,
                )
            }

            AnimationType.TYPEWRITER_REVEAL -> {
                val reveal = (p / 0.75f).coerceIn(0.05f, 1f)
                AnimatedLayerTransform(
                    textRevealFraction = reveal,
                    strokeRevealFraction = reveal,
                )
            }

            AnimationType.BOUNCE_POP -> {
                val wave = abs(sin(rad))
                val shift = -wave * 0.075f * amp
                AnimatedLayerTransform(
                    offsetXFraction = if (config.direction == MotionDirection.HORIZONTAL) shift else 0f,
                    offsetYFraction = if (config.direction != MotionDirection.HORIZONTAL) shift else 0f,
                    scale = 1f + (1f - wave) * 0.10f * amp,
                )
            }

            AnimationType.FLOAT_WAVE -> {
                val wave = sin(rad)
                AnimatedLayerTransform(
                    offsetXFraction = if (config.direction == MotionDirection.ORBIT_3D) {
                        dirX * 0.05f * amp
                    } else {
                        dirX * wave * 0.06f * amp
                    },
                    offsetYFraction = if (config.direction == MotionDirection.ORBIT_3D) {
                        dirY * 0.05f * amp
                    } else if (config.direction == MotionDirection.CENTER_PULSE) {
                        wave * 0.04f * amp
                    } else {
                        dirY * wave * 0.06f * amp
                    },
                    rotationZ = sin(rad + 0.5f) * 3.5f * amp,
                )
            }

            AnimationType.PULSE_HEARTBEAT -> {
                val pulse = abs(sin(rad * 2f)) * 0.16f * amp
                AnimatedLayerTransform(
                    scale = 1f + pulse,
                )
            }

            AnimationType.SPIN_3D_FLIP -> {
                when (config.direction) {
                    MotionDirection.VERTICAL -> AnimatedLayerTransform(
                        tiltX = sin(rad) * 32f * amp,
                        scale = 1f - abs(sin(rad)) * 0.05f,
                    )
                    MotionDirection.HORIZONTAL -> AnimatedLayerTransform(
                        tiltY = sin(rad) * 36f * amp,
                        scale = 1f - abs(sin(rad)) * 0.05f,
                    )
                    MotionDirection.ORBIT_3D -> AnimatedLayerTransform(
                        tiltX = cos(rad) * 24f * amp,
                        tiltY = sin(rad) * 30f * amp,
                    )
                    MotionDirection.CENTER_PULSE -> AnimatedLayerTransform(
                        rotationZ = p * 360f,
                    )
                }
            }

            AnimationType.SWING_PENDULUM -> {
                val swing = sin(rad) * 14f * amp
                AnimatedLayerTransform(
                    rotationZ = swing,
                    offsetXFraction = sin(rad) * 0.03f * amp,
                )
            }

            AnimationType.NEON_GLOW_BLINK -> {
                val glow = 0.48f + 0.52f * ((sin(rad * 2f) + 1f) / 2f)
                AnimatedLayerTransform(
                    alpha = glow.coerceIn(0.25f, 1f),
                    scale = 1f + (glow - 0.5f) * 0.06f * amp,
                )
            }
        }
    }

    /**
     * Slices Bengali Unicode text by grapheme clusters so vowel signs (কার) and conjuncts stay intact.
     */
    fun sliceBengaliTextByGrapheme(text: String, fraction: Float): String {
        if (fraction >= 0.99f || text.isEmpty()) return text
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(text)
        val boundaries = ArrayList<Int>()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            boundaries.add(end)
            end = iterator.next()
        }
        if (boundaries.isEmpty()) return text
        val count = (boundaries.size * fraction).toInt().coerceIn(1, boundaries.size)
        return text.substring(0, boundaries[count - 1])
    }

    /**
     * Slices hand-drawn strokes proportionally so HAND_DRAW_REVEAL draws stroke-by-stroke live.
     */
    fun sliceStrokesForProgress(
        strokes: List<CanvasBrushStroke>,
        fraction: Float,
    ): List<CanvasBrushStroke> {
        if (fraction >= 0.99f || strokes.isEmpty()) return strokes
        val totalPts = strokes.sumOf { it.points.size.coerceAtLeast(1) }
        if (totalPts == 0) return emptyList()
        var budget = (totalPts * fraction).toInt().coerceAtLeast(1)
        val result = ArrayList<CanvasBrushStroke>(strokes.size)
        for (stroke in strokes) {
            if (budget <= 0) break
            val pts = stroke.points
            if (pts.size <= budget) {
                result.add(stroke)
                budget -= pts.size.coerceAtLeast(1)
            } else {
                result.add(stroke.copy(points = pts.subList(0, budget.coerceAtLeast(1))))
                budget = 0
            }
        }
        return result
    }
}
