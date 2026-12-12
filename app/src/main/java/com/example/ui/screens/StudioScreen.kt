package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoFilter
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnimationTarget
import com.example.model.AnimationType
import com.example.model.AppThemeMode
import com.example.model.BanglaDesignPreset
import com.example.model.BanglaFontStyle
import com.example.model.BrushTipStyle
import com.example.model.CalligraphyEffect
import com.example.model.CanvasAspectRatio
import com.example.model.CanvasBackground
import com.example.model.CanvasInteractionMode
import com.example.model.ExportFormat
import com.example.model.MotionDirection
import com.example.model.NormalizedPoint
import com.example.model.OrnamentStyle
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFitMode
import com.example.model.StudioToolTab
import com.example.model.StudioUiState
import com.example.model.TextBackdropStyle
import com.example.ui.components.AnimationToolsPanel
import com.example.ui.components.BackgroundToolPanel
import com.example.ui.components.BrushToolsPanel
import com.example.ui.components.CalligraphyCanvas
import com.example.ui.components.CalligraphyEffectsToolPanel
import com.example.ui.components.ColorAndAlponaToolPanel
import com.example.ui.components.DesignPresetsToolPanel
import com.example.ui.components.ExportFormatSheet
import com.example.ui.components.FontsToolPanel
import com.example.ui.components.PhotoEditToolPanel
import com.example.ui.components.ThreeDToolsPanel

private val quickBanglaPhrases = listOf(
    "শুভ নববর্ষ",
    "শুভ শারদীয়া",
    "জয় বাংলা",
    "তিলোত্তমা কলকাতা",
    "ভালোবাসা অবিরাম",
    "এক কাপ চা",
)

