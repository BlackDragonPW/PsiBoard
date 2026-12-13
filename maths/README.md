# Maths keyboard wiring (Gboard 18.8.3.1022711984, rewritten against the real APK)

| Piece | File (decoded name) | What |
|---|---|---|
| English dot slot | xml_0x7f170c0c (x9, incl. `else`), xml_0x7f170c0d | stock key 1067 on A08 KEPT; a second merge `pixelboard_maths_dot` (coloured pi popup icon) is added after it (1071 is Chinese) |
| Long-press keys | xml_0x7f171231, pixelboard_maths_softkeys.xml | dot opens `maths`; long-press π opens the categorized panel |
| Keyboard | pixelboard_maths_keyboard.xml | clone of xml_0x7f17087d with the symbol grid include (xml_0x7f170a74) replaced |
| Categorized panel | pixelboard_mathpanel_keyboard.xml | registered `mathpanel` keyboard type opens the categorized panel over Gboard |
| Keys | pixelboard_maths_softkeys.xml | template id_0x7f0b2669 (from xml_0x7f170ef9), 27 symbols |
| Positions | in the keyboard clone | D01-D10, C01-C10, B01-B07 (phone layout 0x7f0e0521) |
| Declaration | 24 symbol keyboards in 19 files | maths type inserted before each (self-closing or with children) |
| Type registry | qge.<clinit> | `new Lqge;("maths")` into static map `l` |

Checked: `python3 maths/check_patch_against_apk.py <decoded xml dir>` (all pass); qge/l/<init> exist in the dex.
NOT checked: Kotlin compile, smali verifier, aapt2, on-device behaviour, key-mapping precedence.
Input must be the arm64-v8a build (all PixelBoard patches reject 32-bit).
Build with the GitHub Actions workflow `Build PixelBoard APK (with Math Symbols)`.
`tools/` has the ARSC/AXML decoders used to read the stock APK without apktool.
Long-press the dot: the normal punctuation popup stays, plus a coloured pi that opens the maths
keyboard. Long-press π on that keyboard to open the categorized panel; the LaTeX mode setting
changes its symbol output to TeX commands and enables the LaTeX environment tab. The panel's
Done button dismisses it; use the underlying keyboard's ABC key to return to letters.

The GitHub build wires the maths patch directly into the settings patch dependency chain, preserves its modified XML through APK sanitization, and verifies the generated APK contains the dot shortcut, pi long-press action, and symbol keyboard before uploading it.
