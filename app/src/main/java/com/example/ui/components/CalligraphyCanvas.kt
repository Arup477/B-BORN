package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.size
import com.example.model.AnimationMath
import com.example.model.AnimationType
import com.example.model.BrushTipStyle
import com.example.model.CalligraphyEffect
import com.example.model.CanvasBackground
import com.example.model.CanvasBrushStroke
import com.example.model.CanvasInteractionMode
import com.example.model.NormalizedPoint
import com.example.model.OrnamentStyle
import com.example.model.PhotoEditConfig
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFitMode
import com.example.model.StudioUiState
import com.example.model.TextBackdropStyle
import com.example.model.ThreeDConfig
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CalligraphyCanvas(
    state: StudioUiState,
    onTransformGesture: (panX: Float, panY: Float, zoomChange: Float, rotationChange: Float) -> Unit,
    onDrawingTransformGesture: (panX: Float, panY: Float, zoomChange: Float, rotationChange: Float) -> Unit = { _, _, _, _ -> },
    onAddBrushStroke: (List<NormalizedPoint>) -> Unit = {},
    onEraseAtPoint: (NormalizedPoint) -> Unit = {},
    onToggleAnimationPlay: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val activeStrokePoints = remember { mutableStateListOf<NormalizedPoint>() }
    var isDrawingNow by remember { mutableStateOf(false) }
    var animProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.animation.type, state.animation.isPlaying, state.animation.speed) {
        if (state.animation.type == AnimationType.NONE) {
            animProgress = 1f
            return@LaunchedEffect
        }
        if (!state.animation.isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        val cycleMs = (2400f / state.animation.speed.coerceIn(0.4f, 3f))
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaMs = (frameNanos - lastNanos) / 1_000_000f
                    animProgress = (animProgress + deltaMs / cycleMs) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    val textAnim = AnimationMath.computeTransform(state.animation, animProgress, isTextLayer = true)
    val drawAnim = AnimationMath.computeTransform(state.animation, animProgress, isTextLayer = false)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(state.aspectRatio.ratio),
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .pointerInput(state.interactionMode) {
                    if (state.interactionMode == CanvasInteractionMode.TEXT_MOVE) {
                        detectTransformGestures { _, pan, zoom, rotation ->
                            onTransformGesture(pan.x, pan.y, zoom, rotation)
                        }
                    } else if (state.interactionMode == CanvasInteractionMode.DRAWING_MOVE) {
                        detectTransformGestures { _, pan, zoom, rotation ->
                            onDrawingTransformGesture(pan.x, pan.y, zoom, rotation)
                        }
                    } else if (state.interactionMode == CanvasInteractionMode.BRUSH_DRAW) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                isDrawingNow = true
                                activeStrokePoints.clear()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                activeStrokePoints.add(
                                    NormalizedPoint(
                                        x = (offset.x / w).coerceIn(0f, 1f),
                                        y = (offset.y / h).coerceIn(0f, 1f),
                                    ),
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                activeStrokePoints.add(
                                    NormalizedPoint(
                                        x = (change.position.x / w).coerceIn(0f, 1f),
                                        y = (change.position.y / h).coerceIn(0f, 1f),
                                    ),
                                )
                            },
                            onDragEnd = {
                                if (activeStrokePoints.isNotEmpty()) {
                                    onAddBrushStroke(activeStrokePoints.toList())
                                }
                                activeStrokePoints.clear()
                                isDrawingNow = false
                            },
                            onDragCancel = {
                                activeStrokePoints.clear()
                                isDrawingNow = false
                            },
                        )
                    } else {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                onEraseAtPoint(
                                    NormalizedPoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f)),
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                onEraseAtPoint(
                                    NormalizedPoint((change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f)),
                                )
                            },
                        )
                    }
                }
                .pointerInput(state.interactionMode) {
                    if (state.interactionMode == CanvasInteractionMode.BRUSH_DRAW) {
                        detectTapGestures { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val pt = NormalizedPoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f))
                            onAddBrushStroke(listOf(pt, pt))
                        }
                    } else if (state.interactionMode == CanvasInteractionMode.ERASER) {
                        detectTapGestures { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            onEraseAtPoint(NormalizedPoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f)))
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            CanvasBackgroundLayer(
                background = state.selectedBackground,
                photoEdit = state.photoEdit,
            )

            if (state.showCanvasGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 6
                    val rows = 6
                    val gridColor = if (state.selectedBackground.isDark) {
                        Color.White.copy(alpha = 0.14f)
                    } else {
                        Color.Black.copy(alpha = 0.12f)
                    }
                    for (c in 1 until cols) {
                        val x = size.width * (c / cols.toFloat())
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    }
                    for (r in 1 until rows) {
                        val y = size.height * (r / rows.toFloat())
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    drawLine(
                        color = gridColor.copy(alpha = 0.35f),
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 1.4.dp.toPx(),
                    )
                    drawLine(
                        color = gridColor.copy(alpha = 0.35f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1.4.dp.toPx(),
                    )
                }
            }

            if (state.ornamentStyle != OrnamentStyle.NONE) {
                OrnamentOverlay(
                    style = state.ornamentStyle,
                    color = if (state.selectedBackground.isDark) {
                        state.accentColor.copy(alpha = 0.85f)
                    } else {
                        state.textColor.copy(alpha = 0.75f)
                    },
                    secondaryColor = state.accentColor.copy(alpha = 0.7f),
                )
            }

            val guide = state.bornoGuideText
            if (!guide.isNullOrBlank()) {
                Text(
                    text = guide,
                    style = TextStyle(
                        fontFamily = state.selectedFont.fontFamily,
                        fontSize = 156.sp,
                        color = if (state.selectedBackground.isDark) {
                            Color.White.copy(alpha = 0.14f)
                        } else {
                            Color.Black.copy(alpha = 0.11f)
                        },
                        textAlign = TextAlign.Center,
                    ),
                )
            }

            if (!state.paintOverText) {
                BrushStrokesLayer(
                    strokes = AnimationMath.sliceStrokesForProgress(state.brushStrokes, drawAnim.strokeRevealFraction),
                    livePoints = if (isDrawingNow) activeStrokePoints else emptyList(),
                    liveColor = state.brushColor,
                    liveWidthRatio = state.brushSizeDp / 340f,
                    liveOpacity = state.brushOpacity,
                    liveTipStyle = state.brushTipStyle,
                    offsetX = state.drawingOffsetX,
                    offsetY = state.drawingOffsetY,
                    scale = state.drawingScale,
                    rotationDeg = state.drawingRotationDeg,
                    anim = drawAnim,
                )
            }

            val rawDisplayText = state.text.ifBlank { "বাংলা ক্যালিগ্রাফি" }
            val displayText = if (textAnim.textRevealFraction < 0.99f) {
                AnimationMath.sliceBengaliTextByGrapheme(rawDisplayText, textAnim.textRevealFraction)
            } else {
                rawDisplayText
            }
            val lineHeightSp = (state.fontSizeSp * state.lineHeightMultiplier).sp
            val baseStyle = TextStyle(
                fontFamily = state.selectedFont.fontFamily,
                fontSize = state.fontSizeSp.sp,
                lineHeight = lineHeightSp,
                letterSpacing = state.letterSpacingSp.sp,
                textAlign = state.textAlign,
            )

            val boldStrokePx = if (state.isBoldCalligraphy) {
                with(density) { state.boldWeightPx.dp.toPx() * 0.55f }
            } else {
                0f
            }
            val outlineStrokePx = with(density) { state.outlineWidthDp.dp.toPx() * 1.4f } + boldStrokePx

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .alpha((state.textOpacity * textAnim.alpha).coerceIn(0f, 1f))
                    .graphicsLayer {
                        translationX = state.offsetX + textAnim.offsetXFraction * size.width
                        translationY = state.offsetY + textAnim.offsetYFraction * size.height
                        scaleX = textAnim.scale
                        scaleY = textAnim.scale
                        rotationZ = state.rotationDeg + textAnim.rotationZ
                        rotationX = state.threeD.tiltXDeg + textAnim.tiltX
                        rotationY = state.threeD.tiltYDeg + textAnim.tiltY
                        cameraDistance = 14f * density.density
                    }
                    .drawBehind {
                        drawTextBackdrop(
                            style = state.backdropStyle,
                            accentColor = state.accentColor,
                            textColor = state.textColor,
                        )
                    }
                    .padding(
                        horizontal = if (state.backdropStyle == TextBackdropStyle.RIBBON_BANNER || state.backdropStyle == TextBackdropStyle.HERITAGE_SEAL) 18.dp else 0.dp,
                        vertical = if (state.backdropStyle != TextBackdropStyle.NONE) 10.dp else 0.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.drawWithContent {
                            if (kotlin.math.abs(state.slantSkew) > 0.01f) {
                                drawIntoCanvas { canvas ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    canvas.nativeCanvas.save()
                                    canvas.nativeCanvas.translate(cx, cy)
                                    canvas.nativeCanvas.skew(state.slantSkew, 0f)
                                    canvas.nativeCanvas.translate(-cx, -cy)
                                    drawContent()
                                    canvas.nativeCanvas.restore()
                                }
                            } else {
                                drawContent()
                            }
                        },
                    ) {
                        ThreeDExtrudedCalligraphyWrapper(
                            text = displayText,
                            baseStyle = baseStyle,
                            accentColor = state.accentColor,
                            isBoldCalligraphy = state.isBoldCalligraphy,
                            boldStrokePx = boldStrokePx,
                            threeD = state.threeD,
                        ) {
                            StyledBanglaCalligraphyText(
                                text = displayText,
                                baseStyle = baseStyle,
                                effect = state.effect,
                                textColor = state.textColor,
                                accentColor = state.accentColor,
                                isBoldCalligraphy = state.isBoldCalligraphy,
                                boldStrokePx = boldStrokePx,
                                outlineStrokePx = outlineStrokePx,
                                shadowDepth = state.shadowDepthDp,
                            )
                        }
                    }

                    if (state.subtitleText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.subtitleText,
                            modifier = Modifier.fillMaxWidth(),
                            style = TextStyle(
                                fontFamily = state.selectedFont.fontFamily,
                                fontSize = state.subtitleSizeSp.sp,
                                textAlign = state.textAlign,
                                color = if (state.selectedBackground.isDark) state.accentColor else state.textColor.copy(alpha = 0.85f),
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.25f),
                                    offset = Offset(1f, 2f),
                                    blurRadius = 4f,
                                ),
                            ),
                        )
                    }
                }
            }

            if (state.paintOverText) {
                BrushStrokesLayer(
                    strokes = AnimationMath.sliceStrokesForProgress(state.brushStrokes, drawAnim.strokeRevealFraction),
                    livePoints = if (isDrawingNow) activeStrokePoints else emptyList(),
                    liveColor = state.brushColor,
                    liveWidthRatio = state.brushSizeDp / 340f,
                    liveOpacity = state.brushOpacity,
                    liveTipStyle = state.brushTipStyle,
                    offsetX = state.drawingOffsetX,
                    offsetY = state.drawingOffsetY,
                    scale = state.drawingScale,
                    rotationDeg = state.drawingRotationDeg,
                    anim = drawAnim,
                )
            }

            if (state.animation.type != AnimationType.NONE) {
                Surface(
                    onClick = onToggleAnimationPlay,
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .testTag("canvas_anim_play_toggle"),
                ) {
                    Icon(
                        imageVector = if (state.animation.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.animation.isPlaying) "বিরতি" else "চালান",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThreeDExtrudedCalligraphyWrapper(
    text: String,
    baseStyle: TextStyle,
    accentColor: Color,
    isBoldCalligraphy: Boolean,
    boldStrokePx: Float,
    threeD: ThreeDConfig,
    content: @Composable () -> Unit,
) {
    val depth = threeD.extrusionDepth.toInt().coerceIn(0, 24)
    val rad = Math.toRadians(threeD.extrusionAngleDeg.toDouble())
    val dirX = cos(rad).toFloat()
    val dirY = sin(rad).toFloat()
    val baseExtrudeColor = threeD.extrusionColor ?: lerp(accentColor, Color.Black, 0.35f)
    val farShadowColor = lerp(baseExtrudeColor, Color.Black, 0.55f)

    Box(contentAlignment = Alignment.Center) {
        if (depth > 0) {
            for (step in depth downTo 1) {
                val t = step / depth.toFloat()
                val layerColor = lerp(baseExtrudeColor, farShadowColor, t * 0.72f)
                val shift = step * 1.45f
                Text(
                    text = text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationX = dirX * shift
                            translationY = dirY * shift
                        },
                    style = baseStyle.copy(
                        color = layerColor,
                        drawStyle = if (isBoldCalligraphy && boldStrokePx > 0f) {
                            Stroke(width = boldStrokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                        } else null,
                    ),
                )
            }
        }

        if (threeD.isBevelHighlight) {
            Text(
                text = text,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = -1.6f
                        translationY = -1.6f
                    },
                style = baseStyle.copy(
                    color = Color.White.copy(alpha = 0.65f),
                    drawStyle = if (isBoldCalligraphy && boldStrokePx > 0f) {
                        Stroke(width = boldStrokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                    } else null,
                ),
            )
        }

        content()
    }
}

@Composable
private fun BrushStrokesLayer(
    strokes: List<CanvasBrushStroke>,
    livePoints: List<NormalizedPoint>,
    liveColor: Color,
    liveWidthRatio: Float,
    liveOpacity: Float,
    liveTipStyle: BrushTipStyle,
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    rotationDeg: Float,
    anim: com.example.model.AnimatedLayerTransform,
) {
    val density = LocalDensity.current
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(anim.alpha)
            .graphicsLayer {
                translationX = offsetX + anim.offsetXFraction * size.width
                translationY = offsetY + anim.offsetYFraction * size.height
                scaleX = scale * anim.scale
                scaleY = scale * anim.scale
                rotationZ = rotationDeg + anim.rotationZ
                rotationX = anim.tiltX
                rotationY = anim.tiltY
                cameraDistance = 14f * density.density
            },
    ) {
        val minDim = minOf(size.width, size.height)
        for (stroke in strokes) {
            drawSingleBrushStroke(
                points = stroke.points,
                color = stroke.color,
                strokeWidthPx = stroke.widthRatio * minDim,
                opacity = stroke.opacity,
                tipStyle = stroke.tipStyle,
            )
        }
        if (livePoints.isNotEmpty()) {
            drawSingleBrushStroke(
                points = livePoints,
                color = liveColor,
                strokeWidthPx = liveWidthRatio * minDim,
                opacity = liveOpacity,
                tipStyle = liveTipStyle,
            )
        }
    }
}

private fun DrawScope.drawSingleBrushStroke(
    points: List<NormalizedPoint>,
    color: Color,
    strokeWidthPx: Float,
    opacity: Float,
    tipStyle: BrushTipStyle,
) {
    if (points.isEmpty()) return
    val path = Path().apply {
        val first = points.first()
        moveTo(first.x * size.width, first.y * size.height)
        if (points.size == 1) {
            lineTo(first.x * size.width + 0.5f, first.y * size.height + 0.5f)
        } else {
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val px = prev.x * size.width
                val py = prev.y * size.height
                val cx = curr.x * size.width
                val cy = curr.y * size.height
                quadraticTo(px, py, (px + cx) / 2f, (py + cy) / 2f)
            }
            val last = points.last()
            lineTo(last.x * size.width, last.y * size.height)
        }
    }

    when (tipStyle) {
        BrushTipStyle.CALLIGRAPHY_PEN -> {
            drawPath(
                path = path,
                color = color.copy(alpha = opacity),
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Square, join = StrokeJoin.Round),
            )
        }

        BrushTipStyle.SMOOTH_PEN -> {
            drawPath(
                path = path,
                color = color.copy(alpha = opacity),
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        BrushTipStyle.NEON_GLOW -> {
            drawPath(
                path = path,
                color = color.copy(alpha = opacity * 0.28f),
                style = Stroke(width = strokeWidthPx * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = BlendMode.SrcOver,
            )
            drawPath(
                path = path,
                color = color.copy(alpha = opacity * 0.55f),
                style = Stroke(width = strokeWidthPx * 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = path,
                color = Color.White.copy(alpha = opacity * 0.92f),
                style = Stroke(width = strokeWidthPx * 0.65f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

fun buildPhotoColorMatrix(photoEdit: PhotoEditConfig): ColorMatrix {
    val sat = when (photoEdit.filterPreset) {
        PhotoFilterPreset.BW_NOIR -> 0f
        PhotoFilterPreset.VIVID_POP -> (photoEdit.saturation * 1.4f).coerceIn(0f, 2f)
        PhotoFilterPreset.SEPIA_VINTAGE -> (photoEdit.saturation * 0.45f).coerceIn(0f, 2f)
        else -> photoEdit.saturation
    }

    val mat = ColorMatrix().apply { setToSaturation(sat) }

    val contrast = when (photoEdit.filterPreset) {
        PhotoFilterPreset.BW_NOIR -> photoEdit.contrast * 1.18f
        PhotoFilterPreset.VIVID_POP -> photoEdit.contrast * 1.12f
        else -> photoEdit.contrast
    }
    val translate = (1f - contrast) * 127.5f + photoEdit.brightness * 255f

    val rScale = when (photoEdit.filterPreset) {
        PhotoFilterPreset.SEPIA_VINTAGE -> 1.12f
        PhotoFilterPreset.WARM_SUNSET -> 1.15f
        PhotoFilterPreset.COOL_MONSOON -> 0.88f
        else -> 1f
    }
    val gScale = when (photoEdit.filterPreset) {
        PhotoFilterPreset.SEPIA_VINTAGE -> 0.98f
        PhotoFilterPreset.WARM_SUNSET -> 1.02f
        PhotoFilterPreset.COOL_MONSOON -> 1.02f
        else -> 1f
    }
    val bScale = when (photoEdit.filterPreset) {
        PhotoFilterPreset.SEPIA_VINTAGE -> 0.78f
        PhotoFilterPreset.WARM_SUNSET -> 0.85f
        PhotoFilterPreset.COOL_MONSOON -> 1.16f
        else -> 1f
    }

    val adjust = ColorMatrix(
        floatArrayOf(
            contrast * rScale, 0f, 0f, 0f, translate,
            0f, contrast * gScale, 0f, 0f, translate,
            0f, 0f, contrast * bScale, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    mat.timesAssign(adjust)
    return mat
}

@Composable
private fun CanvasBackgroundLayer(
    background: CanvasBackground,
    photoEdit: PhotoEditConfig,
) {
    val colorFilter = remember(photoEdit) { ColorFilter.colorMatrix(buildPhotoColorMatrix(photoEdit)) }
    val blurModifier = if (photoEdit.blurDp > 0.5f) {
        Modifier.blur(photoEdit.blurDp.dp)
    } else {
        Modifier
    }
    val contentScale = if (photoEdit.fitMode == PhotoFitMode.CROP) ContentScale.Crop else ContentScale.Fit

    when (background) {
        CanvasBackground.TransparentSticker -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = 18.dp.toPx()
                val cols = (size.width / cell).toInt() + 1
                val rows = (size.height / cell).toInt() + 1
                for (r in 0..rows) {
                    for (c in 0..cols) {
                        val isLight = (r + c) % 2 == 0
                        drawRect(
                            color = if (isLight) Color(0xFFF6F2EC) else Color(0xFFE5DDD2),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell),
                        )
                    }
                }
            }
        }

        is CanvasBackground.Solid -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(background.color),
            )
        }

        is CanvasBackground.Gradient -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(background.startColor, background.endColor),
                        ),
                    ),
            )
        }

        is CanvasBackground.Artwork -> {
            Image(
                painter = painterResource(id = background.drawableRes),
                contentDescription = background.labelBangla,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier),
                contentScale = contentScale,
                colorFilter = colorFilter,
            )
            if (photoEdit.scrimAlpha > 0.02f && background.isDark) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = photoEdit.scrimAlpha * 0.45f)),
                )
            }
        }

        is CanvasBackground.CustomPhoto -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                AsyncImage(
                    model = background.uriString,
                    contentDescription = background.labelBangla,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                    contentScale = contentScale,
                    colorFilter = colorFilter,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = photoEdit.scrimAlpha)),
                )
            }
        }
    }
}

