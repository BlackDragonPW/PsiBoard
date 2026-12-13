/**
 * PixelBoard - Gboard Enhancement Mod
 *
 * Licensed under the GNU General Public License v3.0 (GPLv3)
 */
package com.akshaykadam.pixelboard.extension.symbols;

import android.content.Context;
import android.content.SharedPreferences;

import com.akshaykadam.pixelboard.extension.settings.GboardPatchesSettings;

import java.util.ArrayList;
import java.util.List;

/** Preferences for the Math Symbols panel: on/off toggle and recently used symbols. */
public final class GboardMathSymbolsSettings {
    public static final String PREF_KEY_ENABLED = "math_symbols_enabled";
    public static final boolean DEFAULT_ENABLED = true;
    public static final String PREF_KEY_LATEX_MODE = "math_symbols_latex_mode";
    public static final boolean DEFAULT_LATEX_MODE = false;
    public static final String PREF_KEY_RECENTS = "math_symbols_recents";
    public static final String PREF_KEY_LAST_CATEGORY = "math_symbols_last_category";
    public static final int MAX_RECENTS = 40;
    /** Unit separator; cannot appear in any symbol. */
    static final char RECENTS_SEPARATOR = '\u001F';

    private GboardMathSymbolsSettings() {
    }

    public static boolean isEnabled(Context context) {
        if (context == null) {
            return DEFAULT_ENABLED;
        }
        try {
            return preferences(context).getBoolean(PREF_KEY_ENABLED, DEFAULT_ENABLED);
        } catch (Throwable t) {
            return DEFAULT_ENABLED;
        }
    }

    public static boolean setEnabled(Context context, boolean enabled) {
        return preferences(context).edit().putBoolean(PREF_KEY_ENABLED, enabled).commit();
    }

    public static boolean isLatexMode(Context context) {
        if (context == null) {
            return DEFAULT_LATEX_MODE;
        }
        try {
            return preferences(context).getBoolean(PREF_KEY_LATEX_MODE, DEFAULT_LATEX_MODE);
        } catch (Throwable t) {
            return DEFAULT_LATEX_MODE;
        }
    }

    public static boolean setLatexMode(Context context, boolean enabled) {
        return preferences(context).edit().putBoolean(PREF_KEY_LATEX_MODE, enabled).commit();
    }

    public static List<String> readRecents(Context context) {
        try {
            return decodeRecents(preferences(context).getString(PREF_KEY_RECENTS, ""));
        } catch (Throwable t) {
            return new ArrayList<String>();
        }
    }

    public static void recordRecent(Context context, String symbol) {
        try {
            SharedPreferences prefs = preferences(context);
            List<String> updated =
                    promote(decodeRecents(prefs.getString(PREF_KEY_RECENTS, "")), symbol);
            prefs.edit().putString(PREF_KEY_RECENTS, encodeRecents(updated)).apply();
        } catch (Throwable ignored) {
            // Recents are a convenience only.
        }
    }

    public static String lastCategory(Context context) {
        try {
            return preferences(context).getString(PREF_KEY_LAST_CATEGORY, "basic");
        } catch (Throwable t) {
            return "basic";
        }
    }

    public static void saveLastCategory(Context context, String id) {
        try {
            preferences(context).edit().putString(PREF_KEY_LAST_CATEGORY, id).apply();
        } catch (Throwable ignored) {
            // Convenience only.
        }
    }

    // ---- pure helpers (unit-testable without Android) ----

    static List<String> promote(List<String> current, String symbol) {
        List<String> out = new ArrayList<String>(current);
        out.remove(symbol);
        out.add(0, symbol);
        while (out.size() > MAX_RECENTS) {
            out.remove(out.size() - 1);
        }
        return out;
    }

    static String encodeRecents(List<String> recents) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < recents.size(); i++) {
            if (i > 0) {
                sb.append(RECENTS_SEPARATOR);
            }
            sb.append(recents.get(i));
        }
        return sb.toString();
    }

    static List<String> decodeRecents(String raw) {
        List<String> out = new ArrayList<String>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String part : raw.split(String.valueOf(RECENTS_SEPARATOR))) {
            if (!part.isEmpty()) {
                out.add(part);
            }
        }
        return out;
    }

    private static SharedPreferences preferences(Context context) {
        return GboardPatchesSettings.preferences(context);
    }
}
