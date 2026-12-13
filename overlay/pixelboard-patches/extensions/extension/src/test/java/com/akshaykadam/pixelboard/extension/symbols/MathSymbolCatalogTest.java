package com.akshaykadam.pixelboard.extension.symbols;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class MathSymbolCatalogTest {

    @Test
    public void hasRequestedTopicSections() {
        for (String id : new String[] {"numbertheory", "calculus", "algebra", "linear",
                "geometry", "sets", "logic", "probability", "greek", "topology"}) {
            Assert.assertNotNull(id, MathSymbolCatalog.byId(id));
            Assert.assertFalse(id, MathSymbolCatalog.byId(id).entries().isEmpty());
        }
    }

    @Test
    public void coversFullUnicodeMathBlocks() {
        Assert.assertTrue(MathSymbolCatalog.byId("u_operators").entries().size() >= 250);
        Assert.assertTrue(MathSymbolCatalog.byId("u_suppl_operators").entries().size() >= 250);
        Assert.assertTrue(MathSymbolCatalog.byId("u_alphanumeric").entries().size() > 900);
    }

    @Test
    public void categoryIdsAreUnique() {
        Set<String> ids = new HashSet<String>();
        for (MathSymbolCategory c : MathSymbolCatalog.categories()) {
            Assert.assertTrue(c.id, ids.add(c.id));
        }
    }

    @Test
    public void searchMatchesNameKeywordAndSymbol() {
        Assert.assertFalse(MathSymbolCatalog.searchAll("integral").isEmpty());
        Assert.assertFalse(MathSymbolCatalog.searchAll("\u222B").isEmpty());
        Assert.assertFalse(MathSymbolCatalog.searchAll("sigma").isEmpty());
    }

    @Test
    public void symbolsContainingPipeAreParsed() {
        boolean found = false;
        for (MathSymbolCategory.Entry e : MathSymbolCatalog.byId("complex").entries()) {
            if ("|z|".equals(e.symbol)) {
                found = true;
            }
        }
        Assert.assertTrue(found);
    }

    @Test
    public void recentsPromoteDedupeAndCap() {
        List<String> r = new ArrayList<String>(Arrays.asList("a", "b", "c"));
        Assert.assertEquals(Arrays.asList("c", "a", "b"), GboardMathSymbolsSettings.promote(r, "c"));
        List<String> big = new ArrayList<String>();
        for (int i = 0; i < 60; i++) {
            big.add("s" + i);
        }
        Assert.assertEquals(GboardMathSymbolsSettings.MAX_RECENTS,
                GboardMathSymbolsSettings.promote(big, "new").size());
    }

    @Test
    public void recentsRoundTrip() {
        List<String> in = Arrays.asList("\u222B", "|z|", "\u2211\u1D62\u208C\u2081\u207F");
        Assert.assertEquals(in, GboardMathSymbolsSettings.decodeRecents(
                GboardMathSymbolsSettings.encodeRecents(in)));
    }

    @Test
    public void latexModeMapsCommonSymbolsToCommands() {
        Assert.assertEquals("\\alpha ", LatexSymbolCatalog.commandFor("α"));
        Assert.assertEquals("\\in ", LatexSymbolCatalog.commandFor("∈"));
        Assert.assertEquals("\\Rightarrow ", LatexSymbolCatalog.commandFor("⇒"));
        Assert.assertEquals("x", LatexSymbolCatalog.commandFor("x"));
    }

    @Test
    public void latexSnippetsCloseTheirEnvironments() {
        boolean foundTheorem = false;
        boolean foundProposition = false;
        for (LatexSymbolCatalog.Snippet snippet : LatexSymbolCatalog.snippets()) {
            if ("theorem".equals(snippet.label)) {
                foundTheorem = "\\begin{theorem}\n\n\\end{theorem}".equals(snippet.text);
            } else if ("proposition".equals(snippet.label)) {
                foundProposition = "\\begin{proposition}\n\n\\end{proposition}"
                        .equals(snippet.text);
            }
        }
        Assert.assertTrue(foundTheorem);
        Assert.assertTrue(foundProposition);
    }
}
