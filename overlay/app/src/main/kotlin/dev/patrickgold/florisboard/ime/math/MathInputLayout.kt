/*
 * PsiBoard math panel for FlorisBoard. Licensed under the Apache License, Version 2.0 (same as FlorisBoard).
 */

package dev.patrickgold.florisboard.ime.math

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.patrickgold.florisboard.ime.keyboard.FlorisImeSizing
import dev.patrickgold.florisboard.ime.keyboard3.ImeActions
import dev.patrickgold.florisboard.ime.keyboard3.LocalImeController
import dev.patrickgold.florisboard.ime.keyboard3.ui.ImeKeyButton
import dev.patrickgold.florisboard.ime.theme.FlorisImeUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.florisboard.lib.snygg.ui.SnyggButton
import org.florisboard.lib.snygg.ui.SnyggColumn
import org.florisboard.lib.snygg.ui.SnyggIcon
import org.florisboard.lib.snygg.ui.SnyggRow
import org.florisboard.lib.snygg.ui.SnyggText
import org.k3lp.lib.text.asK3String

/** The PsiBoard math panel: category tabs, symbol grid, long-press variants, and search. */
@Composable
fun MathInputLayout(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repoState = produceState<MathRepository?>(initialValue = null) {
        MathStore.init(context)
        value = withContext(Dispatchers.IO) { MathRepository.get(context) }
    }
    val repo = repoState.value
    var searching by remember { mutableStateOf(false) }

    if (repo == null) {
        SnyggColumn(
            elementName = FlorisImeUi.Media.elementName,
            modifier = modifier.fillMaxWidth().height(FlorisImeSizing.imeUiHeight()),
        ) {
            Text("Loading symbols…", color = mathFg(), modifier = Modifier.padding(16.dp))
        }
    } else if (searching) {
        MathSearchLayout(repo, onClose = { searching = false }, modifier = modifier)
    } else {
        MathBrowseLayout(repo, onSearch = { searching = true }, modifier = modifier)
    }
}

@Composable
private fun MathBrowseLayout(
    repo: MathRepository,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imeController = LocalImeController.current
    val fg = mathFg()
    val tabs = repo.tabs()
    var tab by remember { mutableStateOf(if (MathStore.recents.isNotEmpty()) MathTabs.RECENT else "Greek") }
    var selected by remember { mutableStateOf<String?>(null) }
    val symbols = repo.symbolsOf(tab)

    fun insert(s: String) {
        imeController.updateStateBlocking { emitText(s.asK3String()) }
        MathStore.addRecent(s)
    }

    SnyggColumn(
        elementName = FlorisImeUi.Media.elementName,
        modifier = modifier.fillMaxWidth().height(FlorisImeSizing.imeUiHeight()),
    ) {
        LazyRow(
            Modifier.fillMaxWidth().height(FlorisImeSizing.smartbarHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(tabs) { t ->
                val on = t == tab
                Text(
                    when (t) {
                        MathTabs.RECENT -> "🕘"
                        MathTabs.FAVS -> "★"
                        else -> t
                    },
                    color = if (on) fg else fg.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (on) fg.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { tab = t; selected = null }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (symbols.isEmpty()) {
                Text(
                    if (tab == MathTabs.FAVS) "Long-press a symbol, then tap ☆" else "Symbols you use appear here",
                    color = fg.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.align(Alignment.Center),
                )
            }
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 46.dp), modifier = Modifier.fillMaxSize()) {
                items(symbols, key = { it }) { s ->
                    MathSymbolCell(s, Modifier.height(48.dp), onLongPress = { selected = s }) { insert(s) }
                }
            }
            selected?.let { s ->
                MathVariantsBar(
                    repo, s,
                    onInsert = { insert(it); selected = null },
                    onClose = { selected = null },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }

        SnyggRow(
            elementName = FlorisImeUi.MediaBottomRow.elementName,
            modifier = Modifier.fillMaxWidth().height(FlorisImeSizing.keyboardRowBaseHeight * 0.8f),
        ) {
            ImeKeyButton(
                elementName = FlorisImeUi.MediaBottomRowButton.elementName,
                output = ImeActions.ShowTextPanel,
                modifier = Modifier.fillMaxHeight(),
            )
            Box(Modifier.weight(1f))
            SnyggButton(
                modifier = Modifier.minimumInteractiveComponentSize().align(Alignment.CenterVertically),
                onClick = onSearch,
            ) {
                SnyggIcon(imageVector = Icons.Default.Search)
                SnyggText(text = "Search")
            }
            Box(Modifier.weight(1f))
            ImeKeyButton(
                elementName = FlorisImeUi.MediaBottomRowButton.elementName,
                output = ImeActions.Backspace,
                modifier = Modifier.fillMaxHeight(),
            )
        }
    }
}
