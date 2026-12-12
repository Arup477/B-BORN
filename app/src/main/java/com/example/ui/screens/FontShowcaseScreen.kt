package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BanglaFontCatalog
import com.example.model.BanglaDesignPreset
import com.example.model.BanglaFontStyle
import com.example.model.CalligraphyEffect
import com.example.model.FontCategory
import com.example.model.StudioUiState
import com.example.ui.components.StyledBanglaCalligraphyText

@Composable
fun FontShowcaseScreen(
    state: StudioUiState,
    onSelectCategory: (FontCategory) -> Unit,
    onApplyFont: (BanglaFontStyle) -> Unit,
    onApplyDesignPreset: (BanglaDesignPreset) -> Unit,
    onImportFontFile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDesignGrid by remember { mutableStateOf(true) }
    val previewSample = state.text.replace("\n", " ").trim().ifBlank { "বাংলা আমার গর্ব" }
    val allFonts = state.importedFonts + BanglaFontCatalog.fonts
    val filteredFonts = when (state.selectedFontCategory) {
        FontCategory.ALL -> allFonts
        FontCategory.CUSTOM -> state.importedFonts
        else -> allFonts.filter { it.category == state.selectedFontCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "বাংলা ফন্ট ও ডিজাইন সম্ভার",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "আপনার ফোনের যেকোনো .ttf/.otf বাংলা ফন্ট যুক্ত করুন এবং ২০টি স্টাইলে সাজান",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(10.dp))

            FilledTonalButton(
                onClick = onImportFontFile,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.FontDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ফোন থেকে কাস্টম ফন্ট লোড (.ttf/.otf)", maxLines = 1)
            }

            Spacer(modifier = Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = showDesignGrid,
                    onClick = { showDesignGrid = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("mode_design_styles"),
                    label = { Text("২০টি ডিজাইন স্টাইল") },
                )
                SegmentedButton(
                    selected = !showDesignGrid,
                    onClick = { showDesignGrid = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("mode_font_list"),
                    label = { Text("ফন্ট সম্ভার (${allFonts.size})") },
                )
            }
        }

        if (showDesignGrid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(BanglaFontCatalog.designPresets, key = { it.id }) { preset ->
                    DesignPresetGridCard(
                        preset = preset,
                        previewText = previewSample,
                        isSelected = state.activeDesignPresetId == preset.id,
                        onClick = { onApplyDesignPreset(preset) },
                    )
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(FontCategory.entries) { category ->
                    val selected = state.selectedFontCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category.labelBangla) },
                        modifier = Modifier.testTag("font_category_${category.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredFonts, key = { it.id }) { font ->
                    val isSelected = font.id == state.selectedFont.id
                    FontPreviewCard(
                        font = font,
                        sampleText = previewSample,
                        isBoldMode = state.isBoldCalligraphy,
                        isSelected = isSelected,
                        onClick = { onApplyFont(font) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DesignPresetGridCard(
    preset: BanglaDesignPreset,
    previewText: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val font = BanglaFontCatalog.fontById(preset.fontId)
    val isDarkCard = preset.effect == CalligraphyEffect.ALPONA_GLOW ||
        preset.effect == CalligraphyEffect.LONG_SHADOW ||
        preset.effect == CalligraphyEffect.HIGHLIGHT_BRUSH ||
        (preset.textColor.red * 0.299f + preset.textColor.green * 0.587f + preset.textColor.blue * 0.114f) > 0.78f

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("design_grid_card_${preset.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkCard) Color(0xFF211815) else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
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
                    with(density) { (preset.boldWeightPx * 0.5f).dp.toPx() }
                } else 0f
                val outlinePx = with(density) { (preset.outlineWidthDp * 0.9f).dp.toPx() } + boldPx
                StyledBanglaCalligraphyText(
                    text = previewText,
                    baseStyle = TextStyle(
                        fontFamily = font.fontFamily,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        textAlign = TextAlign.Center,
                    ),
                    effect = preset.effect,
                    textColor = preset.textColor,
                    accentColor = preset.accentColor,
                    isBoldCalligraphy = preset.isBoldCalligraphy,
                    boldStrokePx = boldPx,
                    outlineStrokePx = outlinePx,
                    shadowDepth = preset.shadowDepthDp * 0.65f,
                    maxLines = 2,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = preset.nameBangla,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isDarkCard) Color(0xFFFDF8F0) else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${preset.tagBangla} • ${font.nameBangla}",
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isDarkCard) Color(0xFFF4C552) else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun FontPreviewCard(
    font: BanglaFontStyle,
    sampleText: String,
    isBoldMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("font_showcase_card_${font.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = font.nameBangla,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${font.nameEnglish} • ${if (font.customFontPath != null) "ইম্পোর্টেড" else font.category.labelBangla}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "নির্বাচিত ফন্ট",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    AssistChip(
                        onClick = onClick,
                        label = { Text("ব্যবহার করুন") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                    Box {
                        if (isBoldMode) {
                            Text(
                                text = sampleText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontFamily = font.fontFamily,
                                    fontSize = 30.sp,
                                    lineHeight = 38.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    drawStyle = Stroke(width = 3.2f, join = StrokeJoin.Round),
                                ),
                            )
                        }
                        Text(
                            text = sampleText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontFamily = font.fontFamily,
                                fontSize = 30.sp,
                                lineHeight = 38.sp,
                                color = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "অ আ ই ঈ ক খ গ ঘ • ১ ২ ৩ ৪",
                        style = TextStyle(
                            fontFamily = font.fontFamily,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = font.descriptionBangla,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
