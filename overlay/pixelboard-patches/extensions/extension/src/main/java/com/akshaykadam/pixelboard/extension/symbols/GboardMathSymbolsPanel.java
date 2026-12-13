/**
 * PixelBoard - Gboard Enhancement Mod
 *
 * Licensed under the GNU General Public License v3.0 (GPLv3)
 */
package com.akshaykadam.pixelboard.extension.symbols;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * A keyboard-sized panel listing math symbols by category (Number Theory, Calculus, ...).
 *
 * <p>The panel never talks to Gboard directly. The host passes an {@link Inserter} that commits
 * text to the focused field, which keeps this class independent of Gboard's obfuscated
 * internals.</p>
 */
public final class GboardMathSymbolsPanel extends LinearLayout {
    public static final String RECENTS_ID = "__recents__";
    private static final String LATEX_SNIPPETS_ID = "__latex_snippets__";
    /** Glyph of the keyboard's entry key (the math counterpart of the smiley for emoji). */
    public static final String ENTRY_SYMBOL = "\u03C0";
    private static final int COLUMNS = 8;

    /** Callbacks the host keyboard implements. */
    public interface Inserter {
        /** Insert text at the cursor (InputConnection.commitText). */
        void insert(String text);

        /** Delete one character before the cursor. */
        void backspace();

        /** Leave the panel and return to the letter keyboard. */
        void close();
    }

    private final Inserter inserter;
    private final List<MathSymbolCategory> categories;
    private final LinearLayout tabStrip;
    private final LinearLayout gridHolder;
    private final ScrollView gridScroll;
    private final List<TextView> tabViews = new ArrayList<TextView>();
    private final List<String> tabIds = new ArrayList<String>();
    private final int fg;
    private final int bg;
    private final int accent;
    private final boolean latexMode;
    private String selectedId;

    /**
     * Gboard's keys are drawn in Google Sans Text (system family "google-sans-text"). Typeface.create
     * falls back to the default sans if the family is missing, so this never throws.
     * Math glyphs that Google Sans lacks fall back to the system math font automatically.
     */
    static Typeface symbolTypeface(int style) {
        return Typeface.create("google-sans-text", style);
    }

