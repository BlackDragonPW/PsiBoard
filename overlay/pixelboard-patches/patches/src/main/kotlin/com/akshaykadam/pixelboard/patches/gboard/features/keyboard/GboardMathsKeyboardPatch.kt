package com.akshaykadam.pixelboard.patches.gboard.features.keyboard

import com.akshaykadam.pixelboard.patches.gboard.shared.isOpcode
import com.akshaykadam.pixelboard.patches.gboard.shared.GboardMethodTarget
import com.akshaykadam.pixelboard.patches.gboard.shared.findMutableMethodOrNull
import com.akshaykadam.pixelboard.patches.gboard.shared.gboardPatchesExtensionCarrierPatch
import com.akshaykadam.pixelboard.patches.gboard.shared.isMethodReference
import com.akshaykadam.pixelboard.patches.shared.Constants.COMPATIBILITY_GBOARD
import com.akshaykadam.pixelboard.patches.shared.addInstructions
import com.akshaykadam.pixelboard.patches.shared.bytecodePatch
import com.akshaykadam.pixelboard.patches.shared.resourcePatch

/*
 * Maths keyboard for Gboard 18.8.3: long-press "." shows the usual punctuation popup PLUS a coloured pi; tapping the pi opens a "maths" keyboard.
 *
 * Rewritten against the real 18.8.3.1022711984 APK. What the first version got wrong:
 *  1. English does not use key 1071 (that is Chinese/ii/khb). It falls to the `else` branch of
 *     xml_0x7f170c0c (and to xml_0x7f170c0d), which merge key 1067 onto slot A08.
 *  2. Phone symbol layouts are layout_0x7f0e0521 (rows D, C, B + bottom row), not 051f (tablet).
 *     The keyboard now reuses the stock symbols definition (xml_0x7f17087d) so the header, bottom
 *     row, ABC key, space and delete keep working.
 *  3. Keys had no template (nothing to press) and no positions. They now use the stock text-key
 *     template (id_0x7f0b2669, from xml_0x7f170ef9) and are mapped to D01-D10, C01-C10, B01-B07.
 *  4. Symbol keyboards are declared both self-closing and with a <merge> child; the declaration is
 *     now inserted BEFORE each one so both forms are covered.
 *  5. ids are declared in values/ids.xml and referenced with @id/ (aapt2 does not create "@+id").
 *
 * Every edit checks its anchor first and is skipped when it is not found.
 */

private const val MATHS_ICON = """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="?android:attr/colorAccent"
        android:pathData="M4,6h16v2.2h-2.6v7.4c0,0.9 0.3,1.2 1.1,1.2c0.3,0 0.7,-0.1 1,-0.2v2.1c-0.5,0.2 -1.2,0.3 -1.9,0.3c-2.1,0 -3.2,-1.1 -3.2,-3.1V8.2h-3.4v9.6h-2.3V8.2H6.6V6z" />
</vector>
"""

// One page: 10 + 10 + 7 slots of the phone symbols grid.
private val GRID_SLOTS = (1..10).map { "D%02d".format(it) } +
    (1..10).map { "C%02d".format(it) } +
    (1..7).map { "B%02d".format(it) }

private val MATHS_SYMBOLS = listOf(
    "π", "∑", "√", "∫", "∂", "∞", "±", "×", "÷", "≠",
    "≤", "≥", "≈", "≡", "∈", "∉", "⊂", "∪", "∩", "∀",
    "∃", "∆", "∇", "θ", "λ", "μ", "σ",
)

private const val SYMBOLS_KEYBOARD = "res/xml/xml_0x7f17087d.xml"
private const val SYMBOL_GRID_INCLUDE = """xml_0x7f170a74"""   // stock symbol grid mapping (B/C/D rows)
private const val POSITIONS_INCLUDE = """xml_0x7f170c42"""      // space / delete / switch positions
private const val TEXT_KEY_TEMPLATES = """xml_0x7f170ef9"""     // defines template id_0x7f0b2669
private const val IME_ACTION_MERGE = """xml_0x7f17066b"""

