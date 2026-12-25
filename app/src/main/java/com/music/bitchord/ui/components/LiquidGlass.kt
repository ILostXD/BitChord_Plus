/*
 * The glass rendering itself is Kyant0/backdrop (Apache-2.0), vendored at
 * [com.music.bitchord.ui.components.backdrop] — see that package for the
 * upstream attribution. This file is the integration glue, adapted from
 * EchoMusicApp/Echo-Music's GlassEffectConfig/Modifier.liquidGlass
 * (GPL-3.0), cut down from Echo's full per-component/vibrancy-slider config
 * to the single on/off switch BitChord exposes in Settings. It is used by the
 * floating nav bar and, while enabled, the app-wide floating top controls.
 */
package com.music.bitchord.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.backdrop.Backdrop
import com.music.bitchord.ui.components.backdrop.backdrops.LayerBackdrop
import com.music.bitchord.ui.components.backdrop.drawBackdrop
import com.music.bitchord.ui.components.backdrop.effects.blur
import com.music.bitchord.ui.components.backdrop.effects.colorControls
import com.music.bitchord.ui.components.backdrop.effects.lens
import com.music.bitchord.ui.components.backdrop.highlight.Highlight
import com.music.bitchord.ui.components.backdrop.highlight.HighlightElement
import com.music.bitchord.ui.components.backdrop.internal.ShapeProvider
import com.music.bitchord.ui.components.backdrop.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Whether the liquid glass nav bar is turned on — see [AppSettings.liquidGlass]. */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { false }

/** Color of the page beneath floating chrome. */
val LocalGlassPageColor = compositionLocalOf<Color?> { null }

/** The backdrop content (app UI) that a liquid glass surface samples from. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { error("No AppBackdrop provided") }

/**
 * Where a [liquidGlass] surface composed under it also records the glass it
 * draws — the sampled, blurred and tinted backdrop, without its rim or shadow —
 * so a lens above it can refract that surface rather than the page behind it.
 * The tab bar's travelling selection pill is the one reader; see
 * [com.music.bitchord.ui.components.floatingtabbar.GlassSelectionPill].
 */
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * The backdrop blur pipeline requires [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], available from Android 12 (API 31).
 */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

private const val GLASS_LENS_HEIGHT_DP = 24f

/** Artwork-aware material for the floating navigation and player surfaces. */
internal data class FloatingGlassAppearance(
    val tint: Color,
    val foreground: Color,
    val selection: Color,
)

internal fun floatingGlassAppearance(page: Color, brightness: Float): FloatingGlassAppearance {
    val lightPage = page.luminance() >= 0.40f
    val neutral = if (lightPage) {
        lerp(page, Color.White, 0.16f).copy(alpha = 0.22f)
    } else {
        // A little light caught in the artwork's own color, instead of a
        // charcoal sheet over bright album thumbnails and colored pages.
        lerp(page, Color.White, 0.09f).copy(alpha = 0.15f)
    }
    val adjustment = brightness.coerceIn(-1f, 1f)
    val tint = when {
        adjustment < 0f -> lerp(neutral, Color.Black.copy(alpha = 0.68f), -adjustment)
        adjustment > 0f -> lerp(neutral, Color.White.copy(alpha = 0.48f), adjustment)
        else -> neutral
    }
    val surface = tint.compositeOver(page)
    val foreground = if (surface.luminance() > 0.179f) Color.Black else Color.White
    return FloatingGlassAppearance(
        tint = tint,
        foreground = foreground,
        selection = lerp(page, Color.White, 0.22f).copy(alpha = if (foreground == Color.Black) 0.28f else 0.16f),
    )
}

/** Render the sampled glass below native resolution to limit the cost of the blur. */
private const val GLASS_RESOLUTION_SCALE = 0.50f

/**
 * The blur and resolution under [AppSettings.glassPerformance]. With no lens to
 * bend what is behind it, the frost alone has to break up a page's text, so it
 * is twice the radius — and that wider blur hides a smaller recording, which
 * takes the surface from about 11% of its pixels to about 6%.
 */
private const val FROST_BLUR_RADIUS_DP = 16f
private const val FROST_RESOLUTION_SCALE = 0.25f

