package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.parser.SetExpressions;
import io.github.mjephter2.mathutils.sets.FiniteRelation;
import io.github.mjephter2.mathutils.sets.FiniteSet;
import io.github.mjephter2.mathutils.sets.OrderedPair;
import io.github.mjephter2.mathutils.sets.Tuple;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SetLatexTests {

    @Test
    void numbersAreWrittenAsNumbers() {
        assertEquals("3", SetLatex.of(3));
        assertEquals("-4", SetLatex.of(-4L));
        assertEquals("5", SetLatex.of(BigInteger.valueOf(5)));
        assertEquals("\\frac{1}{2}", SetLatex.of(ExactNumber.of(1).divide(ExactNumber.of(2))));
    }

    @Test
    void wordsAreWrittenAsText() {
        assertEquals("\\text{apple}", SetLatex.of("apple"));
        assertEquals("\\text{true}", SetLatex.of(true));
    }

    @Test
    void charactersWithAMeaningInLatexAreEscaped() {
        assertEquals("\\text{a\\_b \\{\\} \\% \\# \\$ \\&}", SetLatex.of("a_b {} % # $ &"));
        assertEquals("\\text{\\textbackslash{}\\textasciicircum{}\\textasciitilde{}}", SetLatex.of("\\^~"));
    }

    @Test
    void setsPairsAndTuplesWriteTheirElements() {
        assertEquals("\\{1, \\text{a}\\}", FiniteSet.<Object>of(1, "a").toLatex());
        assertEquals("\\varnothing", FiniteSet.empty().toLatex());
        assertEquals("(1, \\text{a})", new OrderedPair<>(1, "a").toLatex());
        assertEquals("(1, 2, 3)", Tuple.of(1, 2, 3).toLatex());
        assertEquals("()", Tuple.of().toLatex());
    }

    @Test
    void elementsInsideElements() {
        assertEquals("\\{\\varnothing, \\{1\\}, (1, 2), (3)\\}", FiniteSet.<Object>of(FiniteSet.empty(),
                FiniteSet.of(1), new OrderedPair<>(1, 2), Tuple.of(3)).toLatex());
    }

    @Test
    void relationsAreWrittenAsTheirPairs() {
        final FiniteSet<Integer> set = FiniteSet.of(1, 2, 3);
        assertEquals("\\{(1, 2), (1, 3), (2, 3)\\}", FiniteRelation.on(set, (a, b) -> a < b).toLatex());
        assertEquals("\\varnothing", FiniteRelation.of(set, set).toLatex());
    }

    @Test
    void longListsAreShortenedWithDots() {
        final List<Integer> twenty = IntStream.rangeClosed(1, 20).boxed().toList();
        final List<Integer> more = IntStream.rangeClosed(1, 21).boxed().toList();
        assertEquals(SetLatex.list(twenty), SetLatex.shortened(twenty, SetLatex::of));
        assertEquals("1, 2, 3, 4, 5, 6, 7, 8, 9, 10, \\ldots, 21", SetLatex.shortened(more, SetLatex::of));
    }

    /** A word may hold an underscore, which has to be escaped inside \text. */
    @Test
    void setExpressionsWriteTheirElementsTheSameWay() {
        assertEquals("\\{\\frac{1}{2}, \\text{a\\_b}\\}", SetExpressions.latex(SetExpressions.evaluate("{a_b, 0.5}")));
    }
}
