#!/usr/bin/env python3
"""Wire the custom math keyboard patch into the upstream settings patch."""

import sys
from pathlib import Path


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: wire-maths-patch.py <GboardPatchesSettingsPatch.kt>")

    path = Path(sys.argv[1])
    source = path.read_text()
    import_line = (
        "import com.akshaykadam.pixelboard.patches.gboard.features.keyboard."
        "gboardMathsKeyboardTypePatch\n"
    )
    import_anchor = (
        "import com.akshaykadam.pixelboard.patches.gboard.features.keyboard."
        "gboardKeyboardPopupGuardPatch\n"
    )
    dependency = "        gboardMathsKeyboardTypePatch,\n"
    dependency_anchor = "        gboardPatchesExtensionCarrierPatch,\n"

    if import_line not in source:
        if source.count(import_anchor) != 1:
            raise SystemExit("Could not uniquely locate the settings patch import anchor.")
        source = source.replace(import_anchor, import_anchor + import_line, 1)

    if dependency not in source:
        if source.count(dependency_anchor) != 1:
            raise SystemExit("Could not uniquely locate the settings patch dependency anchor.")
        source = source.replace(dependency_anchor, dependency_anchor + dependency, 1)

    path.write_text(source)


if __name__ == "__main__":
    main()
