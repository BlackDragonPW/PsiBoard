# PsiBoard on FlorisBoard

FlorisBoard (Apache-2.0) + a math-symbol panel. This repo contains only our additions;
the workflow downloads FlorisBoard at a pinned commit, applies them, and builds an APK.

- `overlay/`  new files (math panel code, symbol database, font) copied into the FlorisBoard tree
- `patches/psiboard.patch`  small edits to existing FlorisBoard files (new ImeUiMode.MATH, ShowMathPanel action, ∑ smartbar action, Gradle mirrors)
- `.github/workflows/build.yml`  fetch → apply → build → upload APK

## Use
1. Push this repo to GitHub (branch `main`). Actions builds it; download **PsiBoard-debug-apk**.
2. Install, enable it as a keyboard (it installs as FlorisBoard debug).
3. In the keyboard, open the smartbar actions (the ⋯ / ▸ area) and tap **∑ Math**.
   If you don't see it: Smartbar → quick-actions editor → drag **Math** into the visible row.

## Math panel
Category tabs · tap to insert · long-press for name/U+code/LaTeX, ☆ favourite and related symbols
(∈ → ∉ ∋ ∌, R → ℝ 𝔯 …) · Search: natural words and LaTeX ("not belongs to", "does not divide", `\nmid`).

## Not yet ported from the standalone app
Symbol packs import/export, custom `\shortcut` expansion, category reorder/hide, Greek hints on letter keys.
