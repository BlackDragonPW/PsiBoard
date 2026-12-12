/*
 * PsiBoard math panel for FlorisBoard. Licensed under the Apache License, Version 2.0 (same as FlorisBoard).
 */

package dev.patrickgold.florisboard.ime.math

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.patrickgold.florisboard.ime.keyboard3.LocalImeController
import dev.patrickgold.florisboard.ime.keyboard3.interaction.InteractionKind
import dev.patrickgold.florisboard.ime.keyboard3.interaction.LocalInteractionController
import dev.patrickgold.florisboard.ime.theme.FlorisImeUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.florisboard.lib.snygg.ui.SnyggColumn
import org.k3lp.lib.text.asK3String

/**
 * Search mode. FlorisBoard cannot type into a normal text field inside its own window yet,
 * so this panel has its own tiny keyboard that feeds the query: "not in", "does not divide", "\nmid", "real numbers".
 */
@Composable
internal fun MathSearchLayout(
    repo: MathRepository,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imeController = LocalImeController.current
    val fg = mathFg()
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<String?>(null) }
    val results = remember(query) { repo.search.search(query, limit = 60) }

    fun insert(s: String) {
        imeController.updateStateBlocking { emitText(s.asK3String()) }
        MathStore.addRecent(s)
    }

    SnyggColumn(elementName = FlorisImeUi.Media.elementName, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(10.dp)).background(fg.copy(alpha = 0.10f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (query.isEmpty()) "\"belongs to\", \"not in\", \\nmid, real numbers…" else "$query▏",
                color = if (query.isEmpty()) fg.copy(alpha = 0.55f) else fg,
                fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1,
            )
            Text("✕", color = fg.copy(alpha = 0.7f), fontSize = 16.sp,
                modifier = Modifier.clickable { onClose() }.padding(4.dp))
        }

        Box(Modifier.fillMaxWidth().height(120.dp)) {
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 56.dp), modifier = Modifier.fillMaxSize()) {
                items(results, key = { it }) { s ->
                    val e = repo.search.index[s]
                    MathSymbolCell(
                        s, Modifier.height(56.dp),
                        caption = e?.l?.firstOrNull() ?: e?.a?.firstOrNull(),
                        onLongPress = { selected = s },
                    ) { insert(s) }
                }
            }
            if (results.isEmpty() && query.isNotBlank()) {
                Text("No match", color = fg.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
            }
            selected?.let { s ->
                MathVariantsBar(
                    repo, s, { insert(it); selected = null }, { selected = null },
                    Modifier.align(Alignment.TopCenter),
                )
            }
        }

        SearchKeyboard(
            onText = { query += it },
            onBackspace = { query = query.dropLast(1) },
        )
    }
}

@Composable
private fun SearchKeyboard(onText: (String) -> Unit, onBackspace: () -> Unit) {
    val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    Column(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, row ->
            Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.Center) {
                if (i == 1) Spacer(Modifier.weight(0.5f))
                row.forEach { ch -> SearchKey(ch.toString(), Modifier.weight(1f)) { onText(ch.toString()) } }
                if (i == 1) Spacer(Modifier.weight(0.5f))
                if (i == 2) SearchKey("⌫", Modifier.weight(1.5f), repeat = true) { onBackspace() }
            }
        }
        Row(Modifier.fillMaxWidth().height(44.dp)) {
            SearchKey("\\", Modifier.weight(1.2f)) { onText("\\") }
            SearchKey("space", Modifier.weight(5f)) { onText(" ") }
            SearchKey("'", Modifier.weight(1.2f)) { onText("'") }
        }
    }
}

@Composable
private fun SearchKey(label: String, modifier: Modifier, repeat: Boolean = false, onClick: () -> Unit) {
    val fg = mathFg()
    val bg = mathKeyBg()
    val interaction = LocalInteractionController.current
    val scope = rememberCoroutineScope()
    val click by rememberUpdatedState(onClick)
    Box(
        modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .pointerInput(repeat) {
                detectTapGestures(
                    onPress = {
                        interaction.performFeedback(InteractionKind.KeyPress)
                        if (repeat) {
                            var fired = false
                            val job = scope.launch {
                                delay(350); fired = true
                                while (true) { click(); delay(45) }
                            }
                            tryAwaitRelease()
                            job.cancel()
                            if (!fired) click()
                        } else {
                            val released = tryAwaitRelease()
                            if (released) click()
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, fontSize = if (label.length > 1) 13.sp else 18.sp, maxLines = 1)
    }
}
