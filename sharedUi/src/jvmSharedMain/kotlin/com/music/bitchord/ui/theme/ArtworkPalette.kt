package com.music.bitchord.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.ImageBitmap
import coil3.compose.LocalPlatformContext
import com.music.bitchord.ui.graphics.ColorUtils
import com.music.bitchord.ui.graphics.forPixelAccess
import com.music.bitchord.ui.graphics.paletteSwatches
import com.music.bitchord.ui.graphics.Swatch
import com.music.bitchord.ui.graphics.toImageBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.player.PlayerPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * The colours an album, playlist or artist page paints itself in.
 *
 * Collection and artist palettes use the artwork's sampled or published background
 * with neutral, contrast-adjusted foreground colours. Classic palettes remain theme-aware.
 */
@Immutable
data class ArtworkPalette(
    /** The page's background wash. */
    val background: Color,
    /**
     * The colour the artwork's own bottom edge blurs down to.
     *
     * A blur wide enough to lose the picture leaves the mean of what it
     * sampled, so a page that starts from this colour where the artwork stops
     * reads as that blur carrying on rather than as a second surface beginning.
     * An artist page is this colour, flat, all the
     * way down under its photograph; a release page, whose sleeve sits in a
     * frame rather than bleeding into the page, is [background] instead.
     */
    val wash: Color,
    /** Fill for the glass buttons and chips that sit on [background]. */
    val elevated: Color,
    /** The artwork's own colour, contrast-corrected — titles, icons, Play. */
    val accent: Color,
    val onBackground: Color,
    val onBackgroundVariant: Color,
    val divider: Color,
)

/**
 * Colours that came with the artwork rather than from decoding it — Apple
 * Music publishes a background and a text colour for every artist photograph.
 */
@Immutable
data class ArtworkKeyColors(val background: Color, val accent: Color) {
    /** Light enough that a release page is left light, with black ink. */
    val isBright: Boolean get() = relativeLuminance(background.toArgb()) >= BRIGHT_COVER_LUMINANCE
}

private const val BRIGHT_COVER_LUMINANCE = 0.45f

/**
 * Pulls [ArtworkPalette] out of the artwork at [imageUrl], or out of
 * [keyColors] when the source already supplied them and there is nothing to
 * decode.
 *
 * Artwork that has already been read once is tinted on the very first frame,
 * off [seedCache] — a sheet opened from a page it shares a cover with, or a
 * page opened twice, has nothing to wait for and nothing to fade. Only a sleeve
 * genuinely being seen for the first time starts from the theme's own colours
 * and warms into the artwork's, so it never flashes a placeholder tint.
 * "Reduce animation" turns that crossfade into a cut.
 */
