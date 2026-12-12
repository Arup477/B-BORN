package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun `phonetic banglish converts common west bengal words`() {
    assertEquals("শুভ নববর্ষ", com.example.data.BanglaPhoneticConverter.toBangla("shubho noboborsho"))
    assertEquals("কলকাতা", com.example.data.BanglaPhoneticConverter.toBangla("kolkata"))
    assertEquals("পশ্চিমবঙ্গ", com.example.data.BanglaPhoneticConverter.toBangla("poschimbongo"))
  }

  @Test
  fun `catalog has 10 distinct bangla fonts and 20 design presets`() {
    assertTrue(com.example.data.BanglaFontCatalog.fonts.size == 10)
    assertTrue(com.example.data.BanglaFontCatalog.designPresets.size == 20)
    assertTrue(com.example.data.BanglaFontCatalog.templates.size >= 8)
  }

  @Test
  fun `export formats, aspect ratios, animation, 3d and brush modes are configured`() {
    assertEquals(6, com.example.model.ExportFormat.entries.size)
    assertEquals(4, com.example.model.CanvasAspectRatio.entries.size)
    assertEquals(6, com.example.model.PhotoFilterPreset.entries.size)
    assertEquals(9, com.example.model.StudioToolTab.entries.size)
    assertEquals(4, com.example.model.AppDestination.entries.size)
    assertEquals(2, com.example.model.AppThemeMode.entries.size)
    assertEquals(3, com.example.model.BrushTipStyle.entries.size)
    assertEquals(4, com.example.model.CanvasInteractionMode.entries.size)
    assertEquals(9, com.example.model.AnimationType.entries.size)
    assertEquals(3, com.example.model.AnimationTarget.entries.size)
    assertEquals(4, com.example.model.MotionDirection.entries.size)
  }

  @Test
  fun `bengali grapheme slicing preserves conjuncts and vowel signs`() {
    val sliced = com.example.model.AnimationMath.sliceBengaliTextByGrapheme("বাংলার", 0.5f)
    assertEquals("বাং", sliced)
    val full = com.example.model.AnimationMath.sliceBengaliTextByGrapheme("বাংলার", 1f)
    assertEquals("বাংলার", full)
  }

  @Test
  fun `animation math transforms target text and drawing selectively`() {
    val cfg = com.example.model.AnimationConfig(
      type = com.example.model.AnimationType.BOUNCE_POP,
      target = com.example.model.AnimationTarget.DRAWING_ONLY,
      isPlaying = true,
    )
    val textTransform = com.example.model.AnimationMath.computeTransform(cfg, 0.25f, isTextLayer = true)
    val drawTransform = com.example.model.AnimationMath.computeTransform(cfg, 0.25f, isTextLayer = false)
    assertEquals(0f, textTransform.offsetYFraction, 0.001f)
    assertTrue(drawTransform.offsetYFraction < 0f)
  }
}