@Composable
fun StudioScreen(
    state: StudioUiState,
    onToggleThemeMode: () -> Unit,
    onSelectInteractionMode: (CanvasInteractionMode) -> Unit,
    onToggleCanvasGrid: () -> Unit,
    onTextChange: (String) -> Unit,
    onUpdateSubtitle: (String) -> Unit,
    onConvertPhonetic: () -> Unit,
    onPolishWithAi: () -> Unit,
    onAnalyzePhotoWithAi: () -> Unit,
    onApplyDesignPreset: (BanglaDesignPreset) -> Unit,
    onSelectFont: (BanglaFontStyle) -> Unit,
    onImportFontFile: () -> Unit,
    onSelectEffect: (CalligraphyEffect) -> Unit,
    onToggleBold: (Boolean) -> Unit,
    onUpdateBoldWeight: (Float) -> Unit,
    onUpdateOutlineWidth: (Float) -> Unit,
    onUpdateShadowDepth: (Float) -> Unit,
    onUpdateSlantSkew: (Float) -> Unit,
    onSelectBackdrop: (TextBackdropStyle) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateLetterSpacing: (Float) -> Unit,
    onUpdateRotation: (Float) -> Unit,
    onUpdateTextOpacity: (Float) -> Unit,
    onSelectTextColor: (Color) -> Unit,
    onSelectAccentColor: (Color) -> Unit,
    onSelectTextAlign: (TextAlign) -> Unit,
    onSelectOrnament: (OrnamentStyle) -> Unit,
    onSelectBackground: (CanvasBackground) -> Unit,
    onSelectAspectRatio: (CanvasAspectRatio) -> Unit,
    onLaunchPhotoPicker: () -> Unit,
    onSelectPhotoFilter: (PhotoFilterPreset) -> Unit,
    onSelectPhotoFitMode: (PhotoFitMode) -> Unit,
    onUpdatePhotoBrightness: (Float) -> Unit,
    onUpdatePhotoContrast: (Float) -> Unit,
    onUpdatePhotoSaturation: (Float) -> Unit,
    onUpdatePhotoBlur: (Float) -> Unit,
    onUpdatePhotoScrim: (Float) -> Unit,
    onResetPhotoEdits: () -> Unit,
    onUpdate3dTiltX: (Float) -> Unit,
    onUpdate3dTiltY: (Float) -> Unit,
    onUpdate3dExtrusionDepth: (Float) -> Unit,
    onUpdate3dExtrusionAngle: (Float) -> Unit,
    onSelect3dExtrusionColor: (Color?) -> Unit,
    onToggle3dBevel: (Boolean) -> Unit,
    onApply3dPreset: (Float, Float, Float, Float, Boolean) -> Unit,
    onReset3dTools: () -> Unit,
    onAddBrushStroke: (List<NormalizedPoint>) -> Unit,
    onEraseAtPoint: (NormalizedPoint) -> Unit,
    onUpdateBrushSize: (Float) -> Unit,
    onUpdateBrushOpacity: (Float) -> Unit,
    onSelectBrushColor: (Color) -> Unit,
    onSelectBrushTip: (BrushTipStyle) -> Unit,
    onTogglePaintOverText: (Boolean) -> Unit,
    onClearBrushStrokes: () -> Unit,
    onSelectAnimationType: (AnimationType) -> Unit,
    onSelectAnimationTarget: (AnimationTarget) -> Unit,
    onSelectMotionDirection: (MotionDirection) -> Unit,
    onUpdateAnimationSpeed: (Float) -> Unit,
    onUpdateAnimationIntensity: (Float) -> Unit,
    onToggleAnimationPlay: () -> Unit,
    onSelectBornoGuide: (String?) -> Unit,
    onJumpToBrushDraw: () -> Unit,
    onDrawingTransform: (Float, Float, Float, Float) -> Unit,
    onResetDrawingTransform: () -> Unit,
    onAnimateDrawingNow: () -> Unit,
    onCanvasTransform: (Float, Float, Float, Float) -> Unit,
    onResetTransform: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSelectToolTab: (StudioToolTab) -> Unit,
    onSaveFormat: (ExportFormat) -> Unit,
    onShareFormat: (ExportFormat) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showExportSheet by remember { mutableStateOf(false) }
    var showTextEditor by remember { mutableStateOf(false) }

    if (showExportSheet) {
        ExportFormatSheet(
            currentAspectRatio = state.aspectRatio,
            isAnimationActive = state.animation.type != AnimationType.NONE,
            onSelectAspectRatio = onSelectAspectRatio,
            onSaveFormat = onSaveFormat,
            onShareFormat = onShareFormat,
            onDismiss = { showExportSheet = false },
        )
    }

    val panelContent: @Composable () -> Unit = {
        ToolPanelHost(
            state = state,
            onApplyDesignPreset = onApplyDesignPreset,
            onSelectFont = onSelectFont,
            onImportFontFile = onImportFontFile,
            onToggleBold = onToggleBold,
            onUpdateBoldWeight = onUpdateBoldWeight,
            onSelectEffect = onSelectEffect,
            onSelectBackdrop = onSelectBackdrop,
            onUpdateSlantSkew = onUpdateSlantSkew,
            onUpdateFontSize = onUpdateFontSize,
            onUpdateOutlineWidth = onUpdateOutlineWidth,
            onUpdateShadowDepth = onUpdateShadowDepth,
            onUpdateLetterSpacing = onUpdateLetterSpacing,
            onUpdateRotation = onUpdateRotation,
            onUpdateTextOpacity = onUpdateTextOpacity,
            onUpdateSubtitle = onUpdateSubtitle,
            onSelectTextColor = onSelectTextColor,
            onSelectAccentColor = onSelectAccentColor,
            onSelectOrnament = onSelectOrnament,
            onSelectBackground = onSelectBackground,
            onLaunchPhotoPicker = onLaunchPhotoPicker,
            onAnalyzePhotoWithAi = onAnalyzePhotoWithAi,
            onSelectPhotoFilter = onSelectPhotoFilter,
            onSelectPhotoFitMode = onSelectPhotoFitMode,
            onUpdatePhotoBrightness = onUpdatePhotoBrightness,
            onUpdatePhotoContrast = onUpdatePhotoContrast,
            onUpdatePhotoSaturation = onUpdatePhotoSaturation,
            onUpdatePhotoBlur = onUpdatePhotoBlur,
            onUpdatePhotoScrim = onUpdatePhotoScrim,
            onResetPhotoEdits = onResetPhotoEdits,
            onUpdate3dTiltX = onUpdate3dTiltX,
            onUpdate3dTiltY = onUpdate3dTiltY,
            onUpdate3dExtrusionDepth = onUpdate3dExtrusionDepth,
            onUpdate3dExtrusionAngle = onUpdate3dExtrusionAngle,
            onSelect3dExtrusionColor = onSelect3dExtrusionColor,
            onToggle3dBevel = onToggle3dBevel,
            onApply3dPreset = onApply3dPreset,
            onReset3dTools = onReset3dTools,
            onSelectInteractionMode = onSelectInteractionMode,
            onSelectBrushTip = onSelectBrushTip,
            onUpdateBrushSize = onUpdateBrushSize,
            onUpdateBrushOpacity = onUpdateBrushOpacity,
            onSelectBrushColor = onSelectBrushColor,
            onTogglePaintOverText = onTogglePaintOverText,
            onClearBrushStrokes = onClearBrushStrokes,
            onSelectAnimationType = onSelectAnimationType,
            onSelectAnimationTarget = onSelectAnimationTarget,
            onSelectMotionDirection = onSelectMotionDirection,
            onUpdateAnimationSpeed = onUpdateAnimationSpeed,
            onUpdateAnimationIntensity = onUpdateAnimationIntensity,
            onToggleAnimationPlay = onToggleAnimationPlay,
            onSelectBornoGuide = onSelectBornoGuide,
            onJumpToBrushDraw = onJumpToBrushDraw,
            onResetDrawingTransform = onResetDrawingTransform,
            onAnimateDrawingNow = onAnimateDrawingNow,
            onSaveFormat = onSaveFormat,
            onShareFormat = onShareFormat,
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWideStudio = maxWidth >= 720.dp

        Column(modifier = Modifier.fillMaxSize()) {
            StudioTopBar(
                themeMode = state.themeMode,
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                isExporting = state.isExporting,
                onToggleThemeMode = onToggleThemeMode,
                onUndo = onUndo,
                onRedo = onRedo,
                onShare = { onShareFormat(ExportFormat.PNG) },
                onOpenExport = { showExportSheet = true },
            )

            if (isWideStudio) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PinnedCanvasViewport(
                            state = state,
                            onTransformGesture = onCanvasTransform,
                            onDrawingTransformGesture = onDrawingTransform,
                            onAddBrushStroke = onAddBrushStroke,
                            onEraseAtPoint = onEraseAtPoint,
                            onToggleAnimationPlay = onToggleAnimationPlay,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                        StudioQuickActionStrip(
                            state = state,
                            showTextEditor = showTextEditor,
                            onToggleTextEditor = { showTextEditor = !showTextEditor },
                            onSelectInteractionMode = onSelectInteractionMode,
                            onToggleGrid = onToggleCanvasGrid,
                            onSelectTextAlign = onSelectTextAlign,
                            onResetTransform = onResetTransform,
                            onLaunchPhotoPicker = onLaunchPhotoPicker,
                            onSelectAspectRatio = onSelectAspectRatio,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InlineBanglaTextEditor(
                            state = state,
                            onTextChange = onTextChange,
                            onConvertPhonetic = onConvertPhonetic,
                            onPolishWithAi = onPolishWithAi,
                            onClose = null,
                        )
                        StudioToolRibbon(
                            activeTab = state.activeToolTab,
                            onSelectTab = onSelectToolTab,
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                            ) {
                                panelContent()
                            }
                        }
                    }
                }
            } else {
                // Portrait Split-Screen Studio (Pinned Canvas + Live Tool Dock)
                Column(modifier = Modifier.fillMaxSize()) {
                    PinnedCanvasViewport(
                        state = state,
                        onTransformGesture = onCanvasTransform,
                        onDrawingTransformGesture = onDrawingTransform,
                        onAddBrushStroke = onAddBrushStroke,
                        onEraseAtPoint = onEraseAtPoint,
                        onToggleAnimationPlay = onToggleAnimationPlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (showTextEditor) 0.34f else 0.44f)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )

                    StudioQuickActionStrip(
                        state = state,
                        showTextEditor = showTextEditor,
                        onToggleTextEditor = { showTextEditor = !showTextEditor },
                        onSelectInteractionMode = onSelectInteractionMode,
                        onToggleGrid = onToggleCanvasGrid,
                        onSelectTextAlign = onSelectTextAlign,
                        onResetTransform = onResetTransform,
                        onLaunchPhotoPicker = onLaunchPhotoPicker,
                        onSelectAspectRatio = onSelectAspectRatio,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )

                    AnimatedVisibility(visible = showTextEditor) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            InlineBanglaTextEditor(
                                state = state,
                                onTextChange = onTextChange,
                                onConvertPhonetic = onConvertPhonetic,
                                onPolishWithAi = onPolishWithAi,
                                onClose = { showTextEditor = false },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    StudioToolRibbon(
                        activeTab = state.activeToolTab,
                        onSelectTab = onSelectToolTab,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )

                    Surface(
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (showTextEditor) 0.40f else 0.56f),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            panelContent()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTopBar(
    themeMode: AppThemeMode,
    canUndo: Boolean,
    canRedo: Boolean,
    isExporting: Boolean,
    onToggleThemeMode: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onShare: () -> Unit,
    onOpenExport: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "ব",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                Column {
                    Text(
                        text = "B BORNO",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = themeMode.labelBangla,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    onClick = onToggleThemeMode,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("theme_mode_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (themeMode.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "মোড পরিবর্তন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (themeMode.isDark) "লাইট" else "ডার্ক",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("undo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "পূর্বাবস্থায়",
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("redo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "পুনরায়",
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onShare,
                    enabled = !isExporting,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("share_png_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "শেয়ার",
                        modifier = Modifier.size(19.dp),
                    )
                }

                Button(
                    onClick = onOpenExport,
                    enabled = !isExporting,
                    modifier = Modifier.testTag("save_png_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "সেভ ও এক্সপোর্ট",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("সেভ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PinnedCanvasViewport(
    state: StudioUiState,
    onTransformGesture: (Float, Float, Float, Float) -> Unit,
    onDrawingTransformGesture: (Float, Float, Float, Float) -> Unit,
    onAddBrushStroke: (List<NormalizedPoint>) -> Unit,
    onEraseAtPoint: (NormalizedPoint) -> Unit,
    onToggleAnimationPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewportBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    BoxWithConstraints(
        modifier = modifier
            .background(viewportBg, RoundedCornerShape(16.dp))
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val ratio = state.aspectRatio.ratio
        val availW = maxWidth
        val availH = maxHeight
        val targetW = if (availW / availH > ratio) availH * ratio else availW

        Box(modifier = Modifier.width(targetW)) {
            CalligraphyCanvas(
                state = state,
                onTransformGesture = onTransformGesture,
                onDrawingTransformGesture = onDrawingTransformGesture,
                onAddBrushStroke = onAddBrushStroke,
                onEraseAtPoint = onEraseAtPoint,
                onToggleAnimationPlay = onToggleAnimationPlay,
            )
        }
    }
}

@Composable
private fun StudioQuickActionStrip(
    state: StudioUiState,
    showTextEditor: Boolean,
    onToggleTextEditor: () -> Unit,
    onSelectInteractionMode: (CanvasInteractionMode) -> Unit,
    onToggleGrid: () -> Unit,
    onSelectTextAlign: (TextAlign) -> Unit,
    onResetTransform: () -> Unit,
    onLaunchPhotoPicker: () -> Unit,
    onSelectAspectRatio: (CanvasAspectRatio) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item {
            val previewLabel = state.text.replace("\n", " ").trim().ifBlank { "বাংলা লিখুন" }
            Surface(
                onClick = onToggleTextEditor,
                shape = RoundedCornerShape(10.dp),
                color = if (showTextEditor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.testTag("toggle_text_editor_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "বাংলা লিখুন",
                        tint = if (showTextEditor) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = previewLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showTextEditor) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.width(96.dp),
                    )
                }
            }
        }

        item {
            QuickModePill(
                label = "লেখা মুভ",
                icon = Icons.Filled.OpenWith,
                selected = state.interactionMode == CanvasInteractionMode.TEXT_MOVE,
                onClick = { onSelectInteractionMode(CanvasInteractionMode.TEXT_MOVE) },
                testTag = "quick_mode_move",
            )
        }

        item {
            QuickModePill(
                label = "আঁকা",
                icon = Icons.Filled.Brush,
                selected = state.interactionMode == CanvasInteractionMode.BRUSH_DRAW,
                onClick = { onSelectInteractionMode(CanvasInteractionMode.BRUSH_DRAW) },
                testTag = "quick_mode_brush",
            )
        }

        item {
            QuickModePill(
                label = "আঁকা মুভ",
                icon = Icons.Filled.OpenWith,
                selected = state.interactionMode == CanvasInteractionMode.DRAWING_MOVE,
                onClick = { onSelectInteractionMode(CanvasInteractionMode.DRAWING_MOVE) },
                testTag = "quick_mode_drawing_move",
            )
        }

        item {
            QuickModePill(
                label = "গ্রিড",
                icon = Icons.Filled.GridOn,
                selected = state.showCanvasGrid,
                onClick = onToggleGrid,
                testTag = "quick_grid_toggle",
            )
        }

        item {
            QuickModePill(
                label = "ছবি",
                icon = Icons.Filled.AddPhotoAlternate,
                selected = false,
                onClick = onLaunchPhotoPicker,
                testTag = "quick_gallery_photo_button",
            )
        }

        item {
            Surface(
                onClick = {
                    val ratios = CanvasAspectRatio.entries
                    val next = ratios[(ratios.indexOf(state.aspectRatio) + 1) % ratios.size]
                    onSelectAspectRatio(next)
                },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.testTag("cycle_aspect_ratio_chip"),
            ) {
                Text(
                    text = state.aspectRatio.labelBangla,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onSelectTextAlign(TextAlign.Start) },
                    modifier = Modifier.size(34.dp).testTag("align_left_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.FormatAlignLeft,
                        contentDescription = "বাম",
                        modifier = Modifier.size(18.dp),
                        tint = if (state.textAlign == TextAlign.Start) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { onSelectTextAlign(TextAlign.Center) },
                    modifier = Modifier.size(34.dp).testTag("align_center_button"),
                ) {
                    Icon(
                        Icons.Filled.FormatAlignCenter,
                        contentDescription = "মাঝখানে",
                        modifier = Modifier.size(18.dp),
                        tint = if (state.textAlign == TextAlign.Center) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { onSelectTextAlign(TextAlign.End) },
                    modifier = Modifier.size(34.dp).testTag("align_right_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.FormatAlignRight,
                        contentDescription = "ডান",
                        modifier = Modifier.size(18.dp),
                        tint = if (state.textAlign == TextAlign.End) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onResetTransform,
                    modifier = Modifier.size(34.dp).testTag("reset_transform_button"),
                ) {
                    Icon(
                        Icons.Filled.CenterFocusStrong,
                        contentDescription = "মাঝখানে আনুন",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary) else null,
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InlineBanglaTextEditor(
    state: StudioUiState,
    onTextChange: (String) -> Unit,
    onConvertPhonetic: () -> Unit,
    onPolishWithAi: () -> Unit,
    onClose: (() -> Unit)?,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = state.text,
                onValueChange = onTextChange,
                label = { Text("বাংলা বা Banglish লিখুন") },
                placeholder = { Text("যেমন: শুভ নববর্ষ অথবা shubho noboborsho") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bangla_text_input"),
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPolishWithAi,
                            modifier = Modifier.testTag("ai_polish_text_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "AI দিয়ে সুন্দর করুন",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (state.text.isNotEmpty()) {
                            IconButton(
                                onClick = { onTextChange("") },
                                modifier = Modifier.testTag("clear_text_button"),
                            ) {
                                Icon(Icons.Filled.Clear, contentDescription = "লেখা মুছুন")
                            }
                        }
                        if (onClose != null) {
                            IconButton(onClick = onClose) {
                                Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
                            }
                        }
                    }
                },
            )

            val phoneticHint = state.phoneticHint
            if (!phoneticHint.isNullOrBlank()) {
                AssistChip(
                    onClick = onConvertPhonetic,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("convert_phonetic_button"),
                    leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = "বাংলায় রূপান্তর") },
                    label = { Text("বাংলায় রূপান্তর করুন: \"$phoneticHint\"", maxLines = 1) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(quickBanglaPhrases) { phrase ->
                    SuggestionChip(
                        onClick = { onTextChange(phrase) },
                        label = { Text(phrase, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioToolRibbon(
    activeTab: StudioToolTab,
    onSelectTab: (StudioToolTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(StudioToolTab.entries) { tab ->
            val selected = activeTab == tab
            val icon = when (tab) {
                StudioToolTab.ANIMATION -> Icons.Filled.Animation
                StudioToolTab.THREED -> Icons.Filled.ViewInAr
                StudioToolTab.BRUSH -> Icons.Filled.Brush
                StudioToolTab.DESIGNS -> Icons.Filled.Style
                StudioToolTab.FONTS -> Icons.Filled.TextFields
                StudioToolTab.CALLIGRAPHY -> Icons.Filled.Tune
                StudioToolTab.COLOR_ALPONA -> Icons.Filled.Palette
                StudioToolTab.BACKGROUND -> Icons.Filled.Wallpaper
                StudioToolTab.PHOTO_EDIT -> Icons.Filled.PhotoFilter
            }
            Surface(
                onClick = { onSelectTab(tab) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.labelEnglish,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.labelBangla,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolPanelHost(
    state: StudioUiState,
    onApplyDesignPreset: (BanglaDesignPreset) -> Unit,
    onSelectFont: (BanglaFontStyle) -> Unit,
    onImportFontFile: () -> Unit,
    onToggleBold: (Boolean) -> Unit,
    onUpdateBoldWeight: (Float) -> Unit,
    onSelectEffect: (CalligraphyEffect) -> Unit,
    onSelectBackdrop: (TextBackdropStyle) -> Unit,
    onUpdateSlantSkew: (Float) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateOutlineWidth: (Float) -> Unit,
    onUpdateShadowDepth: (Float) -> Unit,
    onUpdateLetterSpacing: (Float) -> Unit,
    onUpdateRotation: (Float) -> Unit,
    onUpdateTextOpacity: (Float) -> Unit,
    onUpdateSubtitle: (String) -> Unit,
    onSelectTextColor: (Color) -> Unit,
    onSelectAccentColor: (Color) -> Unit,
    onSelectOrnament: (OrnamentStyle) -> Unit,
    onSelectBackground: (CanvasBackground) -> Unit,
    onLaunchPhotoPicker: () -> Unit,
    onAnalyzePhotoWithAi: () -> Unit,
    onSelectPhotoFilter: (PhotoFilterPreset) -> Unit,
    onSelectPhotoFitMode: (PhotoFitMode) -> Unit,
    onUpdatePhotoBrightness: (Float) -> Unit,
    onUpdatePhotoContrast: (Float) -> Unit,
    onUpdatePhotoSaturation: (Float) -> Unit,
    onUpdatePhotoBlur: (Float) -> Unit,
    onUpdatePhotoScrim: (Float) -> Unit,
    onResetPhotoEdits: () -> Unit,
    onUpdate3dTiltX: (Float) -> Unit,
    onUpdate3dTiltY: (Float) -> Unit,
    onUpdate3dExtrusionDepth: (Float) -> Unit,
    onUpdate3dExtrusionAngle: (Float) -> Unit,
    onSelect3dExtrusionColor: (Color?) -> Unit,
    onToggle3dBevel: (Boolean) -> Unit,
    onApply3dPreset: (Float, Float, Float, Float, Boolean) -> Unit,
    onReset3dTools: () -> Unit,
    onSelectInteractionMode: (CanvasInteractionMode) -> Unit,
    onSelectBrushTip: (BrushTipStyle) -> Unit,
    onUpdateBrushSize: (Float) -> Unit,
    onUpdateBrushOpacity: (Float) -> Unit,
    onSelectBrushColor: (Color) -> Unit,
    onTogglePaintOverText: (Boolean) -> Unit,
    onClearBrushStrokes: () -> Unit,
    onSelectAnimationType: (AnimationType) -> Unit,
    onSelectAnimationTarget: (AnimationTarget) -> Unit,
    onSelectMotionDirection: (MotionDirection) -> Unit,
    onUpdateAnimationSpeed: (Float) -> Unit,
    onUpdateAnimationIntensity: (Float) -> Unit,
    onToggleAnimationPlay: () -> Unit,
    onSelectBornoGuide: (String?) -> Unit,
    onJumpToBrushDraw: () -> Unit,
    onResetDrawingTransform: () -> Unit,
    onAnimateDrawingNow: () -> Unit,
    onSaveFormat: (ExportFormat) -> Unit,
    onShareFormat: (ExportFormat) -> Unit,
) {
    when (state.activeToolTab) {
        StudioToolTab.ANIMATION -> {
            AnimationToolsPanel(
                state = state,
                onSelectAnimationType = onSelectAnimationType,
                onSelectAnimationTarget = onSelectAnimationTarget,
                onSelectMotionDirection = onSelectMotionDirection,
                onUpdateSpeed = onUpdateAnimationSpeed,
                onUpdateIntensity = onUpdateAnimationIntensity,
                onTogglePlay = onToggleAnimationPlay,
                onSelectBornoGuide = onSelectBornoGuide,
                onJumpToBrushDraw = onJumpToBrushDraw,
                onResetDrawingTransform = onResetDrawingTransform,
                onSaveGif = { onSaveFormat(ExportFormat.GIF) },
                onShareGif = { onShareFormat(ExportFormat.GIF) },
            )
        }

        StudioToolTab.THREED -> {
            ThreeDToolsPanel(
                state = state,
                onUpdateTiltX = onUpdate3dTiltX,
                onUpdateTiltY = onUpdate3dTiltY,
                onUpdateExtrusionDepth = onUpdate3dExtrusionDepth,
                onUpdateExtrusionAngle = onUpdate3dExtrusionAngle,
                onSelectExtrusionColor = onSelect3dExtrusionColor,
                onToggleBevel = onToggle3dBevel,
                onApplyPreset = onApply3dPreset,
                onReset3d = onReset3dTools,
            )
        }

        StudioToolTab.BRUSH -> {
            BrushToolsPanel(
                state = state,
                onSelectInteractionMode = onSelectInteractionMode,
                onSelectBrushTip = onSelectBrushTip,
                onUpdateBrushSize = onUpdateBrushSize,
                onUpdateBrushOpacity = onUpdateBrushOpacity,
                onSelectBrushColor = onSelectBrushColor,
                onSelectBornoGuide = onSelectBornoGuide,
                onTogglePaintOverText = onTogglePaintOverText,
                onResetDrawingTransform = onResetDrawingTransform,
                onAnimateDrawingNow = onAnimateDrawingNow,
                onClearStrokes = onClearBrushStrokes,
            )
        }

        StudioToolTab.DESIGNS -> {
            DesignPresetsToolPanel(
                userText = state.text,
                activePresetId = state.activeDesignPresetId,
                onApplyPreset = onApplyDesignPreset,
            )
        }

        StudioToolTab.FONTS -> {
            FontsToolPanel(
                selectedFont = state.selectedFont,
                importedFonts = state.importedFonts,
                isBoldMode = state.isBoldCalligraphy,
                onSelectFont = onSelectFont,
                onImportFontFile = onImportFontFile,
            )
        }

        StudioToolTab.CALLIGRAPHY -> {
            CalligraphyEffectsToolPanel(
                state = state,
                onToggleBold = onToggleBold,
                onUpdateBoldWeight = onUpdateBoldWeight,
                onSelectEffect = onSelectEffect,
                onSelectBackdrop = onSelectBackdrop,
                onUpdateSlantSkew = onUpdateSlantSkew,
                onUpdateFontSize = onUpdateFontSize,
                onUpdateOutlineWidth = onUpdateOutlineWidth,
                onUpdateShadowDepth = onUpdateShadowDepth,
                onUpdateLetterSpacing = onUpdateLetterSpacing,
                onUpdateRotation = onUpdateRotation,
                onUpdateTextOpacity = onUpdateTextOpacity,
                onUpdateSubtitle = onUpdateSubtitle,
            )
        }

        StudioToolTab.COLOR_ALPONA -> {
            ColorAndAlponaToolPanel(
                state = state,
                onSelectTextColor = onSelectTextColor,
                onSelectAccentColor = onSelectAccentColor,
                onSelectOrnament = onSelectOrnament,
            )
        }

        StudioToolTab.BACKGROUND -> {
            BackgroundToolPanel(
                state = state,
                onSelectBackground = onSelectBackground,
                onLaunchPhotoPicker = onLaunchPhotoPicker,
            )
        }

        StudioToolTab.PHOTO_EDIT -> {
            PhotoEditToolPanel(
                state = state,
                onLaunchPhotoPicker = onLaunchPhotoPicker,
                onAnalyzePhotoWithAi = onAnalyzePhotoWithAi,
                onSelectFilter = onSelectPhotoFilter,
                onSelectFitMode = onSelectPhotoFitMode,
                onUpdateBrightness = onUpdatePhotoBrightness,
                onUpdateContrast = onUpdatePhotoContrast,
                onUpdateSaturation = onUpdatePhotoSaturation,
                onUpdateBlur = onUpdatePhotoBlur,
                onUpdateScrim = onUpdatePhotoScrim,
                onResetPhotoEdits = onResetPhotoEdits,
            )
        }
    }
}