@Composable
fun rememberArtworkPalette(
    imageUrl: String?,
    dark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    /**
     * The artwork size to read, which should be whichever one the surface
     * already has on screen, matching the backdrop drawn from it.
     *
     * A quantiser cares about a thumbnail's resolution no more than a blur
     * does, so the only thing this choice decides is whether the read comes
     * out of the cache or off the network.
     */
    artPx: Int = CARD_ART_PX,
    keyColors: ArtworkKeyColors? = null,
    /** Collections and artist pages: one artwork tint with neutral ink. */
    collection: Boolean = false,
    /** Release pages retain depth for darker or chromatic artwork. */
    release: Boolean = false,
    /** Artist portraits transition into a contrasting continuation of their background. */
    artist: Boolean = false,
    /** Apple calls this cover light: a release page is not darkened for it. */
    keepLight: Boolean = false,
    /** The text sits on the cover's blur, so black ink needs that blur light all over. */
    overBlur: Boolean = false,
): ArtworkPalette {
    val scheme = MaterialTheme.colorScheme
    val reduceAnimation by PlayerPlatform.host.settings.reduceAnimation.collectAsStateWithLifecycle()
    // Always asked, so the composable call is unconditional; handed nothing to
    // read when the colours are already in hand.
    val decoded = rememberArtworkSeed(if (keyColors == null) imageUrl else null, artPx)
    val seed = keyColors?.toSeed() ?: decoded
    // Whether the colours were there from the first frame. If they were, there
    // is nothing to crossfade *from* and animating would only put a delay in
    // front of a surface that could already be right.
    val knownUpFront = remember(imageUrl) { decoded != null }

    val target = (if (collection) seed?.toCollectionPalette(release, artist, keepLight, overBlur) else seed?.toPalette(dark)) ?: ArtworkPalette(
        background = scheme.background,
        wash = scheme.background,
        elevated = scheme.surfaceVariant,
        accent = scheme.primary,
        onBackground = scheme.onBackground,
        onBackgroundVariant = scheme.onSurfaceVariant,
        divider = scheme.outline,
    )

    val spec: AnimationSpec<Color> = if (reduceAnimation || knownUpFront) {
        snap()
    } else {
        tween(TINT_FADE_MS)
    }
    return ArtworkPalette(
        background = animateColorAsState(target.background, spec, label = "tintBackground").value,
        wash = animateColorAsState(target.wash, spec, label = "tintWash").value,
        elevated = animateColorAsState(target.elevated, spec, label = "tintElevated").value,
        accent = animateColorAsState(target.accent, spec, label = "tintAccent").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "tintOn").value,
        onBackgroundVariant = animateColorAsState(
            target.onBackgroundVariant, spec, label = "tintOnVariant",
        ).value,
        divider = animateColorAsState(target.divider, spec, label = "tintDivider").value,
    )
}

/**
 * Reads top-band relative luminance from the cached palette decode.
 * Returns raw artwork luminance without applying top scrim calculations.
 */
@Composable
fun rememberArtworkTopBandLuminance(
    imageUrl: String?,
    artPx: Int = CARD_ART_PX,
): Float? = rememberArtworkSeed(imageUrl, artPx)?.topBandLuminance

@Composable
private fun rememberArtworkSeed(imageUrl: String?, artPx: Int): Seed? {
    val context = LocalPlatformContext.current
    var seed by remember(imageUrl) { mutableStateOf(imageUrl?.let(seedCache::get)) }

    LaunchedEffect(imageUrl, artPx) {
        if (imageUrl == null || seed != null) return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(imageUrl.artworkAt(artPx))
            .size(PALETTE_PX)
            .forPixelAccess()
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        val bitmap = (result as? SuccessResult)?.image?.toImageBitmap() ?: return@LaunchedEffect
        val found = withContext(Dispatchers.Default) { seedOf(bitmap) } ?: return@LaunchedEffect
        seedCache[imageUrl] = found
        seed = found
    }
    return seed
}

/**
 * Colours already read, keyed by artwork URL.
 *
 * Reading them again costs a decode and a quantise for an answer that cannot
 * have changed — the artwork at a URL is the artwork at that URL. Access is
 * from composition and from the resumption of [rememberArtworkPalette]'s
 * effect, both on the main thread, so it needs no locking of its own.
 */
private val seedCache = object : LinkedHashMap<String, Seed>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, Seed>) = size > SEED_CACHE_ENTRIES
}

/** Deep enough to cover a session's browsing without holding a screenful of colours. */
private const val SEED_CACHE_ENTRIES = 128

private const val PALETTE_PX = 128

/** Short: this is a surface settling into its colour, not an effect in itself. */
private const val TINT_FADE_MS = 260

/**
 * The raw artwork colours: what the page is mostly made of, its brightest
 * note, and what its bottom edge averages out to.
 */
private data class Seed(
    val dominant: Color,
    /** Every swatch averaged by how much of the artwork it covers: the cover's overall colour. */
    val average: Color = dominant,
    /**
     * The average of the cover's most populated hue family, or null when the
     * cover is mostly black, white or grey. Averaging every hue together mixes
     * a blue sky and a gold statue into brown; one family keeps the colour.
     */
    val family: Color? = null,
    /** A colour the source supplied (Apple's `bgColor`): used as the page exactly as given. */
    val exact: Boolean = false,
    val vibrant: Color,
    val edge: Color,
    val topBandLuminance: Float,
    /** See [darkestPatchLuminance]. */
    val darkestPatch: Float = 0f,
)

