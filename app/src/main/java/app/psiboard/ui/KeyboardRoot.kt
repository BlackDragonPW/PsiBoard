package app.psiboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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

private enum class Mode { LETTERS, MATH, SEARCH }

@Composable
fun KeyboardRoot(repo: SymbolRepository, out: KeyOutput) {
    val c = psiColors()
    var mode by remember { mutableStateOf(Mode.LETTERS) }
    var query by remember { mutableStateOf("") }

    fun insert(s: String) { out.text(s); Store.addRecent(s) }

    Column(Modifier.fillMaxWidth().background(c.bg).navigationBarsPadding()) {
        SmartBar(
            onSearch = { mode = Mode.SEARCH },
            onSettings = { out.openSettings() },
            onInsert = ::insert,
        )
        when (mode) {
            Mode.LETTERS -> QwertyPanel(out, onMath = { mode = Mode.MATH })
            Mode.MATH -> MathPanel(
                repo, out, onInsert = ::insert,
                onBackToLetters = { mode = Mode.LETTERS },
                onSearch = { mode = Mode.SEARCH },
            )
            Mode.SEARCH -> SearchPanel(
                repo, query, onQuery = { query = it }, onInsert = ::insert,
                onClose = { mode = Mode.MATH; query = "" },
            )
        }
    }
}

/** Top strip: search button, quick access to favourites then recents, settings. */
@Composable
private fun SmartBar(onSearch: () -> Unit, onSettings: () -> Unit, onInsert: (String) -> Unit) {
    val c = psiColors()
    val quick = (Store.favourites + Store.recents).distinct().take(40)
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("🔍", fontSize = 16.sp, modifier = Modifier.clickable { onSearch() }.padding(horizontal = 12.dp, vertical = 8.dp))
        LazyRow(Modifier.weight(1f)) {
            if (quick.isEmpty()) item {
                Text("PsiBoard — tap ∑ for symbols, long-press a letter for Greek",
                    color = c.hint, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp))
            }
            items(quick) { s ->
                Text(
                    s, color = c.text, fontSize = 20.sp, fontFamily = MathFont,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onInsert(s) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Text("⚙", color = c.hint, fontSize = 18.sp, modifier = Modifier.clickable { onSettings() }.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}
