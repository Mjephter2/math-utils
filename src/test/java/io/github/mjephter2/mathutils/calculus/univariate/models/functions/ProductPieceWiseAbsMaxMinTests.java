package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * getMaxValue(Range) and getMinValue(Range) of products, piecewise functions and absolute values,
 * which are found by sampling. The max searches used to start at Double.MIN_VALUE (a tiny positive
 * number), so a function that is negative everywhere reported a max of about 4.9e-324.
 */
public class ProductPieceWiseAbsMaxMinTests {

    private static final double SAMPLING = 1e-4;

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

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static AbsoluteValueFunction abs(final Function inner) {
        return AbsoluteValueFunction.builder().funcName("a").varName("x").innerFunction(inner).build();
    }

    private static SquareRootFunction sqrtX() {
        return new SquareRootFunction("r", "x", polynomial(1, 0));
    }

    /** x² / x, which equals x everywhere except 0, where it is undefined. */
    private static RationalFunction xWithAHoleAtZero() {
        return RationalFunction.builder().funcName("q").varName("x")
                .numerator(polynomial(1, 0, 0)).denominator(polynomial(1, 0)).build();
    }

    private static PieceWiseFunction pieces(final Object... functionsAndRanges) {
        final Map<Function, Range> map = new LinkedHashMap<>();
        for (int i = 0; i < functionsAndRanges.length; i += 2) {
            map.put((Function) functionsAndRanges[i], (Range) functionsAndRanges[i + 1]);
        }
        return new PieceWiseFunction("f", "x", map);
    }

    @Nested
    class Products {

        @Test
        void productThatIsNegativeEverywhere() {
            // -1 · (x² + 1) = -x² - 1 on [-1, 1]: highest -1 at 0, lowest -2 at ±1
            final CompositeFunction f = product(constant(-1), polynomial(1, 0, 1));
            assertEquals(-1.0, f.getMaxValue(Range.closed(-1, 1)), SAMPLING);
            assertEquals(-2.0, f.getMinValue(Range.closed(-1, 1)), SAMPLING);
        }

        @Test
        void productThatChangesSign() {
            // x · (x + 1) = x² + x on [-2, 1]: highest 2 at 1, lowest -1/4 at -1/2
            final CompositeFunction f = product(polynomial(1, 0), polynomial(1, 1));
            assertEquals(2.0, f.getMaxValue(Range.closed(-2, 1)), SAMPLING);
            assertEquals(-0.25, f.getMinValue(Range.closed(-2, 1)), SAMPLING);
        }

        @Test
        void domainWithAGapUsesEveryPiece() {
            // x · x²/x = x² on [-2, 1] except 0: highest 4 at -2 (first piece), lowest near 0
            final CompositeFunction f = product(polynomial(1, 0), xWithAHoleAtZero());
            assertEquals(4.0, f.getMaxValue(Range.closed(-2, 1)), SAMPLING);
            assertEquals(0.0, f.getMinValue(Range.closed(-2, 1)), SAMPLING);
        }

        @Test
        void rangePartlyOutsideTheDomain() {
            // x · √x on [-4, 4]: only [0, 4] is in the domain
            final CompositeFunction f = product(polynomial(1, 0), sqrtX());
            assertEquals(8.0, f.getMaxValue(Range.closed(-4, 4)), SAMPLING);
            assertEquals(0.0, f.getMinValue(Range.closed(-4, 4)), SAMPLING);
        }

