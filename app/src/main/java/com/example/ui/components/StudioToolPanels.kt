package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BanglaFontCatalog
import com.example.model.AnimationTarget
import com.example.model.AnimationType
import com.example.model.BanglaDesignPreset
import com.example.model.BanglaFontStyle
import com.example.model.BrushTipStyle
import com.example.model.CalligraphyEffect
import com.example.model.CanvasBackground
import com.example.model.CanvasInteractionMode
import com.example.model.MotionDirection
import com.example.model.OrnamentStyle
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFitMode
import com.example.model.StudioUiState
import com.example.model.TextBackdropStyle

@Composable
fun DesignPresetsToolPanel(
    userText: String,
    activePresetId: String?,
    onApplyPreset: (BanglaDesignPreset) -> Unit,
) {
    val density = LocalDensity.current
    val previewWord = userText.replace("\n", " ").trim().ifBlank { "বাংলা" }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "আপনার লেখায় ১-ট্যাপে ২০টি বাংলা ডিজাইন স্টাইল",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(BanglaFontCatalog.designPresets, key = { it.id }) { preset ->
                val selected = preset.id == activePresetId
                val font = BanglaFontCatalog.fontById(preset.fontId)
                val isDarkCard = preset.effect == CalligraphyEffect.ALPONA_GLOW ||
                    preset.effect == CalligraphyEffect.LONG_SHADOW ||
                    preset.effect == CalligraphyEffect.HIGHLIGHT_BRUSH ||
                    (preset.textColor.red * 0.299f + preset.textColor.green * 0.587f + preset.textColor.blue * 0.114f) > 0.78f

                Surface(
                    onClick = { onApplyPreset(preset) },
                    modifier = Modifier
                        .width(148.dp)
                        .testTag("studio_design_${preset.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDarkCard) Color(0xFF231A17) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .drawWithContent {
                                    if (kotlin.math.abs(preset.slantSkew) > 0.01f) {
                                        drawIntoCanvas { canvas ->
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f
                                            canvas.nativeCanvas.save()
                                            canvas.nativeCanvas.translate(cx, cy)
                                            canvas.nativeCanvas.skew(preset.slantSkew, 0f)
                                            canvas.nativeCanvas.translate(-cx, -cy)
                                            drawContent()
                                            canvas.nativeCanvas.restore()
                                        }
                                    } else {
                                        drawContent()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            val boldPx = if (preset.isBoldCalligraphy) {
                                with(density) { (preset.boldWeightPx * 0.45f).dp.toPx() }
                            } else 0f
                            val outlinePx = with(density) { (preset.outlineWidthDp * 0.85f).dp.toPx() } + boldPx
                            StyledBanglaCalligraphyText(
                                text = previewWord,
                                baseStyle = TextStyle(
                                    fontFamily = font.fontFamily,
                                    fontSize = 21.sp,
                                    lineHeight = 25.sp,
                                    textAlign = TextAlign.Center,
                                ),
                                effect = preset.effect,
                                textColor = preset.textColor,
                                accentColor = preset.accentColor,
                                isBoldCalligraphy = preset.isBoldCalligraphy,
                                boldStrokePx = boldPx,
                                outlineStrokePx = outlinePx,
                                shadowDepth = preset.shadowDepthDp * 0.6f,
                                maxLines = 1,
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.nameBangla,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isDarkCard) Color(0xFFFDF8F0) else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = preset.tagBangla,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDarkCard) Color(0xFFF4C552) else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FontsToolPanel(
    selectedFont: BanglaFontStyle,
    importedFonts: List<BanglaFontStyle>,
    isBoldMode: Boolean,
    onSelectFont: (BanglaFontStyle) -> Unit,
    onImportFontFile: () -> Unit,
) {
    val allFonts = importedFonts + BanglaFontCatalog.fonts

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledTonalButton(
            onClick = onImportFontFile,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_font_button"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(Icons.Filled.FontDownload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("ফোন থেকে কাস্টম ফন্ট লোড (.ttf/.otf)", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(allFonts, key = { it.id }) { font ->
                val selected = font.id == selectedFont.id
                Surface(
                    onClick = { onSelectFont(font) },
                    modifier = Modifier
                        .width(126.dp)
                        .testTag("studio_font_${font.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isBoldMode) {
                                Text(
                                    text = "বর্ণ",
                                    style = TextStyle(
                                        fontFamily = font.fontFamily,
                                        fontSize = 26.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        drawStyle = Stroke(width = 2.6f, join = StrokeJoin.Round),
                                    ),
                                )
                            }
                            Text(
                                text = "বর্ণ",
                                style = TextStyle(
                                    fontFamily = font.fontFamily,
                                    fontSize = 26.sp,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = font.nameBangla,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (font.customFontPath != null) "ইম্পোর্টেড" else font.category.labelBangla,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalligraphyEffectsToolPanel(
    state: StudioUiState,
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
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatBold,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "বোল্ড ক্যালিগ্রাফি মোড",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "গাঢ় ও মোটা অক্ষরের ক্যালিগ্রাফি ডিজাইন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = state.isBoldCalligraphy,
                    onCheckedChange = onToggleBold,
                    modifier = Modifier.testTag("bold_calligraphy_switch"),
                )
            }
        }

        Text(
            text = "১২টি ক্যালিগ্রাফি ও পোস্টার ইফেক্ট",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CalligraphyEffect.entries) { effect ->
                val selected = state.effect == effect
                FilterChip(
                    selected = selected,
                    onClick = { onSelectEffect(effect) },
                    label = { Text(effect.labelBangla) },
                    modifier = Modifier.testTag("effect_chip_${effect.id}"),
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }

        Text(
            text = "লেখার ব্যানার ও আন্ডারলাইন",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TextBackdropStyle.entries) { backdrop ->
                val selected = state.backdropStyle == backdrop
                FilterChip(
                    selected = selected,
                    onClick = { onSelectBackdrop(backdrop) },
                    label = { Text(backdrop.labelBangla) },
                    modifier = Modifier.testTag("backdrop_chip_${backdrop.id}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
            }
        }

        OutlinedTextField(
            value = state.subtitleText,
            onValueChange = onUpdateSubtitle,
            label = { Text("উপ-শিরোনাম বা স্বাক্ষর (ঐচ্ছিক)") },
            placeholder = { Text("যেমন: — রবীন্দ্রনাথ ঠাকুর বা @আপনার নাম") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        StudioSliderRow(
            label = "অক্ষরের আকার (${state.fontSizeSp.toInt()}sp)",
            value = state.fontSizeSp,
            valueRange = 22f..88f,
            onValueChange = onUpdateFontSize,
        )

        StudioSliderRow(
            label = "বাঁকা / ইটালিক ক্যালিগ্রাফি",
            value = state.slantSkew,
            valueRange = -0.35f..0.35f,
            onValueChange = onUpdateSlantSkew,
        )

        StudioSliderRow(
            label = "ঘোরানো (${state.rotationDeg.toInt()}°)",
            value = state.rotationDeg,
            valueRange = -45f..45f,
            onValueChange = onUpdateRotation,
        )

        StudioSliderRow(
            label = "লেখার স্বচ্ছতা (${(state.textOpacity * 100).toInt()}%)",
            value = state.textOpacity,
            valueRange = 0.25f..1f,
            onValueChange = onUpdateTextOpacity,
        )

        if (state.isBoldCalligraphy) {
            StudioSliderRow(
                label = "বোল্ড কালির ঘনত্ব",
                value = state.boldWeightPx,
                valueRange = 0.5f..8f,
                onValueChange = onUpdateBoldWeight,
            )
        }

        if (state.effect == CalligraphyEffect.BOLD_OUTLINE || state.effect == CalligraphyEffect.DOUBLE_OUTLINE || state.effect == CalligraphyEffect.METALLIC_FIRE) {
            StudioSliderRow(
                label = "আউটলাইন বর্ডার",
                value = state.outlineWidthDp,
                valueRange = 1.5f..10f,
                onValueChange = onUpdateOutlineWidth,
            )
        }

        StudioSliderRow(
            label = "ছায়া / থ্রিডি গভীরতা",
            value = state.shadowDepthDp,
            valueRange = 0f..14f,
            onValueChange = onUpdateShadowDepth,
        )

        StudioSliderRow(
            label = "অক্ষরের দূরত্ব",
            value = state.letterSpacingSp,
            valueRange = -2f..10f,
            onValueChange = onUpdateLetterSpacing,
        )
    }
}

@Composable
fun ColorAndAlponaToolPanel(
    state: StudioUiState,
    onSelectTextColor: (Color) -> Unit,
    onSelectAccentColor: (Color) -> Unit,
    onSelectOrnament: (OrnamentStyle) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "লেখার রঙ (Ink Color)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(BanglaFontCatalog.inkColors) { (name, color) ->
                ColorSwatchCircle(
                    color = color,
                    label = name,
                    selected = state.textColor == color,
                    onClick = { onSelectTextColor(color) },
                    testTag = "ink_swatch_$name",
                )
            }
        }

        Text(
            text = "আউটলাইন ও শ্যাডো রঙ (Accent)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(BanglaFontCatalog.accentColors) { (name, color) ->
                ColorSwatchCircle(
                    color = color,
                    label = name,
                    selected = state.accentColor == color,
                    onClick = { onSelectAccentColor(color) },
                    testTag = "accent_swatch_$name",
                )
            }
        }

        Text(
            text = "বাংলার আলপনা ও অলংকরণ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(OrnamentStyle.entries) { ornament ->
                val selected = state.ornamentStyle == ornament
                FilterChip(
                    selected = selected,
                    onClick = { onSelectOrnament(ornament) },
                    label = { Text(ornament.labelBangla) },
                    modifier = Modifier.testTag("ornament_chip_${ornament.id}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
            }
        }
    }
}

@Composable
fun BackgroundToolPanel(
    state: StudioUiState,
    onSelectBackground: (CanvasBackground) -> Unit,
    onLaunchPhotoPicker: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "পশ্চিমবঙ্গ পটভূমি ও স্টিকার",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onLaunchPhotoPicker,
                modifier = Modifier.testTag("pick_photo_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = "গ্যালারি থেকে ছবি বাছুন",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("গ্যালারি ছবি", style = MaterialTheme.typography.labelMedium)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(BanglaFontCatalog.backgrounds, key = { it.id }) { bg ->
                val selected = state.selectedBackground.id == bg.id
                Surface(
                    onClick = { onSelectBackground(bg) },
                    modifier = Modifier
                        .width(96.dp)
                        .testTag("bg_option_${bg.id}"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (bg) {
                                CanvasBackground.TransparentSticker -> {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val c = 8.dp.toPx()
                                        for (r in 0..8) {
                                            for (col in 0..14) {
                                                drawRect(
                                                    color = if ((r + col) % 2 == 0) Color.White else Color(0xFFDAD3C8),
                                                    topLeft = Offset(col * c, r * c),
                                                    size = Size(c, c),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        "PNG",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E1815),
                                    )
                                }

                                is CanvasBackground.Solid -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(bg.color),
                                    )
                                }

                                is CanvasBackground.Gradient -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(listOf(bg.startColor, bg.endColor))),
                                    )
                                }

                                is CanvasBackground.Artwork -> {
                                    Image(
                                        painter = painterResource(id = bg.drawableRes),
                                        contentDescription = bg.labelBangla,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                    )
                                }

                                is CanvasBackground.CustomPhoto -> Unit
                            }
                        }
                        Text(
                            text = bg.labelBangla,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoEditToolPanel(
    state: StudioUiState,
    onLaunchPhotoPicker: () -> Unit,
    onAnalyzePhotoWithAi: () -> Unit,
    onSelectFilter: (PhotoFilterPreset) -> Unit,
    onSelectFitMode: (PhotoFitMode) -> Unit,
    onUpdateBrightness: (Float) -> Unit,
    onUpdateContrast: (Float) -> Unit,
    onUpdateSaturation: (Float) -> Unit,
    onUpdateBlur: (Float) -> Unit,
    onUpdateScrim: (Float) -> Unit,
    onResetPhotoEdits: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = onLaunchPhotoPicker,
                modifier = Modifier
                    .weight(1f)
                    .testTag("photo_edit_pick_button"),
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("গ্যালারি ছবি", maxLines = 1)
            }

            FilledTonalButton(
                onClick = onAnalyzePhotoWithAi,
                modifier = Modifier
                    .weight(1f)
                    .testTag("photo_edit_ai_button"),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI ক্যাপশন", maxLines = 1)
            }
        }

        Text(
            text = "ছবির ফিল্টার (Photo Filters)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PhotoFilterPreset.entries) { filter ->
                val selected = state.photoEdit.filterPreset == filter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.labelBangla) },
                    modifier = Modifier.testTag("photo_filter_${filter.id}"),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoFitMode.entries.forEach { fit ->
                    FilterChip(
                        selected = state.photoEdit.fitMode == fit,
                        onClick = { onSelectFitMode(fit) },
                        label = { Text(fit.labelBangla) },
                    )
                }
            }

            OutlinedButton(
                onClick = onResetPhotoEdits,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("রিসেট", style = MaterialTheme.typography.labelSmall)
            }
        }

        StudioSliderRow(
            label = "উজ্জ্বলতা (Brightness)",
            value = state.photoEdit.brightness,
            valueRange = -0.35f..0.35f,
            onValueChange = onUpdateBrightness,
        )

        StudioSliderRow(
            label = "কনট্রাস্ট (Contrast)",
            value = state.photoEdit.contrast,
            valueRange = 0.6f..1.6f,
            onValueChange = onUpdateContrast,
        )

        StudioSliderRow(
            label = "রঙের গাঢ়ত্ব (Saturation)",
            value = state.photoEdit.saturation,
            valueRange = 0f..1.8f,
            onValueChange = onUpdateSaturation,
        )

        StudioSliderRow(
            label = "ব্যাকগ্রাউন্ড ব্লার (Blur)",
            value = state.photoEdit.blurDp,
            valueRange = 0f..22f,
            onValueChange = onUpdateBlur,
        )

        StudioSliderRow(
            label = "অন্ধকার আস্তরণ (Dim Overlay)",
            value = state.photoEdit.scrimAlpha,
            valueRange = 0f..0.85f,
            onValueChange = onUpdateScrim,
        )
    }
}