private fun DrawScope.drawTextBackdrop(
    style: TextBackdropStyle,
    accentColor: Color,
    textColor: Color,
) {
    when (style) {
        TextBackdropStyle.NONE -> Unit

        TextBackdropStyle.RIBBON_BANNER -> {
            drawRoundRect(
                color = accentColor.copy(alpha = 0.92f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            )
            val inset = 5.dp.toPx()
            drawRoundRect(
                color = textColor.copy(alpha = 0.35f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }

        TextBackdropStyle.BRUSH_UNDERLINE -> {
            val y = size.height - 4.dp.toPx()
            val path = Path().apply {
                moveTo(size.width * 0.14f, y)
                quadraticTo(size.width * 0.5f, y - 9.dp.toPx(), size.width * 0.86f, y + 2.dp.toPx())
            }
            drawPath(
                path = path,
                color = accentColor.copy(alpha = 0.85f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        TextBackdropStyle.HERITAGE_SEAL -> {
            drawRoundRect(
                color = accentColor.copy(alpha = 0.12f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 2.4.dp.toPx()),
            )
        }
    }
}

@Composable
fun StyledBanglaCalligraphyText(
    text: String,
    baseStyle: TextStyle,
    effect: CalligraphyEffect,
    textColor: Color,
    accentColor: Color,
    isBoldCalligraphy: Boolean,
    boldStrokePx: Float,
    outlineStrokePx: Float,
    shadowDepth: Float,
    maxLines: Int = Int.MAX_VALUE,
) {
    val fillModifier = Modifier.fillMaxWidth()

    @Composable
    fun BoldCoreOverlay(color: Color? = null, brush: Brush? = null) {
        if (isBoldCalligraphy && boldStrokePx > 0f) {
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = if (brush != null) {
                    baseStyle.copy(
                        brush = brush,
                        drawStyle = Stroke(
                            width = boldStrokePx,
                            join = StrokeJoin.Round,
                            cap = StrokeCap.Round,
                        ),
                    )
                } else {
                    baseStyle.copy(
                        color = color ?: textColor,
                        drawStyle = Stroke(
                            width = boldStrokePx,
                            join = StrokeJoin.Round,
                            cap = StrokeCap.Round,
                        ),
                    )
                },
            )
        }
    }

    when (effect) {
        CalligraphyEffect.CLASSIC_INK -> {
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = textColor,
                    shadow = if (shadowDepth > 0.5f) {
                        Shadow(
                            color = Color.Black.copy(alpha = 0.22f),
                            offset = Offset(shadowDepth * 0.6f, shadowDepth * 0.8f),
                            blurRadius = shadowDepth * 1.4f,
                        )
                    } else null,
                ),
            )
        }

        CalligraphyEffect.BOLD_OUTLINE -> {
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = accentColor,
                    drawStyle = Stroke(
                        width = outlineStrokePx.coerceAtLeast(4f),
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round,
                    ),
                    shadow = if (shadowDepth > 0.5f) {
                        Shadow(
                            color = Color.Black.copy(alpha = 0.28f),
                            offset = Offset(shadowDepth * 0.7f, shadowDepth * 0.9f),
                            blurRadius = shadowDepth * 1.2f,
                        )
                    } else null,
                ),
            )
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(color = textColor),
            )
        }

        CalligraphyEffect.DOUBLE_OUTLINE -> {
            val outerWidth = outlineStrokePx.coerceAtLeast(5f) * 1.9f
            val innerWidth = outlineStrokePx.coerceAtLeast(4f) * 1.05f
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = textColor,
                    drawStyle = Stroke(
                        width = outerWidth,
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round,
                    ),
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.30f),
                        offset = Offset(3f, 5f),
                        blurRadius = 8f,
                    ),
                ),
            )
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = accentColor,
                    drawStyle = Stroke(
                        width = innerWidth,
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round,
                    ),
                ),
            )
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(color = textColor),
            )
        }

        CalligraphyEffect.BLOCK_SHADOW_3D -> {
            val steps = shadowDepth.toInt().coerceIn(3, 10)
            for (step in steps downTo 1) {
                val shift = step * 1.5f
                Text(
                    text = text,
                    modifier = fillModifier.graphicsLayer {
                        translationX = shift
                        translationY = shift
                    },
                    maxLines = maxLines,
                    style = baseStyle.copy(
                        color = accentColor,
                        drawStyle = if (isBoldCalligraphy && boldStrokePx > 0f) {
                            Stroke(width = boldStrokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                        } else null,
                    ),
                )
            }
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(color = textColor),
            )
        }

        CalligraphyEffect.LONG_SHADOW -> {
            val steps = shadowDepth.toInt().coerceIn(6, 16)
            for (step in steps downTo 1) {
                val shift = step * 1.7f
                Text(
                    text = text,
                    modifier = fillModifier.graphicsLayer {
                        translationX = shift * 0.85f
                        translationY = shift
                    },
                    maxLines = maxLines,
                    style = baseStyle.copy(
                        color = accentColor.copy(alpha = 0.92f),
                        drawStyle = if (isBoldCalligraphy && boldStrokePx > 0f) {
                            Stroke(width = boldStrokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                        } else null,
                    ),
                )
            }
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(color = textColor),
            )
        }

        CalligraphyEffect.SHANTINIKETAN_GOLD -> {
            val gradientBrush = Brush.linearGradient(
                colors = listOf(textColor, accentColor, textColor.copy(alpha = 0.92f), accentColor),
            )
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = Color.Black.copy(alpha = 0.34f),
                    drawStyle = Stroke(width = boldStrokePx + 4f, join = StrokeJoin.Round),
                ),
            )
            BoldCoreOverlay(brush = gradientBrush)
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    brush = gradientBrush,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.35f),
                        offset = Offset(2f, 4f),
                        blurRadius = 6f,
                    ),
                ),
            )
        }

        CalligraphyEffect.METALLIC_FIRE -> {
            val fireBrush = Brush.verticalGradient(
                colors = listOf(accentColor, textColor, accentColor.copy(alpha = 0.88f)),
            )
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = Color(0xFF1D0D09),
                    drawStyle = Stroke(width = outlineStrokePx.coerceAtLeast(5f), join = StrokeJoin.Round),
                ),
            )
            BoldCoreOverlay(brush = fireBrush)
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(brush = fireBrush),
            )
        }

        CalligraphyEffect.ALPONA_GLOW -> {
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = accentColor.copy(alpha = 0.85f),
                    shadow = Shadow(
                        color = accentColor,
                        offset = Offset.Zero,
                        blurRadius = (shadowDepth * 4f).coerceAtLeast(16f),
                    ),
                ),
            )
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = textColor,
                    shadow = Shadow(
                        color = accentColor.copy(alpha = 0.7f),
                        offset = Offset.Zero,
                        blurRadius = 12f,
                    ),
                ),
            )
        }

        CalligraphyEffect.DOUBLE_STAMP -> {
            val offsetDist = (shadowDepth * 1.4f).coerceAtLeast(6f)
            Text(
                text = text,
                modifier = fillModifier.graphicsLayer {
                    translationX = offsetDist
                    translationY = offsetDist * 0.85f
                },
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = accentColor.copy(alpha = 0.78f),
                    drawStyle = if (isBoldCalligraphy && boldStrokePx > 0f) {
                        Stroke(width = boldStrokePx, join = StrokeJoin.Round)
                    } else null,
                ),
            )
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(color = textColor),
            )
        }

        CalligraphyEffect.RETRO_STRIPE -> {
            val d = (shadowDepth * 1.1f).coerceAtLeast(5f)
            Text(
                text = text,
                modifier = fillModifier.graphicsLayer {
                    translationX = d * 1.6f
                    translationY = d * 1.6f
                },
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = Color(0xFF1A1412),
                    drawStyle = if (isBoldCalligraphy && boldStrokePx > 0f) {
                        Stroke(width = boldStrokePx, join = StrokeJoin.Round)
                    } else null,
                ),
            )
            Text(
                text = text,
                modifier = fillModifier.graphicsLayer {
                    translationX = d * 0.8f
                    translationY = d * 0.8f
                },
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = accentColor,
                    drawStyle = if (isBoldCalligraphy && boldStrokePx > 0f) {
                        Stroke(width = boldStrokePx, join = StrokeJoin.Round)
                    } else null,
                ),
            )
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(color = textColor),
            )
        }

        CalligraphyEffect.HOLLOW_STROKE -> {
            Text(
                text = text,
                modifier = fillModifier.graphicsLayer {
                    translationX = 4f
                    translationY = 4f
                },
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = accentColor.copy(alpha = 0.65f),
                    drawStyle = Stroke(
                        width = (boldStrokePx + 4f).coerceAtLeast(4.5f),
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round,
                    ),
                ),
            )
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = textColor,
                    drawStyle = Stroke(
                        width = (boldStrokePx + 4f).coerceAtLeast(4.5f),
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round,
                    ),
                ),
            )
        }

        CalligraphyEffect.HIGHLIGHT_BRUSH -> {
            Text(
                text = text,
                modifier = fillModifier.graphicsLayer {
                    translationX = 3f
                    translationY = 3f
                },
                maxLines = maxLines,
                style = baseStyle.copy(
                    color = Color.Black.copy(alpha = 0.28f),
                ),
            )
            BoldCoreOverlay()
            Text(
                text = text,
                modifier = fillModifier,
                maxLines = maxLines,
                style = baseStyle.copy(color = textColor),
            )
        }
    }
}

