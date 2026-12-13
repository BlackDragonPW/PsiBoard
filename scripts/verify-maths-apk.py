#!/usr/bin/env python3
"""Fail a build if the math keyboard's dot shortcut is absent from the APK."""

import sys
import tempfile
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "tools"))
from arsc import parse_arsc
from axml import decode

SYMBOL_KEYBOARD_RESOURCE_IDS = (
    0x7F170204,
    0x7F170205,
    0x7F170206,
    0x7F17020A,
    0x7F170909,
    0x7F17090A,
    0x7F17090B,
    0x7F17090C,
    0x7F17090D,
    0x7F17090E,
    0x7F17090F,
    0x7F170910,
    0x7F170911,
    0x7F170912,
    0x7F170913,
    0x7F170914,
    0x7F170915,
    0x7F170916,
    0x7F170917,
)


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: verify-maths-apk.py <PixelBoard.apk>")

    apk = Path(sys.argv[1])
    with zipfile.ZipFile(apk) as archive, tempfile.TemporaryDirectory() as temp_dir:
        temp_path = Path(temp_dir)
        arsc_path = temp_path / "resources.arsc"
        arsc_path.write_bytes(archive.read("resources.arsc"))
        resources = parse_arsc(str(arsc_path))

        def find_xml(name: str) -> str:
            if name.startswith("xml_0x"):
                resource_id = int(name.removeprefix("xml_0x"), 16)
                entry = resources.get(resource_id)
                matches = [(resource_id, entry)] if entry and entry["type"] == "xml" else []
            else:
                matches = [
                    (resource_id, entry)
                    for resource_id, entry in resources.items()
                    if entry["type"] == "xml" and entry["name"] == name
                ]
            if len(matches) != 1:
                raise RuntimeError(f"Expected one XML resource named {name}, found {len(matches)}.")
            resource_id, entry = matches[0]
            paths = [
                value
                for value_type, _, value in entry["vals"]
                if value_type == 3 and value and value.startswith("res/")
            ]
            if not paths:
                raise RuntimeError(f"XML resource {name} has no APK path.")
            resource_path = paths[0]
            decoded_path = temp_path / f"{resource_id:08x}.xml"
            decoded_path.write_bytes(archive.read(resource_path))
            return decode(str(decoded_path), resources)

        checks = {
            "English dot-key mapping": ("xml_0x7f170c0c", "pixelboard_maths_dot"),
            "dot-key shortcut": ("xml_0x7f170c0d", "pixelboard_maths_dot"),
            "pi long-press action": ("xml_0x7f171231", 'data="maths"'),
            "pi popup icon": ("xml_0x7f171231", "pixelboard_pi_icon"),
            "math keyboard layout": ("pixelboard_maths_keyboard", "pixelboard_maths_softkeys"),
            "math symbol keys": ("pixelboard_maths_softkeys", "π"),
            "math panel layout": (
                "pixelboard_mathpanel_keyboard",
                "pixelboard_mathpanel_softkeys",
            ),
            "math panel entry": ("pixelboard_maths_softkeys", 'data="mathpanel"'),
            "math panel return": ("pixelboard_mathpanel_softkeys", 'data="maths"'),
        }
        for label, (resource, marker) in checks.items():
            contents = find_xml(resource)
            if marker not in contents:
                details = [
                    line.strip()
                    for line in contents.splitlines()
                    if "1067" in line or "A08" in line or "maths" in line.lower()
                ][:20]
                raise RuntimeError(
                    f"Missing {label}: {resource} does not contain {marker!r}. "
                    f"Relevant XML lines: {details}"
                )
            print(f"Verified {label}.")

        dex_contents = b"".join(
            archive.read(name)
            for name in archive.namelist()
            if name.startswith("classes") and name.endswith(".dex")
        )
        for marker in (b"GboardMathSymbolsRuntime;", b"onKeyboardTypeView"):
            if marker not in dex_contents:
                raise RuntimeError(
                    f"Math panel runtime hook is missing from the APK: {marker.decode()}."
                )
        print("Verified math panel runtime hook in the APK.")

        missing_declarations = [
            f"0x{resource_id:08x}"
            for resource_id in SYMBOL_KEYBOARD_RESOURCE_IDS
            if 'type="maths"' not in find_xml(f"xml_0x{resource_id:08x}")
        ]
        if missing_declarations:
            raise RuntimeError(
                "Maths keyboard type was not declared in symbol layouts: "
                + ", ".join(missing_declarations)
            )
        print(f"Verified maths type in all {len(SYMBOL_KEYBOARD_RESOURCE_IDS)} symbol layouts.")

        missing_panel_declarations = [
            f"0x{resource_id:08x}"
            for resource_id in SYMBOL_KEYBOARD_RESOURCE_IDS
            if 'type="mathpanel"' not in find_xml(f"xml_0x{resource_id:08x}")
        ]
        if missing_panel_declarations:
            raise RuntimeError(
                "Math panel type was not declared in symbol layouts: "
                + ", ".join(missing_panel_declarations)
            )
        print(
            f"Verified mathpanel type in all {len(SYMBOL_KEYBOARD_RESOURCE_IDS)} symbol layouts."
        )


if __name__ == "__main__":
    main()
