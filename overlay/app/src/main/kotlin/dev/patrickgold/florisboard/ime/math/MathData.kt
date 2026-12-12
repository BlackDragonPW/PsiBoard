/*
 * PsiBoard math panel for FlorisBoard. Licensed under the Apache License, Version 2.0 (same as FlorisBoard).
 */

package dev.patrickgold.florisboard.ime.math

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Serializable
data class MathSym(val char: String, val cp: String, val name: String, val block: String, val category: String)

@Serializable
private data class MathSymbolFile(val symbols: List<MathSym>)

/** One entry of search.json: aliases, LaTeX commands, negation flag, category. */
@Serializable
data class MathEntry(
    val a: List<String> = emptyList(),
    val l: List<String> = emptyList(),
    val neg: Boolean = false,
    val c: String = "",
)

object MathTabs {
    const val RECENT = "Recent"
    const val FAVS = "Favourites"
}

/** Loads the bundled symbol database (assets/ime/math). Built once, shared. */
class MathRepository private constructor(ctx: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val byChar: Map<String, MathSym>
    val search: MathSearch
    val latexToChar: Map<String, String>
    val variants: Map<String, List<String>>
    private val byCategory: Map<String, List<String>>
    private val defaultOrder: List<String>

    init {
        fun asset(n: String) = ctx.assets.open("ime/math/$n").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val all = json.decodeFromString<MathSymbolFile>(asset("symbols.json")).symbols
        byChar = all.associateBy { it.char }
        byCategory = all.groupBy { it.category }.mapValues { (_, v) -> v.map { it.char } }
        search = MathSearch.fromJson(asset("search.json"))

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

        defaultOrder = listOf(
            "Greek", "Logic", "Sets", "Relations", "Number theory", "Calculus & analysis", "Algebra",
            "Geometry", "Arrows", "Brackets & delimiters", "Numbers & fractions", "Super/subscripts",
            "Blackboard bold", "Fraktur", "Script", "Bold / italic", "Sans-serif / mono",
            "Accents & marks", "Other",
        ).filter { it in byCategory }
    }

    fun tabs(): List<String> = listOf(MathTabs.RECENT, MathTabs.FAVS) + defaultOrder

    fun symbolsOf(tab: String): List<String> = when (tab) {
        MathTabs.RECENT -> MathStore.recents
        MathTabs.FAVS -> MathStore.favourites
        else -> byCategory[tab] ?: emptyList()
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
        @Volatile private var inst: MathRepository? = null
        fun get(ctx: Context): MathRepository =
            inst ?: synchronized(this) { inst ?: MathRepository(ctx.applicationContext).also { inst = it } }
    }
}

/** Recents and favourites for the math panel, persisted in SharedPreferences. */
object MathStore {
    private var sp: SharedPreferences? = null
    private val json = Json
    private val strList = ListSerializer(String.serializer())

    var recents by mutableStateOf(listOf<String>()); private set
    var favourites by mutableStateOf(listOf<String>()); private set

    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.applicationContext.getSharedPreferences("psiboard_math", Context.MODE_PRIVATE)
        sp = p
        recents = p.getString("recents", null)?.let { runCatching { json.decodeFromString(strList, it) }.getOrNull() } ?: emptyList()
        favourites = p.getString("favs", null)?.let { runCatching { json.decodeFromString(strList, it) }.getOrNull() } ?: emptyList()
    }

    fun addRecent(c: String) {
        recents = (listOf(c) + recents.filter { it != c }).take(48)
        sp?.edit()?.putString("recents", json.encodeToString(strList, recents))?.apply()
    }

    fun toggleFavourite(c: String) {
        favourites = if (c in favourites) favourites - c else favourites + c
        sp?.edit()?.putString("favs", json.encodeToString(strList, favourites))?.apply()
    }
}