@Composable
private fun OrnamentOverlay(
    style: OrnamentStyle,
    color: Color,
    secondaryColor: Color,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        when (style) {
            OrnamentStyle.NONE -> Unit

            OrnamentStyle.CALLIGRAPHY_SWASH -> {
                drawCalligraphySwash(color, yRatio = 0.14f, flip = false)
                drawCalligraphySwash(color, yRatio = 0.86f, flip = true)
            }

            OrnamentStyle.ALPONA_LOTUS -> {
                drawAlponaLotusMotif(color, secondaryColor, centerY = size.height * 0.13f, upright = true)
                drawAlponaLotusMotif(color, secondaryColor, centerY = size.height * 0.87f, upright = false)
            }

            OrnamentStyle.TERRACOTTA_DIAMOND -> {
                drawTerracottaBorderLine(color, secondaryColor, y = size.height * 0.12f)
                drawTerracottaBorderLine(color, secondaryColor, y = size.height * 0.88f)
            }

            OrnamentStyle.POILA_FRAME -> {
                val pad = 16.dp.toPx()
                drawRoundRect(
                    color = color,
                    topLeft = Offset(pad, pad),
                    size = Size(size.width - pad * 2, size.height - pad * 2),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 2.2.dp.toPx()),
                )
                val innerPad = 23.dp.toPx()
                drawRoundRect(
                    color = secondaryColor,
                    topLeft = Offset(innerPad, innerPad),
                    size = Size(size.width - innerPad * 2, size.height - innerPad * 2),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                val dotOffset = 16.dp.toPx()
                val r = 4.dp.toPx()
                drawCircle(color, r, Offset(dotOffset, dotOffset))
                drawCircle(color, r, Offset(size.width - dotOffset, dotOffset))
                drawCircle(color, r, Offset(dotOffset, size.height - dotOffset))
                drawCircle(color, r, Offset(size.width - dotOffset, size.height - dotOffset))
            }
        }
    }
}

