package com.example.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCalligraphyRepository
import com.example.ai.AiCalligraphySuggestion
import com.example.data.BanglaFontCatalog
import com.example.data.BanglaPhoneticConverter
import com.example.data.CustomFontRepository
import com.example.export.CalligraphyBitmapRenderer
import com.example.model.AiUiState
import com.example.model.AnimationTarget
import com.example.model.AnimationType
import com.example.model.AppDestination
import com.example.model.AppThemeMode
import com.example.model.BanglaDesignPreset
import com.example.model.BanglaFontStyle
import com.example.model.BrushTipStyle
import com.example.model.CalligraphyEffect
import com.example.model.CanvasAspectRatio
import com.example.model.CanvasBackground
import com.example.model.CanvasBrushStroke
import com.example.model.CanvasInteractionMode
import com.example.model.CulturalTemplate
import com.example.model.ExportFormat
import com.example.model.FontCategory
import com.example.model.MotionDirection
import com.example.model.NormalizedPoint
import com.example.model.OrnamentStyle
import com.example.model.PhotoEditConfig
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFitMode
import com.example.model.StudioToolTab
import com.example.model.StudioUiState
import com.example.model.TextBackdropStyle
import com.example.model.ThreeDConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

private const val TAG = "StudioViewModel"

sealed class StudioEvent {
    data class ShowMessage(val message: String) : StudioEvent()
    data class LaunchShare(val intent: Intent) : StudioEvent()
}

