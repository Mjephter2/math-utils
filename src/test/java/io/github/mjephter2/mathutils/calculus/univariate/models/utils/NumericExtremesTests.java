package io.github.mjephter2.mathutils.calculus.univariate.models.utils;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericExtremes;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NumericExtremesTests {

    /** The polynomial with these coefficients, highest power first. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i <= degree; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    /** x² / x, which equals x everywhere except 0, where it is undefined. */
    private static RationalFunction xWithAHoleAtZero() {
        return RationalFunction.builder().funcName("r").varName("x")
                .numerator(polynomial(1, 0, 0)).denominator(polynomial(1, 0)).build();
    }

    @Nested
    class Signs {

        @Test
        void maxOfAFunctionThatIsNegativeEverywhere() {
            // -x² - 1 on [-1, 1] is highest at x = 0
            assertEquals(-1.0, NumericExtremes.max(polynomial(-1, 0, -1), Range.closed(-1, 1)), 1e-12);
        }

        @Test
        void minOfAFunctionThatIsPositiveEverywhere() {
            // x² + 1 on [-1, 1] is lowest at x = 0
            assertEquals(1.0, NumericExtremes.min(polynomial(1, 0, 1), Range.closed(-1, 1)), 1e-12);
        }

        @Test
        void maxAndMinOfAConstant() {
            final Function constant = new ConstantFunction("c", -7, false);
            assertEquals(-7.0, NumericExtremes.max(constant, Range.closed(0, 3)));
            assertEquals(-7.0, NumericExtremes.min(constant, Range.closed(0, 3)));
        }

        @Test
        void tinyPositiveValuesAreNotLost() {
            // 1e-320 is below Double.MIN_NORMAL but above zero
            final Function tiny = new ConstantFunction("c", 1e-320, false);
            assertEquals(1e-320, NumericExtremes.max(tiny, Range.closed(0, 1)));
        }
    }

    @Nested
    class Bounds {

        @Test
        void includedBoundsAreEvaluated() {
            // x³ on [-2, 3]: 27 at 3, -8 at -2
            assertEquals(27.0, NumericExtremes.max(polynomial(1, 0, 0, 0), Range.closed(-2, 3)), 1e-12);
            assertEquals(-8.0, NumericExtremes.min(polynomial(1, 0, 0, 0), Range.closed(-2, 3)), 1e-12);
        }

        @Test
        void excludedBoundsAreApproachedFromInside() {
            // x on (0, 1): sup 1 and inf 0 are not reached, but come within a tiny fraction of a step
            final double max = NumericExtremes.max(polynomial(1, 0), Range.open(0, 1));
            final double min = NumericExtremes.min(polynomial(1, 0), Range.open(0, 1));
            assertTrue(max < 1.0 && max > 1.0 - 1e-4, "max was " + max);
            assertTrue(min > 0.0 && min < 1e-4, "min was " + min);
        }

        @Test
        void aSinglePoint() {
            // x² at x = 3
            assertEquals(9.0, NumericExtremes.max(polynomial(1, 0, 0), Range.closed(3, 3)), 1e-12);
            assertEquals(9.0, NumericExtremes.min(polynomial(1, 0, 0), Range.closed(3, 3)), 1e-12);
        }

        @Test
        void aWideRangeIsSampledWithWiderSteps() {
            // x on [0, 100000] would need 10 million points at 0.01 apart
            assertEquals(100000.0, NumericExtremes.max(polynomial(1, 0), Range.closed(0, 100000)), 1e-9);
            assertEquals(0.0, NumericExtremes.min(polynomial(1, 0), Range.closed(0, 100000)), 1e-9);
        }

        @Test
        void anUnboundedRangeThrows() {
            assertThrows(UnsupportedOperationException.class,
                    () -> NumericExtremes.max(polynomial(1, 0), Range.all()));
            assertThrows(UnsupportedOperationException.class,
                    () -> NumericExtremes.min(polynomial(1, 0), Range.atLeast(0)));
        }

        @Test
        void aRangeThatIsBoundedInsideTheDomainIsFine() {
            // √x on (-∞, 4]: only [0, 4] is in the domain
            final Function root = new SquareRootFunction("r", "x", polynomial(1, 0));
            assertEquals(2.0, NumericExtremes.max(root, Range.atMost(4)), 1e-12);
            assertEquals(0.0, NumericExtremes.min(root, Range.atMost(4)), 1e-12);
        }
    }

    @Nested
    class Domain {

        @Test
        void onlyPointsInTheDomainAreEvaluated() {
            // √x on [-4, 9]: [-4, 0) is outside the domain
            final Function root = new SquareRootFunction("r", "x", polynomial(1, 0));
            assertEquals(3.0, NumericExtremes.max(root, Range.closed(-4, 9)), 1e-12);
            assertEquals(0.0, NumericExtremes.min(root, Range.closed(-4, 9)), 1e-12);
        }

        @Test
        void everyPieceOfADomainWithAGapIsSampled() {
            // x²/x = x on [-3, 2] except 0: lowest on the left piece, highest on the right one
            assertEquals(2.0, NumericExtremes.max(xWithAHoleAtZero(), Range.closed(-3, 2)), 1e-12);
            assertEquals(-3.0, NumericExtremes.min(xWithAHoleAtZero(), Range.closed(-3, 2)), 1e-12);
        }

        @Test
        void noValueInTheRangeThrows() {
            // √x on [-3, -1]
            final Function root = new SquareRootFunction("r", "x", polynomial(1, 0));
            assertThrows(ArithmeticException.class, () -> NumericExtremes.max(root, Range.closed(-3, -1)));
            assertThrows(ArithmeticException.class, () -> NumericExtremes.min(root, Range.closed(-3, -1)));
        }

        @Test
        void aRangeThatIsOnlyAnExcludedPointThrows() {
            // x²/x at x = 0 only
            assertThrows(ArithmeticException.class,
                    () -> NumericExtremes.max(xWithAHoleAtZero(), Range.closed(0, 0)));
        }
    }

    @Nested
    class UndefinedValues {

        @Test
        void functionWithoutAnyValueThrows() {
            final Function undefined = new ConstantFunction("c", Double.NaN, false);
            assertThrows(ArithmeticException.class, () -> NumericExtremes.max(undefined, Range.closed(0, 1)));
            assertThrows(ArithmeticException.class, () -> NumericExtremes.min(undefined, Range.closed(0, 1)));
        }
    }
}
