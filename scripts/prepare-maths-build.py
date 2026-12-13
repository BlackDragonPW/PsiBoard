#!/usr/bin/env python3
"""Wire the math patch and preserve its intentional XML edits in the APK build."""

import sys
from pathlib import Path


MATH_XML_PATHS = (
    "res/KaT.xml",
    "res/TOk.xml",
    "res/V9m.xml",
    "res/fhX.xml",
    "res/vVP.xml",
    "res/NyM.xml",
    "res/CZB.xml",
    "res/buk.xml",
    "res/Xkw.xml",
    "res/hIS.xml",
    "res/148.xml",
    "res/MzQ.xml",
    "res/s14.xml",
    "res/gkt.xml",
    "res/1KT.xml",
    "res/GHf.xml",
    "res/Xps.xml",
    "res/jaz.xml",
    "res/YoI.xml",
    "res/KuJ.xml",
    "res/C40.xml",
    "res/MJv.xml",
)


def wire_patch(path: Path) -> None:
    source = path.read_text()
    import_line = (
        "import com.akshaykadam.pixelboard.patches.gboard.features.keyboard."
        "gboardMathsKeyboardTypePatch\n"
    )
    panel_import_line = (
        "import com.akshaykadam.pixelboard.patches.gboard.features.keyboard."
        "gboardMathsKeyboardPanelPatch\n"
    )
    import_anchor = (
        "import com.akshaykadam.pixelboard.patches.gboard.features.keyboard."
        "gboardKeyboardPopupGuardPatch\n"
    )
    dependency = "        gboardMathsKeyboardTypePatch,\n"
    panel_dependency = "        gboardMathsKeyboardPanelPatch,\n"
    dependency_anchor = "        gboardPatchesExtensionCarrierPatch,\n"

    if import_line not in source:
        if source.count(import_anchor) != 1:
            raise SystemExit("Could not uniquely locate the settings patch import anchor.")
        source = source.replace(import_anchor, import_anchor + import_line, 1)

    if panel_import_line not in source:
        if source.count(import_line) != 1:
            raise SystemExit("Could not uniquely locate the math keyboard patch import.")
        source = source.replace(import_line, import_line + panel_import_line, 1)

    if dependency not in source:
        if source.count(dependency_anchor) != 1:
            raise SystemExit("Could not uniquely locate the settings patch dependency anchor.")
        source = source.replace(dependency_anchor, dependency_anchor + dependency, 1)

    if panel_dependency not in source:
        if source.count(dependency) != 1:
            raise SystemExit("Could not uniquely locate the math keyboard patch dependency.")
        source = source.replace(dependency, dependency + panel_dependency, 1)

    path.write_text(source)


def preserve_math_resources(path: Path) -> None:
    source = path.read_text()
    missing = [resource for resource in MATH_XML_PATHS if f"'{resource}'," not in source]
    if not missing:
        return

    anchor = "    'res/70O.xml',\n"
    if source.count(anchor) != 1:
        raise SystemExit("Could not uniquely locate the sanitizer XML preservation list.")

    entries = (
        "    # Gboard 18.8.3 math keyboard mappings, long-press, and keyboard declarations.\n"
        + "".join(f"    '{resource}',\n" for resource in missing)
    )
    path.write_text(source.replace(anchor, anchor + entries, 1))


def wire_latex_settings_feature(path: Path) -> None:
    source = path.read_text()
    import_line = (
        "import com.akshaykadam.pixelboard.extension.symbols.GboardLatexSettingsFeature;\n"
    )
    import_anchor = "import com.akshaykadam.pixelboard.extension.updater.PixelBoardUpdateFeature;\n"
    feature_line = (
        "        addIfAvailable(context, features, new GboardLatexSettingsFeature(context));\n"
    )
    feature_anchor = (
        "        addIfAvailable(context, features, new PixelBoardUpdateFeature(context));\n"
    )

    if import_line not in source:
        if source.count(import_anchor) != 1:
            raise SystemExit("Could not uniquely locate the settings feature import anchor.")
        source = source.replace(import_anchor, import_anchor + import_line, 1)

    if feature_line not in source:
        if source.count(feature_anchor) != 1:
            raise SystemExit("Could not uniquely locate the settings feature registration anchor.")
        source = source.replace(feature_anchor, feature_anchor + feature_line, 1)

    path.write_text(source)


def main() -> None:
    if len(sys.argv) != 4:
        raise SystemExit(
            "usage: prepare-maths-build.py <GboardPatchesSettingsPatch.kt> "
            "<sanitize_apk_resources.py> <GboardPatchesSettingsFeatureRegistry.java>"
        )

    wire_patch(Path(sys.argv[1]))
    preserve_math_resources(Path(sys.argv[2]))
    wire_latex_settings_feature(Path(sys.argv[3]))


if __name__ == "__main__":
    main()