private fun DrawScope.drawCalligraphySwash(color: Color, yRatio: Float, flip: Boolean) {
    val cx = size.width / 2f
    val cy = size.height * yRatio
    val span = size.width * 0.34f
    val curveLift = if (flip) -14.dp.toPx() else 14.dp.toPx()

    val path = Path().apply {
        moveTo(cx - span, cy)
        cubicTo(
            cx - span * 0.55f, cy - curveLift,
            cx - span * 0.25f, cy + curveLift,
            cx, cy,
        )
        cubicTo(
            cx + span * 0.25f, cy - curveLift,
            cx + span * 0.55f, cy + curveLift,
            cx + span, cy,
        )
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
    )
    drawCircle(color = color, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
    drawCircle(color = color, radius = 2.2.dp.toPx(), center = Offset(cx - span - 8.dp.toPx(), cy))
    drawCircle(color = color, radius = 2.2.dp.toPx(), center = Offset(cx + span + 8.dp.toPx(), cy))
}

private fun DrawScope.drawAlponaLotusMotif(
    color: Color,
    secondary: Color,
    centerY: Float,
    upright: Boolean,
) {
    val cx = size.width / 2f
    val dir = if (upright) -1f else 1f
    val petalH = 16.dp.toPx()
    val petalW = 9.dp.toPx()

    val centerPetal = Path().apply {
        moveTo(cx, centerY)
        quadraticTo(cx - petalW, centerY + dir * petalH * 0.55f, cx, centerY + dir * petalH)
        quadraticTo(cx + petalW, centerY + dir * petalH * 0.55f, cx, centerY)
    }
    drawPath(centerPetal, color = color)

    for (sign in listOf(-1f, 1f)) {
        val sidePetal = Path().apply {
            moveTo(cx + sign * 4.dp.toPx(), centerY + dir * 2.dp.toPx())
            quadraticTo(
                cx + sign * (petalW * 2.2f),
                centerY + dir * petalH * 0.35f,
                cx + sign * (petalW * 1.6f),
                centerY + dir * petalH * 0.78f,
            )
            quadraticTo(
                cx + sign * (petalW * 0.8f),
                centerY + dir * petalH * 0.45f,
                cx + sign * 4.dp.toPx(),
                centerY + dir * 2.dp.toPx(),
            )
        }
        drawPath(sidePetal, color = secondary)
    }

    val lineY = centerY - dir * 3.dp.toPx()
    val startOffset = 28.dp.toPx()
    val endOffset = size.width * 0.30f
    drawLine(
        color = color,
        start = Offset(cx - startOffset, lineY),
        end = Offset(cx - endOffset, lineY),
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(cx + startOffset, lineY),
        end = Offset(cx + endOffset, lineY),
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round,
    )
    for (i in 1..3) {
        val dotX = cx + i * 10.dp.toPx()
        val dotXLeft = cx - i * 10.dp.toPx()
        if (i == 3) {
            drawCircle(color, 2.5.dp.toPx(), Offset(cx - endOffset - 7.dp.toPx(), lineY))
            drawCircle(color, 2.5.dp.toPx(), Offset(cx + endOffset + 7.dp.toPx(), lineY))
        } else {
            drawCircle(secondary, 1.5.dp.toPx(), Offset(dotX, lineY - dir * 8.dp.toPx()))
            drawCircle(secondary, 1.5.dp.toPx(), Offset(dotXLeft, lineY - dir * 8.dp.toPx()))
        }
    }
}

private fun DrawScope.drawTerracottaBorderLine(color: Color, secondary: Color, y: Float) {
    val cx = size.width / 2f
    val span = size.width * 0.32f
    drawLine(
        color = color,
        start = Offset(cx - span, y),
        end = Offset(cx + span, y),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round,
    )
    val count = 7
    val step = (span * 1.7f) / (count - 1)
    val startX = cx - (span * 0.85f)
    for (i in 0 until count) {
        val dx = startX + i * step
        val dSize = if (i == count / 2) 6.dp.toPx() else 3.8.dp.toPx()
        val diamond = Path().apply {
            moveTo(dx, y - dSize)
            lineTo(dx + dSize, y)
            lineTo(dx, y + dSize)
            lineTo(dx - dSize, y)
            close()
        }
        drawPath(diamond, color = if (i % 2 == 0) color else secondary)
    }
}
