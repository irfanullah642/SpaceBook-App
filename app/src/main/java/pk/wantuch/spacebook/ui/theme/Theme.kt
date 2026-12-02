package pk.wantuch.spacebook.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import pk.wantuch.spacebook.R
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.RoundedCornerShape

/** SpaceBook's own colours: a violet-to-pink brand, a warm gold for coins, one gradient per subject. */
object Sb {
    val Violet = Color(0xFF0785FF)
    val VioletDeep = Color(0xFF0B2A6B)
    val Pink = Color(0xFFF58220)
    val Gold = Color(0xFFFFC53D)
    val Mint = Color(0xFF22C7A0)
    val Sky = Color(0xFF3FA9FF)
    val Ink = Color(0xFF0B2056)

    val Brand = Brush.linearGradient(listOf(Color(0xFF0785FF), Color(0xFF0064DA)))

    private val gradients = listOf(
        listOf(Color(0xFF6D5CFF), Color(0xFF9B8CFF)),
        listOf(Color(0xFFFF5C8A), Color(0xFFFF9A6B)),
        listOf(Color(0xFF1FB89A), Color(0xFF5EE0B8)),
        listOf(Color(0xFF2F8CFF), Color(0xFF63C6FF)),
        listOf(Color(0xFFF59E0B), Color(0xFFFFD36B)),
        listOf(Color(0xFFB249F8), Color(0xFFE08CFF)),
        listOf(Color(0xFFEF4444), Color(0xFFFF8A7A)),
        listOf(Color(0xFF0EA5A5), Color(0xFF6ADBD0)),
    )

    /** The same subject always gets the same colours, so students learn to find a book by its colour. */
    fun gradientFor(key: String): List<Color> = gradients[(key.hashCode() and 0x7fffffff) % gradients.size]
    fun brushFor(key: String): Brush = Brush.linearGradient(gradientFor(key))
}

private val LightColors = lightColorScheme(
    primary = Sb.Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4F1FF),
    onPrimaryContainer = Sb.VioletDeep,
    secondary = Sb.Pink,
    onSecondary = Color.White,
    tertiary = Sb.Mint,
    background = Color(0xFFF0F7FF),
    onBackground = Sb.Ink,
    surface = Color.White,
    onSurface = Sb.Ink,
    surfaceVariant = Color(0xFFF1F7FD),
    onSurfaceVariant = Color(0xFF536B8E),
    outline = Color(0xFFD4E4F7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5AAEFF),
    onPrimary = Color(0xFF04204A),
    primaryContainer = Color(0xFF123A73),
    onPrimaryContainer = Color(0xFFDCEBFF),
    secondary = Color(0xFFFFA24D),
    tertiary = Color(0xFF3FD08B),
    background = Color(0xFF071A3A),
    onBackground = Color(0xFFEAF2FF),
    surface = Color(0xFF0C2450),
    onSurface = Color(0xFFEAF2FF),
    surfaceVariant = Color(0xFF123060),
    onSurfaceVariant = Color(0xFFB4C8E8),
    outline = Color(0xFF2B4A80),
)

/** Poppins (SIL Open Font License, res/font): round and clear at small sizes for children, smart enough for Class 12. ExtraBold / Black fall back to Bold. */
val SbFont = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

/** Poppins is taller than the system font: a tight 1.25 line (centred) keeps every fixed-height tile and chip as it was drawn. */
private val SbBaseText = TextStyle(
    fontFamily = SbFont,
    lineHeight = 1.25.em,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** Large, friendly type: the same screens are read by a Class 1 child and a Class 12 student. */
private val SbTypography = Typography(
    displayLarge = TextStyle(fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold),
    displayMedium = TextStyle(fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold),
    displaySmall = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
).let { ty ->
    fun TextStyle.f() = copy(fontFamily = SbFont)
    ty.copy(
        displayLarge = ty.displayLarge.f(), displayMedium = ty.displayMedium.f(), displaySmall = ty.displaySmall.f(),
        headlineLarge = ty.headlineLarge.f(), headlineMedium = ty.headlineMedium.f(), headlineSmall = ty.headlineSmall.f(),
        titleLarge = ty.titleLarge.f(), titleMedium = ty.titleMedium.f(), titleSmall = ty.titleSmall.f(),
        bodyLarge = ty.bodyLarge.f(), bodyMedium = ty.bodyMedium.f(), bodySmall = ty.bodySmall.f(),
        labelLarge = ty.labelLarge.f(), labelMedium = ty.labelMedium.f(), labelSmall = ty.labelSmall.f(),
    )
}

private val SbShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

val LocalCoins = staticCompositionLocalOf { 0 }

/** @param themeMode 0 = follow the phone, 1 = light, 2 = dark. @param fontScalePercent 100 = normal. */
@Composable
fun SpaceBookTheme(themeMode: Int, fontScalePercent: Int, content: @Composable () -> Unit) {
    val dark = when (themeMode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    remember(dark) { pk.wantuch.spacebook.ui.home.HeaderLook.sync(!dark); dark } // one theme setting drives the header, tc() and the web pages
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    val base = LocalDensity.current
    val scaled = Density(base.density, base.fontScale * fontScalePercent / 100f)
    CompositionLocalProvider(LocalDensity provides scaled) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = SbTypography,
            shapes = SbShapes,
            content = { ProvideTextStyle(SbBaseText, content) },
        )
    }
}
