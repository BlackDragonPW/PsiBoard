# Math Symbols panel

- `MathSymbolData` – curated symbols per topic (Basic, Relations, Number Theory, Algebra,
  Calculus, Linear Algebra, Geometry/Trig, Sets, Logic, Probability/Stats, Greek, Number Sets,
  Arrows, Complex/Analysis, Topology, Category, Misc).
- `MathSymbolCatalog` – loads the curated data and adds every assigned code point of Unicode's
  math blocks (Operators, Supplemental Operators, Misc Math A/B, Arrows, Letterlike,
  Number Forms, Super/Subscripts, Geometric Shapes, Math Alphanumeric) – about 3,400 symbols.
- `GboardMathSymbolsPanel` – tabbed grid view; the host supplies an `Inserter`
  (`commitText`, backspace, close).
- `GboardMathSymbolsSettings` – on/off toggle, LaTeX mode, recents, last-used tab.
- `LatexSymbolCatalog` – Unicode-to-LaTeX commands and environment templates for theorem,
  proposition, lemma, proof, equation, align, and related environments.
- `GboardLatexSettingsFeature` – adds the LaTeX mode toggle to PixelBoard settings.

The settings/build wiring and LaTeX insertion behavior are implemented, but the bytecode hook
that opens this panel from Gboard is still not implemented (it needs the stock Gboard APK and a
per-version binding, like the other patches).