/**
 * The hairline along a bar's edge, and what stands in for the glass rim
 * wherever the glass itself is not drawn.
 *
 * A surface filled with the theme's own `surface` colour has no edge of its own
 * against a dark page — it is the same near-black the page is. The glass gets
 * its edge from [Highlight], and this is that edge for everything that does not.
 */
internal val GLASS_EDGE_WIDTH = 0.5.dp
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)

/**
 * Icon and label colour for content sitting on a glass surface.
 *
 * Glass shows whatever is behind it rather than the theme's surface colour, so
 * the usual onSurface greys have nothing dependable to sit against. Pure black
 * or white off the theme's luminance is the only tint that holds against
 * arbitrary artwork, and it is what Echo's own glass nav bar uses.
 */
@Composable
fun glassContentColor(pageColor: Color = LocalGlassPageColor.current ?: MaterialTheme.colorScheme.background): Color {
    val brightness by AppSettings.glassBrightness.collectAsStateWithLifecycle()
    return floatingGlassAppearance(pageColor, brightness).foreground
}

/**
 * Selected-tab indicator colour for a glass surface: white in both themes.
 *
 * In light theme that is the inverse of [glassContentColor], a bright lift
 * behind a dark glyph. In dark theme it is a faint white lift over the bar's
 * dark glass rather than a black scrim pressed into it — the selected tab is
 * raised out of the bar, as on iOS, not sunk.
 */
@Composable
fun glassIndicatorColor(): Color {
    val brightness by AppSettings.glassBrightness.collectAsStateWithLifecycle()
    val page = LocalGlassPageColor.current ?: MaterialTheme.colorScheme.background
    return floatingGlassAppearance(page, brightness).selection
}

/**
 * A lightweight visual match for liquid glass over a stable background.
 *
 * This keeps the same translucent tint, directional highlight and hairline as
 * [liquidGlass], but intentionally performs no backdrop capture, blur, lens
 * refraction or shadow rendering. When Liquid Glass is disabled or unsupported,
 * [fallbackColor] preserves the control's existing filled appearance.
 */
@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
    pageColor: Color = LocalGlassPageColor.current ?: MaterialTheme.colorScheme.background,
): Modifier {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val shapeProvider = ShapeProvider { shape }
    val brightness by AppSettings.glassBrightness.collectAsStateWithLifecycle()

    return clip(shape)
        .background(
            color = if (useGlass) floatingGlassAppearance(pageColor, brightness).tint else fallbackColor,
            shape = shape,
        )
        .then(
            if (useGlass) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
}

/**
 * Just the rim of liquid glass — the directional [Highlight] that catches the
 * light along a glass edge — for a control that keeps its own fill.
 *
 * Over a flat, stable page the blur and lens of [liquidGlass] would sample a
 * single colour and change nothing a reader could see; the rim is the part
 * that reads as glass. No backdrop capture, so it costs a stroke. Nothing at
 * all while Liquid Glass is off or unsupported.
 */
@Composable
fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (!LocalLiquidGlassEnabled.current || !isGlassSupported()) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return then(
        HighlightElement(
            shapeProvider = shapeProvider,
            highlight = { Highlight.Default },
        ),
    )
}

