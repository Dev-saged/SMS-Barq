package dev.saged.barq.ui.theme

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.saged.barq.R
import dev.saged.barq.data.db.Category
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.data.settings.ThemeMode

val Plex = FontFamily(
    Font(R.font.plex_regular, FontWeight.Normal),
    Font(R.font.plex_medium, FontWeight.Medium),
    Font(R.font.plex_semibold, FontWeight.SemiBold),
    Font(R.font.plex_bold, FontWeight.Bold),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F5FCB), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E6FB), onPrimaryContainer = Color(0xFF073A80),
    secondary = Color(0xFF54606F), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E6FB), onSecondaryContainer = Color(0xFF073A80),
    tertiary = Color(0xFF1E6B45), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE9A8), onTertiaryContainer = Color(0xFF3A2C00),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFFFFF), onBackground = Color(0xFF1B1C1F),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1B1C1F),
    surfaceVariant = Color(0xFFE4E7EC), onSurfaceVariant = Color(0xFF585C64),
    outline = Color(0xFF767A83), outlineVariant = Color(0xFFD3D7DE),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF6F8FB),
    surfaceContainer = Color(0xFFEDF1F7), surfaceContainerHigh = Color(0xFFECEFF4),
    surfaceContainerHighest = Color(0xFFE0E7F1), inverseSurface = Color(0xFF2F3136),
    inverseOnSurface = Color(0xFFF1F2F5), inversePrimary = Color(0xFFA6C8FF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA6C8FF), onPrimary = Color(0xFF06305F),
    primaryContainer = Color(0xFF1E3F6B), onPrimaryContainer = Color(0xFFD6E5FF),
    secondary = Color(0xFFBCC7D6), onSecondary = Color(0xFF26313E),
    secondaryContainer = Color(0xFF1E3F6B), onSecondaryContainer = Color(0xFFD6E5FF),
    tertiary = Color(0xFF8FD6AC), onTertiary = Color(0xFF00391F),
    tertiaryContainer = Color(0xFF4D3F00), onTertiaryContainer = Color(0xFFFFE9A8),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111316), onBackground = Color(0xFFE6E8EC),
    surface = Color(0xFF111316), onSurface = Color(0xFFE6E8EC),
    surfaceVariant = Color(0xFF42464D), onSurfaceVariant = Color(0xFFA9ADB6),
    outline = Color(0xFF8D919A), outlineVariant = Color(0xFF3A3E45),
    surfaceContainerLowest = Color(0xFF0C0E10), surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1E2126), surfaceContainerHigh = Color(0xFF24282D),
    surfaceContainerHighest = Color(0xFF2A2F36), inverseSurface = Color(0xFFE6E8EC),
    inverseOnSurface = Color(0xFF2F3136), inversePrimary = Color(0xFF0F5FCB),
)

