package app.psiboard.settings

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.psiboard.data.Store
import app.psiboard.data.SymbolRepository

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        val repo = SymbolRepository.get(this)
        setContent { MaterialTheme { Surface { SettingsScreen(repo) } } }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun SettingsScreen(repo: SymbolRepository) {
    val ctx = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var testText by remember { mutableStateOf("") }
    var packName by remember { mutableStateOf("") }
    var scTrigger by remember { mutableStateOf("") }
    var scSymbol by remember { mutableStateOf("") }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val text = runCatching { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
        message = if (text != null && Store.importJson(text)) "Pack imported" else "Not a PsiBoard pack file"
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { ctx.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(Store.exportJson()) } }
        message = "Exported"
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp).statusBarsPadding()) {
        item {
            Text("PsiBoard", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 16.dp))
            Text("${repo.all.size} math symbols · ${repo.latexToChar.size} LaTeX commands",
                style = MaterialTheme.typography.bodySmall)
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp)) }
        }

        item {
            Section("1 · Set up") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { ctx.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }) { Text("Enable") }
                    OutlinedButton(onClick = {
                        (ctx.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
                    }) { Text("Switch to PsiBoard") }
                }
                OutlinedTextField(testText, { testText = it }, label = { Text("Try it here") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }

        item {
            Section("Appearance") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("system", "light", "dark", "amoled").forEach { t ->
                        FilterChip(selected = Store.theme == t, onClick = { Store.setTheme(t) }, label = { Text(t) })
                    }
                }
                Text("Key height: ${Store.keyHeight} dp")
                Slider(Store.keyHeight.toFloat(), { Store.setKeyHeight(it.toInt()) }, valueRange = 36f..64f)
                Text("Symbol size: ${Store.symbolSize} sp")
                Slider(Store.symbolSize.toFloat(), { Store.setSymbolSize(it.toInt()) }, valueRange = 16f..34f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Haptic feedback", Modifier.weight(1f))
                    Switch(Store.haptics, { Store.setHaptics(it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Expand \\alpha␣ → α on space", Modifier.weight(1f))
                    Switch(Store.expandOnSpace, { Store.setExpandOnSpace(it) })
                }
            }
        }

        item { Section("Categories (order & visibility)") {} }
        val cats = repo.allCategoryNames()
        items(cats) { cat ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(cat !in Store.hidden, { Store.setHidden(cat, !it) })
                Text(cat, Modifier.weight(1f).padding(start = 12.dp))
                val i = cats.indexOf(cat)
                TextButton(enabled = i > 0, onClick = { Store.setOrder(cats.toMutableList().also { l -> l.add(i - 1, l.removeAt(i)) }) }) { Text("▲") }
                TextButton(enabled = i < cats.lastIndex, onClick = { Store.setOrder(cats.toMutableList().also { l -> l.add(i + 1, l.removeAt(i)) }) }) { Text("▼") }
            }
        }

        item {
            Section("Symbol packs") {
                Text("Long-press a symbol on the keyboard and tap ＋ to add it to “${Store.DEFAULT_PACK}”.",
                    style = MaterialTheme.typography.bodySmall)
                Store.packs.forEach { (name, syms) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$name  (${syms.size})", Modifier.weight(1f))
                        TextButton(onClick = { Store.deletePack(name) }) { Text("Delete") }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(packName, { packName = it }, label = { Text("New pack name") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { Store.createPack(packName.trim()); packName = "" }) { Text("Create") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "*/*")) }) { Text("Import pack") }
                    OutlinedButton(onClick = { exporter.launch("psiboard-pack.json") }) { Text("Export all") }
                }
            }
        }

        item {
            Section("Text shortcuts") {
                Text("Type the trigger then space. Built-in: every LaTeX command (\\alpha, \\nmid, \\mathbb…).",
                    style = MaterialTheme.typography.bodySmall)
                Store.shortcuts.forEach { (k, v) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$k  →  $v", Modifier.weight(1f))
                        TextButton(onClick = { Store.removeShortcut(k) }) { Text("Remove") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(scTrigger, { scTrigger = it }, label = { Text("\\trigger") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(scSymbol, { scSymbol = it }, label = { Text("text") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { Store.addShortcut(scTrigger.trim(), scSymbol); scTrigger = ""; scSymbol = "" }) { Text("Add") }
                }
            }
        }

        item {
            Section("Data") {
                OutlinedButton(onClick = { Store.clearRecents(); message = "Recents cleared" }) { Text("Clear recent symbols") }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
