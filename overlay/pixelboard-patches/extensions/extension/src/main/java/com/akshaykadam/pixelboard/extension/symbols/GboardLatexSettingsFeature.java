/**
 * PixelBoard - Gboard Enhancement Mod
 *
 * Licensed under the GNU General Public License v3.0 (GPLv3)
 */
package com.akshaykadam.pixelboard.extension.symbols;

import android.content.Context;

import java.util.Collections;

import com.akshaykadam.pixelboard.extension.settings.GboardPatchesSettingsContract;

/** Settings screen for choosing Unicode or LaTeX output in the math-symbol panel. */
public final class GboardLatexSettingsFeature
        implements GboardPatchesSettingsContract.Feature {
    private static final String TITLE = "LaTeX mode";
    private static final String SUMMARY =
            "Long-press π on the math keyboard to open the panel. This toggle switches its symbols "
                    + "between LaTeX commands and Unicode.";
    private final Context context;

    public GboardLatexSettingsFeature(Context context) {
        this.context = context;
    }

    @Override
    public String getEntryTitle() {
        return TITLE;
    }

    @Override
    public String getEntrySummary() {
        return SUMMARY;
    }

    @Override
    public GboardPatchesSettingsContract.Screen buildScreen(
            GboardPatchesSettingsContract.FeatureHost host) {
        Context settingsContext = host == null || host.getContext() == null
                ? context : host.getContext();
        boolean enabled = GboardMathSymbolsSettings.isLatexMode(settingsContext);
        GboardPatchesSettingsContract.ToggleRow toggle =
                new GboardPatchesSettingsContract.ToggleRow(
                        TITLE,
                        "Switch the math panel between LaTeX commands and Unicode symbols.",
                        settingsContext != null,
                        enabled,
                        value -> {
                            if (settingsContext != null) {
                                GboardMathSymbolsSettings.setLatexMode(settingsContext, value);
                            }
                        });
        return new GboardPatchesSettingsContract.Screen(
                TITLE,
                "LaTeX",
                TITLE,
                SUMMARY,
                Collections.emptyList(),
                Collections.singletonList(new GboardPatchesSettingsContract.Section(
                        "Input format",
                        Collections.singletonList(toggle))));
    }
}
