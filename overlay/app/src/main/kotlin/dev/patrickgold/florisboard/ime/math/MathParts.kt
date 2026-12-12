/*
 * PsiBoard math panel for FlorisBoard. Licensed under the Apache License, Version 2.0 (same as FlorisBoard).
 */

package dev.patrickgold.florisboard.ime.math

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.ime.keyboard3.interaction.InteractionKind
import dev.patrickgold.florisboard.ime.keyboard3.interaction.LocalInteractionController
import dev.patrickgold.florisboard.ime.theme.FlorisImeUi
import org.florisboard.lib.snygg.ui.rememberSnyggThemeQuery

/** Noto Sans Math (OFL), bundled so rare symbols never render as empty boxes. */
val MathFont = FontFamily(Font(R.font.math_font))

/** Text colour taken from the active FlorisBoard theme (emoji key style), with a safe fallback. */
@Composable
internal fun mathFg(): Color {
    val style = rememberSnyggThemeQuery(FlorisImeUi.MediaEmojiKey.elementName)
    return style.foreground().takeOrElse { if (isSystemInDarkTheme()) Color.White else Color.Black }
}

@Composable
internal fun mathKeyBg(): Color {
    val fg = mathFg()
    val style = rememberSnyggThemeQuery(FlorisImeUi.MediaEmojiKey.elementName)
    return style.background().takeOrElse { fg.copy(alpha = 0.10f) }
}

/** Opaque surface colour for overlays (variants bar). */
@Composable
internal fun mathPanelBg(): Color {
    val style = rememberSnyggThemeQuery(FlorisImeUi.Media.elementName)
    return style.background().takeOrElse { if (isSystemInDarkTheme()) Color(0xFF2B2D31) else Color(0xFFE3E5EA) }
}

/** One symbol. Tap inserts, long-press opens details/variants. */
@Composable
internal fun MathSymbolCell(
    symbol: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    onLongPress: (() -> Unit)? = null,
    onTap: () -> Unit,
) {
    val fg = mathFg()
    val bg = mathKeyBg()
    val interaction = LocalInteractionController.current
    val tap by rememberUpdatedState(onTap)
    val long by rememberUpdatedState(onLongPress)
    Box(
        modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        interaction.performFeedback(InteractionKind.KeyPress)
                        tap()
                    },
                    onLongPress = {
                        interaction.performFeedback(InteractionKind.LongPress)
                        long?.invoke()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(symbol, color = fg, fontSize = 22.sp, fontFamily = MathFont, maxLines = 1)
            if (caption != null) {
                Text(caption, color = fg.copy(alpha = 0.6f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Info line, ☆ favourite and the related symbols (∈ → ∉ ∋ ∌, R → ℝ 𝔯 …) of a long-pressed symbol. */
@Composable
internal fun MathVariantsBar(
    repo: MathRepository,
    symbol: String,
    onInsert: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fg = mathFg()
    val related = repo.variants[symbol].orEmpty()
    val fav = symbol in MathStore.favourites
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(mathPanelBg())
            .padding(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                repo.describe(symbol), color = fg.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            )
            Text(
                if (fav) "★" else "☆", color = fg, fontSize = 20.sp,
                modifier = Modifier.clickable { MathStore.toggleFavourite(symbol) }.padding(8.dp),
            )
            Text("✕", color = fg.copy(alpha = 0.7f), fontSize = 16.sp, modifier = Modifier.clickable { onClose() }.padding(8.dp))
        }
        LazyRow(Modifier.fillMaxWidth()) {
            item { MathSymbolCell(symbol, Modifier.size(46.dp), onTap = { onInsert(symbol) }) }
            items(related) { r -> MathSymbolCell(r, Modifier.size(46.dp), onTap = { onInsert(r) }) }
        }
    }
}
