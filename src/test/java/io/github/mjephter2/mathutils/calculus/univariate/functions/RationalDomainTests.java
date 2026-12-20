package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.TestRanges;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link RationalFunction#getDomain()}, and for getMaxValue(Range) and
 * getMinValue(Range), which depend on it.
 */
public class RationalDomainTests {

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

    private static RationalFunction quotient(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder().funcName("f").varName("x")
                .numerator(numerator).denominator(denominator).build();
    }

    @Nested
    class PolynomialDenominator {

        @Test
        void oneOverX() {
            assertEquals(RealSet.of(TestRanges.allExcept(0.0)), quotient(constant(1), polynomial(1, 0)).getDomain());
        }

        @Test
        void linearDenominatorExcludesItsZero() {
            // 1 / (x - 2)
            assertEquals(RealSet.of(TestRanges.allExcept(2.0)), quotient(constant(1), polynomial(1, -2)).getDomain());
            // x / (2x + 3)
            assertEquals(RealSet.of(TestRanges.allExcept(-1.5)), quotient(polynomial(1, 0), polynomial(2, 3)).getDomain());
        }

        @Test
        void quadraticDenominatorExcludesBothZeros() {
            // 1 / (x² - 1)
            assertEquals(RealSet.of(Range.lessThan(-1), Range.open(-1, 1), Range.greaterThan(1)),
                    quotient(constant(1), polynomial(1, 0, -1)).getDomain());
        }

        @Test
        void doubleRootIsExcludedOnce() {
            // 1 / (x - 3)² = 1 / (x² - 6x + 9)
            assertEquals(RealSet.of(TestRanges.allExcept(3.0)), quotient(constant(1), polynomial(1, -6, 9)).getDomain());
        }

        @Test
        void denominatorWithoutRealZerosGivesAllReals() {
            // 1 / (x² + 1)
            assertEquals(RealSet.of(Range.all()), quotient(constant(1), polynomial(1, 0, 1)).getDomain());
        }

        @Test
        void cubicDenominatorExcludesAllThreeZeros() {
            // 1 / ((x + 2)(x - 1)(x - 3)) = 1 / (x³ - 2x² - 5x + 6)
            final List<Range> domain = quotient(constant(1), polynomial(1, -2, -5, 6)).getDomain().getIntervals();
            assertEquals(4, domain.size());
            assertEquals(-2.0, domain.get(0).getUpperBound(), 1e-12);
            assertEquals(1.0, domain.get(1).getUpperBound(), 1e-12);
            assertEquals(3.0, domain.get(2).getUpperBound(), 1e-12);
        }

        @Test
        void commonFactorIsStillExcluded() {
            // (x - 1) / (x - 1) is undefined at 1, since simplify never cancels factors
            assertEquals(RealSet.of(TestRanges.allExcept(1.0)), quotient(polynomial(1, -1), polynomial(1, -1)).getDomain());
        }

        @Test
        void denominatorIsUnchanged() {
            final PolynomialFunction denominator = polynomial(1, 0, -4);
            final String before = denominator.toString();
            quotient(constant(1), denominator).getDomain();
            assertEquals(before, denominator.toString());
        }
    }

    @Nested
    class ConstantDenominator {

        @Test
        void nonzeroConstantGivesTheNumeratorDomain() {
            assertEquals(RealSet.of(Range.all()), quotient(polynomial(1, 0), constant(2)).getDomain());
            assertEquals(RealSet.of(Range.atLeast(0)),
                    quotient(new SquareRootFunction("r", "x", polynomial(1, 0)), constant(2)).getDomain());
        }

        @Test
        void zeroConstantGivesAnEmptyDomain() {
            assertEquals(RealSet.empty(), quotient(constant(1), constant(0)).getDomain());
        }

        @Test
        void constantPolynomialDenominator() {
            assertEquals(RealSet.of(Range.all()), quotient(constant(1), polynomial(4)).getDomain());
        }

