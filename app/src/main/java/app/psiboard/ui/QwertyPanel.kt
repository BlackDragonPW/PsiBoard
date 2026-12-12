package app.psiboard.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.psiboard.data.Store

/** Long-press a letter for its Greek counterpart (Shift → capital). */
private val GREEK = mapOf(
    'a' to "α", 'b' to "β", 'c' to "χ", 'd' to "δ", 'e' to "ε", 'f' to "φ", 'g' to "γ", 'h' to "η",
    'i' to "ι", 'j' to "ς", 'k' to "κ", 'l' to "λ", 'm' to "μ", 'n' to "ν", 'o' to "ο", 'p' to "π",
    'q' to "θ", 'r' to "ρ", 's' to "σ", 't' to "τ", 'u' to "υ", 'v' to "ϑ", 'w' to "ω", 'x' to "ξ",
    'y' to "ψ", 'z' to "ζ",
)

private val ROWS = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
private val NUM_ROWS = listOf(
    "1234567890".map { it.toString() },
    listOf("+", "−", "×", "÷", "=", "<", ">", "(", ")", "%"),
    listOf("^", "_", "√", "∞", "∑", "∫", "\\", ",", ".", "!"),
)

@Composable
fun QwertyPanel(out: KeyOutput, onMath: () -> Unit, modifier: Modifier = Modifier) {
    var shift by remember { mutableIntStateOf(0) }   // 0 off, 1 once, 2 caps lock
    var numbers by remember { mutableStateOf(false) }
    val h = Store.keyHeight.dp

    fun letter(ch: Char) {
        out.text(if (shift > 0) ch.uppercaseChar().toString() else ch.toString())
        if (shift == 1) shift = 0
    }

    Column(modifier.fillMaxWidth()) {
        if (!numbers) {
            // Row 1
            Row(Modifier.fillMaxWidth().height(h)) {
                ROWS[0].forEach { ch ->
                    val g = GREEK[ch]!!
                    Key(
                        label = if (shift > 0) ch.uppercase() else ch.toString(),
                        hint = if (shift > 0) g.uppercase() else g,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onLongPress = { out.text(if (shift > 0) g.uppercase() else g) },
                    ) { letter(ch) }
                }
            }
            // Row 2
            Row(Modifier.fillMaxWidth().height(h)) {
                Spacer(Modifier.weight(0.5f))
                ROWS[1].forEach { ch ->
                    val g = GREEK[ch]!!
                    Key(
                        label = if (shift > 0) ch.uppercase() else ch.toString(),
                        hint = if (shift > 0) g.uppercase() else g,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onLongPress = { out.text(if (shift > 0) g.uppercase() else g) },
                    ) { letter(ch) }
                }
                Spacer(Modifier.weight(0.5f))
            }
            // Row 3
            Row(Modifier.fillMaxWidth().height(h)) {
                Key(
                    label = if (shift == 2) "⇪" else "⇧", alt = true,
                    modifier = Modifier.weight(1.5f).fillMaxHeight(),
                    onLongPress = { shift = 2 },
                ) { shift = if (shift == 0) 1 else 0 }
                ROWS[2].forEach { ch ->
                    val g = GREEK[ch]!!
                    Key(
                        label = if (shift > 0) ch.uppercase() else ch.toString(),
                        hint = if (shift > 0) g.uppercase() else g,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onLongPress = { out.text(if (shift > 0) g.uppercase() else g) },
                    ) { letter(ch) }
                }
                Key("⌫", alt = true, repeat = true, modifier = Modifier.weight(1.5f).fillMaxHeight()) { out.backspace() }
            }
        } else {
            NUM_ROWS.forEachIndexed { i, row ->
                Row(Modifier.fillMaxWidth().height(h)) {
                    row.forEach { s ->
                        Key(s, fontFamily = MathFont, modifier = Modifier.weight(1f).fillMaxHeight()) { out.text(s) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(h)) {
                Key("'", modifier = Modifier.weight(1f).fillMaxHeight()) { out.text("'") }
                Key("\"", modifier = Modifier.weight(1f).fillMaxHeight()) { out.text("\"") }
                Key(":", modifier = Modifier.weight(1f).fillMaxHeight()) { out.text(":") }
                Key(";", modifier = Modifier.weight(1f).fillMaxHeight()) { out.text(";") }
                Key("[", fontFamily = MathFont, modifier = Modifier.weight(1f).fillMaxHeight()) { out.text("[") }
                Key("]", fontFamily = MathFont, modifier = Modifier.weight(1f).fillMaxHeight()) { out.text("]") }
                Key("{", fontFamily = MathFont, modifier = Modifier.weight(1f).fillMaxHeight()) { out.text("{") }
                Key("}", fontFamily = MathFont, modifier = Modifier.weight(1f).fillMaxHeight()) { out.text("}") }
                Key("⌫", alt = true, repeat = true, modifier = Modifier.weight(2f).fillMaxHeight()) { out.backspace() }
            }
        }
        // Bottom row
        Row(Modifier.fillMaxWidth().height(h)) {
            Key(if (numbers) "ABC" else "?123", alt = true, fontSize = 14, modifier = Modifier.weight(1.4f).fillMaxHeight()) { numbers = !numbers }
            Key("∑", alt = true, fontFamily = MathFont, modifier = Modifier.weight(1.2f).fillMaxHeight()) { onMath() }
            Key("🌐", alt = true, fontSize = 16, modifier = Modifier.weight(1f).fillMaxHeight()) { out.pickKeyboard() }
            Key("space", fontSize = 14, modifier = Modifier.weight(4f).fillMaxHeight()) { out.space() }
            Key(",", modifier = Modifier.weight(1f).fillMaxHeight()) { out.text(",") }
            Key(".", modifier = Modifier.weight(1f).fillMaxHeight()) { out.text(".") }
            Key("⏎", alt = true, modifier = Modifier.weight(1.4f).fillMaxHeight()) { out.enter() }
        }
    }
}
