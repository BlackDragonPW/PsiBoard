# PsiBoard

A math-first Android keyboard. 2,517 Unicode math symbols, natural-language search ("not in", "does not divide", "real numbers"), 2,181 LaTeX commands, Greek on long-press, user-defined packs and shortcuts.

**Stack:** Kotlin 2.0 · Jetpack Compose · `InputMethodService` · kotlinx.serialization · no Room (the whole dataset is ~2.5k rows, held in memory).

## Build
1. Open this folder in Android Studio (Ladybug or newer). Let it sync (it generates the Gradle wrapper jar).
2. Run on a device/emulator (minSdk 26).
3. Open the PsiBoard app → **Enable** → turn on PsiBoard → **Switch to PsiBoard**.

> Not compiled or run in the environment this was generated in. Expect to fix a few small compile errors / bump library versions on first sync.

## Layout
```
app/src/main/
  assets/psiboard_symbols.json   symbol DB (char, code point, name, block, category)
  assets/psiboard_search.json    aliases, LaTeX names, negation flags
  assets/variants.json           related-symbol groups (∈ ∉ ∋ ∌, 𝔸 𝕒 𝔄 …)
  res/font/math_font.ttf         Noto Sans Math (OFL) – no tofu boxes
  java/app/psiboard/
    PsiBoardService.kt           the IME; backspace is code-point aware; \cmd␣ expansion
    data/Store.kt                all user settings, packs, shortcuts, import/export
    data/SymbolRepository.kt     loads assets, builds tabs
    search/SymbolSearch.kt       the search engine
    ui/                          Key, QwertyPanel, MathPanel, SearchPanel, KeyboardRoot, Theme
    settings/SettingsActivity.kt appearance, categories, packs, shortcuts
```

## Using it
- **∑** key → math panel with category tabs. Tap inserts. **Long-press** → info, ☆ favourite, ＋ add to your pack, and related symbols (∈ → ∉ ∋ ∌ ∊; R → ℝ 𝔯 𝓡 𝐑 …).
- **🔍** → search by words or LaTeX; the on-screen letters type into the search box.
- **Long-press any letter** → its Greek twin (a→α, shift → Α).
- Type `\alpha` then space → α. Add your own `\trigger`s in settings.
- Packs export/import as JSON (`psiboard-pack.json`), so field-specific sets can be shared.

## Roadmap
- Hand-tag the ~318 "Other" symbols into fields (topology, category theory, probability, physics…).
- More hand-written English phrases (only ~150 symbols have them today); user-editable aliases.
- Swipe typing / word prediction (or port the math layer into FlorisBoard, which already has them).
- Per-app profiles, clipboard history, one-handed mode, symbol-size-per-tab.
- Regenerate data with `scripts/` against newer Unicode versions.

## Build with GitHub Actions (no local setup)
1. Create a new GitHub repo and push this folder to it (branch `main`).
2. Open the **Actions** tab → *Build PsiBoard APK* → it runs on every push (or press **Run workflow**).
3. When it finishes, open the run and download **PsiBoard-debug-apk** under *Artifacts*, unzip, and install the APK on your phone (allow "install unknown apps").
4. If it fails, open the failed step and copy the red compiler errors.
