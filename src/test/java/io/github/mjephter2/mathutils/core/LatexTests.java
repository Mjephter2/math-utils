package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LatexTests {

    @ParameterizedTest
    @CsvSource({"x, x", "speed, \\mathit{speed}", "x1, x_{1}", "x_1, x_{1}", "theta, \\theta",
            "Omega, \\Omega", "theta2, \\theta_{2}", "v_max, v_{max}", "rate_2, \\mathit{rate}_{2}"})
    void variableNames(final String name, final String expected) {
        assertEquals(expected, Latex.variable(name));
    }

    @Test
    void aSubscriptKeepsLaterUnderscoresEscaped() {
        assertEquals("a_{b\\_c}", Latex.variable("a_b_c"));
    }

    @Test
    void aNameOfDigitsKeepsItsFirstDigitAsTheBase() {
        assertEquals("1_{2}", Latex.variable("12"));
    }

    @Test
    void missingVariableNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> Latex.variable(null));
        assertThrows(IllegalArgumentException.class, () -> Latex.variable(""));
    }

    @Test
    void numbersAreWrittenInFull() {
        assertEquals("0.000000000000000000001", Latex.number(1e-21));
        assertEquals("-3", Latex.number(-3));
        assertEquals("0", Latex.number(-0.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void nonFiniteNumbersThrow(final double value) {
        assertThrows(IllegalArgumentException.class, () -> Latex.number(value));
        assertThrows(IllegalArgumentException.class, () -> Latex.plainNumber(value));
    }

    @Test
    void aLongDecimalThatStandsForAFractionIsWrittenAsIt() {
        assertEquals("\\frac{1}{3}", Latex.number(1.0 / 3));
        assertEquals("-\\frac{2}{3}", Latex.number(-2.0 / 3));
        assertEquals("\\frac{3}{10}", Latex.number(0.1 + 0.2));
        assertEquals("1/3", Latex.plainNumber(1.0 / 3));
        assertEquals("-2/3", Latex.plainNumber(-2.0 / 3));
    }

    @Test
    void shortDecimalsAndLongDecimalsWithoutAFractionStayDecimals() {
        assertEquals("0.333", Latex.number(0.333));
        assertEquals("0.333", Latex.plainNumber(0.333));
        assertEquals("3.141592653589793", Latex.number(Math.PI));
        assertEquals("3.141592653589793", Latex.plainNumber(Math.PI));
        assertEquals("0", Latex.plainNumber(-0.0));
        assertEquals("-3", Latex.plainNumber(-3));
    }

    @Test
    void setsWithExactBounds() {
        final ExactNumber root2 = ExactNumber.of(2L).sqrt().orElseThrow();
        final Map<Double, ExactNumber> exact = Map.of(-Math.sqrt(2), root2.negate(), Math.sqrt(2), root2,
                1.0 / 3, ExactNumber.fraction(1, 3));
        assertEquals("(-\\sqrt{2}, \\sqrt{2})", Latex.set(RealSet.of(Range.open(-Math.sqrt(2), Math.sqrt(2))), exact));
        assertEquals("(-\\infty, -\\sqrt{2}] \\cup \\{\\frac{1}{3}\\} \\cup [2, \\infty)", Latex.set(RealSet.of(
                Range.atMost(-Math.sqrt(2)), Range.closed(1.0 / 3, 1.0 / 3), Range.atLeast(2)), exact));
        assertEquals("\\varnothing", Latex.set(RealSet.empty(), exact));
        assertEquals("\\mathbb{R}", Latex.set(RealSet.all(), exact));
        assertThrows(NullPointerException.class, () -> Latex.set(RealSet.all(), null));
    }

    @Test
    void aBoundOfNegativeZeroFindsTheExactValueOfZero() {
        assertEquals("(0, 1)", Latex.set(RealSet.of(Range.open(-0.0, 1)), Map.of(0.0, ExactNumber.ZERO)));
    }
    @Test
    void setsInIntervalNotation() {
        assertEquals("\\varnothing", Latex.set(RealSet.empty()));
        assertEquals("\\mathbb{R}", Latex.set(RealSet.all()));
        assertEquals("(-\\infty, 1.5)", Latex.set(RealSet.of(Range.lessThan(1.5))));
        assertEquals("(-\\infty, 2]", Latex.set(RealSet.of(Range.atMost(2))));
        assertEquals("(-3, \\infty)", Latex.set(RealSet.of(Range.greaterThan(-3))));
        assertEquals("[0, \\infty)", Latex.set(RealSet.of(Range.atLeast(0))));
        assertEquals("[1, 2)", Latex.set(RealSet.of(Range.closedOpen(1, 2))));
        assertEquals("\\{4\\}", Latex.set(RealSet.ofValues(4)));
    }

    @Test
    void setsOfSeveralPartsAreJoinedByUnions() {
        assertEquals("(-\\infty, 2) \\cup (2, \\infty)", Latex.set(RealSet.ofValues(2).complement()));
        assertEquals("(-\\infty, 0) \\cup \\{1\\} \\cup [2, 3]",
                Latex.set(RealSet.of(Range.lessThan(0), Range.singleton(1), Range.closed(2, 3))));
    }

    @Test
    void aMissingSetThrows() {
        assertThrows(NullPointerException.class, () -> Latex.set(null));
    }
}