// English period: key 1067 on slot A08 (phone: c0c `else`, plain: c0d).
// The stock merge is KEPT (punctuation popup stays); ours is added right after it, like the emoji on the comma.
private val DOT_MERGE = Regex(
    """<merge\b(?=[^>]*\bkey_id="@id/id_0x7f0b1067")(?=[^>]*\bview_id="@id/A08")[^>]*(?:/>|>\s*</merge>)"""
)
private const val DOT_EXTRA = """<merge key_id="@id/pixelboard_maths_dot" view_id="@id/A08" />"""
private val DOT_MAPPING_FILES = listOf("res/xml/xml_0x7f170c0c.xml", "res/xml/xml_0x7f170c0d.xml")
private const val LONG_PRESS_FILE = "res/xml/xml_0x7f171231.xml"   // where the emoji long-press keys live
private val SYMBOL_KEYBOARD_FILES = listOf(
    "res/xml/xml_0x7f170204.xml",
    "res/xml/xml_0x7f170205.xml",
    "res/xml/xml_0x7f170206.xml",
    "res/xml/xml_0x7f17020a.xml",
    "res/xml/xml_0x7f170909.xml",
    "res/xml/xml_0x7f17090a.xml",
    "res/xml/xml_0x7f17090b.xml",
    "res/xml/xml_0x7f17090c.xml",
    "res/xml/xml_0x7f17090d.xml",
    "res/xml/xml_0x7f17090e.xml",
    "res/xml/xml_0x7f17090f.xml",
    "res/xml/xml_0x7f170910.xml",
    "res/xml/xml_0x7f170911.xml",
    "res/xml/xml_0x7f170912.xml",
    "res/xml/xml_0x7f170913.xml",
    "res/xml/xml_0x7f170914.xml",
    "res/xml/xml_0x7f170915.xml",
    "res/xml/xml_0x7f170916.xml",
    "res/xml/xml_0x7f170917.xml",
)

private const val DOT_LONG_PRESS_KEY = """
    <softkey id="@id/pixelboard_maths_dot" popup_timing="ON_TOUCH">
      <action data="maths" keycode="SWITCH_KEYBOARD" popup_icon="@drawable/pixelboard_pi_icon" popup_layout="@attr/attr_0x7f04026f" type="LONG_PRESS" />
    </softkey>"""
private val SYMBOL_DECLARATION = Regex("""(?m)^([ \t]*)(<keyboard def="@xml/[^"]+" type="symbol")""")
private val GRID_INCLUDE = Regex("""<include href="@xml/$SYMBOL_GRID_INCLUDE"\s*(/>|>\s*</include>)""")

private fun mathsSoftkeysXml(longPressTarget: String): String {
    val keys = MATHS_SYMBOLS.mapIndexed { i, s ->
        if (i == 0) {
            """      <softkey id="@id/pixelboard_maths_key_$i" press_data="$s" popup_timing="ON_TOUCH">
        <action data="$longPressTarget" keycode="SWITCH_KEYBOARD" popup_icon="@drawable/pixelboard_pi_icon" popup_layout="@attr/attr_0x7f04026f" type="LONG_PRESS" />
      </softkey>"""
        } else {
            """      <softkey id="@id/pixelboard_maths_key_$i" press_data="$s" />"""
        }
    }.joinToString("\n")
    return """<?xml version="1.0" encoding="utf-8"?>
<framework>
  <include href="@xml/$TEXT_KEY_TEMPLATES" />
  <softkeys>
    <softkey_list splitter=" " template_id="@id/id_0x7f0b2669">
$keys
    </softkey_list>
  </softkeys>
</framework>
"""
}

private fun mathsMappingBlock(softkeysResource: String): String {
    val mappings = MATHS_SYMBOLS.indices.joinToString("\n") { i ->
        """          <mapping key_id="@id/pixelboard_maths_key_$i" view_id="@id/${GRID_SLOTS[i]}" />"""
    }
    return """<include href="@xml/$POSITIONS_INCLUDE" />
        <softkeys href="@xml/$softkeysResource" />
        <key_mapping>
$mappings
        </key_mapping>"""
}

