package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.TestRanges;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link ExponentialFunction#getDomain()}, and for getMaxValue(Range) and
 * getMinValue(Range), which depend on it.
 */
public class ExponentialDomainTests {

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

    private static ExponentialFunction power(final double base, final UnivariateFunction exponent) {
        return ExponentialFunction.builder().funcName("f").varName("x").base(base).exponent(exponent).build();
    }

    @Nested
    class PositiveBase {

        @Test
        void polynomialExponentIsDefinedEverywhere() {
            // e^x, 2^(2x² + x) and (1/2)^(-x): negative x is fine, unlike the old [0, ∞)
            assertEquals(RealSet.of(Range.all()), power(Math.E, polynomial(1, 0)).getDomain());
            assertEquals(RealSet.of(Range.all()), power(2, polynomial(2, 1, 0)).getDomain());
            assertEquals(RealSet.of(Range.all()), power(0.5, polynomial(-1, 0)).getDomain());
        }

        @Test
        void negativeExponentValuesEvaluate() {
            // 2^x at x = -3 is 1/8, inside the domain
            assertEquals(0.125, power(2, polynomial(1, 0)).evaluate(-3.0), 1e-15);
        }

        @Test
        void baseOneIsDefinedEverywhere() {
            assertEquals(RealSet.of(Range.all()), power(1, polynomial(1, 0)).getDomain());
        }

        @Test
        void constantExponentIsDefinedEverywhere() {
            assertEquals(RealSet.of(Range.all()),
                    power(3, ConstantFunction.builder().funcName("c").value(2).build()).getDomain());
        }

        @Test
        void squareRootExponentKeepsItsDomain() {
            // e^√x on [0, ∞), e^√(4 - x) on (-∞, 4]
            assertEquals(RealSet.of(Range.atLeast(0)),
                    power(Math.E, new SquareRootFunction("r", "x", polynomial(1, 0))).getDomain());
            assertEquals(RealSet.of(Range.atMost(4)),
                    power(Math.E, new SquareRootFunction("r", "x", polynomial(-1, 4))).getDomain());
        }

        @Test
        void logExponentKeepsItsDomain() {
            // 2^(ln x) on (0, ∞)
            assertEquals(RealSet.of(Range.greaterThan(0)),
                    power(2, new NaturalLogFunction("l", "x", polynomial(1, 0))).getDomain());
        }

        @Test
        void rationalExponentKeepsItsDomain() {
            // e^(1/x) on (-∞, 0) ∪ (0, ∞)
            final RationalFunction oneOverX = RationalFunction.builder().funcName("q").varName("x")
                    .numerator(ConstantFunction.builder().funcName("c").value(1).build())
                    .denominator(polynomial(1, 0)).build();
            assertEquals(RealSet.of(TestRanges.allExcept(0.0)), power(Math.E, oneOverX).getDomain());
        }
    }

    @Nested
    class OtherBases {

        @Test
        void zeroBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(0, polynomial(1, 0)).getDomain());
        }

        @Test
        void negativeBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(-2, polynomial(1, 0)).getDomain());
        }

        @Test
        void notANumberBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(Double.NaN, polynomial(1, 0)).getDomain());
        }
    }

    @Nested
    class MaxAndMinOverARange {

        @Test
        void negativeRangeIsSampled() {
            // 2^x on [-3, -1]: from 1/8 up to 1/2. The old code cut the range to [0, ∞) and found nothing.
            final ExponentialFunction f = power(2, polynomial(1, 0));
            assertEquals(0.5, f.getMaxValue(Range.closed(-3, -1)), 1e-2);
            assertEquals(0.125, f.getMinValue(Range.closed(-3, -1)), 1e-12);
        }

        @Test
        void rangeAcrossAnExcludedPointSkipsIt() {
            // e^(1/x) on [-1, 1]: x = 0 is skipped
            final RationalFunction oneOverX = RationalFunction.builder().funcName("q").varName("x")
                    .numerator(ConstantFunction.builder().funcName("c").value(1).build())
                    .denominator(polynomial(1, 0)).build();
            final ExponentialFunction f = power(Math.E, oneOverX);
            final double max = f.getMaxValue(Range.closed(-1, 1));
            final double min = f.getMinValue(Range.closed(-1, 1));
            assertEquals(false, Double.isNaN(max) || Double.isNaN(min));
            assertEquals(true, max > Math.E && min >= 0 && min < 1 / Math.E);
        }

        @Test
        void rangeOutsideTheDomainThrows() {
            // e^√x on [-2, -1]: nothing to sample
            final ExponentialFunction f = power(Math.E, new SquareRootFunction("r", "x", polynomial(1, 0)));
            assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.closed(-2, -1)));
            assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.closed(-2, -1)));
        }
    }
}
