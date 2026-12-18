package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link RadicalFunction#getDomain()} with bodies that are not a single polynomial:
 * products of polynomials, and other functions whose range decides where an even root is defined.
 */
public class RadicalDomainTests {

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

    private static RadicalFunction root(final int rootIndex, final Function body) {
        return RadicalFunction.builder().funcName("r").varName("x").rootIndex(rootIndex).body(body).build();
    }

    private static SquareRootFunction sqrt(final Function body) {
        return new SquareRootFunction("r", "x", body);
    }

    /** 2^x */
    private static ExponentialFunction twoToTheX() {
        return ExponentialFunction.builder().funcName("e").varName("x").base(2).exponent(polynomial(1, 0)).build();
    }

    private static NaturalLogFunction ln(final Function body) {
        return new NaturalLogFunction("l", "x", body);
    }

    private static AbsoluteValueFunction abs(final Function inner) {
        return AbsoluteValueFunction.builder().funcName("a").varName("x").innerFunction(inner).build();
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder()
                .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(polynomial(1, 0)).build();
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static ComplexFunction sum(final CompositeFunction... terms) {
        return ComplexFunction.builder().funcName("s").varName("x").functions(List.of(terms)).build();
    }

    @Nested
    class ProductsOfPolynomials {

        @Test
        void differenceOfSquaresFactored() {
            // √((x - 2)(x + 2)) = √(x² - 4): x ≤ -2 or x ≥ 2
            assertEquals(RealSet.of(Range.atMost(-2), Range.atLeast(2)),
                    sqrt(product(polynomial(1, -2), polynomial(1, 2))).getDomain());
        }

        @Test
        void constantTimesLinear() {
            // √(3 · x) = √(3x): x ≥ 0
            assertEquals(RealSet.of(Range.atLeast(0)), sqrt(product(constant(3), polynomial(1, 0))).getDomain());
        }

        @Test
        void negativeConstantTimesPositivePolynomial() {
            // ⁴√(-1 · (x² + 1)) = ⁴√(-x² - 1): never 0 or more
            assertEquals(RealSet.empty(), root(4, product(constant(-1), polynomial(1, 0, 1))).getDomain());
        }
    }

    @Nested
    class NeverNegativeBodies {

        @Test
        void exponential() {
            // √(2^x): 2^x > 0 everywhere
            assertEquals(RealSet.of(Range.all()), sqrt(twoToTheX()).getDomain());
        }

        @Test
        void logOfAPositivePolynomial() {
            // √(ln(x² + 1)): ln(x² + 1) ≥ 0 everywhere
            assertEquals(RealSet.of(Range.all()), sqrt(ln(polynomial(1, 0, 1))).getDomain());
        }

        @Test
        void absoluteValue() {
            // √|x - 3|: |x - 3| ≥ 0 everywhere
            assertEquals(RealSet.of(Range.all()), sqrt(abs(polynomial(1, -3))).getDomain());
        }

        @Test
        void shiftedSine() {
            // ⁴√(2 + sin x): 2 + sin x is in [1, 3]
            assertEquals(RealSet.of(Range.all()), root(4, sum(product(constant(2)), product(sine()))).getDomain());
        }

        @Test
        void nestedSquareRootKeepsTheBodysDomain() {
            // √(√x): √x ≥ 0 wherever it is defined, which is x ≥ 0
            assertEquals(RealSet.of(Range.atLeast(0)), sqrt(sqrt(polynomial(1, 0))).getDomain());
        }

        @Test
        void logOfXKeepsTheBodysDomainWhenNeverNegative() {
            // √|ln x|: |ln x| ≥ 0 wherever ln x is defined, which is x > 0
            assertEquals(RealSet.of(Range.greaterThan(0)), sqrt(abs(ln(polynomial(1, 0)))).getDomain());
        }
    }

    @Nested
    class AlwaysNegativeBodies {

        @Test
        void negatedExponential() {
            // √(-1 · 2^x): -2^x < 0 everywhere
            assertEquals(RealSet.empty(), sqrt(product(constant(-1), twoToTheX())).getDomain());
        }

        @Test
        void shiftedSineBelowZero() {
            // ⁶√(-3 + sin x): -3 + sin x is in [-4, -2]
            assertEquals(RealSet.empty(), root(6, sum(product(constant(-3)), product(sine()))).getDomain());
        }
    }

    @Nested
    class Unsupported {

        @Test
        void bodyThatChangesSign() {
            // √(sin x): defined on [2kπ, (2k + 1)π], which is not supported
            assertThrows(UnsupportedOperationException.class, () -> sqrt(sine()).getDomain());
        }

        @Test
        void bodyThatIsZeroOnlyAtSomePoints() {
            // √(-1 · |sin x|): only defined where sin x = 0
            assertThrows(UnsupportedOperationException.class,
                    () -> sqrt(product(constant(-1), abs(sine()))).getDomain());
        }

        @Test
        void bodyWithAnUnknownRange() {
            // √(x · sin x): the body's range is not known exactly
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> sqrt(product(polynomial(1, 0), sine())).getDomain());
            assertInstanceOf(UnsupportedOperationException.class, e.getCause());
        }

        @Test
        void logOfX() {
            // √(ln x): ln x < 0 on (0, 1) and ≥ 0 on [1, ∞), which is not supported
            assertThrows(UnsupportedOperationException.class, () -> sqrt(ln(polynomial(1, 0))).getDomain());
        }
    }

    @Nested
    class OddRoots {

        @Test
        void oddRootKeepsTheBodysDomain() {
            // ∛(ln x): ln x needs x > 0, and a cube root takes any value
            assertEquals(RealSet.of(Range.greaterThan(0)), root(3, ln(polynomial(1, 0))).getDomain());
        }

        @Test
        void oddRootOfABodyThatChangesSign() {
            // ∛(sin x): defined everywhere
            assertEquals(RealSet.of(Range.all()), root(3, sine()).getDomain());
        }
    }
}