private fun declareIds(text: String): String {
    val ids = (listOf("pixelboard_maths_dot") + MATHS_SYMBOLS.indices.map { "pixelboard_maths_key_$it" })
        .joinToString("\n") { """    <item name="$it" type="id" />""" }
    return text.replace("</resources>", "$ids\n</resources>")
}

internal val gboardMathsResourcePatch = resourcePatch(
    description = "Add the maths keyboard and open it from a long-press on the dot key.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    execute {
        val symbols = get(SYMBOLS_KEYBOARD)
        val longPress = get(LONG_PRESS_FILE)
        val dotFiles = DOT_MAPPING_FILES.map { get(it) }
        check(symbols.exists() && longPress.exists() && dotFiles.all { it.exists() }) {
            "Maths keyboard patch could not find the expected Gboard XML resources."
        }

        // Check every anchor before touching anything.
        val symbolsText = symbols.readText()
        val longPressText = longPress.readText()
        val dotTexts = dotFiles.map { it.readText() }
        check(GRID_INCLUDE.findAll(symbolsText).count() == 1) {
            "Maths keyboard patch expected exactly one stock symbol-grid include."
        }
        check(longPressText.contains("<softkeys>")) {
            "Maths keyboard patch could not find the long-press softkeys anchor."
        }
        val unmatchedDotFiles = DOT_MAPPING_FILES.zip(dotTexts).filterNot { (_, text) ->
            DOT_MERGE.containsMatchIn(text)
        }
        check(unmatchedDotFiles.isEmpty()) {
            val details = unmatchedDotFiles.joinToString("; ") { (file, text) ->
                val candidates = text.lineSequence().filter { "1067" in it }.take(3).joinToString(" | ")
                "$file: $candidates"
            }
            "Maths keyboard patch could not find the English dot-key mapping. $details"
        }

        dotFiles.forEachIndexed { i, f ->
            f.writeText(DOT_MERGE.replace(dotTexts[i]) { m -> m.value + "\n" + DOT_EXTRA })
        }
        longPress.writeText(longPressText.replaceFirst("<softkeys>", "<softkeys>$DOT_LONG_PRESS_KEY"))

        // Maths keyboard = the stock symbols keyboard with its symbol grid swapped for ours.
        get("res/xml/pixelboard_maths_keyboard.xml", false)
            .writeText(symbolsText.replace(
                GRID_INCLUDE,
                mathsMappingBlock("pixelboard_maths_softkeys"),
            ))
        get("res/xml/pixelboard_mathpanel_keyboard.xml", false)
            .writeText(symbolsText.replace(
                GRID_INCLUDE,
                mathsMappingBlock("pixelboard_mathpanel_softkeys"),
            ))
        get("res/xml/pixelboard_maths_softkeys.xml", false)
            .writeText(mathsSoftkeysXml("mathpanel"))
        get("res/xml/pixelboard_mathpanel_softkeys.xml", false)
            .writeText(mathsSoftkeysXml("maths"))
        get("res/drawable/pixelboard_pi_icon.xml", false).writeText(MATHS_ICON)

        // Declare the keyboard type next to every symbol keyboard (self-closing or with children).
        val declaration = """<keyboard def="@xml/pixelboard_maths_keyboard" type="maths">""" +
            """<merge def="@xml/$IME_ACTION_MERGE" /></keyboard>"""
        val panelDeclaration = """<keyboard def="@xml/pixelboard_mathpanel_keyboard" type="mathpanel">""" +
            """<merge def="@xml/$IME_ACTION_MERGE" /></keyboard>"""
        val symbolKeyboardFiles = SYMBOL_KEYBOARD_FILES.map { get(it) }
        check(symbolKeyboardFiles.all { it.exists() }) {
            "Maths keyboard patch could not find every symbol-layout XML resource."
        }
        val symbolDeclarationCount = symbolKeyboardFiles.sumOf { file ->
            val text = file.readText()
            val matches = SYMBOL_DECLARATION.findAll(text).count()
            val updated = SYMBOL_DECLARATION.replace(text) { m ->
                "${m.groupValues[1]}$declaration\n${m.groupValues[1]}$panelDeclaration\n" +
                    "${m.groupValues[1]}${m.groupValues[2]}"
            }
            if (updated != text) file.writeText(updated)
            matches
        }
        check(symbolDeclarationCount == 24) {
            "Maths keyboard patch expected 24 symbol-layout declarations, found $symbolDeclarationCount."
        }

        val ids = get("res/values/ids.xml")
        if (ids.exists()) ids.writeText(declareIds(ids.readText()))
        else get("res/values/ids.xml", false)
            .writeText("""<?xml version="1.0" encoding="utf-8"?>""" + "\n<resources>\n</resources>\n".let(::declareIds))
    }
}

