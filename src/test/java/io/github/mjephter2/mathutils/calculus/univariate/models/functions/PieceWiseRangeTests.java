package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link PolynomialFunction#getRange(Range)} (a polynomial's values over a range) and
 * {@link PieceWiseFunction#getRange()}, which uses it.
 */
public class PieceWiseRangeTests {

    private static final double DELTA = 1e-9;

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

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder()
                .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(polynomial(1, 0)).build();
    }

    private static PieceWiseFunction pieces(final Object... functionsAndRanges) {
        final Map<Function, Range> map = new LinkedHashMap<>();
        for (int i = 0; i < functionsAndRanges.length; i += 2) {
            map.put((Function) functionsAndRanges[i], (Range) functionsAndRanges[i + 1]);
        }
        return new PieceWiseFunction("f", "x", map);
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

    @Nested
    class PolynomialOverARange {

        @Test
        void wholeLineMatchesGetRange() {
            assertRanges(polynomial(1, 0, 0).getRange().getIntervals(), polynomial(1, 0, 0).getRange(Range.all()));
            assertRanges(polynomial(1, 0, 0, 0).getRange().getIntervals(), polynomial(1, 0, 0, 0).getRange(Range.all()));
        }

        @Test
        void turningPointInsideIsReached() {
            // x² over (-1, 2): 0 at x = 0, up towards 4 at the excluded end
            assertRanges(List.of(Range.closedOpen(0, 4)), polynomial(1, 0, 0).getRange(Range.open(-1, 2)));
        }

        @Test
        void valueAtAnIncludedBoundIsReachedEvenIfTheOtherEndIsOpen() {
            // x² over [-2, 1): 4 at x = -2
            assertRanges(List.of(Range.closed(0, 4)), polynomial(1, 0, 0).getRange(Range.closedOpen(-2, 1)));
            // x² over (-1, 1): 1 only at the excluded ends
            assertRanges(List.of(Range.closedOpen(0, 1)), polynomial(1, 0, 0).getRange(Range.open(-1, 1)));
        }

        @Test
        void monotoneOverTheRange() {
            // 2x + 1 over (0, 3] gives (1, 7]
            assertRanges(List.of(Range.openClosed(1, 7)), polynomial(2, 1).getRange(Range.openClosed(0, 3)));
            // -x over [0, ∞) gives (-∞, 0]
            assertRanges(List.of(Range.atMost(0)), polynomial(-1, 0).getRange(Range.atLeast(0)));
        }

        @Test
        void cubicWithBothTurningPointsInside() {
            // x³ - 3x over [-2, 2]: local max 2 at x = -1 and at x = 2, local min -2 at x = 1 and x = -2
            assertRanges(List.of(Range.closed(-2, 2)), polynomial(1, 0, -3, 0).getRange(Range.closed(-2, 2)));
            // over (-2, 2): still ±2, reached at x = ∓1
            assertRanges(List.of(Range.closed(-2, 2)), polynomial(1, 0, -3, 0).getRange(Range.open(-2, 2)));
        }

        @Test
        void halfLineEvenDegree() {
            // x² over (-∞, -1] gives [1, ∞)
            assertRanges(List.of(Range.atLeast(1)), polynomial(1, 0, 0).getRange(Range.atMost(-1)));
        }

        @Test
        void singlePointAndConstants() {
            assertRanges(List.of(Range.singleton(4.0)), polynomial(1, 0, 0).getRange(Range.singleton(2.0)));
            assertRanges(List.of(Range.singleton(3.0)), polynomial(3).getRange(Range.open(0, 1)));
            assertRanges(List.of(Range.singleton(0.0)), polynomial().getRange(Range.open(0, 1)));
        }
    }

    @Nested
    class PieceWise {

        @Test
        void constantPieces() {
            // 0 below 0, 1 from 0 on
            assertRanges(List.of(Range.singleton(0.0), Range.singleton(1.0)),
                    pieces(constant(0), Range.lessThan(0), constant(1), Range.atLeast(0)).getRange());
        }

        @Test
        void absoluteValueFromTwoLines() {
            // -x below 0, x from 0 on: [0, ∞)
            assertRanges(List.of(Range.atLeast(0)),
                    pieces(polynomial(-1, 0), Range.lessThan(0), polynomial(1, 0), Range.atLeast(0)).getRange());
        }

        @Test
        void piecesThatLeaveAGap() {
            // x on [0, 1) and x + 2 on [1, 2]: [0, 1) ∪ [3, 4]
            assertRanges(List.of(Range.closedOpen(0, 1), Range.closed(3, 4)),
                    pieces(polynomial(1, 0), Range.closedOpen(0, 1), polynomial(1, 2), Range.closed(1, 2)).getRange());
        }

        @Test
        void piecesThatOverlapInValue() {
            // x² on [-2, 0] gives [0, 4], 2x on (0, 3) gives (0, 6): together [0, 6)
            assertRanges(List.of(Range.closedOpen(0, 6)),
                    pieces(polynomial(1, 0, 0), Range.closed(-2, 0), polynomial(2, 0), Range.open(0, 3)).getRange());
        }

        @Test
        void onePieceOnly() {
            // x² - 1 on [-1, 1]: [-1, 0]
            assertRanges(List.of(Range.closed(-1, 0)), pieces(polynomial(1, 0, -1), Range.closed(-1, 1)).getRange());
        }

        @Test
        void pieceCoveringItsWholeDomainUsesItsRange() {
            // √x on [0, ∞) gives [0, ∞); -1 below 0
            assertRanges(List.of(Range.singleton(-1.0), Range.atLeast(0)),
                    pieces(constant(-1), Range.lessThan(0),
                            new SquareRootFunction("r", "x", polynomial(1, 0)), Range.atLeast(0)).getRange());
        }

        @Test
        void pieceCoveringMoreThanItsDomainUsesItsRange() {
            // ln x on [-1, ∞) is only defined on (0, ∞), where it takes every real
            assertRanges(List.of(Range.all()),
                    pieces(new NaturalLogFunction("l", "x", polynomial(1, 0)), Range.atLeast(-1)).getRange());
        }

        @Test
        void pieceOutsideItsDomainAddsNothing() {
            // ln x on (-∞, -1] is never defined; x² on (-1, ∞) gives [0, ∞)
            assertRanges(List.of(Range.atLeast(0)),
                    pieces(new NaturalLogFunction("l", "x", polynomial(1, 0)), Range.atMost(-1),
                            polynomial(1, 0, 0), Range.greaterThan(-1)).getRange());
        }

        @Test
        void sineOnAllRealsUsesItsRange() {
            assertRanges(List.of(Range.closed(-1, 1)), pieces(sine(), Range.all()).getRange());
        }

        @Test
        void otherPiecesCutShortThrow() {
            // sin x on [0, 1]
            assertThrows(UnsupportedOperationException.class, () -> pieces(sine(), Range.closed(0, 1)).getRange());
            // √x on [0, 4]
            assertThrows(UnsupportedOperationException.class,
                    () -> pieces(new SquareRootFunction("r", "x", polynomial(1, 0)), Range.closed(0, 4)).getRange());
        }
    }
}
