package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * getMaxValue() and getMinValue() of piecewise functions, which look at each piece only over the
 * range where it applies (they used to take each piece's max or min over its whole domain).
 */
public class PieceWiseMaxMinTests {

    /** The polynomial with these coefficients, highest power first. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i <= degree; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static ConstantFunction constant(final double value) {
        return new ConstantFunction("c", value, false);
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder().funcName("g").varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE).innerFunction(polynomial(1, 0)).build();
    }

    private static AbsoluteValueFunction abs(final Function inner) {
        return AbsoluteValueFunction.builder().funcName("a").varName("x").innerFunction(inner).build();
    }

    private static PieceWiseFunction pieces(final Object... functionsAndRanges) {
        final Map<Function, Range> map = new LinkedHashMap<>();
        for (int i = 0; i < functionsAndRanges.length; i += 2) {
            map.put((Function) functionsAndRanges[i], (Range) functionsAndRanges[i + 1]);
        }
        return new PieceWiseFunction("f", "x", map);
    }

    @Nested
    class MaxValue {

        @Test
        void eachPieceIsLimitedToItsRange() {
            // x² on [-1, 2] and 1 on (2, 5]: x² alone is unbounded, but on [-1, 2] it is at most 4
            assertEquals(4.0, pieces(polynomial(1, 0, 0), Range.closed(-1, 2), constant(1), Range.openClosed(2, 5))
                    .getMaxValue(), 1e-12);
        }

        @Test
        void highestPieceWins() {
            // sin x on [0, π/2] and 3 on (π/2, 4]
            assertEquals(3.0, pieces(sine(), Range.closed(0, Math.PI / 2), constant(3), Range.openClosed(Math.PI / 2, 4))
                    .getMaxValue(), 1e-12);
        }

        @Test
        void negativeEverywhere() {
            // x - 5 on [-3, 0) and -2 on [0, 3]
            assertEquals(-2.0, pieces(polynomial(1, -5), Range.closedOpen(-3, 0), constant(-2), Range.closed(0, 3))
                    .getMaxValue(), 1e-12);
        }

        @Test
        void unboundedPiecesThatPeakAtTheJoin() {
            // x on (-∞, 0) and -x on [0, ∞): highest 0, at the join
            assertEquals(0.0, pieces(polynomial(1, 0), Range.lessThan(0), polynomial(-1, 0), Range.atLeast(0))
                    .getMaxValue(), 1e-12);
        }

        @Test
        void unboundedAbove() {
            // 0 on (-∞, 0) and x on [0, ∞)
            assertEquals(Double.POSITIVE_INFINITY,
                    pieces(constant(0), Range.lessThan(0), polynomial(1, 0), Range.atLeast(0)).getMaxValue());
        }

        @Test
        void singlePieceMatchesThePiecesOwnMaxOverItsRange() {
            // x³ - 3x on [-2, 1.5]: highest 2, at x = -1
            final PolynomialFunction cubic = polynomial(1, 0, -3, 0);
            final Range range = Range.closed(-2, 1.5);
            assertEquals(cubic.getMaxValue(range), pieces(cubic, range).getMaxValue(), 1e-12);
            assertEquals(2.0, pieces(cubic, range).getMaxValue(), 1e-12);
        }

        @Test
        void pieceThatCannotFindItsMaxThrows() {
            // |x| on [0, ∞) is found by sampling, which cannot cover an unbounded range
            assertThrows(UnsupportedOperationException.class,
                    () -> pieces(constant(0), Range.lessThan(0), abs(polynomial(1, 0)), Range.atLeast(0)).getMaxValue());
        }
    }

    @Nested
    class MinValue {

        @Test
        void eachPieceIsLimitedToItsRange() {
            // x² on [1, 2] and 5 on (2, 5]: x² alone reaches 0, but on [1, 2] it is at least 1
            assertEquals(1.0, pieces(polynomial(1, 0, 0), Range.closed(1, 2), constant(5), Range.openClosed(2, 5))
                    .getMinValue(), 1e-12);
        }

        @Test
        void lowestPieceWins() {
            // sin x on [0, π/2] and -3 on (π/2, 4]
            assertEquals(-3.0, pieces(sine(), Range.closed(0, Math.PI / 2), constant(-3), Range.openClosed(Math.PI / 2, 4))
                    .getMinValue(), 1e-12);
        }

        @Test
        void positiveEverywhere() {
            // x + 5 on [-3, 0) and 2 on [0, 3]
            assertEquals(2.0, pieces(polynomial(1, 5), Range.closedOpen(-3, 0), constant(2), Range.closed(0, 3))
                    .getMinValue(), 1e-12);
        }

        @Test
        void unboundedBelow() {
            // x on (-∞, 0) and -x on [0, ∞)
            assertEquals(Double.NEGATIVE_INFINITY,
                    pieces(polynomial(1, 0), Range.lessThan(0), polynomial(-1, 0), Range.atLeast(0)).getMinValue());
        }

        @Test
        void infimumThatIsNotReached() {
            // x on (0, 1] and 3 on (1, 2]: values come arbitrarily close to 0
            assertEquals(0.0, pieces(polynomial(1, 0), Range.openClosed(0, 1), constant(3), Range.openClosed(1, 2))
                    .getMinValue(), 1e-12);
        }

        @Test
        void pieceThatCannotFindItsMinThrows() {
            assertThrows(UnsupportedOperationException.class,
                    () -> pieces(abs(polynomial(1, 0)), Range.lessThan(0), constant(0), Range.atLeast(0)).getMinValue());
        }
    }
}