/**
 * Renders this composable as a liquid glass surface sampling [LocalAppBackdrop]:
 * vibrancy, blur and lens refraction, then a theme-adaptive surface tint (light
 * glass on light theme, dark on dark). Returns the receiver unchanged on devices
 * without RenderEffect support — callers should still gate on [isGlassSupported]
 * to fall back to the regular Haze treatment there.
 *
 * Under "reduce dynamic blur" the surface is filled solid instead, which is what
 * that setting promises everywhere else in the app. It is checked here rather
 * than at each call site so there is one answer to it: [MainActivity] also stops
 * recording the backdrop layer when it is on, and a surface that still tried to
 * sample would be sampling a layer nothing is drawing into.
 *
 * Under [AppSettings.glassPerformance] the lens goes and the blur frosts instead,
 * for phones that can't spare the refraction shader. The vibrancy, tint, rim and
 * shadow are the same either way.
 *
 * [shape] is restricted to [CornerBasedShape] because the backdrop's lens effect
 * throws for any other shape type.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    /** Drawn over the glass in place of the theme's default tint, when set. */
    surfaceTint: Color? = null,
    /** Page visible beneath the floating navigation and mini player. */
    adaptivePageColor: Color = LocalGlassPageColor.current ?: MaterialTheme.colorScheme.background,
    backdropOverride: Backdrop? = null,
    panel: Boolean = false,
): Modifier {
    if (!isGlassSupported()) return this
    val brightness by AppSettings.glassBrightness.collectAsStateWithLifecycle()
    val appearance = floatingGlassAppearance(adaptivePageColor, brightness)
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    if (reduceDynamicBlur) {
        val fill = appearance.tint.compositeOver(adaptivePageColor)
        return background(fill, shape)
            .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
    }
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val backdrop = backdropOverride ?: LocalAppBackdrop.current
    val exportedBackdrop = LocalGlassExport.current
    val density = LocalDensity.current
    val resolutionScale = when {
        glassPerformance -> FROST_RESOLUTION_SCALE
        panel -> 0.40f
        else -> GLASS_RESOLUTION_SCALE
    }
    val blurRadiusDp = when {
        glassPerformance -> FROST_BLUR_RADIUS_DP
        panel -> 12f
        else -> 3.5f
    }
    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val lensHeightPx = with(density) { (if (panel) 13f else GLASS_LENS_HEIGHT_DP).dp.toPx() } * resolutionScale
    val lensAmountDp = if (panel) 10f else 17f
    val lensAmountPx = with(density) { lensAmountDp.dp.toPx() } * resolutionScale
    val surfaceTintColor = surfaceTint ?: appearance.tint
    // The light follows the curved capsule, including its rounded ends, instead
    // of reading as a flat overlay with an outlined border.
    val contourShader = remember(panel) {
        if (!panel && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(PILL_LIGHTING_SHADER) }.getOrNull()
        } else null
    }
    val contourBrush = remember(contourShader) { contourShader?.let { ShaderBrush(it) } }

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1.18f)
            blur(blurPx)
            if (!glassPerformance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = true,
                    dispersionStrength = if (panel) 0.35f else 0.55f,
                )
            }
        },
        highlight = { Highlight(width = 0.5.dp, alpha = 0.70f) },
        shadow = {
            Shadow(radius = 17.dp, offset = DpOffset(0.dp, 2.dp), color = Color.Black.copy(alpha = 0.09f))
        },
        onDrawSurface = {
            drawRect(color = surfaceTintColor, size = size)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && contourShader != null && contourBrush != null) {
                contourShader.setFloatUniform("bounds", size.width, size.height)
                drawRect(brush = contourBrush)
            } else if (!panel) {
                drawRect(brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.06f),
                    0.34f to Color.Transparent,
                    0.65f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.055f),
                ))
            }
        },
        exportedBackdrop = exportedBackdrop,
        backdropScale = resolutionScale,
    )
}

/**
 * A lit, convex capsule. The straight middle and curved ends share the same
 * circular cross section. Its normal produces a broad reflection above the
 * center, a soft lower bevel and a narrower rim reflection.
 */
private const val PILL_LIGHTING_SHADER = """
    uniform float2 bounds;

    half4 main(float2 p) {
        float radius = max(1.0, min(bounds.x, bounds.y) * 0.5);
        float2 center = p - bounds * 0.5;
        float2 segment = max(bounds * 0.5 - float2(radius), float2(0.0));
        float2 crossSection = center - clamp(center, -segment, segment);
        float2 radial = crossSection / radius;
        float r = length(radial);
        if (r > 1.0) return half4(0.0);
        float z = sqrt(max(0.0, 1.0 - r * r));
        float3 normal = float3(radial, z);
        float3 light = normalize(float3(-0.23, -0.75, 0.63));
        float3 halfVector = normalize(light + float3(0.0, 0.0, 1.0));
        float top = max(-radial.y, 0.0);
        float bottom = max(radial.y, 0.0);
        float shoulder = smoothstep(0.20, 0.92, r);
        float specular = pow(max(dot(normal, halfVector), 0.0), 15.0) * 0.055;
        float rim = smoothstep(0.78, 0.96, r) * (0.018 + top * 0.07);
        float glow = min(0.13, specular + rim + shoulder * top * 0.020);
        float shade = shoulder * (0.015 + bottom * 0.045);
        return half4(half3(glow), half(glow + shade));
    }
"""