private fun seedOf(bitmap: ImageBitmap): Seed? {
    fun swatches(clearFilters: Boolean) =
        paletteSwatches(bitmap, SWATCH_COUNT, clearFilters)

    // The default filter deliberately throws away near-black and near-white.
    // That is useful while looking for an accent, but it is the wrong answer
    // to "what colour is this page mostly made of?" A dark photograph would
    // otherwise be reduced to whatever warm face or tiny coloured detail
    // survived the filter, and a monochrome sleeve to an anti-aliased fringe.
    // Both cases used to turn into the same maroon page.
    val all = swatches(clearFilters = true)
    if (all.isEmpty()) return null
    val accentCandidates = swatches(clearFilters = false).ifEmpty { all }

    val dominant = all.maxBy { it.population }
    // The accent has to earn its place twice over: a colour nobody sees enough
    // of reads as arbitrary, and a grey one isn't an accent at all. Scoring on
    // saturation against the *square root* of population is what stops a sleeve
    // that is four-fifths black sky from accenting in black.
    val vibrant = accentCandidates.maxBy { swatch ->
        val hsl = FloatArray(3).also { ColorUtils.colorToHSL(swatch.rgb, it) }
        hsl[1] * sqrt(swatch.population.toFloat())
    }
    val total = all.sumOf { it.population.toLong() }.coerceAtLeast(1L).toFloat()
    fun channel(shift: Int) = all.sumOf { ((it.rgb shr shift) and 0xFF) * it.population.toLong() } / total / 255f
    return Seed(
        dominant = Color(dominant.rgb),
        average = Color(channel(16), channel(8), channel(0)),
        family = hueFamily(all),
        vibrant = Color(vibrant.rgb),
        edge = bitmap.bottomEdgeColor(),
        topBandLuminance = bitmap.topBandRelativeLuminance(),
        darkestPatch = darkestPatchLuminance(
            IntArray(bitmap.width * bitmap.height).also { bitmap.readPixels(it) },
            bitmap.width,
            bitmap.height,
        ),
    )
}

/**
 * A seed with every note taken from the supplied colours: the page is the
 * background from top to edge, and the accent is the supplied one.
 */
private fun ArtworkKeyColors.toSeed() = Seed(
    dominant = background,
    exact = true,
    // A coloured key colour is the page's hue as given (Apple's bgColor); a grey one stays neutral.
    family = background.takeIf {
        FloatArray(3).also { hsl -> ColorUtils.colorToHSL(background.toArgb(), hsl) }[1] >= 0.12f
    },
    vibrant = accent,
    edge = background,
    topBandLuminance = relativeLuminance(background.toArgb()),
)

private const val SWATCH_COUNT = 24

/**
 * The mean of the artwork's bottom band — what a blur wide enough to lose the
 * picture leaves behind at that edge.
 *
 * A flat mean rather than a quantised swatch on purpose: a blur has no notion
 * of which colour is *important*, and the page under the artwork has to match
 * what the blur actually produced, not what the picture is about.
 */
private fun ImageBitmap.bottomEdgeColor(): Color {
    val band = (height * EDGE_BAND).toInt().coerceIn(1, height)
    val pixels = IntArray(width * band)
    readPixels(pixels, startX = 0, startY = height - band, width = width, height = band)

    var red = 0L
    var green = 0L
    var blue = 0L
    pixels.forEach { pixel ->
        red += (pixel shr 16) and 0xFF
        green += (pixel shr 8) and 0xFF
        blue += pixel and 0xFF
    }
    val count = pixels.size.coerceAtLeast(1)
    return Color(
        red = (red / count).toInt(),
        green = (green / count).toInt(),
        blue = (blue / count).toInt(),
    )
}

/** How much of the artwork's height the edge colour is read from. */
private const val EDGE_BAND = 0.18f

