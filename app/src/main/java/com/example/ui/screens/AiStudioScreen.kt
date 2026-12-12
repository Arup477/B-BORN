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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiCalligraphySuggestion
import com.example.data.BanglaFontCatalog
import com.example.model.AiUiState
import com.example.model.CanvasBackground
import com.example.model.StudioUiState
import com.example.ui.components.StyledBanglaCalligraphyText

private val aiTopicChips = listOf(
    "পহেলা বৈশাখ শুভেচ্ছা",
    "দুর্গাপূজা শারদীয়া পোস্টার",
    "কলকাতার বৃষ্টি ও চা",
    "শুভ জন্মদিন বন্ধু",
    "ভালোবাসার ছোট কবিতা",
    "বাংলার গর্ব বোল্ড স্লোগান",
)

@Composable
fun AiStudioScreen(
    state: StudioUiState,
    onAiPromptChange: (String) -> Unit,
    onGenerateIdeas: (String?) -> Unit,
    onPickPhotoAndAnalyze: () -> Unit,
    onAnalyzeCurrentPhoto: () -> Unit,
    onApplySuggestionToCanvas: (AiCalligraphySuggestion) -> Unit,
    onApplyAndExport: (AiCalligraphySuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasPhoto = state.selectedBackground is CanvasBackground.CustomPhoto ||
        state.selectedBackground is CanvasBackground.Artwork

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "AI বাংলা ক্যালিগ্রাফি স্টুডিও",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "যেকোনো ভাবনা বা গ্যালারির ছবি দিন — AI বাংলা ক্যালিগ্রাফি লিখে দেবে এবং সরাসরি ক্যানভাসে এডিট বা সেভ করতে পারবেন",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            OutlinedTextField(
                value = state.aiPromptInput,
                onValueChange = onAiPromptChange,
                label = { Text("AI-কে বলুন কী ধরনের বাংলা ডিজাইন চান") },
                placeholder = { Text("যেমন: মায়ের জন্মদিন, পুজোর ব্যানার, ভালোবাসা...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_prompt_input"),
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(aiTopicChips) { chip ->
                    SuggestionChip(
                        onClick = { onGenerateIdeas(chip) },
                        label = { Text(chip) },
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onGenerateIdeas(null) },
                    enabled = state.aiUiState !is AiUiState.Loading,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_generate_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("AI ডিজাইন তৈরি করুন")
                }

                FilledTonalButton(
                    onClick = {
                        if (hasPhoto) onAnalyzeCurrentPhoto() else onPickPhotoAndAnalyze()
                    },
                    enabled = state.aiUiState !is AiUiState.Loading,
                    modifier = Modifier.testTag("ai_photo_analyze_button"),
                ) {
                    Icon(
                        imageVector = if (hasPhoto) Icons.Filled.ImageSearch else Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasPhoto) "ছবি দেখে লিখুন" else "ছবি তুলুন/বাছুন")
                }
            }
        }

        if (hasPhoto) {
            item {
                OutlinedButton(
                    onClick = onPickPhotoAndAnalyze,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("গ্যালারি থেকে অন্য ছবি নিয়ে AI বিশ্লেষণ করুন")
                }
            }
        }

        when (val aiState = state.aiUiState) {
            AiUiState.Idle -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "উপরের বিষয় লিখুন অথবা গ্যালারির ছবি নির্বাচন করুন",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "AI থেকে পাওয়া প্রতিটি বাংলা ক্যালিগ্রাফি ১-ট্যাপেই স্টুডিও ক্যানভাসে এডিট ও যেকোনো ফরম্যাটে সেভ করা যাবে।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            AiUiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "AI বাংলা ক্যালিগ্রাফি ও রঙ সাজাচ্ছে...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            is AiUiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = aiState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is AiUiState.Success -> {
                items(aiState.suggestions) { suggestion ->
                    AiSuggestionResultCard(
                        suggestion = suggestion,
                        onApplyToCanvas = { onApplySuggestionToCanvas(suggestion) },
                        onApplyAndExport = { onApplyAndExport(suggestion) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AiSuggestionResultCard(
    suggestion: AiCalligraphySuggestion,
    onApplyToCanvas: () -> Unit,
    onApplyAndExport: () -> Unit,
) {
    val density = LocalDensity.current
    val preset = BanglaFontCatalog.designPresets.firstOrNull { it.id == suggestion.presetId }
        ?: BanglaFontCatalog.designPresets.first()
    val font = BanglaFontCatalog.fontById(preset.fontId)
    val inkColor = parseHexSafe(suggestion.inkColorHex, preset.textColor)
    val accentColor = parseHexSafe(suggestion.accentColorHex, preset.accentColor)
    val isLightInk = (inkColor.red * 0.299f + inkColor.green * 0.587f + inkColor.blue * 0.114f) > 0.72f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLightInk) Color(0xFF211815) else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "${suggestion.moodBangla} • ${font.nameBangla}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val boldPx = if (preset.isBoldCalligraphy) {
                with(density) { (preset.boldWeightPx * 0.5f).dp.toPx() }
            } else 0f
            val outlinePx = with(density) { (preset.outlineWidthDp * 0.9f).dp.toPx() } + boldPx

            StyledBanglaCalligraphyText(
                text = suggestion.banglaText,
                baseStyle = TextStyle(
                    fontFamily = font.fontFamily,
                    fontSize = 28.sp,
                    lineHeight = 36.sp,
                    textAlign = TextAlign.Center,
                ),
                effect = preset.effect,
                textColor = inkColor,
                accentColor = accentColor,
                isBoldCalligraphy = preset.isBoldCalligraphy,
                boldStrokePx = boldPx,
                outlineStrokePx = outlinePx,
                shadowDepth = preset.shadowDepthDp * 0.65f,
            )

            if (suggestion.subtitleText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = suggestion.subtitleText,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isLightInk) Color(0xFFF4C552) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onApplyToCanvas,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Brush,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ক্যানভাসে কাজ করুন")
                }

                FilledTonalButton(onClick = onApplyAndExport) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "সেভ করুন",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("সেভ")
                }
            }
        }
    }
}

private fun parseHexSafe(hex: String, fallback: Color): Color = try {
    val norm = if (hex.startsWith("#")) hex else "#$hex"
    Color(android.graphics.Color.parseColor(norm))
} catch (_: Exception) {
    fallback
}
