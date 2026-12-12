package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import android.graphics.Camera
import android.graphics.Matrix
import androidx.compose.ui.graphics.lerp
import com.example.model.AnimatedLayerTransform
import com.example.model.AnimationMath
import com.example.model.BrushTipStyle
import com.example.model.CalligraphyEffect
import com.example.model.CanvasBackground
import com.example.model.CanvasBrushStroke
import com.example.model.ExportFormat
import com.example.model.OrnamentStyle
import com.example.model.PhotoEditConfig
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFitMode
import com.example.model.StudioUiState
import com.example.model.TextBackdropStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.cos
import kotlin.math.sin

object CalligraphyBitmapRenderer {

    suspend fun renderToBitmap(
        context: Context,
        state: StudioUiState,
        forceTransparent: Boolean = false,
        animProgress: Float = 1f,
        scaleOverride: Float = 1f,
        opaquePaperForTransparent: Boolean = false,
    ): Bitmap = withContext(Dispatchers.Default) {
        val exportW = (state.aspectRatio.exportWidth * scaleOverride).toInt().coerceAtLeast(160)
        val exportH = (state.aspectRatio.exportHeight * scaleOverride).toInt().coerceAtLeast(160)
        val bitmap = Bitmap.createBitmap(exportW, exportH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val textAnim = AnimationMath.computeTransform(state.animation, animProgress, isTextLayer = true)
        val drawAnim = AnimationMath.computeTransform(state.animation, animProgress, isTextLayer = false)

        if (!forceTransparent) {
            if (opaquePaperForTransparent && state.selectedBackground == CanvasBackground.TransparentSticker) {
                canvas.drawColor(android.graphics.Color.rgb(253, 248, 240))
            } else {
                drawBackground(context, canvas, exportW, exportH, state.selectedBackground, state.photoEdit)
            }
        }

        val ornamentPrimary = if (state.selectedBackground.isDark && !forceTransparent) {
            state.accentColor.copy(alpha = 0.85f).toArgb()
        } else {
            state.textColor.copy(alpha = 0.75f).toArgb()
        }
        val ornamentSecondary = state.accentColor.copy(alpha = 0.7f).toArgb()
        drawOrnament(canvas, exportW, exportH, state.ornamentStyle, ornamentPrimary, ornamentSecondary)

        val scaleFactor = minOf(exportW, exportH) / 340f

        if (!state.paintOverText && state.brushStrokes.isNotEmpty()) {
            val sliced = AnimationMath.sliceStrokesForProgress(state.brushStrokes, drawAnim.strokeRevealFraction)
            drawBrushStrokes(canvas, exportW, exportH, scaleFactor, state, sliced, drawAnim)
        }

        val rawDisplayText = state.text.ifBlank { "বাংলা ক্যালিগ্রাফি" }
        val displayText = if (textAnim.textRevealFraction < 0.99f) {
            AnimationMath.sliceBengaliTextByGrapheme(rawDisplayText, textAnim.textRevealFraction)
        } else {
            rawDisplayText
        }
        val typeface = resolveTypeface(context, state)
        val textWidth = (exportW * 0.82f).toInt()
        val textSizePx = state.fontSizeSp * scaleFactor
        val boldStrokePx = if (state.isBoldCalligraphy) {
            state.boldWeightPx * scaleFactor * 0.55f
        } else {
            0f
        }
        val outlineStrokePx = (state.outlineWidthDp * scaleFactor * 1.4f) + boldStrokePx

        val alignment = when (state.textAlign) {
            TextAlign.Left, TextAlign.Start -> Layout.Alignment.ALIGN_NORMAL
            TextAlign.Right, TextAlign.End -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }

        val effectiveOpacity = (state.textOpacity * textAnim.alpha).coerceIn(0f, 1f)

        fun makePaint(
            color: Int,
            style: Paint.Style = Paint.Style.FILL,
            strokeWidth: Float = 0f,
            sizePx: Float = textSizePx,
        ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = sizePx
            this.color = color
            this.alpha = (android.graphics.Color.alpha(color) * effectiveOpacity).toInt().coerceIn(0, 255)
            this.style = style
            this.strokeWidth = strokeWidth
            this.strokeJoin = Paint.Join.ROUND
            this.strokeCap = Paint.Cap.ROUND
            this.letterSpacing = state.letterSpacingSp / 16f
        }

        fun makeLayout(paint: TextPaint, content: String = displayText): StaticLayout =
            StaticLayout.Builder.obtain(content, 0, content.length, paint, textWidth)
                .setAlignment(alignment)
                .setLineSpacing(0f, state.lineHeightMultiplier * 0.92f)
                .setIncludePad(false)
                .build()

        val measureLayout = makeLayout(makePaint(state.textColor.toArgb()))
        val subtitleLayout = if (state.subtitleText.isNotBlank()) {
            val subColor = if (state.selectedBackground.isDark && !forceTransparent) {
                state.accentColor.toArgb()
            } else {
                state.textColor.copy(alpha = 0.85f).toArgb()
            }
            makeLayout(makePaint(subColor, sizePx = state.subtitleSizeSp * scaleFactor), state.subtitleText)
        } else null

        val totalH = measureLayout.height + (subtitleLayout?.let { it.height + (10f * scaleFactor).toInt() } ?: 0)
        val tx = (exportW - textWidth) / 2f + state.offsetX * scaleFactor + textAnim.offsetXFraction * exportW
        val ty = (exportH - totalH) / 2f + state.offsetY * scaleFactor + textAnim.offsetYFraction * exportH

        canvas.save()
        canvas.translate(tx, ty)
        canvas.scale(textAnim.scale, textAnim.scale, textWidth / 2f, totalH / 2f)
        canvas.rotate(state.rotationDeg + textAnim.rotationZ, textWidth / 2f, totalH / 2f)

        val effTiltX = state.threeD.tiltXDeg + textAnim.tiltX
        val effTiltY = state.threeD.tiltYDeg + textAnim.tiltY
        if (kotlin.math.abs(effTiltX) > 0.2f || kotlin.math.abs(effTiltY) > 0.2f) {
            val camera = Camera()
            val matrix = Matrix()
            camera.save()
            camera.setLocation(0f, 0f, -14f * scaleFactor)
            camera.rotateX(effTiltX)
            camera.rotateY(effTiltY)
            camera.getMatrix(matrix)
            camera.restore()
            matrix.preTranslate(-textWidth / 2f, -totalH / 2f)
            matrix.postTranslate(textWidth / 2f, totalH / 2f)
            canvas.concat(matrix)
        }

        drawBackdrop(
            canvas = canvas,
            style = state.backdropStyle,
            width = textWidth.toFloat(),
            height = totalH.toFloat(),
            scaleFactor = scaleFactor,
            accentColorInt = state.accentColor.toArgb(),
            textColorInt = state.textColor.toArgb(),
        )

        canvas.save()
        if (kotlin.math.abs(state.slantSkew) > 0.01f) {
            canvas.translate(textWidth / 2f, measureLayout.height / 2f)
            canvas.skew(state.slantSkew, 0f)
            canvas.translate(-textWidth / 2f, -measureLayout.height / 2f)
        }

        val mainColorInt = state.textColor.toArgb()
        val accentColorInt = state.accentColor.toArgb()

        // 3D Extrusion depth & Bevel highlight layers
        val extDepth = state.threeD.extrusionDepth.toInt().coerceIn(0, 24)
        if (extDepth > 0) {
            val rad = Math.toRadians(state.threeD.extrusionAngleDeg.toDouble())
            val dirX = cos(rad).toFloat()
            val dirY = sin(rad).toFloat()
            val baseExtrude = state.threeD.extrusionColor ?: lerp(state.accentColor, androidx.compose.ui.graphics.Color.Black, 0.35f)
            val farExtrude = lerp(baseExtrude, androidx.compose.ui.graphics.Color.Black, 0.55f)
            val extStyle = if (isBoldActive(state, boldStrokePx)) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
            for (step in extDepth downTo 1) {
                val t = step / extDepth.toFloat()
                val layerColorInt = lerp(baseExtrude, farExtrude, t * 0.72f).toArgb()
                val shift = step * 1.45f * scaleFactor * 0.8f
                canvas.save()
                canvas.translate(dirX * shift, dirY * shift)
                makeLayout(makePaint(layerColorInt, extStyle, boldStrokePx)).draw(canvas)
                canvas.restore()
            }
        }
        if (state.threeD.isBevelHighlight) {
            val bevelColor = android.graphics.Color.argb(165, 255, 255, 255)
            val bevelStyle = if (isBoldActive(state, boldStrokePx)) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
            canvas.save()
            canvas.translate(-1.6f * scaleFactor, -1.6f * scaleFactor)
            makeLayout(makePaint(bevelColor, bevelStyle, boldStrokePx)).draw(canvas)
            canvas.restore()
        }

        when (state.effect) {
            CalligraphyEffect.CLASSIC_INK -> {
                if (state.shadowDepthDp > 0.5f) {
                    val sp = makePaint(android.graphics.Color.argb(60, 0, 0, 0))
                    canvas.save()
                    canvas.translate(state.shadowDepthDp * scaleFactor * 0.4f, state.shadowDepthDp * scaleFactor * 0.6f)
                    makeLayout(sp).draw(canvas)
                    canvas.restore()
                }
                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }

            CalligraphyEffect.BOLD_OUTLINE -> {
                val outlinePaint = makePaint(accentColorInt, Paint.Style.STROKE, outlineStrokePx.coerceAtLeast(10f))
                makeLayout(outlinePaint).draw(canvas)
                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }

            CalligraphyEffect.DOUBLE_OUTLINE -> {
                val outerW = outlineStrokePx.coerceAtLeast(10f) * 1.9f
                val innerW = outlineStrokePx.coerceAtLeast(8f) * 1.05f
                makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, outerW)).draw(canvas)
                makeLayout(makePaint(accentColorInt, Paint.Style.STROKE, innerW)).draw(canvas)
                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }

            CalligraphyEffect.BLOCK_SHADOW_3D -> {
                val steps = state.shadowDepthDp.toInt().coerceIn(3, 10)
                val shadowStyle = if (isBoldActive(state, boldStrokePx)) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
                for (step in steps downTo 1) {
                    val shift = step * 1.5f * scaleFactor * 0.8f
                    canvas.save()
                    canvas.translate(shift, shift)
                    makeLayout(makePaint(accentColorInt, shadowStyle, boldStrokePx)).draw(canvas)
                    canvas.restore()
                }
                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }

            CalligraphyEffect.LONG_SHADOW -> {
                val steps = state.shadowDepthDp.toInt().coerceIn(6, 16)
                val shadowStyle = if (isBoldActive(state, boldStrokePx)) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
                val shadowColor = state.accentColor.copy(alpha = 0.92f).toArgb()
                for (step in steps downTo 1) {
                    val shift = step * 1.7f * scaleFactor * 0.8f
                    canvas.save()
                    canvas.translate(shift * 0.85f, shift)
                    makeLayout(makePaint(shadowColor, shadowStyle, boldStrokePx)).draw(canvas)
                    canvas.restore()
                }
                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }

            CalligraphyEffect.SHANTINIKETAN_GOLD -> {
                val shadowStroke = makePaint(android.graphics.Color.argb(95, 0, 0, 0), Paint.Style.STROKE, boldStrokePx + 10f)
                makeLayout(shadowStroke).draw(canvas)
                val shader = LinearGradient(
                    0f, 0f, textWidth.toFloat(), measureLayout.height.toFloat(),
                    intArrayOf(mainColorInt, accentColorInt, mainColorInt, accentColorInt),
                    null,
                    Shader.TileMode.CLAMP,
                )
                if (isBoldActive(state, boldStrokePx)) {
                    val p = makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx).apply { this.shader = shader }
                    makeLayout(p).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt).apply { this.shader = shader }).draw(canvas)
            }

            CalligraphyEffect.METALLIC_FIRE -> {
                val darkBevel = android.graphics.Color.rgb(29, 13, 9)
                makeLayout(makePaint(darkBevel, Paint.Style.STROKE, outlineStrokePx.coerceAtLeast(12f))).draw(canvas)
                val shader = LinearGradient(
                    0f, 0f, 0f, measureLayout.height.toFloat(),
                    intArrayOf(accentColorInt, mainColorInt, accentColorInt),
                    null,
                    Shader.TileMode.CLAMP,
                )
                if (isBoldActive(state, boldStrokePx)) {
                    val p = makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx).apply { this.shader = shader }
                    makeLayout(p).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt).apply { this.shader = shader }).draw(canvas)
            }

            CalligraphyEffect.ALPONA_GLOW -> {
                val glowPaint = makePaint(accentColorInt, Paint.Style.FILL_AND_STROKE, boldStrokePx + 6f).apply {
                    maskFilter = BlurMaskFilter((state.shadowDepthDp * scaleFactor).coerceAtLeast(18f), BlurMaskFilter.Blur.NORMAL)
                }
                makeLayout(glowPaint).draw(canvas)
                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }

            CalligraphyEffect.DOUBLE_STAMP -> {
                val offsetDist = (state.shadowDepthDp * 1.4f).coerceAtLeast(6f) * scaleFactor * 0.7f
                val stampColor = state.accentColor.copy(alpha = 0.78f).toArgb()
                canvas.save()
                canvas.translate(offsetDist, offsetDist * 0.85f)
                val stampStyle = if (isBoldActive(state, boldStrokePx)) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
                makeLayout(makePaint(stampColor, stampStyle, boldStrokePx)).draw(canvas)
                canvas.restore()
                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }

            CalligraphyEffect.RETRO_STRIPE -> {
                val d = (state.shadowDepthDp * 1.1f).coerceAtLeast(5f) * scaleFactor * 0.7f
                val styleMode = if (isBoldActive(state, boldStrokePx)) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
                canvas.save()
                canvas.translate(d * 1.6f, d * 1.6f)
                makeLayout(makePaint(android.graphics.Color.rgb(26, 20, 18), styleMode, boldStrokePx)).draw(canvas)
                canvas.restore()

                canvas.save()
                canvas.translate(d * 0.8f, d * 0.8f)
                makeLayout(makePaint(accentColorInt, styleMode, boldStrokePx)).draw(canvas)
                canvas.restore()

                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }

            CalligraphyEffect.HOLLOW_STROKE -> {
                val strokeW = (boldStrokePx + 4f * scaleFactor).coerceAtLeast(10f)
                val shadowColor = state.accentColor.copy(alpha = 0.65f).toArgb()
                canvas.save()
                canvas.translate(4f * scaleFactor, 4f * scaleFactor)
                makeLayout(makePaint(shadowColor, Paint.Style.STROKE, strokeW)).draw(canvas)
                canvas.restore()
                makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, strokeW)).draw(canvas)
            }

            CalligraphyEffect.HIGHLIGHT_BRUSH -> {
                canvas.save()
                canvas.translate(3f * scaleFactor, 3f * scaleFactor)
                makeLayout(makePaint(android.graphics.Color.argb(72, 0, 0, 0))).draw(canvas)
                canvas.restore()
                if (isBoldActive(state, boldStrokePx)) {
                    makeLayout(makePaint(mainColorInt, Paint.Style.STROKE, boldStrokePx)).draw(canvas)
                }
                makeLayout(makePaint(mainColorInt)).draw(canvas)
            }
        }
        canvas.restore()

        if (subtitleLayout != null) {
            canvas.save()
            canvas.translate(0f, measureLayout.height + 10f * scaleFactor)
            subtitleLayout.draw(canvas)
            canvas.restore()
        }

        canvas.restore()

        if (state.paintOverText && state.brushStrokes.isNotEmpty()) {
            val sliced = AnimationMath.sliceStrokesForProgress(state.brushStrokes, drawAnim.strokeRevealFraction)
            drawBrushStrokes(canvas, exportW, exportH, scaleFactor, state, sliced, drawAnim)
        }

        bitmap
    }

    private fun drawBrushStrokes(
        canvas: Canvas,
        exportW: Int,
        exportH: Int,
        scaleFactor: Float,
        state: StudioUiState,
        strokes: List<CanvasBrushStroke>,
        anim: AnimatedLayerTransform,
    ) {
        if (strokes.isEmpty()) return
        canvas.save()
        canvas.translate(
            state.drawingOffsetX * scaleFactor + anim.offsetXFraction * exportW,
            state.drawingOffsetY * scaleFactor + anim.offsetYFraction * exportH,
        )
        val totalScale = state.drawingScale * anim.scale
        canvas.scale(totalScale, totalScale, exportW / 2f, exportH / 2f)
        canvas.rotate(state.drawingRotationDeg + anim.rotationZ, exportW / 2f, exportH / 2f)
        if (kotlin.math.abs(anim.tiltX) > 0.2f || kotlin.math.abs(anim.tiltY) > 0.2f) {
            val camera = Camera()
            val matrix = Matrix()
            camera.save()
            camera.setLocation(0f, 0f, -14f * scaleFactor)
            camera.rotateX(anim.tiltX)
            camera.rotateY(anim.tiltY)
            camera.getMatrix(matrix)
            camera.restore()
            matrix.preTranslate(-exportW / 2f, -exportH / 2f)
            matrix.postTranslate(exportW / 2f, exportH / 2f)
            canvas.concat(matrix)
        }

        val minDim = minOf(exportW, exportH).toFloat()
        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val path = Path().apply {
                val first = stroke.points.first()
                moveTo(first.x * exportW, first.y * exportH)
                if (stroke.points.size == 1) {
                    lineTo(first.x * exportW + 1f, first.y * exportH + 1f)
                } else {
                    for (i in 1 until stroke.points.size) {
                        val prev = stroke.points[i - 1]
                        val curr = stroke.points[i]
                        val px = prev.x * exportW
                        val py = prev.y * exportH
                        val cx = curr.x * exportW
                        val cy = curr.y * exportH
                        quadTo(px, py, (px + cx) / 2f, (py + cy) / 2f)
                    }
                    val last = stroke.points.last()
                    lineTo(last.x * exportW, last.y * exportH)
                }
            }
            val strokeW = (stroke.widthRatio * minDim).coerceAtLeast(2f)
            val baseColor = stroke.color.toArgb()
            val alphaInt = (stroke.opacity * anim.alpha * 255).toInt().coerceIn(0, 255)

            when (stroke.tipStyle) {
                BrushTipStyle.CALLIGRAPHY_PEN -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = baseColor
                        alpha = alphaInt
                        style = Paint.Style.STROKE
                        strokeWidth = strokeW
                        strokeCap = Paint.Cap.SQUARE
                        strokeJoin = Paint.Join.ROUND
                    }
                    canvas.drawPath(path, p)
                }

                BrushTipStyle.SMOOTH_PEN -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = baseColor
                        alpha = alphaInt
                        style = Paint.Style.STROKE
                        strokeWidth = strokeW
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    canvas.drawPath(path, p)
                }

                BrushTipStyle.NEON_GLOW -> {
                    val glowP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = baseColor
                        alpha = (alphaInt * 0.48f).toInt().coerceIn(0, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = strokeW * 1.8f
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        maskFilter = BlurMaskFilter(strokeW * 0.9f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawPath(path, glowP)
                    val coreP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        alpha = (alphaInt * 0.92f).toInt().coerceIn(0, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = strokeW * 0.65f
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    canvas.drawPath(path, coreP)
                }
            }
        }
        canvas.restore()
    }

    private fun resolveTypeface(context: Context, state: StudioUiState): Typeface? {
        val customPath = state.selectedFont.customFontPath
        if (!customPath.isNullOrBlank()) {
            val file = File(customPath)
            if (file.exists()) {
                return Typeface.createFromFile(file)
            }
        }
        return if (state.selectedFont.fontResId != 0) {
            ResourcesCompat.getFont(context, state.selectedFont.fontResId)
        } else {
            Typeface.DEFAULT_BOLD
        }
    }

    private fun drawBackdrop(
        canvas: Canvas,
        style: TextBackdropStyle,
        width: Float,
        height: Float,
        scaleFactor: Float,
        accentColorInt: Int,
        textColorInt: Int,
    ) {
        val padH = 18f * scaleFactor
        val padV = 12f * scaleFactor
        val rect = RectF(-padH, -padV, width + padH, height + padV)

        when (style) {
            TextBackdropStyle.NONE -> Unit

            TextBackdropStyle.RIBBON_BANNER -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColorInt
                    alpha = 235
                }
                canvas.drawRoundRect(rect, 16f * scaleFactor, 16f * scaleFactor, fill)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textColorInt
                    alpha = 90
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.5f * scaleFactor
                }
                val inner = RectF(
                    rect.left + 5f * scaleFactor,
                    rect.top + 5f * scaleFactor,
                    rect.right - 5f * scaleFactor,
                    rect.bottom - 5f * scaleFactor,
                )
                canvas.drawRoundRect(inner, 12f * scaleFactor, 12f * scaleFactor, border)
            }

            TextBackdropStyle.BRUSH_UNDERLINE -> {
                val y = height + 6f * scaleFactor
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColorInt
                    alpha = 215
                    this.style = Paint.Style.STROKE
                    strokeWidth = 6f * scaleFactor
                    strokeCap = Paint.Cap.ROUND
                }
                val path = Path().apply {
                    moveTo(width * 0.14f, y)
                    quadTo(width * 0.5f, y - 9f * scaleFactor, width * 0.86f, y + 2f * scaleFactor)
                }
                canvas.drawPath(path, p)
            }

            TextBackdropStyle.HERITAGE_SEAL -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColorInt
                    alpha = 32
                }
                canvas.drawRoundRect(rect, 18f * scaleFactor, 18f * scaleFactor, fill)
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColorInt
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.4f * scaleFactor
                }
                canvas.drawRoundRect(rect, 18f * scaleFactor, 18f * scaleFactor, stroke)
            }
        }
    }

    private fun isBoldActive(state: StudioUiState, boldStrokePx: Float): Boolean =
        state.isBoldCalligraphy && boldStrokePx > 0.5f

    private fun buildAndroidColorMatrix(photoEdit: PhotoEditConfig): ColorMatrix {
        val sat = when (photoEdit.filterPreset) {
            PhotoFilterPreset.BW_NOIR -> 0f
            PhotoFilterPreset.VIVID_POP -> (photoEdit.saturation * 1.4f).coerceIn(0f, 2f)
            PhotoFilterPreset.SEPIA_VINTAGE -> (photoEdit.saturation * 0.45f).coerceIn(0f, 2f)
            else -> photoEdit.saturation
        }
        val mat = ColorMatrix().apply { setSaturation(sat) }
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
        mat.postConcat(adjust)
        return mat
    }

    private fun applyFastDownscaleBlur(source: Bitmap, blurDp: Float): Bitmap {
        if (blurDp <= 0.5f) return source
        val factor = (1f + blurDp / 3f).coerceIn(1f, 14f)
        val smallW = (source.width / factor).toInt().coerceAtLeast(8)
        val smallH = (source.height / factor).toInt().coerceAtLeast(8)
        val downscaled = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val blurred = Bitmap.createScaledBitmap(downscaled, source.width, source.height, true)
        if (downscaled !== blurred) downscaled.recycle()
        return blurred
    }

    private fun drawBackground(
        context: Context,
        canvas: Canvas,
        exportW: Int,
        exportH: Int,
        bg: CanvasBackground,
        photoEdit: PhotoEditConfig,
    ) {
        val filterPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(photoEdit))
        }

        when (bg) {
            CanvasBackground.TransparentSticker -> Unit

            is CanvasBackground.Solid -> {
                canvas.drawColor(bg.color.toArgb())
            }

            is CanvasBackground.Gradient -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, exportW.toFloat(), exportH.toFloat(),
                        bg.startColor.toArgb(),
                        bg.endColor.toArgb(),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, exportW.toFloat(), exportH.toFloat(), paint)
            }

            is CanvasBackground.Artwork -> {
                val raw = BitmapFactory.decodeResource(context.resources, bg.drawableRes)
                if (raw != null) {
                    val processed = applyFastDownscaleBlur(raw, photoEdit.blurDp)
                    drawBitmapFitted(canvas, exportW, exportH, processed, photoEdit.fitMode, filterPaint)
                    if (processed !== raw) processed.recycle()
                    raw.recycle()
                }
            }

            is CanvasBackground.CustomPhoto -> {
                canvas.drawColor(android.graphics.Color.BLACK)
                val uri = Uri.parse(bg.uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream)
                    if (raw != null) {
                        val processed = applyFastDownscaleBlur(raw, photoEdit.blurDp)
                        drawBitmapFitted(canvas, exportW, exportH, processed, photoEdit.fitMode, filterPaint)
                        if (processed !== raw) processed.recycle()
                        raw.recycle()
                    }
                }
                val scrimPaint = Paint().apply {
                    color = android.graphics.Color.argb((photoEdit.scrimAlpha * 255).toInt(), 0, 0, 0)
                }
                canvas.drawRect(0f, 0f, exportW.toFloat(), exportH.toFloat(), scrimPaint)
            }
        }
    }

    private fun drawBitmapFitted(
        canvas: Canvas,
        exportW: Int,
        exportH: Int,
        bmp: Bitmap,
        fitMode: PhotoFitMode,
        paint: Paint,
    ) {
        val srcRatio = bmp.width.toFloat() / bmp.height.toFloat()
        val dstRatio = exportW.toFloat() / exportH.toFloat()
        if (fitMode == PhotoFitMode.CROP) {
            val srcRect = if (srcRatio > dstRatio) {
                val newW = (bmp.height * dstRatio).toInt()
                val left = (bmp.width - newW) / 2
                Rect(left, 0, left + newW, bmp.height)
            } else {
                val newH = (bmp.width / dstRatio).toInt()
                val top = (bmp.height - newH) / 2
                Rect(0, top, bmp.width, top + newH)
            }
            canvas.drawBitmap(bmp, srcRect, Rect(0, 0, exportW, exportH), paint)
        } else {
            val dstRect = if (srcRatio > dstRatio) {
                val targetH = (exportW / srcRatio).toInt()
                val top = (exportH - targetH) / 2
                Rect(0, top, exportW, top + targetH)
            } else {
                val targetW = (exportH * srcRatio).toInt()
                val left = (exportW - targetW) / 2
                Rect(left, 0, left + targetW, exportH)
            }
            canvas.drawBitmap(bmp, null, dstRect, paint)
        }
    }

    private fun drawOrnament(
        canvas: Canvas,
        exportW: Int,
        exportH: Int,
        style: OrnamentStyle,
        primary: Int,
        secondary: Int,
    ) {
        val w = exportW.toFloat()
        val h = exportH.toFloat()
        val scale = minOf(w, h) / 340f
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            this.style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            this.style = Paint.Style.FILL
        }

        when (style) {
            OrnamentStyle.NONE -> Unit

            OrnamentStyle.CALLIGRAPHY_SWASH -> {
                for ((ratio, flip) in listOf(0.14f to false, 0.86f to true)) {
                    val cx = w / 2f
                    val cy = h * ratio
                    val span = w * 0.34f
                    val lift = (if (flip) -14f else 14f) * scale
                    val path = Path().apply {
                        moveTo(cx - span, cy)
                        cubicTo(cx - span * 0.55f, cy - lift, cx - span * 0.25f, cy + lift, cx, cy)
                        cubicTo(cx + span * 0.25f, cy - lift, cx + span * 0.55f, cy + lift, cx + span, cy)
                    }
                    strokePaint.strokeWidth = 2.4f * scale
                    canvas.drawPath(path, strokePaint)
                    canvas.drawCircle(cx, cy, 3.5f * scale, fillPaint)
                    canvas.drawCircle(cx - span - 8f * scale, cy, 2.2f * scale, fillPaint)
                    canvas.drawCircle(cx + span + 8f * scale, cy, 2.2f * scale, fillPaint)
                }
            }

            OrnamentStyle.ALPONA_LOTUS -> {
                for ((ratio, upright) in listOf(0.13f to true, 0.87f to false)) {
                    val cx = w / 2f
                    val cy = h * ratio
                    val dir = if (upright) -1f else 1f
                    val petalH = 16f * scale
                    val petalW = 9f * scale

                    fillPaint.color = primary
                    val centerPetal = Path().apply {
                        moveTo(cx, cy)
                        quadTo(cx - petalW, cy + dir * petalH * 0.55f, cx, cy + dir * petalH)
                        quadTo(cx + petalW, cy + dir * petalH * 0.55f, cx, cy)
                    }
                    canvas.drawPath(centerPetal, fillPaint)

                    fillPaint.color = secondary
                    for (sign in listOf(-1f, 1f)) {
                        val sidePetal = Path().apply {
                            moveTo(cx + sign * 4f * scale, cy + dir * 2f * scale)
                            quadTo(
                                cx + sign * (petalW * 2.2f),
                                cy + dir * petalH * 0.35f,
                                cx + sign * (petalW * 1.6f),
                                cy + dir * petalH * 0.78f,
                            )
                            quadTo(
                                cx + sign * (petalW * 0.8f),
                                cy + dir * petalH * 0.45f,
                                cx + sign * 4f * scale,
                                cy + dir * 2f * scale,
                            )
                        }
                        canvas.drawPath(sidePetal, fillPaint)
                    }

                    val lineY = cy - dir * 3f * scale
                    val startOff = 28f * scale
                    val endOff = w * 0.30f
                    strokePaint.strokeWidth = 1.8f * scale
                    canvas.drawLine(cx - startOff, lineY, cx - endOff, lineY, strokePaint)
                    canvas.drawLine(cx + startOff, lineY, cx + endOff, lineY, strokePaint)
                    fillPaint.color = primary
                    canvas.drawCircle(cx - endOff - 7f * scale, lineY, 2.5f * scale, fillPaint)
                    canvas.drawCircle(cx + endOff + 7f * scale, lineY, 2.5f * scale, fillPaint)
                }
            }

            OrnamentStyle.TERRACOTTA_DIAMOND -> {
                for (y in listOf(h * 0.12f, h * 0.88f)) {
                    val cx = w / 2f
                    val span = w * 0.32f
                    strokePaint.strokeWidth = 1.6f * scale
                    canvas.drawLine(cx - span, y, cx + span, y, strokePaint)
                    val count = 7
                    val step = (span * 1.7f) / (count - 1)
                    val startX = cx - (span * 0.85f)
                    for (i in 0 until count) {
                        val dx = startX + i * step
                        val dSize = (if (i == count / 2) 6f else 3.8f) * scale
                        val diamond = Path().apply {
                            moveTo(dx, y - dSize)
                            lineTo(dx + dSize, y)
                            lineTo(dx, y + dSize)
                            lineTo(dx - dSize, y)
                            close()
                        }
                        fillPaint.color = if (i % 2 == 0) primary else secondary
                        canvas.drawPath(diamond, fillPaint)
                    }
                }
            }

            OrnamentStyle.POILA_FRAME -> {
                val pad = 16f * scale
                strokePaint.color = primary
                strokePaint.strokeWidth = 2.2f * scale
                canvas.drawRoundRect(RectF(pad, pad, w - pad, h - pad), 14f * scale, 14f * scale, strokePaint)
                val innerPad = 23f * scale
                strokePaint.color = secondary
                strokePaint.strokeWidth = 1.2f * scale
                canvas.drawRoundRect(RectF(innerPad, innerPad, w - innerPad, h - innerPad), 10f * scale, 10f * scale, strokePaint)
                val r = 4f * scale
                fillPaint.color = primary
                canvas.drawCircle(pad, pad, r, fillPaint)
                canvas.drawCircle(w - pad, pad, r, fillPaint)
                canvas.drawCircle(pad, h - pad, r, fillPaint)
                canvas.drawCircle(w - pad, h - pad, r, fillPaint)
            }
        }
    }

    private fun writeBitmapOrPdf(
        bitmap: Bitmap,
        format: ExportFormat,
        out: OutputStream,
    ) {
        when (format) {
            ExportFormat.PNG, ExportFormat.TRANSPARENT_STICKER -> {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            ExportFormat.JPEG -> {
                // Composite over white if original had transparency
                val opaque = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
                val c = Canvas(opaque)
                c.drawColor(android.graphics.Color.WHITE)
                c.drawBitmap(bitmap, 0f, 0f, null)
                opaque.compress(Bitmap.CompressFormat.JPEG, 95, out)
                opaque.recycle()
            }

            ExportFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, out)
                } else {
                    @Suppress("DEPRECATION")
                    bitmap.compress(Bitmap.CompressFormat.WEBP, 95, out)
                }
            }

            ExportFormat.PDF -> {
                val doc = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
                val page = doc.startPage(pageInfo)
                page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                doc.finishPage(page)
                doc.writeTo(out)
                doc.close()
            }

            ExportFormat.GIF -> {
                val encoder = AnimatedGifEncoder()
                encoder.setRepeat(0)
                encoder.setDelay(100)
                encoder.start(out)
                encoder.addFrameWithLocalPalette(bitmap)
                encoder.finish()
            }
        }
    }

    private suspend fun writeAnimatedGif(
        context: Context,
        state: StudioUiState,
        out: OutputStream,
    ) = withContext(Dispatchers.Default) {
        val frameCount = 24
        val cycleMs = (2400f / state.animation.speed.coerceIn(0.4f, 3f)).toInt()
        val delayMs = (cycleMs / frameCount).coerceIn(30, 180)
        val maxSide = maxOf(state.aspectRatio.exportWidth, state.aspectRatio.exportHeight).toFloat()
        val scaleOverride = (480f / maxSide).coerceAtMost(1f)

        val encoder = AnimatedGifEncoder()
        encoder.setRepeat(0)
        encoder.setDelay(delayMs)
        check(encoder.start(out)) { "GIF এনকোডার শুরু করা যায়নি" }

        for (i in 0 until frameCount) {
            val progress = i.toFloat() / frameCount.toFloat()
            val frameBmp = renderToBitmap(
                context = context,
                state = state,
                forceTransparent = false,
                animProgress = progress,
                scaleOverride = scaleOverride,
                opaquePaperForTransparent = true,
            )
            encoder.addFrameWithLocalPalette(frameBmp)
            frameBmp.recycle()
        }
        encoder.finish()
    }

    suspend fun saveExport(
        context: Context,
        state: StudioUiState,
        format: ExportFormat,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val filename = "B_BORNO_${System.currentTimeMillis()}.${format.extension}"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val isPdf = format == ExportFormat.PDF
                val collectionUri = if (isPdf) {
                    MediaStore.Files.getContentUri("external")
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }
                val relativeFolder = if (isPdf) {
                    "${Environment.DIRECTORY_DOCUMENTS}/B BORNO"
                } else {
                    "${Environment.DIRECTORY_PICTURES}/B BORNO"
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativeFolder)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(collectionUri, values)
                    ?: error("Could not create MediaStore entry")
                resolver.openOutputStream(uri)?.use { out ->
                    if (format == ExportFormat.GIF) {
                        writeAnimatedGif(context, state, out)
                    } else {
                        val bitmap = renderToBitmap(
                            context = context,
                            state = state,
                            forceTransparent = (format == ExportFormat.TRANSPARENT_STICKER),
                        )
                        writeBitmapOrPdf(bitmap, format, out)
                        bitmap.recycle()
                    }
                } ?: error("Could not open output stream")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "$relativeFolder/$filename"
            } else {
                val baseDir = if (format == ExportFormat.PDF) {
                    Environment.DIRECTORY_DOCUMENTS
                } else {
                    Environment.DIRECTORY_PICTURES
                }
                val dir = File(context.getExternalFilesDir(baseDir), "B BORNO").apply { mkdirs() }
                val file = File(dir, filename)
                FileOutputStream(file).use { out ->
                    if (format == ExportFormat.GIF) {
                        writeAnimatedGif(context, state, out)
                    } else {
                        val bitmap = renderToBitmap(
                            context = context,
                            state = state,
                            forceTransparent = (format == ExportFormat.TRANSPARENT_STICKER),
                        )
                        writeBitmapOrPdf(bitmap, format, out)
                        bitmap.recycle()
                    }
                }
                file.absolutePath
            }
        }
    }

    suspend fun createShareIntent(
        context: Context,
        state: StudioUiState,
        format: ExportFormat = ExportFormat.PNG,
    ): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheFolder = File(context.cacheDir, "calligraphy").apply { mkdirs() }
            val outFile = File(cacheFolder, "b_borno_${System.currentTimeMillis()}.${format.extension}")
            FileOutputStream(outFile).use { out ->
                if (format == ExportFormat.GIF) {
                    writeAnimatedGif(context, state, out)
                } else {
                    val bitmap = renderToBitmap(
                        context = context,
                        state = state,
                        forceTransparent = (format == ExportFormat.TRANSPARENT_STICKER),
                    )
                    writeBitmapOrPdf(bitmap, format, out)
                    bitmap.recycle()
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "B BORNO — বাংলা ক্যালিগ্রাফি")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(sendIntent, "শেয়ার করুন • Share B BORNO (${format.extension.uppercase()})")
        }
    }
}