        @Test
        void zeroPolynomialGivesAnEmptyDomain() {
            assertEquals(RealSet.empty(), quotient(constant(1), polynomial()).getDomain());
        }
    }

    @Nested
    class NumeratorDomain {

        @Test
        void squareRootOverX() {
            // √x / x: x ≥ 0 and x ≠ 0
            assertEquals(RealSet.of(Range.greaterThan(0)),
                    quotient(new SquareRootFunction("r", "x", polynomial(1, 0)), polynomial(1, 0)).getDomain());
        }

        @Test
        void squareRootOverXMinusOne() {
            // √x / (x - 1): [0, 1) ∪ (1, ∞)
            assertEquals(RealSet.of(Range.closedOpen(0, 1), Range.greaterThan(1)),
                    quotient(new SquareRootFunction("r", "x", polynomial(1, 0)), polynomial(1, -1)).getDomain());
        }

        @Test
        void zeroOutsideTheNumeratorDomainChangesNothing() {
            // ln x / (x + 1): -1 is already outside (0, ∞)
            assertEquals(RealSet.of(Range.greaterThan(0)),
                    quotient(new NaturalLogFunction("l", "x", polynomial(1, 0)), polynomial(1, 1)).getDomain());
        }

        @Test
        void zeroAtTheEdgeOfTheNumeratorDomain() {
            // √(x - 2) / (x - 2): (2, ∞)
            assertEquals(RealSet.of(Range.greaterThan(2)),
                    quotient(new SquareRootFunction("r", "x", polynomial(1, -2)), polynomial(1, -2)).getDomain());
        }
    }

    @Test
    void denominatorsWhoseZerosCanBeSolvedAreTakenOut() {
        // ln x is 0 at x = 1 and only defined for x > 0; e^x is never 0
        final NaturalLogFunction lnX = new NaturalLogFunction("l", "x", polynomial(1, 0));
        assertEquals(RealSet.of(Range.open(0, 1), Range.greaterThan(1)), quotient(constant(1), lnX).getDomain());
        assertEquals(RealSet.of(Range.all()), quotient(constant(1), Functions.parseUnivariate("e^x")).getDomain());
        // x·e^x is 0 only at x = 0
        assertEquals(RealSet.of(TestRanges.allExcept(0.0)), quotient(constant(1), Functions.parseUnivariate("x e^x")).getDomain());
    }

    @Test
    void otherDenominatorsThrow() {
        final TrigonometricFunction sine = TrigonometricFunction.builder()
                .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(polynomial(1, 0)).build();
        assertThrows(UnsupportedOperationException.class, () -> quotient(constant(1), sine).getDomain());
    }

    @Nested
    class MaxAndMinOverARange {

        @Test
        void rangeOnTheFarSideOfTheZero() {
            // 1 / (x - 2) on [3, 4]: from 1 down to 0.5. The old code only looked at (-∞, 2).
            final RationalFunction f = quotient(constant(1), polynomial(1, -2));
            assertEquals(1.0, f.getMaxValue(Range.closed(3, 4)), 1e-9);
            assertEquals(0.5, f.getMinValue(Range.closed(3, 4)), 1e-2);
        }

        @Test
        void rangeAcrossTheZeroSkipsIt() {
            // 1 / x on [-1, 1]: x = 0 is skipped, the samples nearest 0 give the extremes
            final RationalFunction f = quotient(constant(1), polynomial(1, 0));
            final double max = f.getMaxValue(Range.closed(-1, 1));
            final double min = f.getMinValue(Range.closed(-1, 1));
            assertEquals(false, Double.isNaN(max) || Double.isInfinite(max));
            assertEquals(true, max >= 1 && min <= -1);
        }

        @Test
        void rangeOutsideTheDomainThrows() {
            // √x / x on [-2, -1]: nothing to sample
            final RationalFunction f = quotient(new SquareRootFunction("r", "x", polynomial(1, 0)), polynomial(1, 0));
            assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.closed(-2, -1)));
            assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.closed(-2, -1)));
        }
    }
}
