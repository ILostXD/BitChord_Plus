package com.music.bitchord.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingGlassAppearanceTest {
    @Test
    fun brightArtworkUsesLightGlassAndDarkInk() {
        val page = Color(0xFFE0DFDC)
        val material = floatingGlassAppearance(page, 0f)
        assertEquals(Color.Black, material.foreground)
        assertTrue(material.tint.alpha < 0.4f)
        assertTrue(material.tint.compositeOver(page).luminance() >= page.luminance())
    }

    @Test
    fun beigeArtworkDoesNotGetAWhiteGlassSlab() {
        val page = Color(0xFFD1BD9F)
        val material = floatingGlassAppearance(page, 0f)
        assertEquals(Color.Black, material.foreground)
        assertTrue(material.tint.red > material.tint.blue + 0.1f)
        assertTrue(material.tint.alpha < 0.3f)
    }

    @Test
    fun darkRedArtworkStaysColoredThroughTheGlass() {
        val page = Color(0xFF650500)
        val material = floatingGlassAppearance(page, 0f)
        val surface = material.tint.compositeOver(page)
        assertEquals(Color.White, material.foreground)
        assertTrue(material.tint.alpha < 0.3f)
        assertTrue(surface.red > surface.green * 3f)
        assertTrue(surface.luminance() > page.luminance())
    }

    @Test
    fun manualDarkTintStillChangesTheGlass() {
        val page = Color(0xFFEEEEEE)
        val default = floatingGlassAppearance(page, 0f).tint.compositeOver(page)
        val darker = floatingGlassAppearance(page, -1f).tint.compositeOver(page)
        assertTrue(darker.luminance() < default.luminance())
    }
}