/**
 * The status inset occupies only the upper sliver of the full-bleed hero on a
 * phone. Keep this tight so titles or faces lower in the cover do not decide
 * the icon colour for pixels that are never behind the system bar.
 */
private const val TOP_BAND = 0.10f

private fun ImageBitmap.topBandRelativeLuminance(): Float {
    val band = (height * TOP_BAND).toInt().coerceIn(1, height)
    val pixels = IntArray(width * band)
    readPixels(pixels, startX = 0, startY = 0, width = width, height = band)
    return averageRelativeLuminance(pixels)
}

/**
 * The luminance of the darkest area left once the cover is blurred: the darkest
 * cell of a coarse grid, each cell averaged as a wide blur would.
 */
internal fun darkestPatchLuminance(pixels: IntArray, width: Int, height: Int): Float =
    (0 until PATCH_GRID * PATCH_GRID).minOf { cell ->
        val columns = (cell % PATCH_GRID) * width / PATCH_GRID until (cell % PATCH_GRID + 1) * width / PATCH_GRID
        val rows = (cell / PATCH_GRID) * height / PATCH_GRID until (cell / PATCH_GRID + 1) * height / PATCH_GRID
        var red = 0L
        var green = 0L
        var blue = 0L
        for (y in rows) for (x in columns) {
            val pixel = pixels[y * width + x]
            red += (pixel shr 16) and 0xFF
            green += (pixel shr 8) and 0xFF
            blue += pixel and 0xFF
        }
        val count = (columns.count() * rows.count()).coerceAtLeast(1)
        relativeLuminance(((red / count).toInt() shl 16) or ((green / count).toInt() shl 8) or (blue / count).toInt())
    }

private const val PATCH_GRID = 4

/** A pale grey cover's darkest area measures about 0.23; one with a dark subject, under 0.07. */
private const val MIN_PATCH_FOR_BLACK_INK = 0.15f

/** WCAG relative luminance: average in linear light, never gamma-encoded RGB. */
internal fun averageRelativeLuminance(pixels: IntArray): Float {
    if (pixels.isEmpty()) return 0f
    return pixels.sumOf { relativeLuminance(it).toDouble() }.div(pixels.size).toFloat()
}