private const val KEYBOARD_TYPE_CLASS = "Lqge;"
private val KEYBOARD_TYPE_MAP_FIELD_TYPE = "Lj${'$'}/util/concurrent/ConcurrentHashMap;"

internal val gboardMathsKeyboardTypePatch = bytecodePatch(
    description = "Register the maths keyboard type so that type=\"maths\" resolves.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    dependsOn(gboardMathsResourcePatch)

    execute {
        val typeClass = mutableClassDefByOrNull(KEYBOARD_TYPE_CLASS)
            ?: error("Math keyboard patch could not find Gboard's keyboard type registry.")
        check(typeClass.fields.any { it.name == "l" && it.type == KEYBOARD_TYPE_MAP_FIELD_TYPE }) {
            "Math keyboard patch could not find the keyboard type registry map."
        }
        val initializer = typeClass.methods.firstOrNull { it.name == "<clinit>" }
            ?: error("Math keyboard patch could not find the keyboard type initializer.")
        val instructions = initializer.implementation?.instructions
            ?: error("Math keyboard patch found no keyboard type initializer implementation.")
        val returnIndex = instructions.indexOfLast { it.isOpcode("RETURN_VOID") }
        check(returnIndex >= 0) { "Math keyboard patch found no registry initializer return." }

        initializer.addInstructions(
            returnIndex,
            """
                new-instance v0, $KEYBOARD_TYPE_CLASS
                const-string v1, "maths"
                invoke-direct {v0, v1}, $KEYBOARD_TYPE_CLASS-><init>(Ljava/lang/String;)V
                sget-object v2, $KEYBOARD_TYPE_CLASS->l:$KEYBOARD_TYPE_MAP_FIELD_TYPE
                invoke-interface {v2, v1, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
                new-instance v0, $KEYBOARD_TYPE_CLASS
                const-string v1, "mathpanel"
                invoke-direct {v0, v1}, $KEYBOARD_TYPE_CLASS-><init>(Ljava/lang/String;)V
                sget-object v2, $KEYBOARD_TYPE_CLASS->l:$KEYBOARD_TYPE_MAP_FIELD_TYPE
                invoke-interface {v2, v1, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
            """.trimIndent(),
        )
    }
}

private val mathPanelViewTargets = listOf(
    GboardMethodTarget(
        classType = "Lrfo;",
        name = "gw",
        parameterTypes = listOf("Lqge;", "Lqgi;", "Landroid/view/View;"),
        returnType = "V",
    ),
    GboardMethodTarget(
        classType = "Lrfo;",
        name = "gx",
        parameterTypes = listOf("Lqge;", "Lqgi;", "Landroid/view/View;"),
        returnType = "V",
    ),
)

internal val gboardMathsKeyboardPanelPatch = bytecodePatch(
    description = "Open the categorized math panel when the math-panel keyboard type is selected.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    dependsOn(gboardPatchesExtensionCarrierPatch)

    execute {
        val reference =
            "Lcom/akshaykadam/pixelboard/extension/symbols/GboardMathSymbolsRuntime;" +
                "->onKeyboardTypeView(Ljava/lang/Object;Landroid/view/View;)V"
        for (target in mathPanelViewTargets) {
            val method = findMutableMethodOrNull(target)
                ?: error("Could not find Gboard keyboard view target ${target.reference}.")
            val instructions = method.implementation?.instructions
                ?: error("Gboard keyboard view target ${target.reference} has no implementation.")
            if (instructions.any { it.isMethodReference(reference) }) {
                continue
            }
            method.addInstructions(
                0,
                "invoke-static {p1, p3}, $reference",
            )
        }
    }
}