    public GboardMathSymbolsPanel(Context context, Inserter inserter, int keyboardBg,
            int foreground, int accent) {
        super(context);
        this.inserter = inserter;
        this.categories = MathSymbolCatalog.categories();
        this.bg = keyboardBg;
        this.fg = foreground;
        this.accent = accent;
        this.latexMode = GboardMathSymbolsSettings.isLatexMode(context);
        setOrientation(VERTICAL);
        setBackgroundColor(keyboardBg);

        // Top bar: [ABC] [category tabs ...] [backspace]
        LinearLayout bar = new LinearLayout(context);
        bar.setOrientation(HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(actionKey(context, "ABC", new OnClickListener() {
            @Override
            public void onClick(View v) {
                GboardMathSymbolsPanel.this.inserter.close();
            }
        }), new LayoutParams(dp(56), dp(40)));

        HorizontalScrollView tabScroll = new HorizontalScrollView(context);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabStrip = new LinearLayout(context);
        tabStrip.setOrientation(HORIZONTAL);
        tabScroll.addView(tabStrip);
        bar.addView(tabScroll, new LayoutParams(0, dp(40), 1f));

        TextView back = actionKey(context, "\u232B", new OnClickListener() {
            @Override
            public void onClick(View v) {
                GboardMathSymbolsPanel.this.inserter.backspace();
            }
        });
        bar.addView(back, new LayoutParams(dp(56), dp(40)));
        addView(bar, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));

        gridScroll = new ScrollView(context);
        gridHolder = new LinearLayout(context);
        gridHolder.setOrientation(VERTICAL);
        gridScroll.addView(gridHolder);
        addView(gridScroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        addTab(context, RECENTS_ID, "\uD83D\uDD52");
        for (MathSymbolCategory c : categories) {
            addTab(context, c.id, c.title);
        }
        if (latexMode) {
            addTab(context, LATEX_SNIPPETS_ID, "LaTeX");
        }
        String last = GboardMathSymbolsSettings.lastCategory(context);
        select(findTab(last) >= 0 ? last : categories.get(0).id);
    }

    private void addTab(final Context context, final String id, String label) {
        TextView tab = new TextView(context);
        tab.setText(label);
        tab.setTextColor(fg);
        tab.setTextSize(13f);
        tab.setTypeface(symbolTypeface(Typeface.NORMAL));
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(dp(12), 0, dp(12), 0);
        tab.setSingleLine(true);
        tab.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                select(id);
            }
        });
        tabViews.add(tab);
        tabIds.add(id);
        tabStrip.addView(tab, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)));
    }

    private int findTab(String id) {
        return tabIds.indexOf(id);
    }

    public void select(String id) {
        int index = findTab(id);
        if (index < 0) {
            return;
        }
        selectedId = id;
        for (int i = 0; i < tabViews.size(); i++) {
            TextView t = tabViews.get(i);
            boolean on = i == index;
            t.setTypeface(symbolTypeface(on ? Typeface.BOLD : Typeface.NORMAL));
            t.setTextColor(on ? accent : fg);
        }
        if (!RECENTS_ID.equals(id)) {
            GboardMathSymbolsSettings.saveLastCategory(getContext(), id);
        }
        showSymbols(symbolsFor(id));
        gridScroll.scrollTo(0, 0);
    }

    public String selectedCategoryId() {
        return selectedId;
    }

    private List<SymbolKey> symbolsFor(String id) {
        List<SymbolKey> out = new ArrayList<SymbolKey>();
        if (LATEX_SNIPPETS_ID.equals(id)) {
            for (LatexSymbolCatalog.Snippet snippet : LatexSymbolCatalog.snippets()) {
                out.add(new SymbolKey(snippet.label, snippet.text, null));
            }
            return out;
        }
        if (RECENTS_ID.equals(id)) {
            for (String symbol : GboardMathSymbolsSettings.readRecents(getContext())) {
                out.add(symbolKey(symbol));
            }
            return out;
        }
        MathSymbolCategory category = MathSymbolCatalog.byId(id);
        if (category != null) {
            for (MathSymbolCategory.Entry e : category.entries()) {
                out.add(symbolKey(e.symbol));
            }
        }
        return out;
    }

    private SymbolKey symbolKey(String symbol) {
        String output = latexMode ? LatexSymbolCatalog.commandFor(symbol) : symbol;
        String label = latexMode ? output.trim() : symbol;
        return new SymbolKey(label, output, symbol);
    }

    private void showSymbols(List<SymbolKey> symbols) {
        gridHolder.removeAllViews();
        Context context = getContext();
        if (symbols.isEmpty()) {
            TextView empty = new TextView(context);
            empty.setText("Symbols you use will show up here.");
            empty.setTypeface(symbolTypeface(Typeface.NORMAL));
            empty.setTextColor(fg);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(24), dp(16), dp(24));
            gridHolder.addView(empty);
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < symbols.size(); i++) {
            if (i % COLUMNS == 0) {
                row = new LinearLayout(context);
                row.setOrientation(HORIZONTAL);
                gridHolder.addView(row, new LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
            }
            row.addView(symbolKey(context, symbols.get(i)),
                    new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
        // Pad the last row so cells keep their width.
        int remainder = symbols.size() % COLUMNS;
        if (remainder != 0 && row != null) {
            for (int i = remainder; i < COLUMNS; i++) {
                row.addView(new View(context),
                        new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            }
        }
    }

    private TextView symbolKey(Context context, final SymbolKey symbol) {
        TextView key = new TextView(context);
        key.setText(symbol.label);
        key.setTextColor(fg);
        key.setTextSize(symbol.label.length() > 3 ? 14f : 20f);
        key.setTypeface(symbolTypeface(Typeface.NORMAL));
        key.setGravity(Gravity.CENTER);
        key.setSingleLine(true);
        key.setContentDescription(symbol.recentValue == null || latexMode
                ? symbol.label : MathSymbolCatalog.nameOf(symbol.recentValue));
        key.setBackground(rounded(Color.TRANSPARENT));
        key.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                inserter.insert(symbol.text);
                if (symbol.recentValue != null) {
                    GboardMathSymbolsSettings.recordRecent(getContext(), symbol.recentValue);
                }
            }
        });
        return key;
    }

    private TextView actionKey(Context context, String label, OnClickListener click) {
        TextView key = new TextView(context);
        key.setText(label);
        key.setTextColor(fg);
        key.setTextSize(15f);
        key.setTypeface(symbolTypeface(Typeface.BOLD));
        key.setGravity(Gravity.CENTER);
        key.setBackground(rounded(blend(bg, fg, 0.12f)));
        key.setOnClickListener(click);
        return key;
    }

    private GradientDrawable rounded(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(10));
        return d;
    }

    private static int blend(int from, int to, float ratio) {
        float inv = 1f - ratio;
        return Color.rgb(
                (int) (Color.red(from) * inv + Color.red(to) * ratio),
                (int) (Color.green(from) * inv + Color.green(to) * ratio),
                (int) (Color.blue(from) * inv + Color.blue(to) * ratio));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class SymbolKey {
        final String label;
        final String text;
        final String recentValue;

        SymbolKey(String label, String text, String recentValue) {
            this.label = label;
            this.text = text;
            this.recentValue = recentValue;
        }
    }
}
