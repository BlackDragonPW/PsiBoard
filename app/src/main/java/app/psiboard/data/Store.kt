package app.psiboard.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Everything the user can customise. Compose-observable and persisted in SharedPreferences. */
object Store {
    private lateinit var sp: SharedPreferences
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val strList = ListSerializer(String.serializer())
    private val strMap = MapSerializer(String.serializer(), String.serializer())
    private val packMap = MapSerializer(String.serializer(), strList)

    const val DEFAULT_PACK = "My symbols"

    var recents by mutableStateOf(listOf<String>()); private set
    var favourites by mutableStateOf(listOf<String>()); private set
    var hidden by mutableStateOf(setOf<String>()); private set
    var order by mutableStateOf(listOf<String>()); private set
    var packs by mutableStateOf(mapOf<String, List<String>>()); private set
    var shortcuts by mutableStateOf(mapOf<String, String>()); private set
    var theme by mutableStateOf("system"); private set        // system | light | dark | amoled
    var keyHeight by mutableStateOf(48); private set           // dp
    var symbolSize by mutableStateOf(22); private set          // sp
    var haptics by mutableStateOf(true); private set
    var expandOnSpace by mutableStateOf(true); private set

    fun init(ctx: Context) {
        if (::sp.isInitialized) return
        sp = ctx.applicationContext.getSharedPreferences("psiboard", Context.MODE_PRIVATE)
        recents = sp.getString("recents", null)?.let { runCatching { json.decodeFromString(strList, it) }.getOrNull() } ?: emptyList()
        favourites = sp.getString("favs", null)?.let { runCatching { json.decodeFromString(strList, it) }.getOrNull() } ?: emptyList()
        hidden = sp.getStringSet("hidden", emptySet()) ?: emptySet()
        order = sp.getString("order", null)?.let { runCatching { json.decodeFromString(strList, it) }.getOrNull() } ?: emptyList()
        packs = sp.getString("packs", null)?.let { runCatching { json.decodeFromString(packMap, it) }.getOrNull() } ?: emptyMap()
        shortcuts = sp.getString("shortcuts", null)?.let { runCatching { json.decodeFromString(strMap, it) }.getOrNull() } ?: emptyMap()
        theme = sp.getString("theme", "system") ?: "system"
        keyHeight = sp.getInt("keyHeight", 48)
        symbolSize = sp.getInt("symbolSize", 22)
        haptics = sp.getBoolean("haptics", true)
        expandOnSpace = sp.getBoolean("expandOnSpace", true)
    }

    // ---- recents / favourites ------------------------------------------------------------
    fun addRecent(c: String) {
        recents = (listOf(c) + recents.filter { it != c }).take(48)
        sp.edit().putString("recents", json.encodeToString(strList, recents)).apply()
    }
    fun clearRecents() { recents = emptyList(); sp.edit().remove("recents").apply() }

    fun toggleFavourite(c: String) {
        favourites = if (c in favourites) favourites - c else favourites + c
        sp.edit().putString("favs", json.encodeToString(strList, favourites)).apply()
    }

    // ---- categories ----------------------------------------------------------------------
    fun setHidden(cat: String, hide: Boolean) {
        hidden = if (hide) hidden + cat else hidden - cat
        sp.edit().putStringSet("hidden", hidden).apply()
    }
    @JvmName("applyOrder") fun setOrder(list: List<String>) {
        order = list
        sp.edit().putString("order", json.encodeToString(strList, order)).apply()
    }

    // ---- packs ---------------------------------------------------------------------------
    private fun savePacks() = sp.edit().putString("packs", json.encodeToString(packMap, packs)).apply()
    fun createPack(name: String) {
        if (name.isBlank() || name in packs) return
        packs = packs + (name to emptyList()); savePacks()
    }
    fun deletePack(name: String) { packs = packs - name; savePacks() }
    fun togglePackMember(pack: String, c: String) {
        val cur = packs[pack] ?: emptyList()
        packs = packs + (pack to (if (c in cur) cur - c else cur + c)); savePacks()
    }

    // ---- text shortcuts (\myalias -> symbol) -------------------------------------------
    fun addShortcut(trigger: String, symbol: String) {
        val t = if (trigger.startsWith("\\")) trigger else "\\$trigger"
        if (t.length < 2 || symbol.isEmpty()) return
        shortcuts = shortcuts + (t to symbol)
        sp.edit().putString("shortcuts", json.encodeToString(strMap, shortcuts)).apply()
    }
    fun removeShortcut(trigger: String) {
        shortcuts = shortcuts - trigger
        sp.edit().putString("shortcuts", json.encodeToString(strMap, shortcuts)).apply()
    }

    // ---- appearance ----------------------------------------------------------------------
    @JvmName("applyTheme") fun setTheme(v: String) { theme = v; sp.edit().putString("theme", v).apply() }
    @JvmName("applyKeyHeight") fun setKeyHeight(v: Int) { keyHeight = v; sp.edit().putInt("keyHeight", v).apply() }
    @JvmName("applySymbolSize") fun setSymbolSize(v: Int) { symbolSize = v; sp.edit().putInt("symbolSize", v).apply() }
    @JvmName("applyHaptics") fun setHaptics(v: Boolean) { haptics = v; sp.edit().putBoolean("haptics", v).apply() }
    @JvmName("applyExpandOnSpace") fun setExpandOnSpace(v: Boolean) { expandOnSpace = v; sp.edit().putBoolean("expandOnSpace", v).apply() }

    // ---- import / export (shareable symbol packs) ----------------------------------------
    @Serializable
    private data class PackFile(
        val format: String = "psiboard-pack",
        val version: Int = 1,
        val packs: Map<String, List<String>> = emptyMap(),
        val shortcuts: Map<String, String> = emptyMap(),
        val favourites: List<String> = emptyList(),
    )

    fun exportJson(): String =
        json.encodeToString(PackFile.serializer(), PackFile(packs = packs, shortcuts = shortcuts, favourites = favourites))

    /** Merges a pack file into the current setup. Returns false if the file isn't a PsiBoard pack. */
    fun importJson(text: String): Boolean {
        val f = runCatching { json.decodeFromString(PackFile.serializer(), text) }.getOrNull() ?: return false
        if (f.format != "psiboard-pack") return false
        f.packs.forEach { (name, chars) ->
            val merged = ((packs[name] ?: emptyList()) + chars).distinct()
            packs = packs + (name to merged)
        }
        savePacks()
        f.shortcuts.forEach { (k, v) -> addShortcut(k, v) }
        favourites = (favourites + f.favourites).distinct()
        sp.edit().putString("favs", json.encodeToString(strList, favourites)).apply()
        return true
    }
}
