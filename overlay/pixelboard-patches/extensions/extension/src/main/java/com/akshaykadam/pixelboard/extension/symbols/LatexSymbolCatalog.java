/**
 * PixelBoard - Gboard Enhancement Mod
 *
 * Licensed under the GNU General Public License v3.0 (GPLv3)
 */
package com.akshaykadam.pixelboard.extension.symbols;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** LaTeX spellings and common environment templates for the math-symbol panel. */
public final class LatexSymbolCatalog {
    public static final class Snippet {
        public final String label;
        public final String text;

        private Snippet(String label, String text) {
            this.label = label;
            this.text = text;
        }
    }

    private static final Map<String, String> COMMANDS = createCommands();
    private static final List<Snippet> SNIPPETS = createSnippets();

    private LatexSymbolCatalog() {
    }

    /** Returns the LaTeX command for a known symbol, or the original text if unmapped. */
    public static String commandFor(String symbol) {
        String command = COMMANDS.get(symbol);
        return command == null ? symbol : command;
    }

    public static List<Snippet> snippets() {
        return SNIPPETS;
    }

    private static Map<String, String> createCommands() {
        Map<String, String> commands = new HashMap<String, String>();
        String[][] mappings = {
            {"α", "\\alpha "}, {"β", "\\beta "}, {"γ", "\\gamma "},
            {"δ", "\\delta "}, {"ε", "\\epsilon "}, {"ϵ", "\\varepsilon "},
            {"ζ", "\\zeta "}, {"η", "\\eta "}, {"θ", "\\theta "},
            {"ϑ", "\\vartheta "}, {"ι", "\\iota "}, {"κ", "\\kappa "},
            {"λ", "\\lambda "}, {"μ", "\\mu "}, {"ν", "\\nu "},
            {"ξ", "\\xi "}, {"ο", "o"}, {"π", "\\pi "},
            {"ϖ", "\\varpi "}, {"ρ", "\\rho "}, {"ϱ", "\\varrho "},
            {"σ", "\\sigma "}, {"ς", "\\varsigma "}, {"τ", "\\tau "},
            {"υ", "\\upsilon "}, {"φ", "\\phi "}, {"ϕ", "\\varphi "},
            {"χ", "\\chi "}, {"ψ", "\\psi "}, {"ω", "\\omega "},
            {"Γ", "\\Gamma "}, {"Δ", "\\Delta "}, {"Θ", "\\Theta "},
            {"Λ", "\\Lambda "}, {"Ξ", "\\Xi "}, {"Π", "\\Pi "},
            {"Σ", "\\Sigma "}, {"Υ", "\\Upsilon "}, {"Φ", "\\Phi "},
            {"Ψ", "\\Psi "}, {"Ω", "\\Omega "},
            {"∀", "\\forall "}, {"∃", "\\exists "}, {"∄", "\\nexists "},
            {"∅", "\\emptyset "}, {"∈", "\\in "}, {"∉", "\\notin "},
            {"∋", "\\ni "}, {"∌", "\\not\\ni "}, {"∪", "\\cup "},
            {"∩", "\\cap "}, {"⊂", "\\subset "}, {"⊃", "\\supset "},
            {"⊆", "\\subseteq "}, {"⊇", "\\supseteq "},
            {"⊄", "\\nsubset "}, {"⊈", "\\nsubseteq "},
            {"⊕", "\\oplus "}, {"⊗", "\\otimes "}, {"⊙", "\\odot "},
            {"∧", "\\land "}, {"∨", "\\lor "}, {"¬", "\\neg "},
            {"∴", "\\therefore "}, {"∵", "\\because "},
            {"∑", "\\sum "}, {"∏", "\\prod "}, {"∐", "\\coprod "},
            {"∫", "\\int "}, {"∬", "\\iint "}, {"∭", "\\iiint "},
            {"∮", "\\oint "}, {"∂", "\\partial "}, {"∇", "\\nabla "},
            {"√", "\\sqrt{}"}, {"∞", "\\infty "}, {"∝", "\\propto "},
            {"±", "\\pm "}, {"∓", "\\mp "}, {"×", "\\times "},
            {"÷", "\\div "}, {"·", "\\cdot "}, {"−", "-"},
            {"≠", "\\neq "}, {"≈", "\\approx "}, {"≃", "\\simeq "},
            {"≅", "\\cong "}, {"≡", "\\equiv "}, {"≤", "\\leq "},
            {"≥", "\\geq "}, {"≪", "\\ll "}, {"≫", "\\gg "},
            {"∼", "\\sim "}, {"∣", "\\mid "}, {"∥", "\\parallel "},
            {"←", "\\leftarrow "}, {"→", "\\rightarrow "},
            {"↔", "\\leftrightarrow "}, {"⇐", "\\Leftarrow "},
            {"⇒", "\\Rightarrow "}, {"⇔", "\\Leftrightarrow "},
            {"↦", "\\mapsto "}, {"↗", "\\nearrow "}, {"↘", "\\searrow "},
            {"↙", "\\swarrow "}, {"↖", "\\nwarrow "},
            {"∠", "\\angle "}, {"°", "^{\\circ}"},
            {"ℝ", "\\mathbb{R}"}, {"ℕ", "\\mathbb{N}"},
            {"ℤ", "\\mathbb{Z}"}, {"ℚ", "\\mathbb{Q}"},
            {"ℂ", "\\mathbb{C}"},
        };
        for (String[] mapping : mappings) {
            commands.put(mapping[0], mapping[1]);
        }
        return Collections.unmodifiableMap(commands);
    }

    private static List<Snippet> createSnippets() {
        String[] environments = {
            "theorem", "proposition", "lemma", "corollary", "definition", "proof",
            "example", "remark", "equation", "align", "cases", "matrix",
        };
        List<Snippet> snippets = new ArrayList<Snippet>(environments.length);
        for (String environment : environments) {
            snippets.add(new Snippet(environment,
                    "\\begin{" + environment + "}\n\n\\end{" + environment + "}"));
        }
        return Collections.unmodifiableList(snippets);
    }
}