@Composable
fun ThreeDToolsPanel(
    state: StudioUiState,
    onUpdateTiltX: (Float) -> Unit,
    onUpdateTiltY: (Float) -> Unit,
    onUpdateExtrusionDepth: (Float) -> Unit,
    onUpdateExtrusionAngle: (Float) -> Unit,
    onSelectExtrusionColor: (Color?) -> Unit,
    onToggleBevel: (Boolean) -> Unit,
    onApplyPreset: (Float, Float, Float, Float, Boolean) -> Unit,
    onReset3d: () -> Unit,
) {
    val threeD = state.threeD
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.ViewInAr,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "থ্রিডি প্রিসেট ও পার্সপেক্টিভ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onReset3d,
                modifier = Modifier.testTag("reset_3d_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("ফ্ল্যাট", style = MaterialTheme.typography.labelSmall)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = threeD.tiltXDeg == 16f && threeD.tiltYDeg == -18f && threeD.extrusionDepth >= 10f,
                    onClick = { onApplyPreset(16f, -18f, 12f, 45f, true) },
                    label = { Text("সিনেমা 3D") },
                    modifier = Modifier.testTag("3d_preset_cinema"),
                )
            }
            item {
                FilterChip(
                    selected = threeD.tiltXDeg == 22f && threeD.tiltYDeg == 20f && threeD.extrusionDepth >= 12f,
                    onClick = { onApplyPreset(22f, 20f, 14f, 135f, true) },
                    label = { Text("আইসোমেট্রিক") },
                    modifier = Modifier.testTag("3d_preset_iso"),
                )
            }
            item {
                FilterChip(
                    selected = threeD.tiltXDeg == 0f && threeD.tiltYDeg == 0f && threeD.extrusionDepth >= 14f,
                    onClick = { onApplyPreset(0f, 0f, 16f, 48f, true) },
                    label = { Text("পপ-আপ ব্লক") },
                    modifier = Modifier.testTag("3d_preset_pop"),
                )
            }
            item {
                FilterChip(
                    selected = threeD.tiltXDeg == -18f && threeD.tiltYDeg == 12f,
                    onClick = { onApplyPreset(-18f, 12f, 10f, 315f, true) },
                    label = { Text("সুইং টিল্ট") },
                    modifier = Modifier.testTag("3d_preset_swing"),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "3D বেভেল ও আলোর ঝলক",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "অক্ষরের কিনারায় উজ্জ্বল থ্রিডি ধার যোগ করুন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = threeD.isBevelHighlight,
                    onCheckedChange = onToggleBevel,
                    modifier = Modifier.testTag("3d_bevel_switch"),
                )
            }
        }

        StudioSliderRow(
            label = "3D গভীরতা / এক্সট্রুশন (${threeD.extrusionDepth.toInt()} স্তর)",
            value = threeD.extrusionDepth,
            valueRange = 0f..22f,
            onValueChange = onUpdateExtrusionDepth,
        )

        StudioSliderRow(
            label = "3D এক্সট্রুশন কোণ (${threeD.extrusionAngleDeg.toInt()}°)",
            value = threeD.extrusionAngleDeg,
            valueRange = 0f..360f,
            onValueChange = onUpdateExtrusionAngle,
        )

        StudioSliderRow(
            label = "3D টিল্ট X (উপর-নিচ: ${threeD.tiltXDeg.toInt()}°)",
            value = threeD.tiltXDeg,
            valueRange = -38f..38f,
            onValueChange = onUpdateTiltX,
        )

        StudioSliderRow(
            label = "3D টিল্ট Y (ডান-বাম: ${threeD.tiltYDeg.toInt()}°)",
            value = threeD.tiltYDeg,
            valueRange = -38f..38f,
            onValueChange = onUpdateTiltY,
        )

        Text(
            text = "3D গভীরতার রঙ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                FilterChip(
                    selected = threeD.extrusionColor == null,
                    onClick = { onSelectExtrusionColor(null) },
                    label = { Text("অটো") },
                )
            }
            items(BanglaFontCatalog.accentColors) { (name, color) ->
                ColorSwatchCircle(
                    color = color,
                    label = name,
                    selected = threeD.extrusionColor == color,
                    onClick = { onSelectExtrusionColor(color) },
                    testTag = "3d_color_$name",
                )
            }
        }
    }
}

