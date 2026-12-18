package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.LinkedList;
import java.util.List;

import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COTANGENT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.TANGENT;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link TrigonometricFunction#getRange()}: the values the function takes over the
 * inner function's range of angles. Asymptote values (±∞) are never part of the range.
 */
public class TrigonometricRangeTests {

    private static final double DELTA = 1e-12;
    private static final double PI = Math.PI;

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    /**
     * An inner function whose values are exactly the given angles: x, reporting a narrower
     * range. It stands in for any inner function with that range, so each test can pick the
     * angles directly.
     */
    private static Function angles(final Range... ranges) {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "g", "x") {
            @Override
            public RealSet getRange() {
                return RealSet.of(ranges);
            }
        };
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder().funcName("t").varName("x")
                .trigonometricFunctionType(type).innerFunction(inner).build();
    }

    private static RealSet rangeOf(final TrigonometricFunctionType type, final Range angles) {
        return trig(type, angles(angles)).getRange();
    }

    private static void assertRanges(final List<Range> expected, final RealSet values) {
        final List<Range> actual = values.getIntervals();
        assertEquals(expected.size(), actual.size(), "ranges: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getLowerBound(), actual.get(i).getLowerBound(), DELTA, "lower bound of " + actual);
            assertEquals(expected.get(i).getUpperBound(), actual.get(i).getUpperBound(), DELTA, "upper bound of " + actual);
            assertEquals(expected.get(i).isIncludeLowerBound(), actual.get(i).isIncludeLowerBound(), "lower bound included in " + actual);
            assertEquals(expected.get(i).isIncludeUpperBound(), actual.get(i).isIncludeUpperBound(), "upper bound included in " + actual);
        }
    }

    private static List<Range> wholeRange(final TrigonometricFunctionType type) {
        switch (type) {
            case SINE:
            case COSINE:
                return List.of(Range.closed(-1, 1));
            case SECANT:
            case COSECANT:
                return List.of(Range.atMost(-1), Range.atLeast(1));
            default:
                return List.of(Range.all());
        }
    }

    @Nested
    class WholeRange {

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void allAnglesGiveTheWholeRange(final TrigonometricFunctionType type) {
            // sin x ... cot x for every real x
            assertRanges(wholeRange(type), trig(type, polynomial(1, 0)).getRange());
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void halfUnboundedAnglesGiveTheWholeRange(final TrigonometricFunctionType type) {
            // sin(x²) ... cot(x²): x² takes every value in [0, ∞)
            assertRanges(wholeRange(type), trig(type, polynomial(1, 0, 0)).getRange());
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void anglesLongerThanOnePeriodGiveTheWholeRange(final TrigonometricFunctionType type) {
            // [0, 7] is longer than 2π ≈ 6.28
            assertRanges(wholeRange(type), rangeOf(type, Range.closed(0, 7)));
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void noAnglesGiveNoValues(final TrigonometricFunctionType type) {
            assertRanges(List.of(), trig(type, angles()).getRange());
        }

        @ParameterizedTest
        @EnumSource(value = TrigonometricFunctionType.class, names = {"SINE", "COSINE", "SECANT", "COSECANT"})
        void oneClosedPeriodGivesTheWholeRange(final TrigonometricFunctionType type) {
            assertRanges(wholeRange(type), rangeOf(type, Range.closed(0, 2 * PI)));
            assertRanges(wholeRange(type), rangeOf(type, Range.closedOpen(-PI / 2, 3 * PI / 2)));
        }
    }

    @Nested
    class Sine {

        @Test
        void firstQuarterTurn() {
            assertRanges(List.of(Range.closed(0, 1)), rangeOf(SINE, Range.closed(0, PI / 2)));
        }

        @Test
        void openFirstQuarterTurnLeavesBothEndsOut() {
            assertRanges(List.of(Range.open(0, 1)), rangeOf(SINE, Range.open(0, PI / 2)));
        }

        @Test
        void peakInsideTheAnglesIsIncluded() {
            // (0, π): sin reaches 1 at π/2 but 0 only at the excluded ends
            assertRanges(List.of(Range.openClosed(0, 1)), rangeOf(SINE, Range.open(0, PI)));
        }

        @Test
        void sixthsOfATurn() {
            // [π/6, 5π/6]: from 1/2 up to 1 at π/2 and back to 1/2
            assertRanges(List.of(Range.closed(0.5, 1)), rangeOf(SINE, Range.closed(PI / 6, 5 * PI / 6)));
        }

        @Test
        void openPeriodMissesTheMinimumAtItsEnds() {
            // (-π/2, 3π/2) is one period long, but -1 is only reached at its excluded ends
            assertRanges(List.of(Range.openClosed(-1, 1)), rangeOf(SINE, Range.open(-PI / 2, 3 * PI / 2)));
        }

        @Test
        void singleAngle() {
            assertRanges(List.of(Range.singleton(1.0)), rangeOf(SINE, Range.singleton(PI / 2)));
            assertRanges(List.of(Range.singleton(0.0)), rangeOf(SINE, Range.singleton(PI)));
        }

        @Test
        void farFromZero() {
            // [100π, 100π + π/2] behaves like [0, π/2]
            assertRanges(List.of(Range.closed(0, 1)), rangeOf(SINE, Range.closed(100 * PI, 100 * PI + PI / 2)));
        }

        @Test
        void severalAngleRangesAreJoined() {
            // [0, π/6] gives [0, 1/2], [π/2, π/2] gives {1}, [-π/2, -π/6] gives [-1, -1/2]
            assertRanges(List.of(Range.closed(-1, -0.5), Range.closed(0, 0.5), Range.singleton(1.0)),
                    trig(SINE, angles(Range.closed(0, PI / 6), Range.singleton(PI / 2), Range.closed(-PI / 2, -PI / 6)))
                            .getRange());
        }
    }

    @Nested
    class Cosine {

        @Test
        void halfTurn() {
            assertRanges(List.of(Range.closed(-1, 1)), rangeOf(COSINE, Range.closed(0, PI)));
        }

        @Test
        void openHalfTurn() {
            assertRanges(List.of(Range.open(-1, 1)), rangeOf(COSINE, Range.open(0, PI)));
        }

        @Test
        void thirdToQuarterTurn() {
            // [π/3, π/2]: cos falls from 1/2 to 0
            assertRanges(List.of(Range.closed(0, 0.5)), rangeOf(COSINE, Range.closed(PI / 3, PI / 2)));
        }

        @Test
        void peakAtZeroInsideTheAngles() {
            // (-π/2, π/2): cos reaches 1 at 0, and 0 only at the excluded ends
            assertRanges(List.of(Range.openClosed(0, 1)), rangeOf(COSINE, Range.open(-PI / 2, PI / 2)));
        }

        @Test
        void constantInnerFunction() {
            // cos π
            assertRanges(List.of(Range.singleton(-1.0)),
                    trig(COSINE, PolynomialFunction.constant(PI, "c", "x")).getRange());
        }
    }

    @Nested
    class Tangent {

        @Test
        void quarterTurnAroundZero() {
            assertRanges(List.of(Range.open(-1, 1)), rangeOf(TANGENT, Range.open(-PI / 4, PI / 4)));
        }

        @Test
        void upToAnAsymptote() {
            // [0, π/2): tan runs from 0 up to +∞
            assertRanges(List.of(Range.atLeast(0)), rangeOf(TANGENT, Range.closedOpen(0, PI / 2)));
        }

        @Test
        void asymptoteAtAnIncludedEndIsLeftOut() {
            // [0, π/2]: tan(π/2) is evaluated as ±∞, which is not a value in the range
            assertRanges(List.of(Range.atLeast(0)), rangeOf(TANGENT, Range.closed(0, PI / 2)));
        }

        @Test
        void startingAtAnAsymptote() {
            // [π/2, π]: tan runs from -∞ up to 0
            assertRanges(List.of(Range.atMost(0)), rangeOf(TANGENT, Range.closed(PI / 2, PI)));
        }

        @Test
        void asymptoteInsideSplitsTheValues() {
            // (π/4, 3π/4): (1, ∞) before π/2 and (-∞, -1) after it
            assertRanges(List.of(Range.lessThan(-1), Range.greaterThan(1)),
                    rangeOf(TANGENT, Range.open(PI / 4, 3 * PI / 4)));
        }

        @Test
        void halfOpenPeriodGivesAllReals() {
            // [0, π): [0, ∞) before π/2 and (-∞, 0) after it
            assertRanges(List.of(Range.all()), rangeOf(TANGENT, Range.closedOpen(0, PI)));
        }

        @Test
        void openPeriodMissesZero() {
            // (0, π): 0 is only reached at the excluded ends
            assertRanges(Range.allExcept(0.0), rangeOf(TANGENT, Range.open(0, PI)));
        }

        @Test
        void periodBetweenTwoAsymptotes() {
            // [-π/2, π/2]: both ends are asymptotes, the inside gives every real
            assertRanges(List.of(Range.all()), rangeOf(TANGENT, Range.closed(-PI / 2, PI / 2)));
        }

        @Test
        void singleAngle() {
            assertRanges(List.of(Range.singleton(1.0)), rangeOf(TANGENT, Range.singleton(PI / 4)));
            assertRanges(List.of(Range.singleton(0.0)), rangeOf(TANGENT, Range.singleton(PI)));
        }

        @Test
        void singleAsymptoteHasNoValue() {
            assertRanges(List.of(), rangeOf(TANGENT, Range.singleton(PI / 2)));
            assertRanges(List.of(), rangeOf(TANGENT, Range.singleton(3 * PI / 2)));
        }

        @Test
        void squareRootInnerFunction() {
            // tan √(π²/16 - x²): the root takes every value in [0, π/4]
            final double quarterPiSquared = PI * PI / 16;
            assertRanges(List.of(Range.closed(0, 1)),
                    trig(TANGENT, new SquareRootFunction("r", "x", polynomial(-1, 0, quarterPiSquared))).getRange());
        }
    }

    @Nested
    class Cotangent {

        @Test
        void downFromAnAsymptote() {
            // (0, π/2]: cot falls from +∞ to 0
            assertRanges(List.of(Range.atLeast(0)), rangeOf(COTANGENT, Range.openClosed(0, PI / 2)));
        }

        @Test
        void quarterTurnAroundAQuarterTurn() {
            // [π/4, 3π/4]: cot falls from 1 to -1
            assertRanges(List.of(Range.closed(-1, 1)), rangeOf(COTANGENT, Range.closed(PI / 4, 3 * PI / 4)));
        }

        @Test
        void asymptoteInsideSplitsTheValues() {
            // (-π/4, π/4): (-∞, -1) before 0 and (1, ∞) after it
            assertRanges(List.of(Range.lessThan(-1), Range.greaterThan(1)),
                    rangeOf(COTANGENT, Range.open(-PI / 4, PI / 4)));
        }

        @Test
        void endingAtAnAsymptote() {
            // [π/2, π]: cot falls from 0 to -∞
            assertRanges(List.of(Range.atMost(0)), rangeOf(COTANGENT, Range.closed(PI / 2, PI)));
        }

        @Test
        void singleAsymptoteHasNoValue() {
            assertRanges(List.of(), rangeOf(COTANGENT, Range.singleton(0.0)));
            assertRanges(List.of(), rangeOf(COTANGENT, Range.singleton(PI)));
        }

        @Test
        void singleAngle() {
            assertRanges(List.of(Range.singleton(0.0)), rangeOf(COTANGENT, Range.singleton(PI / 2)));
        }
    }

    @Nested
    class Secant {

        @Test
        void upToAThirdOfAHalfTurn() {
            // [0, π/3]: cos falls from 1 to 1/2, so sec rises from 1 to 2
            assertRanges(List.of(Range.closed(1, 2)), rangeOf(SECANT, Range.closed(0, PI / 3)));
        }

        @Test
        void halfTurnCrossesTheAsymptote() {
            // [0, π]: cos takes [-1, 1], so sec takes everything outside (-1, 1)
            assertRanges(List.of(Range.atMost(-1), Range.atLeast(1)), rangeOf(SECANT, Range.closed(0, PI)));
        }

        @Test
        void betweenTwoAsymptotes() {
            // (-π/2, π/2): cos takes (0, 1]
            assertRanges(List.of(Range.atLeast(1)), rangeOf(SECANT, Range.open(-PI / 2, PI / 2)));
        }

        @Test
        void startingAtAnAsymptote() {
            // [π/2, π]: cos takes [-1, 0]; 0 is the asymptote
            assertRanges(List.of(Range.atMost(-1)), rangeOf(SECANT, Range.closed(PI / 2, PI)));
        }

        @Test
        void singleAsymptoteHasNoValue() {
            assertRanges(List.of(), rangeOf(SECANT, Range.singleton(PI / 2)));
        }
    }

    @Nested
    class Cosecant {

        @Test
        void sixthToQuarterTurn() {
            // [π/6, π/2]: sin rises from 1/2 to 1, so csc falls from 2 to 1
            assertRanges(List.of(Range.closed(1, 2)), rangeOf(COSECANT, Range.closed(PI / 6, PI / 2)));
        }

        @Test
        void firstHalfTurn() {
            // (0, π): sin takes (0, 1]
            assertRanges(List.of(Range.atLeast(1)), rangeOf(COSECANT, Range.open(0, PI)));
        }

        @Test
        void secondHalfTurn() {
            // (π, 2π): sin takes [-1, 0)
            assertRanges(List.of(Range.atMost(-1)), rangeOf(COSECANT, Range.open(PI, 2 * PI)));
        }

        @Test
        void openEndsLeaveTheirValuesOut() {
            // (π/6, π/2): sin takes (1/2, 1), so csc takes (1, 2)
            assertRanges(List.of(Range.open(1, 2)), rangeOf(COSECANT, Range.open(PI / 6, PI / 2)));
        }
    }
}
