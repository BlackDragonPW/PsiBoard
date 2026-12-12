package app.psiboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.psiboard.data.Store
import app.psiboard.data.SymbolRepository

/**
 * Search mode: a query line, a results grid and a QWERTY whose keys feed the query
 * (not the app's text field), so you can search with words or LaTeX:
 * "not in", "does not divide", "\nmid", "real numbers".
 */
@Composable
fun SearchPanel(
    repo: SymbolRepository,
    query: String,
    onQuery: (String) -> Unit,
    onInsert: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = psiColors()
    val results = remember(query) { repo.search.search(query, limit = 60) }
    var selected by remember { mutableStateOf<String?>(null) }
    val h = Store.keyHeight.dp

    // Re-created whenever the query changes so it always appends to the current text.
    val queryOut = remember(query) {
        object : KeyOutput {
            override fun text(s: String) = onQuery(query + s)
            override fun space() = onQuery("$query ")
            override fun backspace() = onQuery(query.dropLast(1))
            override fun enter() = onClose()
            override fun pickKeyboard() {}
            override fun openSettings() {}
        }
    }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(10.dp)).background(c.keyAlt)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🔍", fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                if (query.isEmpty()) "\"belongs to\", \"not in\", \\nmid, real numbers…" else "$query▏",
                color = if (query.isEmpty()) c.hint else c.text,
                fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1,
            )
            Text("✕", color = c.hint, fontSize = 16.sp,
                modifier = Modifier.clickable { onClose() }.padding(4.dp))
        }
        Box(Modifier.fillMaxWidth().height(h * 2 + 8.dp)) {
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 56.dp), modifier = Modifier.fillMaxSize()) {
                items(results, key = { it }) { s ->
                    val e = repo.search.index[s]
                    SymbolCell(
                        s, Modifier.height(h + 8.dp),
                        caption = e?.l?.firstOrNull() ?: e?.a?.firstOrNull(),
                        onLongPress = { selected = s },
                    ) { onInsert(s) }
                }
            }
            if (results.isEmpty() && query.isNotBlank()) {
                Text("No match", color = c.hint, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
            }
            selected?.let { s ->
                VariantsBar(
                    repo, s, { onInsert(it); selected = null }, { selected = null },
                    Modifier.align(Alignment.TopCenter),
                )
            }
        }
        QwertyPanel(queryOut, onMath = onClose)
    }
}
