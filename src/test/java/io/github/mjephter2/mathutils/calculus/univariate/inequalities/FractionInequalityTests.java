package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests for inequalities whose sides have fractions of polynomials.
 */
class FractionInequalityTests {

    /** The answer of an inequality, with its bounds written exactly. */
    private static String answer(final String inequality) {
        final GeneralInequality parsed = Functions.parseInequality(inequality);
        return parsed.solve().toString(parsed.exactValues());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "(x - 1)/(x + 2) <= 0 | (-2, 1]",
        "(x - 1)/(x + 2) < 0  | (-2, 1)",
        "(x - 1)/(x + 2) >= 0 | (-∞, -2) ∪ [1, ∞)",
        "(x - 1)/(x + 2) > 0  | (-∞, -2) ∪ (1, ∞)",
    })
    void eachSignKeepsItsSideOfTheZeroAndNeverTheZeroOfTheDenominator(final String inequality, final String expected) {
        assertEquals(expected, answer(inequality));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "1/x > 1                | (0, 1)",
        "5 > 1/y                | (-∞, 0) ∪ (1/5, ∞)",
        "1/x < x                | (-1, 0) ∪ (1, ∞)",
        "2/x + 3/(x + 1) >= 1   | (-1, 2 - √6] ∪ (0, 2 + √6]",
        "1/(x - 1) <= 1/(x + 1) | (-1, 1)",
        "x*(1/x) > 0            | (-∞, 0) ∪ (0, ∞)",
        "(x + 1/x)^2 > 4        | (-∞, -1) ∪ (-1, 0) ∪ (0, 1) ∪ (1, ∞)",
    })
    void theVariableCanBeOnBothSidesAndInSeveralFractions(final String inequality, final String expected) {
        assertEquals(expected, answer(inequality));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "1/x < x/2            | (-√2, 0) ∪ (√2, ∞)",
        "1/(x^2 - 2) < 0      | (-√2, √2)",
        "1/(y^3 - 2) > 0      | (2^(1/3), ∞)",
        "1/(3x - 1) < 0.1     | (-∞, 1/3) ∪ (11/3, ∞)",
        "1/(x*(x + 1)) > 1    | ((-1 - √5)/2, -1) ∪ (0, (-1 + √5)/2)",
    })
    void boundsAreExact(final String inequality, final String expected) {
        assertEquals(expected, answer(inequality));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "(x^2 - 1)/(x - 1) > 0             | (-1, 1) ∪ (1, ∞)",
        "(x^2 - 1)/(x - 1) >= 2            | (1, ∞)",
        "(x - 1)(x - 3)/(x - 2)^2 <= 0     | [1, 2) ∪ (2, 3]",
        "1/x^2 > 0                         | (-∞, 0) ∪ (0, ∞)",
        "1/(1/x) > 0                       | (0, ∞)",
        "1/(1/x + 1) <= 2                  | (-∞, -2] ∪ (-1, 0) ∪ (0, ∞)",
        "0/x + x < 1                       | (-∞, 0) ∪ (0, 1)",
        "1/(x^2 - 2) < 1/(x^4 - 4)         | (-√2, √2)",
    })
    void pointsWhereASideIsUndefinedAreLeftOut(final String inequality, final String expected) {
        assertEquals(expected, answer(inequality));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "1/(x^2 + 1) > 0   | (-∞, ∞)",
        "1/(x^2 + 1) < 0   | ∅",
        "1/x^2 <= 0        | ∅",
        "x/x >= 1          | (-∞, 0) ∪ (0, ∞)",
        "x/x > 1           | ∅",
        "1/x <= 1/x        | (-∞, 0) ∪ (0, ∞)",
        "1/x < 1/x         | ∅",
        "1/(x - x) > 0     | ∅",
        "1/(1/x - 1/x) > 0 | ∅",
    })
    void theAnswerCanBeEveryNumberWhereDefinedOrNone(final String inequality, final String expected) {
        assertEquals(expected, answer(inequality));
    }

    @Test
    void pointsKnownOnlyAsDecimalsAreMatchedBetweenTheSides() {
        final String both = "1/(x^5 - x - 1) <= 1/(2x^5 - 2x - 2)";
        final RealSet solution = Functions.parseInequality(both).solve();
        assertEquals(1, solution.getIntervals().size());
        final Range interval = solution.getIntervals().get(0);
        assertEquals(Double.NEGATIVE_INFINITY, interval.getLowerBound());
        assertEquals(1.1673039782614187, interval.getUpperBound(), 1e-12);
    }

    @Test
    void nearbyExactPointsAreToldApart() {
        assertEquals("(1, 10000000001/10000000000)", answer("1/(x - 1) - 1/(x - 1.0000000001) > 0"));
        assertEquals("(1/1000000, 1/500000)", answer("1/(1000000x - 1) > 1/(1000000x - 2)"));
    }

    @Test
    void equalAndNotEqualCompareTheSidesWhereBothAreDefined() {
        assertEquals("{2}", solve("(x - 2)/(x + 2)", InequalityType.EQUAL_TO).toString());
        assertEquals("(-∞, -2) ∪ (-2, 2) ∪ (2, ∞)", solve("(x - 2)/(x + 2)", InequalityType.NOT_EQUAL_TO).toString());
    }

    private static RealSet solve(final String left, final InequalityType type) {
        return GeneralInequality.builder().leftSide(Functions.parseUnivariate(left)).type(type)
                .rightSide(new ConstantFunction("c", 0)).build().solve();
    }

    @Test
    void coefficientsWithoutASimpleExactValueAreComparedAsDecimals() {
        final RealSet solution = Functions.parseInequality("1/(x - pi) > 0").solve();
        assertEquals(RealSet.of(Range.greaterThan(Math.PI)), solution);
        assertEquals(RealSet.of(Range.lessThan(0), Range.greaterThan(1 / Math.PI)),
                Functions.parseInequality("1/x < pi").solve());
    }

    @ParameterizedTest
    @ValueSource(strings = {"sqrt(x) > 1", "1/sqrt(x) > 1", "2^x/x > 0", "x*2^x > 0", "x*sqrt(x) > 1",
        "1/2^x > x", "x*sin(x) > 0", "x*abs(x) > 1",
        "1/x + sqrt(x) > 1", "1/x < ln(x)"})
    void otherFunctionsAreStillNotSolved(final String text) {
        final GeneralInequality inequality = Functions.parseInequality(text);
        assertThrows(UnsupportedOperationException.class, inequality::solve);
        assertThrows(UnsupportedOperationException.class, inequality::exactValues);
    }

    /** Compares the answer with the values of the sides at many points, for random fractions. */
    @Test
    void theAnswerHoldsExactlyWhereTheValuesOfTheSidesDo() {
        final Random random = new Random(20261226);
        final InequalityType[] types = {InequalityType.LESS_THAN, InequalityType.LESS_THAN_OR_EQUAL_TO,
            InequalityType.GREATER_THAN, InequalityType.GREATER_THAN_OR_EQUAL_TO};
        for (int i = 0; i < 200; i++) {
            final String text = fraction(random) + " + " + fraction(random) + " " + types[i % 4].getSymbol() + " "
                    + fraction(random);
            final GeneralInequality inequality = Functions.parseInequality(text);
            final RealSet solution = inequality.solve();
            for (int k = -60; k <= 60; k++) {
                final ExactNumber x = ExactNumber.fraction(k, 12);
                assertEquals(holds(inequality, x), solution.contains(x.doubleValue()), text + " at " + x);
            }
        }
    }

    private static String fraction(final Random random) {
        return "(" + polynomial(random) + ")/(" + polynomial(random) + ")";
    }

    private static String polynomial(final Random random) {
        return (1 + random.nextInt(4)) + "x^" + random.nextInt(3) + " + " + (1 + random.nextInt(4)) + "x - " + random.nextInt(5);
    }

    private static boolean holds(final GeneralInequality inequality, final ExactNumber x) {
        final UnivariateFunction left = inequality.getLeftSide();
        final UnivariateFunction right = inequality.getRightSide();
        if (left.exactValueAt(x).isEmpty() || right.exactValueAt(x).isEmpty()) {
            return false;
        }
        final int sign = ((ExactNumber) left.exactValueAt(x).get())
                .subtract((ExactNumber) right.exactValueAt(x).get()).signum();
        return switch (inequality.getType()) {
            case LESS_THAN -> sign < 0;
            case LESS_THAN_OR_EQUAL_TO -> sign <= 0;
            case GREATER_THAN -> sign > 0;
            default -> sign >= 0;
        };
    }

    @Test
    void aFractionWithManyZerosIsSolvedQuickly() {
        final String top = IntStream.rangeClosed(1, 10).mapToObj(i -> "(x - " + 2 * i + ")").collect(Collectors.joining("*"));
        final String bottom = IntStream.rangeClosed(1, 10).mapToObj(i -> "(x - " + (2 * i - 1) + ")").collect(Collectors.joining("*"));
        final String expected = IntStream.rangeClosed(1, 10).mapToObj(i -> "(" + (2 * i - 1) + ", " + 2 * i + "]")
                .collect(Collectors.joining(" ∪ "));
        assertEquals(expected, assertTimeoutPreemptively(Duration.ofSeconds(20),
                () -> answer(top + "/(" + bottom + ") <= 0")));
    }
}
