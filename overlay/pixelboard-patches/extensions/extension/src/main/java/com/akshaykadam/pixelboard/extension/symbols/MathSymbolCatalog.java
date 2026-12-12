/**
 * PixelBoard - Gboard Enhancement Mod
 *
 * Licensed under the GNU General Public License v3.0 (GPLv3)
 */
package com.akshaykadam.pixelboard.extension.symbols;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * All math symbol categories: a curated, topic-based set (number theory, calculus, ...)
 * followed by every assigned code point of Unicode's math-related blocks, so nothing is missing.
 */
public final class MathSymbolCatalog {
    private static final int[][] UNICODE_BLOCKS = {
        // start, end(inclusive)
        {0x2200, 0x22FF},   // Mathematical Operators
        {0x2A00, 0x2AFF},   // Supplemental Mathematical Operators
        {0x27C0, 0x27EF},   // Miscellaneous Mathematical Symbols-A
        {0x2980, 0x29FF},   // Miscellaneous Mathematical Symbols-B
        {0x2190, 0x21FF},   // Arrows
        {0x27F0, 0x27FF},   // Supplemental Arrows-A
        {0x2900, 0x297F},   // Supplemental Arrows-B
        {0x2100, 0x214F},   // Letterlike Symbols
        {0x2150, 0x218F},   // Number Forms
        {0x2070, 0x209F},   // Superscripts and Subscripts
        {0x25A0, 0x25FF},   // Geometric Shapes
        {0x1D400, 0x1D7FF}, // Mathematical Alphanumeric Symbols
    };
    private static final String[][] UNICODE_BLOCK_META = {
        {"u_operators", "Unicode: Math Operators"},
        {"u_suppl_operators", "Unicode: Suppl. Operators"},
        {"u_misc_a", "Unicode: Misc Math A"},
        {"u_misc_b", "Unicode: Misc Math B"},
        {"u_arrows", "Unicode: Arrows"},
        {"u_suppl_arrows_a", "Unicode: Arrows A"},
        {"u_suppl_arrows_b", "Unicode: Arrows B"},
        {"u_letterlike", "Unicode: Letterlike"},
        {"u_number_forms", "Unicode: Number Forms"},
        {"u_sup_sub", "Unicode: Super/Subscripts"},
        {"u_shapes", "Unicode: Geometric Shapes"},
        {"u_alphanumeric", "Unicode: Math Alphanumeric"},
    };

    private static volatile List<MathSymbolCategory> cached;
    private static volatile Map<String, String> names;

    private MathSymbolCatalog() {
    }

    public static List<MathSymbolCategory> categories() {
        List<MathSymbolCategory> local = cached;
        if (local == null) {
            synchronized (MathSymbolCatalog.class) {
                local = cached;
                if (local == null) {
                    local = build();
                    cached = local;
                }
            }
        }
        return local;
    }

    public static MathSymbolCategory byId(String id) {
        for (MathSymbolCategory c : categories()) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        return null;
    }

    /** Human-readable name for a symbol, or the symbol itself if unknown. */
    public static String nameOf(String symbol) {
        Map<String, String> local = names;
        if (local == null) {
            local = new java.util.HashMap<String, String>();
            for (MathSymbolCategory c : categories()) {
                for (MathSymbolCategory.Entry e : c.entries()) {
                    if (!local.containsKey(e.symbol)) {
                        local.put(e.symbol, e.name);
                    }
                }
            }
            names = local;
        }
        String name = local.get(symbol);
        return name == null ? symbol : name;
    }

    /** Searches every category; the first occurrence of each symbol wins. */
    public static List<MathSymbolCategory.Entry> searchAll(String query) {
        Map<String, MathSymbolCategory.Entry> seen =
                new LinkedHashMap<String, MathSymbolCategory.Entry>();
        for (MathSymbolCategory c : categories()) {
            for (MathSymbolCategory.Entry e : c.search(query)) {
                if (!seen.containsKey(e.symbol)) {
                    seen.put(e.symbol, e);
                }
            }
        }
        return new ArrayList<MathSymbolCategory.Entry>(seen.values());
    }

    private static List<MathSymbolCategory> build() {
        List<MathSymbolCategory> out = new ArrayList<MathSymbolCategory>();
        out.addAll(parseCurated(MathSymbolData.DATA));
        for (int i = 0; i < UNICODE_BLOCKS.length; i++) {
            out.add(unicodeBlock(UNICODE_BLOCK_META[i][0], UNICODE_BLOCK_META[i][1],
                    UNICODE_BLOCKS[i][0], UNICODE_BLOCKS[i][1]));
        }
        return Collections.unmodifiableList(out);
    }

    static List<MathSymbolCategory> parseCurated(String data) {
        List<MathSymbolCategory> result = new ArrayList<MathSymbolCategory>();
        String id = null;
        String title = null;
        Map<String, MathSymbolCategory.Entry> entries =
                new LinkedHashMap<String, MathSymbolCategory.Entry>();
        for (String line : data.split("\n")) {
            if (line.isEmpty()) {
                continue;
            }
            if (line.charAt(0) == '#') {
                if (id != null) {
                    result.add(new MathSymbolCategory(id, title,
                            new ArrayList<MathSymbolCategory.Entry>(entries.values())));
                }
                int bar = line.indexOf('|');
                id = line.substring(1, bar);
                title = line.substring(bar + 1);
                entries.clear();
                continue;
            }
            // symbol|name|keywords; the symbol itself may contain '|' (e.g. |z|), so parse
            // from the right.
            int last = line.lastIndexOf('|');
            int prev = line.lastIndexOf('|', last - 1);
            if (last <= 0 || prev <= 0) {
                continue;
            }
            String symbol = line.substring(0, prev);
            String name = line.substring(prev + 1, last);
            String keywords = line.substring(last + 1);
            if (!entries.containsKey(symbol)) {
                entries.put(symbol, new MathSymbolCategory.Entry(symbol, name, keywords));
            }
        }
        if (id != null) {
            result.add(new MathSymbolCategory(id, title,
                    new ArrayList<MathSymbolCategory.Entry>(entries.values())));
        }
        return result;
    }

    private static MathSymbolCategory unicodeBlock(String id, String title, int start, int end) {
        List<MathSymbolCategory.Entry> list = new ArrayList<MathSymbolCategory.Entry>();
        for (int cp = start; cp <= end; cp++) {
            if (!Character.isDefined(cp) || Character.isISOControl(cp)) {
                continue;
            }
            String name = null;
            try {
                name = Character.getName(cp);
            } catch (Throwable ignored) {
                // Some runtimes lack code point names; fall back to the hex value.
            }
            if (name == null) {
                name = String.format("U+%04X", cp);
            }
            String lower = name.toLowerCase();
            list.add(new MathSymbolCategory.Entry(new String(Character.toChars(cp)), lower,
                    String.format("u+%04x", cp)));
        }
        return new MathSymbolCategory(id, title, list);
    }
}
