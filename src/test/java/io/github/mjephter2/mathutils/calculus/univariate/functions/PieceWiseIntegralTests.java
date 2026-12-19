package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link PieceWiseFunction#integral()}: each piece's antiderivative, shifted so the
 * result is continuous where pieces join. Gaps between pieces throw.
 */
public class PieceWiseIntegralTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-10;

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
        return new ConstantFunction("c", value, false);
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type) {
        return TrigonometricFunction.builder()
                .funcName("t").varName("x").trigonometricFunctionType(type)
                .innerFunction(polynomial(1, 0)).build();
    }

    /** Pieces in the order given, so tests can check that order does not matter. */
    private static PieceWiseFunction pieces(final Object... functionsAndRanges) {
        final Map<UnivariateFunction, Range> map = new LinkedHashMap<>();
        for (int i = 0; i < functionsAndRanges.length; i += 2) {
            map.put((UnivariateFunction) functionsAndRanges[i], (Range) functionsAndRanges[i + 1]);
        }
        return new PieceWiseFunction("f", "x", map);
    }

    private static void assertValues(final UnivariateFunction function, final double[] points, final DoubleUnaryOperator expected) {
        for (final double x : points) {
            assertEquals(expected.applyAsDouble(x), function.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    private static void assertDerivativeIsTheFunction(final UnivariateFunction f, final UnivariateFunction antiderivative, final double[] points) {
        final double h = 1e-6;
        for (final double x : points) {
            final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
            assertEquals(f.evaluate(x), slope, 1e-6, "at x = " + x);
        }
    }

    // ---------- pieces that share endpoints ----------

    @Nested
    class SharedEndpoints {

        @Test
        void singlePiece() {
            // x² on all reals: ∫ = x³/3
            final UnivariateFunction antiderivative = pieces(polynomial(1, 0, 0), Range.all()).integral();
            assertValues(antiderivative, new double[]{-2, 0, 1, 3}, x -> x * x * x / 3);
        }

        @Test
        void singlePointPieceComesBeforeThePieceStartingJustAfterIt() {
            // 5 at x = 0 only, x on (0, 2], given in that reverse order: ∫ = 5x at 0, then x²/2
            final UnivariateFunction antiderivative = pieces(polynomial(1, 0), Range.openClosed(0, 2),
                    constant(5), Range.closed(0, 0)).integral();
            assertValues(antiderivative, new double[]{0, 1, 2}, x -> x * x / 2);
        }

        @Test
        void absoluteValueAsTwoPieces() {
            // -x on (-∞, 0), x on [0, ∞): ∫ = -x²/2 then x²/2, continuous at 0
            final UnivariateFunction antiderivative = pieces(polynomial(-1, 0), Range.lessThan(0), polynomial(1, 0), Range.atLeast(0)).integral();
            assertValues(antiderivative, new double[]{-3, -1, 0, 1, 4}, x -> x * Math.abs(x) / 2);
        }

        @Test
        void secondPieceIsShiftedToJoinTheFirst() {
            // 2 on (-∞, 1), x on [1, ∞): ∫ = 2x, then x²/2 + 3/2 (equal to 2 at x = 1)
            final UnivariateFunction antiderivative = pieces(polynomial(2), Range.lessThan(1), polynomial(1, 0), Range.atLeast(1)).integral();
            assertValues(antiderivative, new double[]{-2, 0, 0.5}, x -> 2 * x);
            assertValues(antiderivative, new double[]{1, 2, 3}, x -> x * x / 2 + 1.5);
        }

        @Test
        void threeStepsAreJoinedInOrder() {
            // -1 on (-∞, 0), 1 on [0, 2), 3 on [2, ∞): ∫ = -x, x, 3x - 4
            final UnivariateFunction antiderivative = pieces(
                    polynomial(-1), Range.lessThan(0),
                    polynomial(1), Range.closedOpen(0, 2),
                    polynomial(3), Range.atLeast(2)).integral();
            assertValues(antiderivative, new double[]{-3, -1}, x -> -x);
            assertValues(antiderivative, new double[]{0, 1, 1.5}, x -> x);
            assertValues(antiderivative, new double[]{2, 3, 10}, x -> 3 * x - 4);
        }

        @Test
        void orderOfThePiecesDoesNotMatter() {
            final UnivariateFunction inOrder = pieces(
                    polynomial(-1), Range.lessThan(0),
                    polynomial(1), Range.closedOpen(0, 2),
                    polynomial(3), Range.atLeast(2)).integral();
            final UnivariateFunction reversed = pieces(
                    polynomial(3), Range.atLeast(2),
                    polynomial(1), Range.closedOpen(0, 2),
                    polynomial(-1), Range.lessThan(0)).integral();
            final UnivariateFunction shuffled = pieces(
                    polynomial(1), Range.closedOpen(0, 2),
                    polynomial(3), Range.atLeast(2),
                    polynomial(-1), Range.lessThan(0)).integral();
            for (final double x : new double[]{-3, -0.5, 0, 1, 2, 5}) {
                assertEquals(inOrder.evaluate(x), reversed.evaluate(x), ALLOWED_ERROR);
                assertEquals(inOrder.evaluate(x), shuffled.evaluate(x), ALLOWED_ERROR);
            }
        }

        @Test
        void boundedPiecesStartingAtAFiniteBound() {
            // x on [1, 3), 6 - x on [3, 5]: ∫ = x²/2, then 6x - x²/2 - 9 (equal to 4.5 at x = 3)
            final UnivariateFunction antiderivative = pieces(polynomial(1, 0), Range.closedOpen(1, 3),
                    polynomial(-1, 6), Range.closed(3, 5)).integral();
            assertValues(antiderivative, new double[]{1, 2}, x -> x * x / 2);
            assertValues(antiderivative, new double[]{3, 4, 5}, x -> 6 * x - x * x / 2 - 9);
        }

        @Test
        void constantFunctionPieces() {
            // The default function is 1 on (-∞, 0) and -1 on [0, ∞): ∫ = x, then -x
            final UnivariateFunction antiderivative = PieceWiseFunction.defaultFunction().integral();
            assertValues(antiderivative, new double[]{-4, -1}, x -> x);
            assertValues(antiderivative, new double[]{0, 2, 5}, x -> -x);
        }

        @Test
        void constantFunctionPieceThatNeedsAShift() {
            // 4 on (-∞, 1), x on [1, ∞): ∫ = 4x, then x²/2 + 7/2
            final UnivariateFunction antiderivative = pieces(constant(4), Range.lessThan(1), polynomial(1, 0), Range.atLeast(1)).integral();
            assertValues(antiderivative, new double[]{-1, 0}, x -> 4 * x);
            assertValues(antiderivative, new double[]{1, 3}, x -> x * x / 2 + 3.5);
        }

        @Test
        void nonPolynomialPieceIsShiftedWithASum() {
            // sin on (-∞, 0), cos on [0, ∞): ∫ = -cos x, then sin x - 1 (equal to -1 at 0)
            final PieceWiseFunction f = pieces(trig(TrigonometricFunctionType.SINE), Range.lessThan(0),
                    trig(TrigonometricFunctionType.COSINE), Range.atLeast(0));
            final UnivariateFunction antiderivative = f.integral();
            assertValues(antiderivative, new double[]{-2, -0.5}, x -> -Math.cos(x));
            assertValues(antiderivative, new double[]{0, 1, Math.PI / 2, 4}, x -> Math.sin(x) - 1);
            final PieceWiseFunction result = (PieceWiseFunction) antiderivative;
            assertTrue(result.getPieces().stream().map(PieceWiseFunction.Piece::function).anyMatch(ComplexFunction.class::isInstance));
        }

        @Test
        void derivativeOfTheAntiderivativeIsTheFunctionInsideEachPiece() {
            final PieceWiseFunction f = pieces(
                    polynomial(1, 0, 0), Range.atMost(0),
                    polynomial(1, -1), Range.open(0, 2),
                    trig(TrigonometricFunctionType.COSINE), Range.atLeast(2));
            assertDerivativeIsTheFunction(f, f.integral(), new double[]{-3, -1, -0.2, 0.3, 1, 1.7, 2.5, 4, 7});
        }

        @ParameterizedTest(name = "∫ from {0} to {1}")
        @CsvSource({"-2, 1", "-1, 3", "0.5, 1.5", "-3, -1", "1, 6"})
        void antiderivativeGivesTheDefiniteIntegralAcrossJoins(final double lower, final double upper) {
            // x² on (-∞, 0], x - 1 on (0, 2), 1 on [2, ∞): a jump at 0, continuous at 2
            final PieceWiseFunction f = pieces(
                    polynomial(1, 0, 0), Range.atMost(0),
                    polynomial(1, -1), Range.open(0, 2),
                    polynomial(1), Range.atLeast(2));
            final UnivariateFunction antiderivative = f.integral();
            final double exact = antiderivative.evaluate(upper) - antiderivative.evaluate(lower);
            assertEquals(NumericIntegration.integrate(f, lower, upper), exact, 1e-6);
        }
    }

    // ---------- gaps between pieces ----------

    @Nested
    class Gaps {

        @Test
        void gapBetweenUnboundedPiecesThrows() {
            // x on (-∞, 0], 1 on [2, ∞): undefined on (0, 2)
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.atMost(0), polynomial(1), Range.atLeast(2));
            final ArithmeticException e = assertThrows(ArithmeticException.class, f::integral);
            assertTrue(e.getMessage().contains("gap"), e.getMessage());
        }

        @Test
        void gapBetweenBoundedPiecesThrows() {
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.closed(0, 1), polynomial(2), Range.closed(1.5, 3));
            assertThrows(ArithmeticException.class, f::integral);
        }

        @Test
        void gapAfterAJoinThrows() {
            // -1 on (-∞, 0), 1 on [0, 1), 3 on [2, ∞): the first join is fine, the gap (1, 2) is not
            final PieceWiseFunction f = pieces(polynomial(-1), Range.lessThan(0), polynomial(1), Range.closedOpen(0, 1),
                    polynomial(3), Range.atLeast(2));
            assertThrows(ArithmeticException.class, f::integral);
        }

        @Test
        void singleMissingPointAtAJoinIsAGap() {
            // -1 on (-∞, 0), 1 on (0, ∞): x = 0 belongs to neither piece
            final PieceWiseFunction f = pieces(polynomial(-1), Range.lessThan(0), polynomial(1), Range.greaterThan(0));
            final ArithmeticException e = assertThrows(ArithmeticException.class, f::integral);
            assertTrue(e.getMessage().contains("gap"), e.getMessage());
        }

        @Test
        void singleMissingPointBetweenBoundedPiecesIsAGap() {
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.closedOpen(0, 1), polynomial(2), Range.openClosed(1, 3));
            assertThrows(ArithmeticException.class, f::integral);
        }

        @Test
        void joinPointIncludedOnEitherSideIsNotAGap() {
            // -1 then 1 at 0, with 0 in the left piece or in the right piece: ∫ = |x| either way
            final UnivariateFunction leftHasZero = pieces(polynomial(-1), Range.atMost(0), polynomial(1), Range.greaterThan(0)).integral();
            final UnivariateFunction rightHasZero = pieces(polynomial(-1), Range.lessThan(0), polynomial(1), Range.atLeast(0)).integral();
            assertValues(leftHasZero, new double[]{-3, -0.5, 0, 0.5, 2}, Math::abs);
            assertValues(rightHasZero, new double[]{-3, -0.5, 0, 0.5, 2}, Math::abs);
        }
    }

    // ---------- result ----------

    @Nested
    class Result {

        private final PieceWiseFunction f = pieces(polynomial(-1, 0), Range.lessThan(0), polynomial(1, 0), Range.atLeast(0));

        @Test
        void resultIsAPiecewiseIndefiniteIntegralNamedAfterTheFunction() {
            final UnivariateFunction antiderivative = f.integral();
            assertInstanceOf(PieceWiseFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
            assertEquals("x", antiderivative.getVarName());
            assertTrue(antiderivative.isIndefiniteIntegral());
        }

        @Test
        void resultKeepsTheRanges() {
            final PieceWiseFunction antiderivative = (PieceWiseFunction) f.integral();
            assertEquals(2, antiderivative.getPieces().size());
            assertEquals(Range.lessThan(0), antiderivative.getPieces().get(0).range());
            assertEquals(Range.atLeast(0), antiderivative.getPieces().get(1).range());
        }

        @Test
        void originalFunctionIsUnchanged() {
            final PieceWiseFunction g = pieces(polynomial(2), Range.lessThan(1), polynomial(1, 0), Range.atLeast(1));
            g.integral();
            assertValues(g, new double[]{-1, 0}, x -> 2);
            assertValues(g, new double[]{1, 3}, x -> x);
            assertTrue(!g.isIndefiniteIntegral());
        }
    }

    // ---------- unsupported and divergent ----------

    @Nested
    class Unsupported {

        @Test
        void pieceWithoutAnIndefiniteIntegralThrows() {
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.lessThan(0),
                    new SquareRootFunction("r", "x", polynomial(1, 0, 1)), Range.atLeast(0));
            assertThrows(UnsupportedOperationException.class, f::integral);
        }

        @Test
        void antiderivativeThatIsInfiniteAtAJoinThrows() {
            // ∫1/x = ln|x| is -∞ at 0, where the pieces join
            final RationalFunction oneOverX = RationalFunction.builder()
                    .funcName("q").varName("x").numerator(polynomial(1)).denominator(polynomial(1, 0)).build();
            final PieceWiseFunction f = pieces(polynomial(1), Range.atMost(0), oneOverX, Range.greaterThan(0));
            final ArithmeticException e = assertThrows(ArithmeticException.class, f::integral);
            assertTrue(e.getMessage().contains("not finite"), e.getMessage());
        }

        @Test
        void infiniteAntiderivativeAtAnOuterEndIsFine() {
            // 1/x on (0, 1] joined to 1 on (1, ∞): only x = 1 is a join, where ln 1 = 0
            final RationalFunction oneOverX = RationalFunction.builder()
                    .funcName("q").varName("x").numerator(polynomial(1)).denominator(polynomial(1, 0)).build();
            final UnivariateFunction antiderivative = pieces(oneOverX, Range.openClosed(0, 1), polynomial(1), Range.greaterThan(1)).integral();
            assertEquals(Math.log(0.5), antiderivative.evaluate(0.5), ALLOWED_ERROR);
            assertEquals(2.0, antiderivative.evaluate(3.0), ALLOWED_ERROR);
        }
    }
}
