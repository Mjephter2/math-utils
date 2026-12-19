package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction.Piece;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Piecewise functions built from a list of pieces, where the same function can be used on several
 * ranges (a map keyed by function used to merge such pieces into one).
 */
public class PieceWiseRepeatedPiecesTests {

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

    private static PieceWiseFunction pieces(final Object... functionsAndRanges) {
        final List<Piece> list = new ArrayList<>();
        for (int i = 0; i < functionsAndRanges.length; i += 2) {
            list.add(new Piece((UnivariateFunction) functionsAndRanges[i], (Range) functionsAndRanges[i + 1]));
        }
        return new PieceWiseFunction("f", "x", list);
    }

    /** x on (-∞, -1], 0 on (-1, 1), and x again on [1, ∞): the same polynomial on two ranges. */
    private static PieceWiseFunction deadZone() {
        return pieces(polynomial(1, 0), Range.atMost(-1), constant(0), Range.open(-1, 1),
                polynomial(1, 0), Range.atLeast(1));
    }

    @Nested
    class Building {

        @Test
        void sameFunctionOnTwoRangesKeepsBothPieces() {
            final PieceWiseFunction f = deadZone();
            assertEquals(3, f.getPieces().size());
            assertEquals(f.getPieces().get(0).function(), f.getPieces().get(2).function());
            assertEquals(Range.atMost(-1), f.getPieces().get(0).range());
            assertEquals(Range.atLeast(1), f.getPieces().get(2).range());
        }

        @Test
        void evaluatesEveryPiece() {
            final PieceWiseFunction f = deadZone();
            assertEquals(-2.0, f.evaluate(-2.0), 0.0);
            assertEquals(0.0, f.evaluate(0.5), 0.0);
            assertEquals(3.0, f.evaluate(3.0), 0.0);
        }

        @Test
        void domainCoversEveryPiece() {
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.closed(-3, -1), polynomial(1, 0), Range.closed(1, 2));
            assertEquals(RealSet.of(Range.closed(-3, -1), Range.closed(1, 2)), f.getDomain());
        }

        @Test
        void printsEveryPiece() {
            final String body = deadZone().printBody();
            assertEquals(3, body.split("  for ").length - 1, body);
        }

        @Test
        void overlappingRangesAreStillRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> pieces(polynomial(1, 0), Range.closed(0, 2), polynomial(1, 0), Range.closed(1, 3)));
        }

        @Test
        void noPiecesIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> new PieceWiseFunction("f", "x", List.of()));
        }

        @Test
        void aPieceNeedsAFunctionAndARange() {
            assertThrows(NullPointerException.class, () -> new Piece(null, Range.all()));
            assertThrows(NullPointerException.class, () -> new Piece(polynomial(1, 0), null));
        }
    }

    @Nested
    class Operations {

        @Test
        void derivativeOfPiecesWithEqualDerivatives() {
            // (x + 1)' = (x + 2)' = 1; collecting these into a map used to throw
            final UnivariateFunction derivative = pieces(polynomial(1, 1), Range.lessThan(0), polynomial(1, 2), Range.atLeast(0))
                    .derivative();
            assertEquals(2, ((PieceWiseFunction) derivative).getPieces().size());
            assertEquals(1.0, derivative.evaluate(-1.0), 0.0);
            assertEquals(1.0, derivative.evaluate(1.0), 0.0);
        }

        @Test
        void integralOfPiecesWithEqualAntiderivatives() {
            // 1 on (-∞, 0) and 1 on [0, ∞): both antiderivatives are x, which used to throw
            final UnivariateFunction antiderivative = pieces(constant(1), Range.lessThan(0), constant(1), Range.atLeast(0))
                    .integral();
            assertEquals(-2.0, antiderivative.evaluate(-2.0), 1e-12);
            assertEquals(3.0, antiderivative.evaluate(3.0), 1e-12);
        }

        @Test
        void simplifyKeepsRepeatedPieces() {
            final PieceWiseFunction simplified = (PieceWiseFunction) deadZone().simplify();
            assertEquals(3, simplified.getPieces().size());
            assertEquals(5.0, simplified.evaluate(5.0), 0.0);
        }

        @Test
        void withNameKeepsOrderAndRepeatedPieces() {
            final PieceWiseFunction copy = (PieceWiseFunction) deadZone().withName("g");
            assertEquals("g", copy.getFuncName());
            assertEquals(List.of(Range.atMost(-1), Range.open(-1, 1), Range.atLeast(1)),
                    copy.getPieces().stream().map(Piece::range).toList());
        }

        @Test
        void withNameKeepsTheIndefiniteIntegralFlag() {
            final UnivariateFunction antiderivative = pieces(polynomial(1, 0), Range.lessThan(0), constant(2), Range.atLeast(0))
                    .integral();
            assertTrue(antiderivative.withName("g").isIndefiniteIntegral());
        }

        @Test
        void maxAndMinLookAtEveryPiece() {
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.closed(-3, -1), polynomial(1, 0), Range.closed(1, 2));
            assertEquals(2.0, f.getMaxValue(), 1e-12);
            assertEquals(-3.0, f.getMinValue(), 1e-12);
        }

        @Test
        void piecesFromAMapKeepTheMapsFunctions() {
            final PolynomialFunction x = polynomial(1, 0);
            final Map<UnivariateFunction, Range> map = new LinkedHashMap<>();
            map.put(x, Range.lessThan(0));
            map.put(constant(0), Range.atLeast(0));
            final PieceWiseFunction f = new PieceWiseFunction("f", "x", map);
            assertSame(x, f.getPieces().get(0).function());
            assertEquals(Range.atLeast(0), f.getPieces().get(1).range());
        }
    }
}