private fun typography(): Typography {
    val base = Typography()
    fun TextStyle.r() = copy(fontFamily = Plex, letterSpacing = 0.sp)
    return Typography(
        displayLarge = base.displayLarge.r(), displayMedium = base.displayMedium.r(), displaySmall = base.displaySmall.r(),
        headlineLarge = base.headlineLarge.r().copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.r().copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.r().copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.r().copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.r().copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.r().copy(fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.r().copy(lineHeight = 24.sp),
        bodyMedium = base.bodyMedium.r().copy(lineHeight = 21.sp),
        // Arabic letters need a little more height than Latin ones to read comfortably.
        bodySmall = base.bodySmall.r().copy(lineHeight = 18.sp),
        labelLarge = base.labelLarge.r().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.r().copy(lineHeight = 18.sp), labelSmall = base.labelSmall.r().copy(lineHeight = 18.sp),
    )
}

/** Category accent colours that sit beside the Material scheme. */
@Immutable
data class CategoryColors(val container: Color, val content: Color)

@Immutable
data class BarqExtraColors(val dark: Boolean) {
    fun category(category: Category, scheme: ColorScheme): CategoryColors = when (category) {
        Category.OTP -> CategoryColors(scheme.primaryContainer, scheme.onPrimaryContainer)
        Category.BANK -> if (dark) CategoryColors(Color(0xFF1F4D36), Color(0xFFB2F1C9))
        else CategoryColors(Color(0xFFCDEEDD), Color(0xFF00210F))
        Category.OFFERS -> if (dark) CategoryColors(Color(0xFF5C4300), Color(0xFFFFDEA6))
        else CategoryColors(Color(0xFFFFDEA6), Color(0xFF261A00))
        Category.SPAM -> CategoryColors(scheme.errorContainer, scheme.onErrorContainer)
        Category.PERSONAL -> CategoryColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
    }

    /** Pleasant, stable avatar colours derived from the conversation id. */
    fun avatar(seed: Long): CategoryColors {
        val light = listOf(
            0xFFDEE0FF to 0xFF00105C, 0xFFFFD9E2 to 0xFF3E001D, 0xFFCDEEDD to 0xFF00210F,
            0xFFFFDEA6 to 0xFF261A00, 0xFFD3E4FF to 0xFF001C38, 0xFFF3DAFF to 0xFF2C0051,
        )
        val darkList = listOf(
            0xFF293CA0 to 0xFFDEE0FF, 0xFF6F2B44 to 0xFFFFD9E2, 0xFF1F4D36 to 0xFFB2F1C9,
            0xFF5C4300 to 0xFFFFDEA6, 0xFF0F4A7E to 0xFFD3E4FF, 0xFF5A2E7E to 0xFFF3DAFF,
        )
        val list = if (dark) darkList else light
        val (bg, fg) = list[((seed % list.size + list.size) % list.size).toInt()]
        return CategoryColors(Color(bg), Color(fg))
    }
}

val LocalBarqColors = staticCompositionLocalOf { BarqExtraColors(false) }

/** Fixed brand colours: the same on every phone, in light and dark, whatever the wallpaper theme is. */
object BarqBrand {
    val Night = listOf(Color(0xFF4F63E6), Color(0xFF2F3BA8), Color(0xFF121747))
    val Glow = Color(0x669AA8FF)
    val OnNightSoft = Color(0xFFC9D0FF)
    val Ink = Color(0xFF1B2470)
    val Badge = listOf(Color(0xFF6F82FF), Color(0xFF3243B8))
    val Call = Color(0xFF1FA35B)
    val CallDeep = Color(0xFF0E7A40)
    val Heart = Color(0xFFE5486D)
}

/** The only corner radii in the app (see DESIGN.md). */
object BarqShape {
    val XXS = 4.dp
    val XS = 8.dp
    val S = 12.dp
    val M = 16.dp
    val L = 24.dp
    val XL = 28.dp
    val Island = L
}

/** Fill of a block (settings, cards, fields): one quiet step away from the background. */
@Composable
fun islandColor(): Color = MaterialTheme.colorScheme.surfaceContainer

/** Fill of every bar (status, top, bottom, navigation), so the content sheet stands apart from them. */
@Composable
fun barColor(): Color = MaterialTheme.colorScheme.surfaceContainerHighest

/** Band behind the clock and battery: one clear step darker than the app's header ([barColor]). */
@Composable
fun statusBandColor(dark: Boolean = isSystemDarkScheme()): Color {
    val bar = barColor()
    return if (dark) lerp(bar, Color.Black, 0.55f) else lerp(bar, MaterialTheme.colorScheme.onSurface, 0.30f)
}

/** Band behind the navigation buttons or gesture line: the app's own bottom surface. */
@Composable
fun navBandColor(): Color = barColor()

/** The lock screen is always the brand's night: its bands follow it, whatever the theme. */
val LockStatusBand = lerp(BarqBrand.Night[2], Color.Black, 0.45f)
val LockNavBand = BarqBrand.Night[2]

@Composable
private fun isSystemDarkScheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun isBarqDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Only the first and last item of a group get the large corners; the rest stay square. */
fun islandShape(index: Int, count: Int): Shape {
    val top = if (index == 0) BarqShape.Island else 0.dp
    val bottom = if (index == count - 1) BarqShape.Island else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

private val BarqShapes = Shapes(
    extraSmall = RoundedCornerShape(BarqShape.XS),
    small = RoundedCornerShape(BarqShape.S),
    medium = RoundedCornerShape(BarqShape.M),
    large = RoundedCornerShape(BarqShape.L),
    extraLarge = RoundedCornerShape(BarqShape.XL),
)

@Composable
fun BarqTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = isBarqDark(settings.themeMode)
    val context = LocalContext.current
    val scheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        // Arabic-first: right-to-left whenever the Arabic texts are used (every language except
        // English, which has its own texts and reads left-to-right).
        LocalLayoutDirection provides if (context.resources.getBoolean(dev.saged.barq.R.bool.barq_rtl)) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        },
        LocalDensity provides Density(density.density, density.fontScale * settings.fontScale),
        LocalBarqColors provides BarqExtraColors(dark),
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography(), shapes = BarqShapes, content = content)
    }
}
