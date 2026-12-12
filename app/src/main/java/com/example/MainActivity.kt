package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.AppDestination
import com.example.model.ExportFormat
import com.example.ui.StudioEvent
import com.example.ui.StudioViewModel
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.FontShowcaseScreen
import com.example.ui.screens.HeritageTemplatesScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.BBornoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check before UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            BBornoApp()
        }
    }
}

@Composable
fun BBornoApp(
    viewModel: StudioViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var analyzeAfterPhotoPick by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.setCustomPhotoBackground(uri, switchToPhotoEdit = !analyzeAfterPhotoPick)
                if (analyzeAfterPhotoPick) {
                    analyzeAfterPhotoPick = false
                    viewModel.analyzeCurrentPhotoWithAi(context)
                }
            } else {
                analyzeAfterPhotoPick = false
            }
        },
    )

    val fontFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importCustomFont(context, uri)
            }
        },
    )

    LaunchedEffect(Unit) {
        viewModel.loadSavedPreferences(context)
        viewModel.loadSavedCustomFonts(context)
        viewModel.events.collect { event ->
            when (event) {
                is StudioEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is StudioEvent.LaunchShare -> context.startActivity(event.intent)
            }
        }
    }

    if (state.activeDestination != AppDestination.STUDIO) {
        BackHandler {
            viewModel.selectDestination(AppDestination.STUDIO)
        }
    }

    val launchFontPicker: () -> Unit = {
        fontFilePickerLauncher.launch(
            arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "*/*"),
        )
    }

    BBornoTheme(darkTheme = state.themeMode.isDark) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AppDestination.entries.forEach { dest ->
                                val selected = state.activeDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(dest) },
                                    icon = { DestinationIcon(dest, selected) },
                                    label = { Text(dest.labelBangla, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail {
                            AppDestination.entries.forEach { dest ->
                                val selected = state.activeDestination == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectDestination(dest) },
                                    icon = { DestinationIcon(dest, selected) },
                                    label = { Text(dest.labelBangla) },
                                    modifier = Modifier.testTag("rail_${dest.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        when (state.activeDestination) {
                            AppDestination.STUDIO -> {
                                StudioScreen(
                                    state = state,
                                    onToggleThemeMode = viewModel::toggleThemeMode,
                                    onSelectInteractionMode = viewModel::selectInteractionMode,
                                    onToggleCanvasGrid = viewModel::toggleCanvasGrid,
                                    onTextChange = viewModel::updateText,
                                    onUpdateSubtitle = viewModel::updateSubtitleText,
                                    onConvertPhonetic = viewModel::convertPhoneticText,
                                    onPolishWithAi = viewModel::polishCurrentTextWithAi,
                                    onAnalyzePhotoWithAi = {
                                        viewModel.selectDestination(AppDestination.AI_STUDIO)
                                        viewModel.analyzeCurrentPhotoWithAi(context)
                                    },
                                    onApplyDesignPreset = { preset ->
                                        viewModel.applyDesignPreset(preset, switchToStudio = false)
                                    },
                                    onSelectFont = viewModel::selectFont,
                                    onImportFontFile = launchFontPicker,
                                    onSelectEffect = viewModel::selectEffect,
                                    onToggleBold = viewModel::toggleBoldCalligraphy,
                                    onUpdateBoldWeight = viewModel::updateBoldWeight,
                                    onUpdateOutlineWidth = viewModel::updateOutlineWidth,
                                    onUpdateShadowDepth = viewModel::updateShadowDepth,
                                    onUpdateSlantSkew = viewModel::updateSlantSkew,
                                    onSelectBackdrop = viewModel::selectBackdropStyle,
                                    onUpdateFontSize = viewModel::updateFontSize,
                                    onUpdateLetterSpacing = viewModel::updateLetterSpacing,
                                    onUpdateRotation = viewModel::updateRotation,
                                    onUpdateTextOpacity = viewModel::updateTextOpacity,
                                    onSelectTextColor = viewModel::selectTextColor,
                                    onSelectAccentColor = viewModel::selectAccentColor,
                                    onSelectTextAlign = viewModel::selectTextAlign,
                                    onSelectOrnament = viewModel::selectOrnament,
                                    onSelectBackground = viewModel::selectBackground,
                                    onSelectAspectRatio = viewModel::selectAspectRatio,
                                    onLaunchPhotoPicker = {
                                        analyzeAfterPhotoPick = false
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    onSelectPhotoFilter = viewModel::updatePhotoFilter,
                                    onSelectPhotoFitMode = viewModel::updatePhotoFitMode,
                                    onUpdatePhotoBrightness = viewModel::updatePhotoBrightness,
                                    onUpdatePhotoContrast = viewModel::updatePhotoContrast,
                                    onUpdatePhotoSaturation = viewModel::updatePhotoSaturation,
                                    onUpdatePhotoBlur = viewModel::updatePhotoBlur,
                                    onUpdatePhotoScrim = viewModel::updatePhotoScrim,
                                    onResetPhotoEdits = viewModel::resetPhotoEdits,
                                    onUpdate3dTiltX = viewModel::update3dTiltX,
                                    onUpdate3dTiltY = viewModel::update3dTiltY,
                                    onUpdate3dExtrusionDepth = viewModel::update3dExtrusionDepth,
                                    onUpdate3dExtrusionAngle = viewModel::update3dExtrusionAngle,
                                    onSelect3dExtrusionColor = viewModel::select3dExtrusionColor,
                                    onToggle3dBevel = viewModel::toggle3dBevel,
                                    onApply3dPreset = viewModel::apply3dPreset,
                                    onReset3dTools = viewModel::reset3dTools,
                                    onAddBrushStroke = viewModel::addBrushStroke,
                                    onEraseAtPoint = viewModel::eraseBrushAt,
                                    onUpdateBrushSize = viewModel::updateBrushSize,
                                    onUpdateBrushOpacity = viewModel::updateBrushOpacity,
                                    onSelectBrushColor = viewModel::selectBrushColor,
                                    onSelectBrushTip = viewModel::selectBrushTip,
                                    onTogglePaintOverText = viewModel::togglePaintOverText,
                                    onClearBrushStrokes = viewModel::clearBrushStrokes,
                                    onSelectAnimationType = viewModel::selectAnimationType,
                                    onSelectAnimationTarget = viewModel::selectAnimationTarget,
                                    onSelectMotionDirection = viewModel::selectMotionDirection,
                                    onUpdateAnimationSpeed = viewModel::updateAnimationSpeed,
                                    onUpdateAnimationIntensity = viewModel::updateAnimationIntensity,
                                    onToggleAnimationPlay = viewModel::toggleAnimationPlaying,
                                    onSelectBornoGuide = viewModel::selectBornoGuide,
                                    onJumpToBrushDraw = viewModel::jumpToBrushDraw,
                                    onDrawingTransform = viewModel::onDrawingTransform,
                                    onResetDrawingTransform = viewModel::resetDrawingTransform,
                                    onAnimateDrawingNow = viewModel::animateDrawingNow,
                                    onCanvasTransform = viewModel::onCanvasTransform,
                                    onResetTransform = viewModel::resetTransform,
                                    onUndo = viewModel::undo,
                                    onRedo = viewModel::redo,
                                    onSelectToolTab = viewModel::selectToolTab,
                                    onSaveFormat = { format -> viewModel.saveInFormat(context, format) },
                                    onShareFormat = { format -> viewModel.shareInFormat(context, format) },
                                )
                            }

                            AppDestination.AI_STUDIO -> {
                                AiStudioScreen(
                                    state = state,
                                    onAiPromptChange = viewModel::updateAiPrompt,
                                    onGenerateIdeas = viewModel::generateAiIdeas,
                                    onPickPhotoAndAnalyze = {
                                        analyzeAfterPhotoPick = true
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    onAnalyzeCurrentPhoto = {
                                        viewModel.analyzeCurrentPhotoWithAi(context)
                                    },
                                    onApplySuggestionToCanvas = { suggestion ->
                                        viewModel.applyAiSuggestionDirectly(suggestion, switchToStudio = true)
                                    },
                                    onApplyAndExport = { suggestion ->
                                        viewModel.applyAiSuggestionDirectly(suggestion, switchToStudio = false)
                                        viewModel.saveInFormat(context, ExportFormat.PNG)
                                    },
                                )
                            }

                            AppDestination.FONTS -> {
                                FontShowcaseScreen(
                                    state = state,
                                    onSelectCategory = viewModel::selectFontCategory,
                                    onApplyFont = { font ->
                                        viewModel.selectFont(font, switchToStudio = true)
                                    },
                                    onApplyDesignPreset = { preset ->
                                        viewModel.applyDesignPreset(preset, switchToStudio = true)
                                    },
                                    onImportFontFile = launchFontPicker,
                                )
                            }

                            AppDestination.HERITAGE -> {
                                HeritageTemplatesScreen(
                                    onApplyTemplate = viewModel::applyTemplate,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationIcon(dest: AppDestination, selected: Boolean) {
    val icon = when (dest) {
        AppDestination.STUDIO -> if (selected) Icons.Filled.Brush else Icons.Outlined.Brush
        AppDestination.AI_STUDIO -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
        AppDestination.FONTS -> if (selected) Icons.Filled.FontDownload else Icons.Outlined.FontDownload
        AppDestination.HERITAGE -> if (selected) Icons.Filled.Palette else Icons.Outlined.Palette
    }
    Icon(imageVector = icon, contentDescription = dest.labelEnglish)
}
