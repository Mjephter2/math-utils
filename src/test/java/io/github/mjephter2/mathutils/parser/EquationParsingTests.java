package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.univariate.models.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.GeneralInequality;
import io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquationParsingTests {

    private static final double TOLERANCE = 1e-9;

    /** The single-value solutions of the parsed and solved equation, in order. */
    private static TreeSet<Double> roots(final String text) {
        final GeneralEquation equation = Functions.parseEquation(text);
        equation.solve();
        final TreeSet<Double> roots = new TreeSet<>();
        equation.getSolutions().keySet().forEach(range -> roots.add(range.getLowerBound()));
        return roots;
    }

    private static RealSet solution(final String text) {
        final GeneralInequality inequality = Functions.parseInequality(text);
        inequality.solve();
        return inequality.getSolution();
    }

    @Nested
    class Equations {

        @Test
        void linear() {
            assertEquals(new TreeSet<>(java.util.List.of(3.0)), roots("2x + 1 = 7"));
        }

        @Test
        void quadratic() {
            assertEquals(new TreeSet<>(java.util.List.of(-2.0, 2.0)), roots("x^2 - 4 = 0"));
            assertEquals(new TreeSet<>(java.util.List.of(-1.0, 3.0)), roots("(x - 1)^2 = 4"));
        }

        @Test
        void constantOnTheLeft() {
            assertEquals(new TreeSet<>(java.util.List.of(5.0)), roots("10 = 2x"));
        }

        @Test
        void logarithmsAndSquareRoots() {
            assertEquals(Math.exp(2), roots("ln(x) = 2").first(), TOLERANCE);
            assertEquals(9.0, roots("sqrt(x) = 3").first(), TOLERANCE);
        }

        @Test
        void sidesShareTheVariable() {
            final GeneralEquation equation = Functions.parseEquation("t^2 = sin(t)");
            assertEquals("t", equation.getLeftSide().getVarName());
            assertEquals("t", equation.getRightSide().getVarName());
            assertInstanceOf(PolynomialFunction.class, equation.getLeftSide());
            assertInstanceOf(TrigonometricFunction.class, equation.getRightSide());
            assertEquals("t", Functions.parseEquation("2 = t").getRightSide().getVarName());
        }

        @Test
        void equalSidesHoldEverywhere() {
            final GeneralEquation equation = Functions.parseEquation("x + 1 = 1 + x");
            equation.solve();
            assertEquals(Map.of(Range.all(), -1), equation.getSolutions());
        }

        @Test
        void equationsWithoutASolverParseButDoNotSolve() {
            final GeneralEquation equation = Functions.parseEquation("sin(x) = x/2");
            assertThrows(UnsupportedOperationException.class, equation::solve);
        }

        @Test
        void twoVariablesThrow() {
            final ParseException e = assertThrows(ParseException.class, () -> Functions.parseEquation("x + 1 = y"));
            assertEquals(8, e.getIndex());
            assertEquals("A function of one variable can't have both x and y at index 8 in \"x + 1 = y\"",
                    e.getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"x < 2", "x <= 2", "x > 2", "x >= 2"})
        void inequalitySignsThrow(final String text) {
            final ParseException e = assertThrows(ParseException.class, () -> Functions.parseEquation(text));
            assertEquals(2, e.getIndex());
            assertTrue(e.getMessage().startsWith("Expected '=' in an equation but found '"
                    + text.substring(2, text.lastIndexOf(' ')) + "'; parseInequality reads inequalities"));
        }

        @Test
        void sidesOutsideTheOneVariableTypesThrow() {
            assertEquals(4, assertThrows(ParseException.class, () -> Functions.parseEquation("x = x^x")).getIndex());
            assertEquals(6, assertThrows(ParseException.class, () -> Functions.parseEquation("x = 1/0")).getIndex());
        }

        @Test
        void textErrorsThrow() {
            assertEquals(5, assertThrows(ParseException.class, () -> Functions.parseEquation("x + 1")).getIndex());
            assertThrows(NullPointerException.class, () -> Functions.parseEquation(null));
        }

        @Test
        @Timeout(10)
        void polynomialSidesOfManyTerms() {
            // 1000 copies of x^2 on the left and of 4 on the right: 1000 x^2 = 4000
            final String text = "x^2" + " + x^2".repeat(999) + " = 4" + " + 4".repeat(999);
            assertEquals(new TreeSet<>(java.util.List.of(-2.0, 2.0)), roots(text));
        }
    }

    @Nested
    class Inequalities {

        @Test
        void eachSign() {
            assertEquals(RealSet.of(Range.lessThan(2)), solution("2x + 1 < 5"));
            assertEquals(RealSet.of(Range.atMost(2)), solution("2x + 1 <= 5"));
            assertEquals(RealSet.of(Range.greaterThan(2)), solution("2x + 1 > 5"));
            assertEquals(RealSet.of(Range.atLeast(2)), solution("2x + 1 >= 5"));
        }

        @Test
        void quadratic() {
            assertEquals(RealSet.of(Range.closed(-2, 2)), solution("x^2 <= 4"));
            assertEquals(RealSet.of(Range.lessThan(-2), Range.greaterThan(2)), solution("x^2 > 4"));
        }

        @Test
        void constantSidesArePolynomials() {
            final GeneralInequality inequality = Functions.parseInequality("3 < x");
            assertInstanceOf(PolynomialFunction.class, inequality.getLeftSide());
            assertEquals("x", inequality.getLeftSide().getVarName());
            assertEquals(InequalityType.LESS_THAN, inequality.getType());
            assertEquals(RealSet.of(Range.greaterThan(3)), solution("3 < x"));
            assertInstanceOf(PolynomialFunction.class, Functions.parseInequality("2 < 3").getRightSide());
        }

        @Test
        void sidesThatAreNotConstantsAreKept() {
            final GeneralInequality inequality = Functions.parseInequality("sin(t) >= t^2");
            assertInstanceOf(TrigonometricFunction.class, inequality.getLeftSide());
            assertEquals("t", inequality.getRightSide().getVarName());
            assertEquals(InequalityType.GREATER_THAN_OR_EQUAL_TO, inequality.getType());
        }

        @Test
        void equalsSignThrows() {
            final ParseException e = assertThrows(ParseException.class, () -> Functions.parseInequality("x = 2"));
            assertEquals(2, e.getIndex());
            assertEquals("Expected '<', '<=', '>' or '>=' in an inequality but found '='; parseEquation reads "
                    + "equations at index 2 in \"x = 2\"", e.getMessage());
        }

        @Test
        void twoVariablesThrow() {
            assertEquals(4, assertThrows(ParseException.class, () -> Functions.parseInequality("x < y")).getIndex());
        }

        @Test
        void textErrorsThrow() {
            assertEquals(6, assertThrows(ParseException.class,
                    () -> Functions.parseInequality("1 < x < 2")).getIndex());
            assertThrows(NullPointerException.class, () -> Functions.parseInequality(null));
        }
    }
}
