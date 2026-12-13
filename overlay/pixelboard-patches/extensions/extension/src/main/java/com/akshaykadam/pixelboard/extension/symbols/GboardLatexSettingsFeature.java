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
            "Insert LaTeX commands and theorem, proposition, and other environment templates.";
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
                        "When enabled, math symbols insert LaTeX commands instead of Unicode.",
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
