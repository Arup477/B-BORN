package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import com.example.ai.AiCalligraphySuggestion

enum class FontCategory(val labelBangla: String, val labelEnglish: String) {
    ALL("সব", "All"),
    CALLIGRAPHY("ক্যালিগ্রাফি", "Calligraphy"),
    BOLD_DISPLAY("বোল্ড ডিজাইন", "Bold"),
    CLASSIC_SERIF("ক্লাসিক সেরিফ", "Serif"),
    MODERN_SANS("আধুনিক", "Modern"),
    CUSTOM("ইম্পোর্টেড", "Custom"),
}

data class BanglaFontStyle(
    val id: String,
    val nameBangla: String,
    val nameEnglish: String,
    val category: FontCategory,
    @FontRes val fontResId: Int = 0,
    val customFontPath: String? = null,
    val fontFamily: FontFamily,
    val descriptionBangla: String,
    val defaultBoldStroke: Float = 0f,
)

enum class CalligraphyEffect(
    val id: String,
    val labelBangla: String,
    val labelEnglish: String,
) {
    CLASSIC_INK("classic", "ক্লাসিক কালি", "Classic Ink"),
    BOLD_OUTLINE("outline", "বোল্ড আউটলাইন", "Bold Outline"),
    DOUBLE_OUTLINE("double_outline", "ডাবল বর্ডার", "Sticker Outline"),
    BLOCK_SHADOW_3D("shadow3d", "থ্রিডি ব্লক", "3D Block"),
    LONG_SHADOW("long_shadow", "লং পোস্টার শ্যাডো", "Long Shadow"),
    SHANTINIKETAN_GOLD("gradient", "সোনালী ঢেউ", "Gold Wave"),
    METALLIC_FIRE("fire", "সিঁদুর-সোনা", "Sindoor Gold"),
    ALPONA_GLOW("glow", "নিয়ন আলো", "Neon Glow"),
    DOUBLE_STAMP("stamp", "ডবল স্ট্যাম্প", "Dual Stamp"),
    RETRO_STRIPE("retro", "রেট্রো বাংলা", "Retro Bengal"),
    HOLLOW_STROKE("hollow", "ফাঁপা রেখা", "Hollow Stroke"),
    HIGHLIGHT_BRUSH("brush", "ব্রাশ হাইলাইট", "Brush Highlight"),
}

enum class TextBackdropStyle(
    val id: String,
    val labelBangla: String,
) {
    NONE("none", "সাধারণ"),
    RIBBON_BANNER("ribbon", "রিবন ব্যানার"),
    BRUSH_UNDERLINE("underline", "তুলির দাগ"),
    HERITAGE_SEAL("seal", "সীল বর্ডার"),
}

enum class OrnamentStyle(
    val id: String,
    val labelBangla: String,
    val labelEnglish: String,
) {
    NONE("none", "সাধারণ", "None"),
    CALLIGRAPHY_SWASH("swash", "তুলির টান", "Swash"),
    ALPONA_LOTUS("lotus", "পদ্ম আলপনা", "Alpona"),
    TERRACOTTA_DIAMOND("terracotta", "টেরাকোটা", "Terracotta"),
    POILA_FRAME("frame", "উৎসব বর্ডার", "Border"),
}

enum class CanvasAspectRatio(
    val id: String,
    val labelBangla: String,
    val ratio: Float,
    val exportWidth: Int,
    val exportHeight: Int,
) {
    POSTER_4_3("4_3", "৪:৩ পোস্টার", 4f / 3f, 1440, 1080),
    SQUARE_1_1("1_1", "১:১ স্কোয়ার", 1f, 1440, 1440),
    STORY_9_16("9_16", "৯:১৬ স্টোরি", 9f / 16f, 1080, 1920),
    BANNER_16_9("16_9", "১৬:৯ ব্যানার", 16f / 9f, 1920, 1080),
}

enum class ExportFormat(
    val id: String,
    val labelBangla: String,
    val extension: String,
    val mimeType: String,
) {
    PNG("png", "PNG (উচ্চমানের)", "png", "image/png"),
    TRANSPARENT_STICKER("sticker_png", "স্বচ্ছ স্টিকার PNG", "png", "image/png"),
    GIF("gif", "অ্যানিমেটেড GIF", "gif", "image/gif"),
    JPEG("jpg", "JPEG ফটো", "jpg", "image/jpeg"),
    WEBP("webp", "WEBP স্টিকার", "webp", "image/webp"),
    PDF("pdf", "PDF পোস্টার", "pdf", "application/pdf"),
}

enum class PhotoFilterPreset(val id: String, val labelBangla: String) {
    ORIGINAL("original", "মূল ছবি"),
    BW_NOIR("bw", "সাদাকালো"),
    SEPIA_VINTAGE("sepia", "ভিন্টেজ"),
    WARM_SUNSET("warm", "উষ্ণ সোনালী"),
    COOL_MONSOON("cool", "শীতল নীল"),
    VIVID_POP("vivid", "উজ্জ্বল"),
}