internal fun relativeLuminance(argb: Int): Float {
    fun linear(channel: Int): Float {
        val srgb = channel / 255f
        return if (srgb <= 0.04045f) srgb / 12.92f else ((srgb + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }
    return 0.2126f * linear((argb shr 16) and 0xFF) +
        0.7152f * linear((argb shr 8) and 0xFF) +
        0.0722f * linear(argb and 0xFF)
}

/**
 * Maps artwork luminance to top scrim opacity to keep white status bar
 * icons legible over light album covers while staying subtle on dark ones.
 */
internal fun topBandScrimAlpha(artworkLuminance: Float?): Float {
    val luminance = artworkLuminance?.coerceIn(0f, 1f) ?: 0f
    return PLAYER_STATUS_SCRIM_MIN_ALPHA +
        (PLAYER_STATUS_SCRIM_MAX_ALPHA - PLAYER_STATUS_SCRIM_MIN_ALPHA) * luminance
}

private const val PLAYER_STATUS_SCRIM_MIN_ALPHA = 0.16f
private const val PLAYER_STATUS_SCRIM_MAX_ALPHA = 0.65f

/**
 * Glaze's collection backdrop: the artwork's colour mixed into a near-black (or
 * near-white) base without boosting its saturation, so a dark sleeve gives a
 * dark page instead of a coloured one, and ink that is just white (or black).
 */
private fun Seed.toCollectionPalette(release: Boolean, artist: Boolean, keepLight: Boolean, overBlur: Boolean): ArtworkPalette {
    val base = if (exact) dominant else family ?: average
    if (artist) return collectionPaletteOf(artistPageColor(base))
    // A dark face or jacket is still dark in the blur, however light the cover is as a whole.
    val bright = keepLight || (if (exact) dominant else average).luminance() >= BRIGHT_COVER_LUMINANCE
    if (!release || (bright && (!overBlur || darkestPatch >= MIN_PATCH_FOR_BLACK_INK))) {
        return collectionPaletteOf(base)
    }
    // Keep dark releases anchored in their artwork's hue while reserving the
    // brighter adaptive treatment for genuinely bright covers.
    val darkBase = when {
        exact && dominant.luminance() <= 0.179f -> dominant
        exact -> dominant.withHsl(saturation = { it * 0.4f }, lightness = { 0.16f })
        family != null -> family.withHsl(saturation = { it.coerceIn(0.25f, 0.62f) }, lightness = { 0.17f })
        else -> {
            val tinted = mix(Color(0xFF101416), average, 0.70f)
            val scale = (0.35f / maxOf(tinted.red, tinted.green, tinted.blue)).coerceAtMost(1f)
            Color(tinted.red * scale, tinted.green * scale, tinted.blue * scale)
        }
    }
    return collectionPaletteOf(darkBase)
}

/** Keep a mid-tone portrait's hue, with enough headroom for secondary white text. */
internal fun artistPageColor(base: Color): Color {
    if (base.luminance() >= 0.42f || base.luminance() <= 0.14f) return base
    return (1..100).firstNotNullOfOrNull { strength ->
        mix(base, Color.Black, strength / 100f).takeIf { it.luminance() <= 0.14f }
    } ?: base
}

private fun collectionPaletteOf(base: Color): ArtworkPalette {
    // At this luminance the contrast ratios of black and white are equal.
    val dark = base.luminance() <= 0.179f
    val ink = if (dark) Color.White else Color.Black
    val baseLuminance = base.luminance()
    val secondary = (78..100).firstNotNullOfOrNull { strength ->
        val candidate = mix(base, ink, strength / 100f)
        val luminance = candidate.luminance()
        val contrast = (maxOf(baseLuminance, luminance) + 0.05f) / (minOf(baseLuminance, luminance) + 0.05f)
        candidate.takeIf { contrast >= 4.5f }
    } ?: ink
    return ArtworkPalette(
        background = base,
        wash = base,
        elevated = mix(base, ink, 0.10f),
        accent = ink,
        onBackground = ink,
        onBackgroundVariant = secondary,
        divider = ink.copy(alpha = 0.13f),
    )
}

private fun mix(from: Color, to: Color, amount: Float) = Color(
    red = from.red + (to.red - from.red) * amount,
    green = from.green + (to.green - from.green) * amount,
    blue = from.blue + (to.blue - from.blue) * amount,
)

private fun Seed.toPalette(dark: Boolean): ArtworkPalette = if (dark) {
    ArtworkPalette(
        // Deep enough that white body text clears contrast on any sleeve, but
        // not so deep the hue is gone — the whole point is that the page is
        // recognisably *this* record's colour.
        background = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.20f, maximum = 0.62f) },
            lightness = { 0.13f },
        ),
        // Follows the edge's own brightness within a band that stays clear of
        // white body text at the top and of [background] at the bottom: a
        // sleeve that ends dark hands over almost invisibly, one that ends
        // bright leaves a page that is visibly lit from under the artwork.
        wash = edge.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.18f, maximum = 0.58f) },
            lightness = { it.coerceIn(0.14f, 0.24f) },
        ),
        elevated = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.20f, maximum = 0.62f) },
            lightness = { 0.22f },
        ),
        accent = vibrant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.55f, maximum = 1f) },
            lightness = { it.coerceIn(0.62f, 0.78f) },
        ),
        onBackground = Color.White,
        // A pale tint of the page's own hue rather than a translucent white —
        // Apple Music's secondary lines are the sleeve's colour, lifted, so a
        // blue record's credits read light blue on its blue page. Bright
        // enough that it still clears contrast on [background].
        onBackgroundVariant = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.22f, maximum = 0.50f) },
            lightness = { 0.80f },
        ),
        divider = Color.White.copy(alpha = 0.12f),
    )
} else {
    ArtworkPalette(
        background = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.14f, maximum = 0.50f) },
            lightness = { 0.91f },
        ),
        wash = edge.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.12f, maximum = 0.46f) },
            lightness = { it.coerceIn(0.78f, 0.90f) },
        ),
        elevated = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.14f, maximum = 0.50f) },
            lightness = { 0.83f },
        ),
        accent = vibrant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.55f, maximum = 1f) },
            lightness = { it.coerceIn(0.30f, 0.44f) },
        ),
        onBackground = Color.Black,
        // The same hue taken down rather than up, for the pale page.
        onBackgroundVariant = dominant.withHsl(
            saturation = { adaptedArtworkSaturation(it, minimum = 0.22f, maximum = 0.55f) },
            lightness = { 0.34f },
        ),
        divider = Color.Black.copy(alpha = 0.10f),
    )
}