        @Test
        void noValueInTheRangeThrows() {
            final CompositeFunction f = product(polynomial(1, 0), sqrtX());
            assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.closed(-3, -1)));
            assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.closed(-3, -1)));
        }

        @Test
        void unboundedRangeThrows() {
            final CompositeFunction f = product(polynomial(1, 0), polynomial(1, 1));
            assertThrows(UnsupportedOperationException.class, () -> f.getMaxValue(Range.all()));
            assertThrows(UnsupportedOperationException.class, () -> f.getMinValue(Range.atMost(0)));
        }
    }

    @Nested
    class PieceWise {

        @Test
        void piecewiseThatIsNegativeEverywhere() {
            // x - 5 on [-3, 0), -2 on [0, 3]: highest -2, lowest -8 at -3
            final PieceWiseFunction f = pieces(polynomial(1, -5), Range.closedOpen(-3, 0),
                    constant(-2), Range.closed(0, 3));
            assertEquals(-2.0, f.getMaxValue(Range.closed(-3, 3)), SAMPLING);
            assertEquals(-8.0, f.getMinValue(Range.closed(-3, 3)), SAMPLING);
        }

        @Test
        void extremesBetweenWholeNumbersAreFound() {
            // x² - x on [0, 1.5]: lowest -1/4 at 1/2, highest 3/4 at 1.5 (the old search only tried 0 and 1)
            final PieceWiseFunction f = pieces(polynomial(1, -1, 0), Range.closed(0, 1.5));
            assertEquals(0.75, f.getMaxValue(Range.closed(0, 1.5)), SAMPLING);
            assertEquals(-0.25, f.getMinValue(Range.closed(0, 1.5)), SAMPLING);
        }

        @Test
        void gapBetweenPiecesIsSkipped() {
            // x on [-2, -1] and 2x on [1, 2], over [-3, 3]: the points outside the pieces are never evaluated
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.closed(-2, -1),
                    polynomial(2, 0), Range.closed(1, 2));
            assertEquals(4.0, f.getMaxValue(Range.closed(-3, 3)), SAMPLING);
            assertEquals(-2.0, f.getMinValue(Range.closed(-3, 3)), SAMPLING);
        }

        @Test
        void noValueInTheRangeThrows() {
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.closed(-2, -1));
            assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.closed(0, 1)));
            assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.closed(0, 1)));
        }

        @Test
        void unboundedRangeThrows() {
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.lessThan(0), constant(1), Range.atLeast(0));
            assertThrows(UnsupportedOperationException.class, () -> f.getMaxValue(Range.all()));
            assertThrows(UnsupportedOperationException.class, () -> f.getMinValue(Range.atLeast(-1)));
        }
    }

    @Nested
    class AbsoluteValue {

        @Test
        void maxThatIsZeroIsExactlyZero() {
            // |x| at x = 0 only: the old search started at Double.MIN_VALUE and returned it
            assertEquals(0.0, abs(polynomial(1, 0)).getMaxValue(Range.closed(0, 0)), 0.0);
        }

        @Test
        void absoluteValueOfAPolynomial() {
            // |x - 1| on [-2, 3]: highest 3 at -2, lowest 0 at 1
            final AbsoluteValueFunction f = abs(polynomial(1, -1));
            assertEquals(3.0, f.getMaxValue(Range.closed(-2, 3)), SAMPLING);
            assertEquals(0.0, f.getMinValue(Range.closed(-2, 3)), SAMPLING);
        }

        @Test
        void domainWithAGapUsesEveryPiece() {
            // |x²/x| = |x| on [-2, 3] except 0: highest 3 at 3 (second piece)
            final AbsoluteValueFunction f = abs(xWithAHoleAtZero());
            assertEquals(3.0, f.getMaxValue(Range.closed(-2, 3)), SAMPLING);
            assertEquals(0.0, f.getMinValue(Range.closed(-2, 3)), SAMPLING);
        }

        @Test
        void noValueInTheRangeThrows() {
            final AbsoluteValueFunction f = abs(sqrtX());
            assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.closed(-3, -1)));
            assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.closed(-3, -1)));
        }

        @Test
        void unboundedRangeThrows() {
            final AbsoluteValueFunction f = abs(polynomial(1, 0));
            assertThrows(UnsupportedOperationException.class, () -> f.getMaxValue(Range.all()));
            assertThrows(UnsupportedOperationException.class, () -> f.getMinValue(Range.greaterThan(0)));
        }
    }
}