class StudioViewModel(
    private val aiRepository: AiCalligraphyRepository = AiCalligraphyRepository(),
) : ViewModel() {

    private val initialTemplate = BanglaFontCatalog.templates.first()

    private val _uiState = MutableStateFlow(
        StudioUiState(
            text = "বাংলার মাটি\nবাংলার জল",
            selectedFont = BanglaFontCatalog.fontById(initialTemplate.fontId),
            effect = CalligraphyEffect.BOLD_OUTLINE,
            isBoldCalligraphy = true,
            boldWeightPx = 3.5f,
            outlineWidthDp = 4.5f,
            shadowDepthDp = 6f,
            fontSizeSp = 46f,
            textColor = Color(0xFF9E2220),
            accentColor = Color(0xFFFDF7EE),
            ornamentStyle = OrnamentStyle.ALPONA_LOTUS,
            selectedBackground = BanglaFontCatalog.backgroundById("bg_terracotta"),
        ),
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<StudioEvent>()
    val events: SharedFlow<StudioEvent> = _events.asSharedFlow()

    private val undoStack = ArrayDeque<StudioUiState>()
    private val redoStack = ArrayDeque<StudioUiState>()
    private var nextStrokeId = 1L
    private var prefs: SharedPreferences? = null

    fun loadSavedPreferences(context: Context) {
        val sp = context.applicationContext.getSharedPreferences("b_borno_prefs", Context.MODE_PRIVATE)
        prefs = sp
        val isDark = sp.getBoolean("dark_mode", false)
        val savedText = sp.getString("last_text", null)
        val savedSubtitle = sp.getString("last_subtitle", null)
        val savedFontId = sp.getString("last_font_id", null)
        val savedTextColor = sp.getInt("last_text_color", 0)
        val savedAccentColor = sp.getInt("last_accent_color", 0)
        _uiState.update { cur ->
            val allFonts = cur.importedFonts + BanglaFontCatalog.fonts
            val font = savedFontId?.let { id -> allFonts.firstOrNull { it.id == id } } ?: cur.selectedFont
            cur.copy(
                themeMode = if (isDark) AppThemeMode.DARK else AppThemeMode.LIGHT,
                text = savedText?.takeIf { it.isNotBlank() } ?: cur.text,
                subtitleText = savedSubtitle ?: cur.subtitleText,
                selectedFont = font,
                textColor = if (savedTextColor != 0) Color(savedTextColor) else cur.textColor,
                accentColor = if (savedAccentColor != 0) Color(savedAccentColor) else cur.accentColor,
            )
        }
    }

    private fun savePrefs(state: StudioUiState) {
        prefs?.edit()
            ?.putBoolean("dark_mode", state.themeMode.isDark)
            ?.putString("last_text", state.text)
            ?.putString("last_subtitle", state.subtitleText)
            ?.putString("last_font_id", state.selectedFont.id)
            ?.putInt("last_text_color", state.textColor.toArgb())
            ?.putInt("last_accent_color", state.accentColor.toArgb())
            ?.apply()
    }

    fun loadSavedCustomFonts(context: Context) {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                CustomFontRepository.loadSavedCustomFonts(context)
            }
            val savedFontId = prefs?.getString("last_font_id", null)
            _uiState.update { cur ->
                val matched = savedFontId?.let { id -> loaded.firstOrNull { it.id == id } }
                cur.copy(
                    importedFonts = loaded,
                    selectedFont = matched ?: cur.selectedFont,
                )
            }
        }
    }

    fun importCustomFont(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                CustomFontRepository.importFontFromUri(context, uri)
            }
            result.fold(
                onSuccess = { newFont ->
                    val updatedList = listOf(newFont) + _uiState.value.importedFonts.filterNot { it.id == newFont.id }
                    mutate {
                        it.copy(
                            importedFonts = updatedList,
                            selectedFont = newFont,
                            activeDesignPresetId = null,
                        )
                    }
                    _events.emit(StudioEvent.ShowMessage("ফন্ট যুক্ত হয়েছে: ${newFont.nameBangla}"))
                },
                onFailure = { err ->
                    _events.emit(StudioEvent.ShowMessage(err.localizedMessage ?: "ফন্ট লোড করা যায়নি"))
                },
            )
        }
    }

    fun toggleThemeMode() {
        val next = if (_uiState.value.themeMode == AppThemeMode.LIGHT) {
            AppThemeMode.DARK
        } else {
            AppThemeMode.LIGHT
        }
        _uiState.update {
            val updated = it.copy(themeMode = next)
            savePrefs(updated)
            updated
        }
    }

    fun selectInteractionMode(mode: CanvasInteractionMode) {
        _uiState.update {
            val nextTab = when {
                mode == CanvasInteractionMode.BRUSH_DRAW || mode == CanvasInteractionMode.ERASER -> StudioToolTab.BRUSH
                else -> it.activeToolTab
            }
            it.copy(interactionMode = mode, activeToolTab = nextTab)
        }
    }

    fun toggleCanvasGrid() {
        _uiState.update { it.copy(showCanvasGrid = !it.showCanvasGrid) }
    }

    // --- Animation & Hand-Drawn Borno Controls ---

    fun selectAnimationType(type: AnimationType) {
        mutate {
            it.copy(
                animation = it.animation.copy(
                    type = type,
                    isPlaying = true,
                ),
            )
        }
    }

    fun selectAnimationTarget(target: AnimationTarget) {
        mutate { it.copy(animation = it.animation.copy(target = target)) }
    }

    fun selectMotionDirection(direction: MotionDirection) {
        mutate { it.copy(animation = it.animation.copy(direction = direction)) }
    }

    fun updateAnimationSpeed(speed: Float) {
        _uiState.update { it.copy(animation = it.animation.copy(speed = speed.coerceIn(0.4f, 3f))) }
    }

    fun updateAnimationIntensity(intensity: Float) {
        _uiState.update { it.copy(animation = it.animation.copy(intensity = intensity.coerceIn(0.2f, 2f))) }
    }

    fun toggleAnimationPlaying() {
        _uiState.update { it.copy(animation = it.animation.copy(isPlaying = !it.animation.isPlaying)) }
    }

    fun selectBornoGuide(guide: String?) {
        _uiState.update { it.copy(bornoGuideText = guide) }
    }

    fun jumpToBrushDraw() {
        _uiState.update {
            it.copy(
                activeToolTab = StudioToolTab.BRUSH,
                interactionMode = CanvasInteractionMode.BRUSH_DRAW,
            )
        }
    }

    fun animateDrawingNow() {
        mutate { cur ->
            val nextAnimType = if (cur.animation.type == AnimationType.NONE) {
                if (cur.brushStrokes.isNotEmpty()) AnimationType.HAND_DRAW_REVEAL else AnimationType.FLOAT_WAVE
            } else {
                cur.animation.type
            }
            cur.copy(
                activeToolTab = StudioToolTab.ANIMATION,
                interactionMode = CanvasInteractionMode.DRAWING_MOVE,
                bornoGuideText = null,
                animation = cur.animation.copy(type = nextAnimType, isPlaying = true),
            )
        }
    }

    fun onDrawingTransform(panX: Float, panY: Float, zoomChange: Float, rotationChange: Float) {
        _uiState.update { state ->
            state.copy(
                drawingOffsetX = (state.drawingOffsetX + panX).coerceIn(-260f, 260f),
                drawingOffsetY = (state.drawingOffsetY + panY).coerceIn(-220f, 220f),
                drawingScale = (state.drawingScale * zoomChange).coerceIn(0.4f, 2.8f),
                drawingRotationDeg = (state.drawingRotationDeg + rotationChange).coerceIn(-180f, 180f),
            )
        }
    }

    fun resetDrawingTransform() {
        mutate {
            it.copy(
                drawingOffsetX = 0f,
                drawingOffsetY = 0f,
                drawingScale = 1f,
                drawingRotationDeg = 0f,
            )
        }
    }

    // --- 3D Tools ---

    fun update3dTiltX(deg: Float) {
        mutate(recordUndo = false) { it.copy(threeD = it.threeD.copy(tiltXDeg = deg)) }
    }

    fun update3dTiltY(deg: Float) {
        mutate(recordUndo = false) { it.copy(threeD = it.threeD.copy(tiltYDeg = deg)) }
    }

    fun update3dExtrusionDepth(depth: Float) {
        mutate(recordUndo = false) { it.copy(threeD = it.threeD.copy(extrusionDepth = depth)) }
    }

    fun update3dExtrusionAngle(angle: Float) {
        mutate(recordUndo = false) { it.copy(threeD = it.threeD.copy(extrusionAngleDeg = angle)) }
    }

    fun select3dExtrusionColor(color: Color?) {
        mutate { it.copy(threeD = it.threeD.copy(extrusionColor = color)) }
    }

    fun toggle3dBevel(enabled: Boolean) {
        mutate { it.copy(threeD = it.threeD.copy(isBevelHighlight = enabled)) }
    }

    fun apply3dPreset(tiltX: Float, tiltY: Float, depth: Float, angle: Float, bevel: Boolean) {
        mutate {
            it.copy(
                threeD = it.threeD.copy(
                    tiltXDeg = tiltX,
                    tiltYDeg = tiltY,
                    extrusionDepth = depth,
                    extrusionAngleDeg = angle,
                    isBevelHighlight = bevel,
                ),
            )
        }
    }

    fun reset3dTools() {
        mutate { it.copy(threeD = ThreeDConfig()) }
    }

    // --- Brush & Layer Tools ---

    fun addBrushStroke(points: List<NormalizedPoint>) {
        if (points.isEmpty()) return
        val current = _uiState.value
        val newStroke = CanvasBrushStroke(
            id = nextStrokeId++,
            points = points,
            color = current.brushColor,
            widthRatio = current.brushSizeDp / 340f,
            opacity = current.brushOpacity,
            tipStyle = current.brushTipStyle,
        )
        mutate { it.copy(brushStrokes = it.brushStrokes + newStroke) }
    }

    fun eraseBrushAt(point: NormalizedPoint) {
        val current = _uiState.value
        if (current.brushStrokes.isEmpty()) return
        val hitThreshold = (current.brushSizeDp / 340f).coerceAtLeast(0.04f)
        val remaining = current.brushStrokes.filterNot { stroke ->
            stroke.points.any { p -> hypot((p.x - point.x).toDouble(), (p.y - point.y).toDouble()) <= hitThreshold }
        }
        if (remaining.size != current.brushStrokes.size) {
            mutate { it.copy(brushStrokes = remaining) }
        }
    }

    fun updateBrushSize(sizeDp: Float) {
        _uiState.update { it.copy(brushSizeDp = sizeDp) }
    }

    fun updateBrushOpacity(opacity: Float) {
        _uiState.update { it.copy(brushOpacity = opacity) }
    }

    fun selectBrushColor(color: Color) {
        _uiState.update { it.copy(brushColor = color) }
    }

    fun selectBrushTip(tip: BrushTipStyle) {
        _uiState.update { it.copy(brushTipStyle = tip) }
    }

    fun togglePaintOverText(overText: Boolean) {
        mutate { it.copy(paintOverText = overText) }
    }

    fun clearBrushStrokes() {
        if (_uiState.value.brushStrokes.isEmpty()) return
        mutate { it.copy(brushStrokes = emptyList()) }
    }

    private fun pushHistory(current: StudioUiState) {
        if (undoStack.size >= 25) undoStack.removeFirst()
        undoStack.addLast(current)
        redoStack.clear()
    }

    private fun mutate(recordUndo: Boolean = true, transform: (StudioUiState) -> StudioUiState) {
        _uiState.update { current ->
            if (recordUndo) pushHistory(current)
            val updated = transform(current).copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
            savePrefs(updated)
            updated
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        val current = _uiState.value
        if (redoStack.size >= 25) redoStack.removeFirst()
        redoStack.addLast(current)
        _uiState.value = prev.copy(
            themeMode = current.themeMode,
            interactionMode = current.interactionMode,
            activeDestination = current.activeDestination,
            activeToolTab = current.activeToolTab,
            importedFonts = current.importedFonts,
            aiUiState = current.aiUiState,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        )
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _uiState.value
        if (undoStack.size >= 25) undoStack.removeFirst()
        undoStack.addLast(current)
        _uiState.value = next.copy(
            themeMode = current.themeMode,
            interactionMode = current.interactionMode,
            activeDestination = current.activeDestination,
            activeToolTab = current.activeToolTab,
            importedFonts = current.importedFonts,
            aiUiState = current.aiUiState,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        )
    }

    fun updateText(newText: String) {
        val hint = if (BanglaPhoneticConverter.containsLatinLetters(newText)) {
            BanglaPhoneticConverter.toBangla(newText)
        } else {
            null
        }
        mutate(recordUndo = false) {
            it.copy(text = newText, phoneticHint = hint)
        }
    }

    fun updateSubtitleText(subtitle: String) {
        mutate(recordUndo = false) { it.copy(subtitleText = subtitle) }
    }

    fun updateSubtitleSize(sizeSp: Float) {
        mutate(recordUndo = false) { it.copy(subtitleSizeSp = sizeSp) }
    }

    fun updateTextOpacity(opacity: Float) {
        mutate(recordUndo = false) { it.copy(textOpacity = opacity) }
    }

    fun updateRotation(deg: Float) {
        mutate(recordUndo = false) { it.copy(rotationDeg = deg) }
    }

    fun selectAspectRatio(ratio: CanvasAspectRatio) {
        mutate { it.copy(aspectRatio = ratio) }
    }

    fun convertPhoneticText() {
        val currentText = _uiState.value.text
        if (!BanglaPhoneticConverter.containsLatinLetters(currentText)) return
        val converted = BanglaPhoneticConverter.toBangla(currentText)
        mutate {
            it.copy(text = converted, phoneticHint = null)
        }
    }

    fun applyDesignPreset(preset: BanglaDesignPreset, switchToStudio: Boolean = false) {
        mutate { current ->
            val currentBg = current.selectedBackground
            val adjustedBg = when {
                preset.effect == CalligraphyEffect.ALPONA_GLOW && !currentBg.isDark ->
                    BanglaFontCatalog.backgroundById("solid_kajol")
                preset.effect == CalligraphyEffect.LONG_SHADOW && !currentBg.isDark ->
                    BanglaFontCatalog.backgroundById("bg_alpona")
                else -> currentBg
            }
            // Keep imported custom font if currently selected and user didn't pick from font list, or apply preset font
            current.copy(
                selectedFont = BanglaFontCatalog.fontById(preset.fontId),
                effect = preset.effect,
                isBoldCalligraphy = preset.isBoldCalligraphy,
                boldWeightPx = preset.boldWeightPx,
                outlineWidthDp = preset.outlineWidthDp,
                shadowDepthDp = preset.shadowDepthDp,
                slantSkew = preset.slantSkew,
                textColor = preset.textColor,
                accentColor = preset.accentColor,
                backdropStyle = preset.backdropStyle,
                ornamentStyle = preset.ornament,
                selectedBackground = adjustedBg,
                activeDesignPresetId = preset.id,
                activeDestination = if (switchToStudio) AppDestination.STUDIO else current.activeDestination,
            )
        }
    }

    fun selectFont(font: BanglaFontStyle, switchToStudio: Boolean = false) {
        mutate {
            it.copy(
                selectedFont = font,
                boldWeightPx = if (it.isBoldCalligraphy) font.defaultBoldStroke else it.boldWeightPx,
                activeDesignPresetId = null,
                activeDestination = if (switchToStudio) AppDestination.STUDIO else it.activeDestination,
            )
        }
    }

    fun selectEffect(effect: CalligraphyEffect) {
        mutate { it.copy(effect = effect, activeDesignPresetId = null) }
    }

    fun toggleBoldCalligraphy(enabled: Boolean) {
        mutate {
            it.copy(
                isBoldCalligraphy = enabled,
                boldWeightPx = if (enabled && it.boldWeightPx < 1f) it.selectedFont.defaultBoldStroke else it.boldWeightPx,
                activeDesignPresetId = null,
            )
        }
    }

    fun updateBoldWeight(weight: Float) {
        mutate(recordUndo = false) { it.copy(boldWeightPx = weight, isBoldCalligraphy = weight > 0.4f) }
    }

    fun updateOutlineWidth(width: Float) {
        mutate(recordUndo = false) { it.copy(outlineWidthDp = width) }
    }

    fun updateShadowDepth(depth: Float) {
        mutate(recordUndo = false) { it.copy(shadowDepthDp = depth) }
    }

    fun updateSlantSkew(skew: Float) {
        mutate(recordUndo = false) { it.copy(slantSkew = skew) }
    }

    fun selectBackdropStyle(style: TextBackdropStyle) {
        mutate { it.copy(backdropStyle = style) }
    }

    fun updateFontSize(sizeSp: Float) {
        mutate(recordUndo = false) { it.copy(fontSizeSp = sizeSp) }
    }

    fun updateLetterSpacing(spacingSp: Float) {
        mutate(recordUndo = false) { it.copy(letterSpacingSp = spacingSp) }
    }

    fun selectTextColor(color: Color) {
        mutate { it.copy(textColor = color, activeDesignPresetId = null) }
    }

    fun selectAccentColor(color: Color) {
        mutate { it.copy(accentColor = color, activeDesignPresetId = null) }
    }

    fun selectTextAlign(align: TextAlign) {
        mutate { it.copy(textAlign = align) }
    }

    fun selectOrnament(ornament: OrnamentStyle) {
        mutate { it.copy(ornamentStyle = ornament) }
    }

    fun selectBackground(bg: CanvasBackground) {
        mutate { state ->
            val adjustedTextColor = when {
                bg.isDark && isVeryDarkColor(state.textColor) -> Color(0xFFFDF8F0)
                !bg.isDark && isVeryLightColor(state.textColor) && state.effect != CalligraphyEffect.HIGHLIGHT_BRUSH -> Color(0xFF9E2220)
                else -> state.textColor
            }
            state.copy(selectedBackground = bg, textColor = adjustedTextColor)
        }
    }

    fun setCustomPhotoBackground(uri: Uri, switchToPhotoEdit: Boolean = true) {
        mutate {
            it.copy(
                selectedBackground = CanvasBackground.CustomPhoto(uriString = uri.toString()),
                textColor = if (isVeryDarkColor(it.textColor)) Color(0xFFFDF8F0) else it.textColor,
                activeToolTab = if (switchToPhotoEdit) StudioToolTab.PHOTO_EDIT else it.activeToolTab,
            )
        }
    }

    fun updatePhotoFilter(filter: PhotoFilterPreset) {
        mutate { it.copy(photoEdit = it.photoEdit.copy(filterPreset = filter)) }
    }

    fun updatePhotoBrightness(brightness: Float) {
        mutate(recordUndo = false) { it.copy(photoEdit = it.photoEdit.copy(brightness = brightness)) }
    }

    fun updatePhotoContrast(contrast: Float) {
        mutate(recordUndo = false) { it.copy(photoEdit = it.photoEdit.copy(contrast = contrast)) }
    }

    fun updatePhotoSaturation(saturation: Float) {
        mutate(recordUndo = false) { it.copy(photoEdit = it.photoEdit.copy(saturation = saturation)) }
    }

    fun updatePhotoBlur(blurDp: Float) {
        mutate(recordUndo = false) { it.copy(photoEdit = it.photoEdit.copy(blurDp = blurDp)) }
    }

    fun updatePhotoScrim(alpha: Float) {
        mutate(recordUndo = false) { it.copy(photoEdit = it.photoEdit.copy(scrimAlpha = alpha)) }
    }

    fun updatePhotoFitMode(fitMode: PhotoFitMode) {
        mutate { it.copy(photoEdit = it.photoEdit.copy(fitMode = fitMode)) }
    }

    fun resetPhotoEdits() {
        mutate { it.copy(photoEdit = PhotoEditConfig()) }
    }

    fun onCanvasTransform(panX: Float, panY: Float, zoomChange: Float, rotationChange: Float) {
        _uiState.update { state ->
            val newSize = (state.fontSizeSp * zoomChange).coerceIn(22f, 96f)
            state.copy(
                offsetX = (state.offsetX + panX).coerceIn(-260f, 260f),
                offsetY = (state.offsetY + panY).coerceIn(-220f, 220f),
                fontSizeSp = newSize,
                rotationDeg = (state.rotationDeg + rotationChange).coerceIn(-45f, 45f),
            )
        }
    }

    fun resetTransform() {
        mutate {
            it.copy(offsetX = 0f, offsetY = 0f, rotationDeg = 0f, fontSizeSp = 46f, slantSkew = 0f, textOpacity = 1f)
        }
    }

    fun applyTemplate(template: CulturalTemplate) {
        mutate {
            it.copy(
                text = template.text,
                selectedFont = BanglaFontCatalog.fontById(template.fontId),
                effect = template.effect,
                isBoldCalligraphy = template.isBoldCalligraphy,
                boldWeightPx = template.boldStrokeWidth,
                shadowDepthDp = template.shadowDepth,
                slantSkew = template.slantSkew,
                backdropStyle = template.backdropStyle,
                textColor = template.textColor,
                accentColor = template.accentColor,
                ornamentStyle = template.ornament,
                selectedBackground = BanglaFontCatalog.backgroundById(template.backgroundId),
                fontSizeSp = template.fontSizeSp,
                offsetX = 0f,
                offsetY = 0f,
                rotationDeg = 0f,
                phoneticHint = null,
                activeDesignPresetId = null,
                activeDestination = AppDestination.STUDIO,
            )
        }
    }

    // --- Firebase AI Logic features ---

    fun updateAiPrompt(prompt: String) {
        _uiState.update { it.copy(aiPromptInput = prompt) }
    }

    fun generateAiIdeas(topicOverride: String? = null) {
        val topic = (topicOverride ?: _uiState.value.aiPromptInput).trim()
        if (topic.isBlank()) {
            _uiState.update { it.copy(aiUiState = AiUiState.Error("অনুগ্রহ করে একটি বিষয় বা ভাবনা লিখুন")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(aiPromptInput = topic, aiUiState = AiUiState.Loading) }
            try {
                val results = aiRepository.generateCalligraphyIdeas(topic)
                _uiState.update { it.copy(aiUiState = AiUiState.Success(results)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _uiState.update {
                    it.copy(aiUiState = AiUiState.Error(e.localizedMessage ?: "AI ক্যালিগ্রাফি তৈরি করা যায়নি"))
                }
            }
        }
    }

    fun polishCurrentTextWithAi() {
        val raw = _uiState.value.text.trim()
        if (raw.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeDestination = AppDestination.AI_STUDIO,
                    aiPromptInput = raw,
                    aiUiState = AiUiState.Loading,
                )
            }
            try {
                val results = aiRepository.polishBanglaText(raw)
                _uiState.update { it.copy(aiUiState = AiUiState.Success(results)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI polish failed", e)
                _uiState.update {
                    it.copy(aiUiState = AiUiState.Error(e.localizedMessage ?: "AI টেক্সট সাজানো যায়নি"))
                }
            }
        }
    }

    fun analyzeCurrentPhotoWithAi(context: Context) {
        val bg = _uiState.value.selectedBackground
        viewModelScope.launch {
            _uiState.update { it.copy(aiUiState = AiUiState.Loading) }
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    when (bg) {
                        is CanvasBackground.CustomPhoto -> {
                            val uri = Uri.parse(bg.uriString)
                            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        }
                        is CanvasBackground.Artwork -> {
                            BitmapFactory.decodeResource(context.resources, bg.drawableRes)
                        }
                        else -> null
                    }
                }
                if (bitmap == null) {
                    _uiState.update {
                        it.copy(aiUiState = AiUiState.Error("প্রথমে গ্যালারি থেকে একটি ছবি বা আর্টওয়ার্ক বেছে নিন"))
                    }
                    return@launch
                }
                val results = aiRepository.analyzePhotoForCalligraphy(bitmap)
                bitmap.recycle()
                _uiState.update { it.copy(aiUiState = AiUiState.Success(results)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI photo analysis failed", e)
                _uiState.update {
                    it.copy(aiUiState = AiUiState.Error(e.localizedMessage ?: "ছবি বিশ্লেষণ করা যায়নি"))
                }
            }
        }
    }

    fun applyAiSuggestionDirectly(suggestion: AiCalligraphySuggestion, switchToStudio: Boolean = true) {
        val preset = BanglaFontCatalog.designPresets.firstOrNull { it.id == suggestion.presetId }
            ?: BanglaFontCatalog.designPresets.first()
        val inkColor = parseHexOrNull(suggestion.inkColorHex) ?: preset.textColor
        val accentColor = parseHexOrNull(suggestion.accentColorHex) ?: preset.accentColor

        mutate { current ->
            current.copy(
                text = suggestion.banglaText,
                subtitleText = suggestion.subtitleText,
                selectedFont = BanglaFontCatalog.fontById(preset.fontId),
                effect = preset.effect,
                isBoldCalligraphy = preset.isBoldCalligraphy,
                boldWeightPx = preset.boldWeightPx,
                outlineWidthDp = preset.outlineWidthDp,
                shadowDepthDp = preset.shadowDepthDp,
                slantSkew = preset.slantSkew,
                textColor = inkColor,
                accentColor = accentColor,
                backdropStyle = preset.backdropStyle,
                ornamentStyle = preset.ornament,
                activeDesignPresetId = preset.id,
                phoneticHint = null,
                activeDestination = if (switchToStudio) AppDestination.STUDIO else current.activeDestination,
            )
        }
    }

    private fun parseHexOrNull(hex: String): Color? = try {
        val normalized = if (hex.startsWith("#")) hex else "#$hex"
        Color(android.graphics.Color.parseColor(normalized))
    } catch (_: Exception) {
        null
    }

    fun selectToolTab(tab: StudioToolTab) {
        _uiState.update { it.copy(activeToolTab = tab) }
    }

    fun selectDestination(dest: AppDestination) {
        _uiState.update { it.copy(activeDestination = dest) }
    }

    fun selectFontCategory(category: FontCategory) {
        _uiState.update { it.copy(selectedFontCategory = category) }
    }

    fun saveInFormat(context: Context, format: ExportFormat) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = CalligraphyBitmapRenderer.saveExport(context, _uiState.value, format)
            _uiState.update { it.copy(isExporting = false) }
            result.fold(
                onSuccess = { path ->
                    _events.emit(StudioEvent.ShowMessage("${format.labelBangla} সেভ হয়েছে: $path"))
                },
                onFailure = { err ->
                    _events.emit(StudioEvent.ShowMessage("সেভ করা যায়নি: ${err.localizedMessage ?: "Error"}"))
                },
            )
        }
    }

    fun shareInFormat(context: Context, format: ExportFormat = ExportFormat.PNG) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = CalligraphyBitmapRenderer.createShareIntent(context, _uiState.value, format)
            _uiState.update { it.copy(isExporting = false) }
            result.fold(
                onSuccess = { intent ->
                    _events.emit(StudioEvent.LaunchShare(intent))
                },
                onFailure = { err ->
                    _events.emit(StudioEvent.ShowMessage("শেয়ার করা যায়নি: ${err.localizedMessage ?: "Error"}"))
                },
            )
        }
    }

    private fun isVeryDarkColor(c: Color): Boolean =
        (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f) < 0.28f

    private fun isVeryLightColor(c: Color): Boolean =
        (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f) > 0.78f
}
