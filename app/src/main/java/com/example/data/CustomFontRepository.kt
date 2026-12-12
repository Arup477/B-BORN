package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import com.example.model.BanglaFontStyle
import com.example.model.FontCategory
import java.io.File
import java.io.FileOutputStream

object CustomFontRepository {

    private const val DIR_NAME = "custom_fonts"

    fun loadSavedCustomFonts(context: Context): List<BanglaFontStyle> {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".ttf", true) || it.name.endsWith(".otf", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.mapNotNull { file -> buildStyleFromFile(file) }
            ?: emptyList()
    }

    fun importFontFromUri(context: Context, uri: Uri): Result<BanglaFontStyle> = runCatching {
        val displayName = resolveFileName(context, uri) ?: "Custom_Font_${System.currentTimeMillis()}.ttf"
        val lower = displayName.lowercase()
        require(lower.endsWith(".ttf") || lower.endsWith(".otf")) {
            "অনুগ্রহ করে .ttf অথবা .otf ফন্ট ফাইল বেছে নিন"
        }

        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(dir, safeName)

        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: error("ফন্ট ফাইল খোলা যায়নি")

        buildStyleFromFile(destFile) ?: run {
            destFile.delete()
            error("অবৈধ ফন্ট ফাইল")
        }
    }

    private fun buildStyleFromFile(file: File): BanglaFontStyle? {
        return try {
            val nativeTypeface = Typeface.createFromFile(file)
            val composeFamily = FontFamily(androidx.compose.ui.text.font.Typeface(nativeTypeface))
            val cleanName = file.nameWithoutExtension
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .ifBlank { "Custom Bangla Font" }

            BanglaFontStyle(
                id = "custom_${file.name}",
                nameBangla = cleanName,
                nameEnglish = "Imported Custom Font (.ttf/.otf)",
                category = FontCategory.CALLIGRAPHY,
                fontResId = 0,
                customFontPath = file.absolutePath,
                fontFamily = composeFamily,
                descriptionBangla = "ফোন থেকে ইম্পোর্ট করা কাস্টম বাংলা ফন্ট",
                defaultBoldStroke = 2.8f,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }
}
