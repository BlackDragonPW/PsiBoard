/**
 * PixelBoard - Gboard Enhancement Mod
 *
 * Licensed under the GNU General Public License v3.0 (GPLv3)
 */
package com.akshaykadam.pixelboard.extension.symbols;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A named group of math symbols (for example "Calculus" or "Number theory"). */
public final class MathSymbolCategory {
    /** One symbol with a human-readable name and extra search keywords. */
    public static final class Entry {
        public final String symbol;
        public final String name;
        public final String keywords;

        public Entry(String symbol, String name, String keywords) {
            this.symbol = symbol;
            this.name = name;
            this.keywords = keywords;
        }

        public boolean matches(String lowerQuery) {
            if (lowerQuery == null || lowerQuery.isEmpty()) {
                return true;
            }
            return symbol.contains(lowerQuery)
                    || name.toLowerCase().contains(lowerQuery)
                    || keywords.toLowerCase().contains(lowerQuery);
        }
    }

    public final String id;
    public final String title;
    private final List<Entry> entries;

    public MathSymbolCategory(String id, String title, List<Entry> entries) {
        this.id = id;
        this.title = title;
        this.entries = Collections.unmodifiableList(new ArrayList<Entry>(entries));
    }

    public List<Entry> entries() {
        return entries;
    }

    public List<Entry> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        if (q.isEmpty()) {
            return entries;
        }
        List<Entry> out = new ArrayList<Entry>();
        for (Entry e : entries) {
            if (e.matches(q)) {
                out.add(e);
            }
        }
        return out;
    }
}
