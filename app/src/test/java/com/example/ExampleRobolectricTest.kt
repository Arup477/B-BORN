package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("B BORNO", appName)
  }

  @Test
  fun `bundled bangla fonts load cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.data.BanglaFontCatalog.fonts.forEach { font ->
      val typeface = androidx.core.content.res.ResourcesCompat.getFont(context, font.fontResId)
      org.junit.Assert.assertNotNull("Font ${font.id} failed to load", typeface)
    }
  }
}