enum class PhotoFitMode(val labelBangla: String) {
    CROP("পূর্ণ ফ্রেম"),
    FIT("সম্পূর্ণ ছবি"),
}

data class PhotoEditConfig(
    val filterPreset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val blurDp: Float = 0f,
    val scrimAlpha: Float = 0.28f,
    val fitMode: PhotoFitMode = PhotoFitMode.CROP,
)

sealed class CanvasBackground {
    abstract val id: String
    abstract val labelBangla: String
    abstract val isDark: Boolean

    data object TransparentSticker : CanvasBackground() {
        override val id: String = "transparent"
        override val labelBangla: String = "স্টিকার (PNG)"
        override val isDark: Boolean = false
    }

    data class Solid(
        override val id: String,
        override val labelBangla: String,
        val color: Color,
        override val isDark: Boolean,
    ) : CanvasBackground()

    data class Gradient(
        override val id: String,
        override val labelBangla: String,
        val startColor: Color,
        val endColor: Color,
        override val isDark: Boolean,
    ) : CanvasBackground()

    data class Artwork(
        override val id: String,
        override val labelBangla: String,
        @DrawableRes val drawableRes: Int,
        override val isDark: Boolean,
    ) : CanvasBackground()

    data class CustomPhoto(
        override val id: String = "custom_photo",
        override val labelBangla: String = "গ্যালারি ছবি",
        val uriString: String,
        override val isDark: Boolean = true,
    ) : CanvasBackground()
}

data class BanglaDesignPreset(
    val id: String,
    val nameBangla: String,
    val tagBangla: String,
    val fontId: String,
    val effect: CalligraphyEffect,
    val isBoldCalligraphy: Boolean,
    val boldWeightPx: Float,
    val outlineWidthDp: Float,
    val shadowDepthDp: Float,
    val slantSkew: Float,
    val textColor: Color,
    val accentColor: Color,
    val backdropStyle: TextBackdropStyle = TextBackdropStyle.NONE,
    val ornament: OrnamentStyle = OrnamentStyle.NONE,
    val suggestedBgId: String? = null,
)

data class CulturalTemplate(
    val id: String,
    val titleBangla: String,
    val categoryBangla: String,
    val subtitleEnglish: String,
    val text: String,
    val fontId: String,
    val effect: CalligraphyEffect,
    val isBoldCalligraphy: Boolean,
    val boldStrokeWidth: Float,
    val shadowDepth: Float,
    val textColor: Color,
    val accentColor: Color,
    val ornament: OrnamentStyle,
    val backgroundId: String,
    val fontSizeSp: Float = 44f,
    val slantSkew: Float = 0f,
    val backdropStyle: TextBackdropStyle = TextBackdropStyle.NONE,
)

enum class StudioToolTab(val labelBangla: String, val labelEnglish: String) {
    ANIMATION("অ্যানিমেশন", "Animate"),
    THREED("থ্রিডি", "3D"),
    BRUSH("হাতে আঁকা", "Draw"),
    DESIGNS("ডিজাইন", "Designs"),
    FONTS("ফন্ট", "Fonts"),
    CALLIGRAPHY("শৈলী", "Effects"),
    COLOR_ALPONA("রঙ", "Color"),
    BACKGROUND("পটভূমি", "Canvas"),
    PHOTO_EDIT("ছবি এডিট", "Photo Edit"),
}

enum class AppDestination(val labelBangla: String, val labelEnglish: String) {
    STUDIO("স্টুডিও", "Studio"),
    AI_STUDIO("AI স্টুডিও", "AI Studio"),
    FONTS("ফন্ট ও ডিজাইন", "Fonts"),
    HERITAGE("ঐতিহ্য", "Heritage"),
}

enum class AppThemeMode(val labelBangla: String, val isDark: Boolean) {
    LIGHT("লাইট মোড", false),
    DARK("ডার্ক মোড", true),
}

enum class CanvasInteractionMode(val labelBangla: String) {
    TEXT_MOVE("লেখা মুভ"),
    BRUSH_DRAW("হাতে আঁকা"),
    DRAWING_MOVE("আঁকা মুভ"),
    ERASER("ইরেজার"),
}

enum class BrushTipStyle(val labelBangla: String) {
    CALLIGRAPHY_PEN("ক্যালিগ্রাফি পেন"),
    SMOOTH_PEN("মসৃণ পেন"),
    NEON_GLOW("গ্লো ব্রাশ"),
}

