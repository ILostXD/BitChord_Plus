package com.music.bitchord.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkPaletteTest {
    @Test
    fun midToneArtistBlueKeepsItsHueAndSupportsWhiteText() {
        val blue = Color(0xFF008DC7)
        val page = artistPageColor(blue)
        assertTrue(page.luminance() <= 0.14f)
        assertEquals(blue.green / blue.blue, page.green / page.blue, 0.005f)
        assertTrue(1.05f / (page.luminance() + 0.05f) >= 4.5f)
    }

    @Test
    fun brightAndDarkArtistBackgroundsKeepTheirArtworkColor() {
        val bright = Color(0xFFE0DFDC)
        val dark = Color(0xFF162029)
        assertEquals(bright, artistPageColor(bright))
        assertEquals(dark, artistPageColor(dark))
    }

    @Test
    fun grayscaleDoesNotAcquireTheDefaultRedHue() {
        assertEquals(0f, adaptedArtworkSaturation(0f, minimum = 0.20f, maximum = 0.62f), 0f)
        assertEquals(0f, adaptedArtworkSaturation(0f, minimum = 0.55f, maximum = 1f), 0f)
    }

    @Test
    fun nearlyNeutralArtworkKeepsItsSubtleSaturation() {
        assertEquals(0.08f, adaptedArtworkSaturation(0.08f, minimum = 0.20f, maximum = 0.62f), 0f)
    }

    @Test
    fun genuinelyChromaticArtworkIsStillStrengthenedAndCapped() {
        assertEquals(0.55f, adaptedArtworkSaturation(0.25f, minimum = 0.55f, maximum = 1f), 0f)
        assertEquals(0.62f, adaptedArtworkSaturation(0.90f, minimum = 0.20f, maximum = 0.62f), 0f)
    }

    /** Cocoon by Yeat: Apple publishes a pale grey; the darkened estimate was mid grey. */
    @Test
    fun onlyAPaleCoverColourCountsAsBright() {
        assertTrue(ArtworkKeyColors(Color(0xFFE4E4E4), Color.Black).isBright)
        assertFalse(ArtworkKeyColors(Color(0xFF585858), Color.White).isBright)
    }

    /** A bright cover with a dark subject keeps white ink; its blur is not light all over. */
    @Test
    fun aDarkAreaInABrightCoverShowsAsADarkPatch() {
        val pale = IntArray(64) { 0xC8C8C8 }
        val withSubject = IntArray(64) { if (it % 8 < 2 && it / 8 < 2) 0x302018 else 0xFFFFFF }
        assertTrue(darkestPatchLuminance(pale, 8, 8) > 0.5f)
        assertTrue(darkestPatchLuminance(withSubject, 8, 8) < 0.05f)
    }

}
