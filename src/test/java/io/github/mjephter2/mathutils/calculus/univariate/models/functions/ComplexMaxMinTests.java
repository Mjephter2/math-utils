package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** getMaxValue(Range) and getMinValue(Range) of sums, which are found by sampling. */
public class ComplexMaxMinTests {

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

    /** The sum of the given functions, each as its own term. */
    private static ComplexFunction sum(final Function... terms) {
        return ComplexFunction.builder().funcName("s").varName("x")
                .functions(Arrays.stream(terms).map(t -> new CompositeFunction("t", List.of(t))).toList())
                .build();
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder().funcName("g").varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE).innerFunction(polynomial(1, 0)).build();
    }

    private static SquareRootFunction sqrtX() {
        return new SquareRootFunction("r", "x", polynomial(1, 0));
    }

    /** x² / x, which equals x everywhere except 0, where it is undefined. */
    private static RationalFunction xWithAHoleAtZero() {
        return RationalFunction.builder().funcName("q").varName("x")
                .numerator(polynomial(1, 0, 0)).denominator(polynomial(1, 0)).build();
    }

    @Nested
    class MaxValue {

        @Test
        void sumOfAPolynomialAndASine() {
            // x + sin x is increasing, so on [0, 1] it is highest at 1
            assertEquals(1 + Math.sin(1), sum(polynomial(1, 0), sine()).getMaxValue(Range.closed(0, 1)), SAMPLING);
        }

        @Test
        void sumThatIsNegativeEverywhere() {
            // -x² + (-1) on [-1, 1] is highest at x = 0
            assertEquals(-1.0, sum(polynomial(-1, 0, 0), new ConstantFunction("c", -1, false))
                    .getMaxValue(Range.closed(-1, 1)), SAMPLING);
        }

        @Test
        void rangePartlyOutsideTheDomain() {
            // x + √x on [-4, 4]: only [0, 4] is in the domain, highest at 4
            assertEquals(6.0, sum(polynomial(1, 0), sqrtX()).getMaxValue(Range.closed(-4, 4)), SAMPLING);
        }

        @Test
        void domainWithAGapUsesEveryPiece() {
            // x²/x + 1 on [-3, 2] except 0: highest at 2, on the second piece of the domain
            assertEquals(3.0, sum(xWithAHoleAtZero(), new ConstantFunction("c", 1, false))
                    .getMaxValue(Range.closed(-3, 2)), SAMPLING);
        }

        @Test
        void noValueInTheRangeThrows() {
            assertThrows(ArithmeticException.class,
                    () -> sum(polynomial(1, 0), sqrtX()).getMaxValue(Range.closed(-3, -1)));
        }

        @Test
        void unboundedRangeThrows() {
            assertThrows(UnsupportedOperationException.class,
                    () -> sum(polynomial(1, 0), sine()).getMaxValue(Range.all()));
        }
    }

    @Nested
    class MinValue {

        @Test
        void sumOfAPolynomialAndASine() {
            // x + sin x is increasing, so on [0, 1] it is lowest at 0
            assertEquals(0.0, sum(polynomial(1, 0), sine()).getMinValue(Range.closed(0, 1)), SAMPLING);
        }

        @Test
        void sumThatIsPositiveEverywhere() {
            // x² + 1 on [-1, 1] is lowest at x = 0
            assertEquals(1.0, sum(polynomial(1, 0, 0), new ConstantFunction("c", 1, false))
                    .getMinValue(Range.closed(-1, 1)), SAMPLING);
        }

        @Test
        void rangePartlyOutsideTheDomain() {
            // x + √x on [-4, 4]: only [0, 4] is in the domain, lowest at 0
            assertEquals(0.0, sum(polynomial(1, 0), sqrtX()).getMinValue(Range.closed(-4, 4)), SAMPLING);
        }

        @Test
        void domainWithAGapUsesEveryPiece() {
            // x²/x + 1 on [-1, 5] except 0: lowest at -1, on the first piece of the domain
            assertEquals(0.0, sum(xWithAHoleAtZero(), new ConstantFunction("c", 1, false))
                    .getMinValue(Range.closed(-1, 5)), SAMPLING);
        }

        @Test
        void noValueInTheRangeThrows() {
            assertThrows(ArithmeticException.class,
                    () -> sum(polynomial(1, 0), sqrtX()).getMinValue(Range.closed(-3, -1)));
        }

        @Test
        void unboundedRangeThrows() {
            assertThrows(UnsupportedOperationException.class,
                    () -> sum(polynomial(1, 0), sine()).getMinValue(Range.atLeast(0)));
        }
    }
}