/**
 * Keeps neutral artwork neutral instead of inventing a hue for it.
 *
 * HSL represents grey with hue zero. Raising that grey to a saturation floor
 * therefore does not make it "more colourful"; it manufactures red, which
 * becomes brown/maroon once the page lightness is lowered. A small real amount
 * of colour is kept as-is, while an unmistakably chromatic swatch can still be
 * strengthened enough to make controls legible and the page recognisable.
 */
internal fun adaptedArtworkSaturation(source: Float, minimum: Float, maximum: Float): Float {
    val saturation = source.coerceIn(0f, 1f)
    return if (saturation < CHROMATIC_SATURATION_THRESHOLD) {
        saturation
    } else {
        saturation.coerceIn(minimum, maximum)
    }
}

/** Below this, boosting saturation makes quantisation noise visible as a tint. */
private const val CHROMATIC_SATURATION_THRESHOLD = 0.12f

private fun Color.withHsl(
    saturation: (Float) -> Float = { it },
    lightness: (Float) -> Float = { it },
): Color {
    val hsl = FloatArray(3).also { ColorUtils.colorToHSL(toArgb(), it) }
    hsl[1] = saturation(hsl[1]).coerceIn(0f, 1f)
    hsl[2] = lightness(hsl[2]).coerceIn(0f, 1f)
    return Color(ColorUtils.HSLToColor(hsl))
}

/** Perceived brightness, used only to tell a dark theme from a light one. */
private fun Color.luminance(): Float = ColorUtils.calculateLuminance(toArgb()).toFloat()


/**
 * The pop-weighted average of the hue family (30° bins) carrying the most
 * coloured area, or null when coloured pixels cover under a quarter of the
 * cover: then it is a black, white or grey record and should look like one.
 */
internal fun hueFamily(swatches: List<Swatch>): Color? {
    val total = swatches.sumOf { it.population.toLong() }.toFloat().takeIf { it > 0f } ?: return null
    val hsl = FloatArray(3)
    val bins = HashMap<Int, MutableList<Swatch>>()
    for (swatch in swatches) {
        ColorUtils.colorToHSL(swatch.rgb, hsl)
        // Too grey, too dark or too pale to carry a hue.
        if (hsl[1] < 0.18f || hsl[2] < 0.10f || hsl[2] > 0.92f) continue
        bins.getOrPut((hsl[0] / 30f).toInt() % 12) { mutableListOf() }.add(swatch)
    }
    val best = bins.values.maxByOrNull { bin ->
        bin.sumOf { swatch ->
            ColorUtils.colorToHSL(swatch.rgb, hsl)
            (swatch.population * hsl[1]).toDouble()
        }
    } ?: return null
    val population = best.sumOf { it.population.toLong() }.toFloat()
    if (population / total < MIN_FAMILY_SHARE) return null
    fun channel(shift: Int) = best.sumOf { ((it.rgb shr shift) and 0xFF) * it.population.toLong() } / population / 255f
    return Color(channel(16), channel(8), channel(0))
}

/** How much of a cover one hue family must cover before the page takes its colour. */
private const val MIN_FAMILY_SHARE = 0.25f
