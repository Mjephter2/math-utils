package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that polynomial inequalities give their bounds exactly, as fractions, square roots and other roots.
 */
class ExactBoundsTests {

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static ExactNumber sqrt(final long value) {
        return ExactNumber.of(value).sqrt().orElseThrow();
    }

    /** {@return the answer to the inequality written with its exact bounds} */
    private static String exactAnswer(final String text) {
        final GeneralInequality inequality = Functions.parseInequality(text);
        return inequality.solve().toString(inequality.exactValues());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "3x > 1; (1/3, ∞)",
            "3x <= 1; (-∞, 1/3]",
            "-3x >= 1; (-∞, -1/3]",
            "x/3 < 1/9; (-∞, 1/3)",
            "2x < 3; (-∞, 3/2)",
            "x + 1 > 3; (2, ∞)",
            "0.1x + 0.2 < 0.3; (-∞, 1)",
            "x^2 < 2; (-√2, √2)",
            "x^2 >= 2; (-∞, -√2] ∪ [√2, ∞)",
            "x^2 - 2x - 1 <= 0; [1 - √2, 1 + √2]",
            "x^2 - x - 1 > 0; (-∞, (1 - √5)/2) ∪ ((1 + √5)/2, ∞)",
            "9x^2 < 4; (-2/3, 2/3)",
            "3x^2 > x; (-∞, 0) ∪ (1/3, ∞)",
            "x^2 + x + 1 > 0; (-∞, ∞)",
            "x^2 + x + 1 < 0; ∅",
            "x^2 - 4 >= 0; (-∞, -2] ∪ [2, ∞)"})
    void answersAreExact(final String inequality, final String expected) {
        assertEquals(expected, exactAnswer(inequality));
    }

    @Test
    void theBoundsAreTheNearestDoublesToTheExactValues() {
        final RealSet answer = new PolynomialInequality(InequalityType.LESS_THAN, polynomial(1, 0, -2), polynomial(0))
                .solve();
        assertEquals(-Math.sqrt(2), answer.getIntervals().get(0).getLowerBound());
        assertEquals(Math.sqrt(2), answer.getIntervals().get(0).getUpperBound());
        assertEquals(1.0 / 3, new LinearInequality(InequalityType.GREATER_THAN, polynomial(3, 0), polynomial(1)).solve()
                .getIntervals().get(0).getLowerBound());
    }

    @Test
    void exactValuesAreKeyedByTheBounds() {
        assertEquals(Map.of(-Math.sqrt(2), sqrt(2).negate(), Math.sqrt(2), sqrt(2)),
                new PolynomialInequality(InequalityType.LESS_THAN, polynomial(1, 0, -2), polynomial(0)).exactValues());
        assertEquals(Map.of(1.0 / 3, ExactNumber.fraction(1, 3)),
                new LinearInequality(InequalityType.GREATER_THAN, polynomial(3, 0), polynomial(1)).exactValues());
        assertEquals(Map.of(1.0 / 3, ExactNumber.fraction(1, 3)),
                new PolynomialInequality(InequalityType.GREATER_THAN, polynomial(3, 0), polynomial(1)).exactValues());
    }

    @Test
    void aBoundOfZeroIsKeyedByPositiveZero() {
        final Map<Double, ExactNumber> exact =
                new LinearInequality(InequalityType.LESS_THAN, polynomial(-2, 0), polynomial(0)).exactValues();
        assertEquals(Map.of(0.0, ExactNumber.ZERO), exact);
        assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(exact.keySet().iterator().next()));
    }

    @Test
    void equalAndNotEqualUseTheExactBound() {
        final LinearInequality notEqual = new LinearInequality(InequalityType.NOT_EQUAL_TO, polynomial(3, 0), polynomial(1));
        assertEquals("(-∞, 1/3) ∪ (1/3, ∞)", notEqual.solve().toString(notEqual.exactValues()));
        final PolynomialInequality equal = new PolynomialInequality(InequalityType.EQUAL_TO, polynomial(1, 0, -2), polynomial(0));
        assertEquals("{-√2} ∪ {√2}", equal.solve().toString(equal.exactValues()));
    }

    @Test
    void noExactValuesWhenTheVariableCancelsOut() {
        assertTrue(new LinearInequality(InequalityType.LESS_THAN, polynomial(1, 0), polynomial(1, 5)).exactValues().isEmpty());
    }

    @Test
    void noExactValuesWhenACoefficientIsNotFinite() {
        assertTrue(new LinearInequality(InequalityType.LESS_THAN, polynomial(Double.POSITIVE_INFINITY, 0), polynomial(1))
                .exactValues().isEmpty());
        assertTrue(new LinearInequality(InequalityType.LESS_THAN, polynomial(1, 0), polynomial(Double.NaN))
                .exactValues().isEmpty());
        assertTrue(new LinearInequality(InequalityType.LESS_THAN, polynomial(Double.NaN, 0), polynomial(1))
                .exactValues().isEmpty());
        final PolynomialInequality notANumber = new PolynomialInequality(InequalityType.LESS_THAN,
                polynomial(1, Double.NaN, 0), polynomial(0));
        assertTrue(notANumber.exactValues().isEmpty());
        // Its test point gives NaN, which satisfies no inequality.
        assertEquals(RealSet.empty(), notANumber.solve());
    }

    @Test
    void sidesThatStandForTheSameSlopeAreLeftToTheDoubles() {
        // 0.30000000000000004x and 0.3x both read as 3/10 x, though their doubles differ.
        final LinearInequality inequality = new LinearInequality(InequalityType.LESS_THAN,
                polynomial(0.1 + 0.2, 0), polynomial(0.3, 1));
        assertTrue(inequality.exactValues().isEmpty());
        assertEquals(1, inequality.solve().getIntervals().size());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "(x - 1)(x - 2)(x - 3) <= 0; (-∞, 1] ∪ [2, 3]",
            "(x - 1)(x - 2)(x - 3) > 0; (1, 2) ∪ (3, ∞)",
            "x^3 - 2x > 0; (-√2, 0) ∪ (√2, ∞)",
            "x^3 < 2; (-∞, 2^(1/3))",
            "x^4 - 5x^2 + 6 <= 0; [-√3, -√2] ∪ [√2, √3]",
            "(3x - 1)(x^2 - 2) >= 0; [-√2, 1/3] ∪ [√2, ∞)",
            "(x - 1)^2 (x + 2) < 0; (-∞, -2)",
            "x^4 + 1 > 0; (-∞, ∞)"})
    void higherDegreesGiveExactBounds(final String inequality, final String expected) {
        assertEquals(expected, exactAnswer(inequality));
    }

    @Test
    void aHigherDegreeRootWithNoExactFormStaysADecimal() {
        // x^5 - x - 1 has one real root, about 1.1673, with no exact form here
        final GeneralInequality inequality = Functions.parseInequality("x^5 - x - 1 > 0");
        assertTrue(inequality.exactValues().isEmpty());
        assertEquals(1, inequality.solve().getIntervals().size());
        assertEquals(1.1673039782614187, inequality.solve().getIntervals().get(0).getLowerBound(), 1e-12);
        final List<Step> steps = new PolynomialInequality(InequalityType.GREATER_THAN,
                polynomial(1, 0, 0, 0, -1, -1), polynomial(0)).solveWithSteps().steps();
        assertTrue(steps.stream().anyMatch(step -> step.latex().contains("1.1673")), steps.toString());
        assertTrue(steps.stream().anyMatch(step -> String.valueOf(step.values().get("roots")).startsWith("1.1673")),
                steps.toString());
    }

    @Test
    void theHigherDegreeStepsShowTheExactRoots() {
        final List<Step> steps = new PolynomialInequality(InequalityType.LESS_THAN_OR_EQUAL_TO,
                polynomial(1, -6, 11, -6), polynomial(0)).solveWithSteps().steps();
        assertTrue(steps.stream().anyMatch(step -> "1, 2, 3".equals(step.values().get("roots"))), steps.toString());
        assertTrue(steps.stream().anyMatch(step -> "(2, 3)".equals(step.values().get("interval"))), steps.toString());
    }

    @Test
    void manyRootsAreFoundExactlyAndQuickly() {
        final StringBuilder product = new StringBuilder("(x - 1)");
        for (int k = 2; k <= 12; k++) {
            product.append("(x - ").append(k).append(")");
        }
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            final GeneralInequality inequality = Functions.parseInequality(product + " < 0");
            assertEquals("(1, 2) ∪ (3, 4) ∪ (5, 6) ∪ (7, 8) ∪ (9, 10) ∪ (11, 12)",
                    inequality.solve().toString(inequality.exactValues()));
        });
    }

    @Test
    void anInequalityBetweenOtherFunctionsCannotGiveExactValues() {
        final GeneralInequality inequality = Functions.parseInequality("sin(x) < 1");
        assertThrows(UnsupportedOperationException.class, inequality::exactValues);
        final GeneralInequality polynomialLeft = Functions.parseInequality("x < sin(x)");
        assertTrue(polynomialLeft.getLeftSide() instanceof PolynomialFunction);
        assertThrows(UnsupportedOperationException.class, polynomialLeft::exactValues);
    }

    @Test
    void theLinearStepsShowTheExactBound() {
        assertEquals(List.of(
                Step.of("inequality.collect", "3x > 1"),
                Step.of("inequality.divide", "x > \\frac{1}{3}", Map.of("a", "3")),
                Step.of("inequality.interval", "x \\in (\\frac{1}{3}, \\infty)")),
                new LinearInequality(InequalityType.GREATER_THAN, polynomial(3, 0), polynomial(1)).solveWithSteps().steps());
        assertEquals(List.of(
                Step.of("inequality.collect", "\\frac{1}{3}x < \\frac{1}{9}"),
                Step.of("inequality.divide", "x < \\frac{1}{3}", Map.of("a", "1/3")),
                Step.of("inequality.interval", "x \\in (-\\infty, \\frac{1}{3})")),
                new LinearInequality(InequalityType.LESS_THAN, polynomial(1.0 / 3, 0), polynomial(1.0 / 9))
                        .solveWithSteps().steps());
    }

    @Test
    void theLinearStepsOfSidesThatStandForTheSameSlopeUseDoubles() {
        final List<Step> steps = new LinearInequality(InequalityType.LESS_THAN,
                polynomial(0.1 + 0.2, 0), polynomial(0.3, 1)).solveWithSteps().steps();
        assertEquals("inequality.divide", steps.get(1).rule());
    }

    @Test
    void theQuadraticStepsShowTheExactRoots() {
        final List<Step> steps = new PolynomialInequality(InequalityType.LESS_THAN, polynomial(1, 0, 0), polynomial(2))
                .solveWithSteps().steps();
        assertEquals(Step.of("inequality.roots", "x^{2} - 2 = 0 \\iff x \\in \\{-\\sqrt{2}, \\sqrt{2}\\}",
                Map.of("roots", "-√2, √2")), steps.get(1));
        assertEquals(Step.of("inequality.testDropped", "x = -3: \\quad 7 \\ge 0",
                test("(-∞, -√2)", "-3", "7")), steps.get(2));
        assertEquals(Step.of("inequality.testKept", "x = 0: \\quad -2 < 0", test("(-√2, √2)", "0", "-2")), steps.get(3));
        assertEquals(Step.of("inequality.testDropped", "x = 3: \\quad 7 \\ge 0", test("(√2, ∞)", "3", "7")),
                steps.get(4));
        assertEquals(Step.of("inequality.interval", "x \\in (-\\sqrt{2}, \\sqrt{2})"), steps.get(6));
    }

    @Test
    void aTestPointBetweenFractionsIsAFraction() {
        // 12x² - 10x + 2 = 2(2x - 1)(3x - 1): roots 1/3 and 1/2, tested at their midpoint 5/12.
        final List<Step> steps = new PolynomialInequality(InequalityType.LESS_THAN, polynomial(12, -10, 2), polynomial(0))
                .solveWithSteps().steps();
        assertEquals(Map.of("roots", "1/3, 1/2"), steps.get(0).values());
        assertEquals(test("(1/3, 1/2)", "5/12", "-1/12"), steps.get(2).values());
        assertEquals("x = \\frac{5}{12}: \\quad -\\frac{1}{12} < 0", steps.get(2).latex());
        assertEquals(Step.of("inequality.interval", "x \\in (\\frac{1}{3}, \\frac{1}{2})"), steps.get(5));
    }

    @Test
    void aHigherDegreeKeepsItsDecimalSteps() {
        final List<Step> steps = new PolynomialInequality(InequalityType.GREATER_THAN, polynomial(1, 0, -4, 0), polynomial(0))
                .solveWithSteps().steps();
        assertEquals(Map.of("roots", "-2, 0, 2"), steps.get(0).values());
    }

    @Test
    void manyQuadraticInequalitiesAreExactAndQuick() {
        for (int k = 1; k <= 2_000; k++) {
            final PolynomialInequality inequality = new PolynomialInequality(InequalityType.LESS_THAN,
                    polynomial(k, 0, -2.0 * k * k), polynomial(0));
            final RealSet answer = inequality.solve();
            assertEquals(sqrt(2L * k), inequality.exactValues().get(answer.getIntervals().get(0).getUpperBound()));
        }
    }

    /** The values of a test step of a polynomial in x, in the order variable, interval, point, value. */
    private static Map<String, String> test(final String interval, final String point, final String value) {
        final Map<String, String> values = new LinkedHashMap<>();
        values.put("variable", "x");
        values.put("interval", interval);
        values.put("point", point);
        values.put("value", value);
        return values;
    }
}
