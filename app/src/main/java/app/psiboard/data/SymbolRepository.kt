package app.psiboard.data

import android.content.Context
import app.psiboard.search.SymbolSearch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Serializable
data class Sym(val char: String, val cp: String, val name: String, val block: String, val category: String)

@Serializable
private data class SymbolFile(val symbols: List<Sym>)

/** Pseudo-tabs that aren't Unicode categories. */
object Tabs {
    const val RECENT = "Recent"
    const val FAVS = "Favourites"
    const val PACK_PREFIX = "★ "
}

class SymbolRepository private constructor(ctx: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val all: List<Sym>
    val byChar: Map<String, Sym>
    val search: SymbolSearch
    /** `\alpha` -> α (every LaTeX command in the index). */
    val latexToChar: Map<String, String>
    /** symbol -> its related symbols (negations, siblings, styled alphabets, ...). */
    val variants: Map<String, List<String>>
    private val byCategory: Map<String, List<Sym>>

    init {
        fun asset(n: String) = ctx.assets.open(n).bufferedReader(Charsets.UTF_8).use { it.readText() }
        all = json.decodeFromString<SymbolFile>(asset("psiboard_symbols.json")).symbols
        byChar = all.associateBy { it.char }
        byCategory = all.groupBy { it.category }
        search = SymbolSearch.fromJson(asset("psiboard_search.json"))

        val l2c = HashMap<String, String>()
        for ((ch, e) in search.index) for (l in e.l) l2c.putIfAbsent(l, ch)
        latexToChar = l2c

        val groups = json.decodeFromString(ListSerializer(ListSerializer(String.serializer())), asset("variants.json"))
        val v = HashMap<String, MutableList<String>>()
        for (g in groups) for (c in g) {
            val l = v.getOrPut(c) { mutableListOf() }
            for (o in g) if (o != c && o !in l) l += o
        }
        variants = v
    }

    /** Built-in category names in a sensible default order. */
    val defaultOrder: List<String> = listOf(
        "Greek", "Logic", "Sets", "Relations", "Number theory", "Calculus & analysis", "Algebra",
        "Geometry", "Arrows", "Brackets & delimiters", "Numbers & fractions", "Super/subscripts",
        "Blackboard bold", "Fraktur", "Script", "Bold / italic", "Sans-serif / mono",
        "Accents & marks", "Other"
    ).filter { it in byCategory }

    /** All category names (built-in + user packs), honouring user order, regardless of hidden state. */
    fun allCategoryNames(): List<String> {
        val builtin = defaultOrder
        val ordered = Store.order.filter { it in builtin } + builtin.filter { it !in Store.order }
        return ordered + Store.packs.keys.map { Tabs.PACK_PREFIX + it }
    }

    /** Tabs to show in the keyboard. */
    fun visibleTabs(): List<String> =
        listOf(Tabs.RECENT, Tabs.FAVS) + allCategoryNames().filter { it !in Store.hidden }

    fun symbolsOf(tab: String): List<String> = when {
        tab == Tabs.RECENT -> Store.recents
        tab == Tabs.FAVS -> Store.favourites
        tab.startsWith(Tabs.PACK_PREFIX) -> Store.packs[tab.removePrefix(Tabs.PACK_PREFIX)] ?: emptyList()
        else -> byCategory[tab]?.map { it.char } ?: emptyList()
    }

    fun describe(c: String): String {
        val s = byChar[c]
        val tex = search.index[c]?.l?.firstOrNull()
        return buildString {
            append(s?.name ?: "")
            if (s != null) append("  ${s.cp}")
            if (tex != null) append("  $tex")
        }
    }

    companion object {
        @Volatile private var inst: SymbolRepository? = null
        fun get(ctx: Context): SymbolRepository =
            inst ?: synchronized(this) { inst ?: SymbolRepository(ctx.applicationContext).also { inst = it } }
    }
}
