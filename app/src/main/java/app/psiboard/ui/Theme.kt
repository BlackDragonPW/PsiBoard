package app.psiboard.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import app.psiboard.R
import app.psiboard.data.Store

data class PsiColors(
    val bg: Color, val key: Color, val keyAlt: Color, val pressed: Color,
    val text: Color, val hint: Color, val accent: Color,
)

/** Noto Sans Math is bundled so rare symbols never render as empty boxes. */
val MathFont = FontFamily(Font(R.font.math_font))

@Composable
fun psiColors(): PsiColors {
    val dark = when (Store.theme) {
        "light" -> false
        "dark", "amoled" -> true
        else -> isSystemInDarkTheme()
    }
    return when {
        Store.theme == "amoled" -> PsiColors(Color.Black, Color(0xFF151515), Color(0xFF0C0C0C), Color(0xFF2A2A2A), Color.White, Color(0xFF8A8A8A), Color(0xFF8AB4F8))
        dark -> PsiColors(Color(0xFF1E1F22), Color(0xFF3A3C42), Color(0xFF2B2D31), Color(0xFF55585F), Color(0xFFECECEC), Color(0xFF9AA0A6), Color(0xFF8AB4F8))
        else -> PsiColors(Color(0xFFE3E5EA), Color.White, Color(0xFFCDD0D8), Color(0xFFBFC4CF), Color(0xFF1B1C1F), Color(0xFF6B7078), Color(0xFF1A73E8))
    }
}
