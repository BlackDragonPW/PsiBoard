package app.psiboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.psiboard.data.Store
import app.psiboard.data.SymbolRepository
import app.psiboard.data.Tabs

/** A single tappable symbol cell. Tap inserts; long-press opens variants/info. */
@Composable
fun SymbolCell(
    symbol: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    onLongPress: (() -> Unit)? = null,
    onTap: () -> Unit,
) {
    val c = psiColors()
    var pressed by remember { mutableStateOf(false) }
    val tap by rememberUpdatedState(onTap)
    val long by rememberUpdatedState(onLongPress)
    Box(
        modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) c.pressed else c.key)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { tap() },
                    onLongPress = { long?.invoke() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(symbol, color = c.text, fontSize = Store.symbolSize.sp, fontFamily = MathFont, maxLines = 1)
            if (caption != null) {
                Text(caption, color = c.hint, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun MathPanel(
    repo: SymbolRepository,
    out: KeyOutput,
    onInsert: (String) -> Unit,
    onBackToLetters: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = psiColors()
    val tabs = repo.visibleTabs()
    var tab by remember { mutableStateOf(Tabs.RECENT.takeIf { Store.recents.isNotEmpty() } ?: "Greek") }
    if (tab !in tabs) tab = tabs.firstOrNull() ?: "Greek"
    var selected by remember { mutableStateOf<String?>(null) }
    val symbols = repo.symbolsOf(tab)
    val h = Store.keyHeight.dp

    Column(modifier.fillMaxWidth().height(h * 4)) {
        // Category tabs
        LazyRow(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            items(tabs) { t ->
                val on = t == tab
                Text(
                    when (t) { Tabs.RECENT -> "🕘"; Tabs.FAVS -> "★"; else -> t },
                    color = if (on) c.accent else c.hint,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (on) c.keyAlt else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { tab = t; selected = null }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        // Grid (+ variants overlay)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (symbols.isEmpty()) {
                Text(
                    when (tab) {
                        Tabs.RECENT -> "Symbols you use will appear here"
                        Tabs.FAVS -> "Long-press a symbol, then tap ☆ to favourite it"
                        else -> "Empty"
                    },
                    color = c.hint, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center),
                )
            }
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 46.dp), modifier = Modifier.fillMaxSize()) {
                items(symbols, key = { it }) { s ->
                    SymbolCell(
                        s, Modifier.height(h),
                        onLongPress = { selected = s },
                    ) { onInsert(s) }
                }
            }
            selected?.let { s ->
                VariantsBar(
                    repo, s,
                    onInsert = { onInsert(it); selected = null },
                    onClose = { selected = null },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }

        // Bottom bar
        Row(Modifier.fillMaxWidth().height(h)) {
            Key("ABC", alt = true, fontSize = 14, modifier = Modifier.weight(1.4f).fillMaxHeight()) { onBackToLetters() }
            Key("🔍", alt = true, fontSize = 16, modifier = Modifier.weight(1.2f).fillMaxHeight()) { onSearch() }
            Key("space", fontSize = 14, modifier = Modifier.weight(4f).fillMaxHeight()) { out.space() }
            Key("⌫", alt = true, repeat = true, modifier = Modifier.weight(1.4f).fillMaxHeight()) { out.backspace() }
            Key("⏎", alt = true, modifier = Modifier.weight(1.4f).fillMaxHeight()) { out.enter() }
        }
    }
}

/** Info + favourite/pack buttons + related symbols for a long-pressed symbol. */
@Composable
fun VariantsBar(
    repo: SymbolRepository,
    symbol: String,
    onInsert: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = psiColors()
    val related = repo.variants[symbol].orEmpty()
    val fav = symbol in Store.favourites
    val inPack = symbol in (Store.packs[Store.DEFAULT_PACK] ?: emptyList())
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(c.bg)
            .padding(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                repo.describe(symbol), color = c.hint, fontSize = 11.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            )
            Text(if (fav) "★" else "☆", color = c.accent, fontSize = 20.sp,
                modifier = Modifier.clickable { Store.toggleFavourite(symbol) }.padding(8.dp))
            Text(if (inPack) "✔＋" else "＋", color = c.accent, fontSize = 18.sp,
                modifier = Modifier.clickable {
                    Store.createPack(Store.DEFAULT_PACK)
                    Store.togglePackMember(Store.DEFAULT_PACK, symbol)
                }.padding(8.dp))
            Text("✕", color = c.hint, fontSize = 16.sp, modifier = Modifier.clickable { onClose() }.padding(8.dp))
        }
        LazyRow(Modifier.fillMaxWidth()) {
            item { SymbolCell(symbol, Modifier.size(46.dp), onTap = { onInsert(symbol) }) }
            items(related) { r -> SymbolCell(r, Modifier.size(46.dp), onTap = { onInsert(r) }) }
        }
    }
}
