# PixelBoard + Math Symbols (overlay)

This repo holds **only our changes**. The workflow downloads the original
`Akshayykadam/PixelBoard` every run, copies `overlay/` on top of it, and builds the APK.

## Layout
- `overlay/` – mirrors the original project's folder structure. Anything here overwrites or adds
  to the same path in the original. Currently: `.../extension/symbols/` (catalog, panel,
  settings, including an optional LaTeX mode and environment snippets) and its unit test.
- `input/` – optional: drop the stock Gboard 18.8.3 `gboard.apk` (or `gboard.apkm`) here.
- `.github/workflows/build-apk.yml` – the build.

## Run it
1. Push this repo to GitHub.
2. Provide the stock Gboard APK one of three ways:
   - commit it as `input/gboard.apk` / `input/gboard.apkm`,
   - paste a direct link in the **apk_url** box when you click *Run workflow*,
   - or add a repo secret `GBOARD_APK_URL`.
3. Actions -> **Build PixelBoard APK** -> Run workflow. Download `PixelBoard-apk` from the run.
   Without a stock APK it still builds the `.mpp` patch bundle.

## Status
- Done: panel font = Gboard's Google Sans Text; `GboardMathsKeyboardPatch.kt` wires long-press `.`
  to a new `maths` keyboard (see `maths/README.md` for the exact wiring and what is unverified).
- Long-press `.` to open the custom math keyboard, then long-press `π` to open the categorized
  symbol panel. The settings toggle switches the panel output between Unicode and LaTeX.
- Not verified: full Android build and Gboard runtime behavior still require the project build
  dependencies and stock Gboard APK.