private val bornoGuideOptions = listOf(
    null to "নেই",
    "অ" to "অ",
    "আ" to "আ",
    "ক" to "ক",
    "খ" to "খ",
    "ব" to "ব",
    "মা" to "মা",
    "♥" to "♥",
)

@Composable
fun AnimationToolsPanel(
    state: StudioUiState,
    onSelectAnimationType: (AnimationType) -> Unit,
    onSelectAnimationTarget: (AnimationTarget) -> Unit,
    onSelectMotionDirection: (MotionDirection) -> Unit,
    onUpdateSpeed: (Float) -> Unit,
    onUpdateIntensity: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onSelectBornoGuide: (String?) -> Unit,
    onJumpToBrushDraw: () -> Unit,
    onResetDrawingTransform: () -> Unit,
    onSaveGif: () -> Unit,
    onShareGif: () -> Unit,
) {
    val anim = state.animation
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = onTogglePlay,
                enabled = anim.type != AnimationType.NONE,
                modifier = Modifier.testTag("anim_panel_play_toggle"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = if (anim.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (anim.isPlaying) "বিরতি" else "চালান", maxLines = 1)
            }

            Button(
                onClick = onSaveGif,
                enabled = !state.isExporting,
                modifier = Modifier
                    .weight(1f)
                    .testTag("anim_save_gif_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("GIF সেভ", maxLines = 1)
            }

            OutlinedButton(
                onClick = onShareGif,
                enabled = !state.isExporting,
                modifier = Modifier.testTag("anim_share_gif_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("শেয়ার", maxLines = 1)
            }
        }

        Text(
            text = "কোন অংশে অ্যানিমেশন হবে?",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AnimationTarget.entries) { target ->
                FilterChip(
                    selected = anim.target == target,
                    onClick = { onSelectAnimationTarget(target) },
                    label = { Text(target.labelBangla) },
                    modifier = Modifier.testTag("anim_target_${target.name.lowercase()}"),
                )
            }
        }

        Text(
            text = "অ্যানিমেশনের ধরন (৯টি মুভমেন্ট)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AnimationType.entries) { type ->
                FilterChip(
                    selected = anim.type == type,
                    onClick = { onSelectAnimationType(type) },
                    leadingIcon = if (anim.type == type && type != AnimationType.NONE) {
                        {
                            Icon(Icons.Filled.Animation, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    } else null,
                    label = { Text(type.labelBangla) },
                    modifier = Modifier.testTag("anim_type_${type.id}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }

        Text(
            text = "গতির দিক (Motion Direction)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MotionDirection.entries) { dir ->
                FilterChip(
                    selected = anim.direction == dir,
                    onClick = { onSelectMotionDirection(dir) },
                    label = { Text(dir.labelBangla) },
                    modifier = Modifier.testTag("anim_dir_${dir.name.lowercase()}"),
                )
            }
        }

        StudioSliderRow(
            label = "গতি / স্পিড (${String.format("%.1fx", anim.speed)})",
            value = anim.speed,
            valueRange = 0.4f..3.0f,
            onValueChange = onUpdateSpeed,
        )

        StudioSliderRow(
            label = "নড়াচড়ার মাত্রা (${(anim.intensity * 100).toInt()}%)",
            value = anim.intensity,
            valueRange = 0.2f..2.0f,
            onValueChange = onUpdateIntensity,
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "হাতে বর্ণ / ছবি এঁকে অ্যানিমেট করুন",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (state.drawingOffsetX != 0f || state.drawingOffsetY != 0f || state.drawingScale != 1f || state.drawingRotationDeg != 0f) {
                        OutlinedButton(
                            onClick = onResetDrawingTransform,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("আঁকা সোজা", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(bornoGuideOptions) { (guide, label) ->
                        FilterChip(
                            selected = state.bornoGuideText == guide,
                            onClick = { onSelectBornoGuide(guide) },
                            label = { Text(label) },
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onJumpToBrushDraw,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("anim_jump_to_draw_button"),
                ) {
                    Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("হাতে আঁকা ব্রাশে যান (বর্ণ / ছবি আঁকুন)")
                }
            }
        }
    }
}

@Composable
fun BrushToolsPanel(
    state: StudioUiState,
    onSelectInteractionMode: (CanvasInteractionMode) -> Unit,
    onSelectBrushTip: (BrushTipStyle) -> Unit,
    onUpdateBrushSize: (Float) -> Unit,
    onUpdateBrushOpacity: (Float) -> Unit,
    onSelectBrushColor: (Color) -> Unit,
    onSelectBornoGuide: (String?) -> Unit,
    onTogglePaintOverText: (Boolean) -> Unit,
    onResetDrawingTransform: () -> Unit,
    onAnimateDrawingNow: () -> Unit,
    onClearStrokes: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = state.interactionMode == CanvasInteractionMode.BRUSH_DRAW,
                    onClick = { onSelectInteractionMode(CanvasInteractionMode.BRUSH_DRAW) },
                    leadingIcon = { Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("হাতে আঁকুন") },
                    modifier = Modifier.testTag("tool_mode_brush"),
                )
            }
            item {
                FilterChip(
                    selected = state.interactionMode == CanvasInteractionMode.DRAWING_MOVE,
                    onClick = { onSelectInteractionMode(CanvasInteractionMode.DRAWING_MOVE) },
                    leadingIcon = { Icon(Icons.Filled.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("আঁকা মুভ/জুম") },
                    modifier = Modifier.testTag("tool_mode_drawing_move"),
                )
            }
            item {
                FilterChip(
                    selected = state.interactionMode == CanvasInteractionMode.ERASER,
                    onClick = { onSelectInteractionMode(CanvasInteractionMode.ERASER) },
                    label = { Text("ইরেজার") },
                    modifier = Modifier.testTag("tool_mode_eraser"),
                )
            }
            item {
                FilterChip(
                    selected = state.interactionMode == CanvasInteractionMode.TEXT_MOVE,
                    onClick = { onSelectInteractionMode(CanvasInteractionMode.TEXT_MOVE) },
                    leadingIcon = { Icon(Icons.Filled.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("লেখা মুভ") },
                    modifier = Modifier.testTag("tool_mode_move"),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = onAnimateDrawingNow,
                modifier = Modifier
                    .weight(1f)
                    .testTag("brush_animate_now_button"),
            ) {
                Icon(Icons.Filled.Animation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("হাতে আঁকা অ্যানিমেট করুন", maxLines = 1)
            }

            if (state.drawingOffsetX != 0f || state.drawingOffsetY != 0f || state.drawingScale != 1f || state.drawingRotationDeg != 0f) {
                OutlinedButton(
                    onClick = onResetDrawingTransform,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("সোজা", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Text(
            text = "বর্ণ লেখার গাইড (ট্রেসিং করে বর্ণ আঁকুন)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(bornoGuideOptions) { (guide, label) ->
                FilterChip(
                    selected = state.bornoGuideText == guide,
                    onClick = {
                        onSelectBornoGuide(guide)
                        onSelectInteractionMode(CanvasInteractionMode.BRUSH_DRAW)
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("borno_guide_${label}"),
                )
            }
        }

        Text(
            text = "ক্যালিগ্রাফি ব্রাশ স্টাইল",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BrushTipStyle.entries) { tip ->
                FilterChip(
                    selected = state.brushTipStyle == tip,
                    onClick = {
                        onSelectBrushTip(tip)
                        onSelectInteractionMode(CanvasInteractionMode.BRUSH_DRAW)
                    },
                    label = { Text(tip.labelBangla) },
                    modifier = Modifier.testTag("brush_tip_${tip.name.lowercase()}"),
                )
            }
        }

        StudioSliderRow(
            label = "তুলির আকার (${state.brushSizeDp.toInt()}px)",
            value = state.brushSizeDp,
            valueRange = 2f..36f,
            onValueChange = onUpdateBrushSize,
        )

        StudioSliderRow(
            label = "তুলির স্বচ্ছতা (${(state.brushOpacity * 100).toInt()}%)",
            value = state.brushOpacity,
            valueRange = 0.15f..1f,
            onValueChange = onUpdateBrushOpacity,
        )

        Text(
            text = "ব্রাশের রঙ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(BanglaFontCatalog.accentColors + BanglaFontCatalog.inkColors.take(5)) { (name, color) ->
                ColorSwatchCircle(
                    color = color,
                    label = name,
                    selected = state.brushColor == color,
                    onClick = {
                        onSelectBrushColor(color)
                        onSelectInteractionMode(CanvasInteractionMode.BRUSH_DRAW)
                    },
                    testTag = "brush_color_$name",
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = if (state.paintOverText) "লেয়ার: লেখার উপরে ব্রাশ" else "লেয়ার: লেখার নিচে ব্রাশ",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "মোট স্ট্রোক: ${state.brushStrokes.size}টি",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = state.paintOverText,
                    onCheckedChange = onTogglePaintOverText,
                )
            }
        }

        if (state.brushStrokes.isNotEmpty()) {
            OutlinedButton(
                onClick = onClearStrokes,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_brush_button"),
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("সব ব্রাশ স্ট্রোক মুছুন")
            }
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val isLight = (color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f) > 0.65f
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.5.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "$label নির্বাচিত",
                tint = if (isLight) Color(0xFF1E1815) else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}