enum class AnimationType(val id: String, val labelBangla: String) {
    NONE("none", "স্থির"),
    HAND_DRAW_REVEAL("hand_draw", "তুলির টানে আঁকা"),
    TYPEWRITER_REVEAL("typewriter", "অক্ষর একে একে"),
    BOUNCE_POP("bounce", "লাফানো পপ"),
    FLOAT_WAVE("float", "ঢেউ দোলা"),
    PULSE_HEARTBEAT("pulse", "হৃদস্পন্দন"),
    SPIN_3D_FLIP("spin3d", "৩ডি ঘূর্ণন"),
    SWING_PENDULUM("swing", "দোলনা দুলুনি"),
    NEON_GLOW_BLINK("glow_blink", "আলো ঝলক"),
}

enum class AnimationTarget(val labelBangla: String) {
    BOTH("লেখা + আঁকা দুটোই"),
    TEXT_ONLY("শুধু লেখা"),
    DRAWING_ONLY("শুধু হাতে আঁকা"),
}

enum class MotionDirection(val labelBangla: String) {
    CENTER_PULSE("মাঝখানে"),
    VERTICAL("উপর-নিচ"),
    HORIZONTAL("ডান-বাম"),
    ORBIT_3D("৩ডি অরবিট"),
}

data class AnimationConfig(
    val type: AnimationType = AnimationType.NONE,
    val target: AnimationTarget = AnimationTarget.BOTH,
    val direction: MotionDirection = MotionDirection.VERTICAL,
    val speed: Float = 1f,
    val intensity: Float = 1f,
    val isPlaying: Boolean = true,
)

data class NormalizedPoint(
    val x: Float,
    val y: Float,
)

data class CanvasBrushStroke(
    val id: Long,
    val points: List<NormalizedPoint>,
    val color: Color,
    val widthRatio: Float,
    val opacity: Float,
    val tipStyle: BrushTipStyle,
)

data class ThreeDConfig(
    val tiltXDeg: Float = 0f,
    val tiltYDeg: Float = 0f,
    val extrusionDepth: Float = 0f,
    val extrusionAngleDeg: Float = 45f,
    val extrusionColor: Color? = null,
    val isBevelHighlight: Boolean = false,
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Success(val suggestions: List<AiCalligraphySuggestion>) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class StudioUiState(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val interactionMode: CanvasInteractionMode = CanvasInteractionMode.TEXT_MOVE,
    val text: String = "বাংলার মাটি\nবাংলার জল",
    val subtitleText: String = "",
    val subtitleSizeSp: Float = 16f,
    val textOpacity: Float = 1f,
    val selectedFont: BanglaFontStyle,
    val importedFonts: List<BanglaFontStyle> = emptyList(),
    val effect: CalligraphyEffect = CalligraphyEffect.BOLD_OUTLINE,
    val isBoldCalligraphy: Boolean = true,
    val boldWeightPx: Float = 3.5f,
    val outlineWidthDp: Float = 4.5f,
    val shadowDepthDp: Float = 6f,
    val slantSkew: Float = 0f,
    val backdropStyle: TextBackdropStyle = TextBackdropStyle.NONE,
    val fontSizeSp: Float = 48f,
    val lineHeightMultiplier: Float = 1.25f,
    val letterSpacingSp: Float = 0f,
    val textColor: Color = Color(0xFF9E2220),
    val accentColor: Color = Color(0xFFFDF7EE),
    val textAlign: TextAlign = TextAlign.Center,
    val rotationDeg: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val threeD: ThreeDConfig = ThreeDConfig(),
    val brushStrokes: List<CanvasBrushStroke> = emptyList(),
    val brushColor: Color = Color(0xFFF5B942),
    val brushSizeDp: Float = 10f,
    val brushOpacity: Float = 1f,
    val brushTipStyle: BrushTipStyle = BrushTipStyle.CALLIGRAPHY_PEN,
    val paintOverText: Boolean = true,
    val bornoGuideText: String? = null,
    val drawingOffsetX: Float = 0f,
    val drawingOffsetY: Float = 0f,
    val drawingScale: Float = 1f,
    val drawingRotationDeg: Float = 0f,
    val animation: AnimationConfig = AnimationConfig(),
    val showCanvasGrid: Boolean = false,
    val ornamentStyle: OrnamentStyle = OrnamentStyle.ALPONA_LOTUS,
    val selectedBackground: CanvasBackground,
    val aspectRatio: CanvasAspectRatio = CanvasAspectRatio.POSTER_4_3,
    val photoEdit: PhotoEditConfig = PhotoEditConfig(),
    val activeToolTab: StudioToolTab = StudioToolTab.THREED,
    val activeDestination: AppDestination = AppDestination.STUDIO,
    val selectedFontCategory: FontCategory = FontCategory.ALL,
    val activeDesignPresetId: String? = null,
    val aiPromptInput: String = "",
    val aiUiState: AiUiState = AiUiState.Idle,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isExporting: Boolean = false,
    val phoneticHint: String? = null,
)
