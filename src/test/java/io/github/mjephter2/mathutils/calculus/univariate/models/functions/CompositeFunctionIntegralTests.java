package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.LinkedList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link CompositeFunction#integral()}: products of polynomials and constants, and a
 * constant times one other function.
 */
public class CompositeFunctionIntegralTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-10;

    private static final double[] POINTS = {-3, -1.5, -0.5, 0, 0.25, 1, 2, 3.5};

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

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final PolynomialFunction inner) {
        return TrigonometricFunction.builder()
                .funcName("t").varName("x").trigonometricFunctionType(type).innerFunction(inner).build();
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static void assertValues(final Function function, final double[] points, final DoubleUnaryOperator expected) {
        for (final double x : points) {
            assertEquals(expected.applyAsDouble(x), function.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    // ---------- products of polynomials and constants ----------

    @Nested
    class Polynomials {

        @Test
        void xTimesX() {
            assertValues(product(polynomial(1, 0), polynomial(1, 0)).integral(), POINTS, x -> x * x * x / 3);
        }

        @Test
        void differenceOfSquares() {
            // (x + 1)(x - 1) = x² - 1: ∫ = x³/3 - x
            assertValues(product(polynomial(1, 1), polynomial(1, -1)).integral(), POINTS, x -> x * x * x / 3 - x);
        }

        @Test
        void constantTimesTwoPolynomials() {
            // 3 · 2x · (x² + 1) = 6x³ + 6x: ∫ = 1.5x⁴ + 3x²
            assertValues(product(constant(3), polynomial(2, 0), polynomial(1, 0, 1)).integral(), POINTS,
                    x -> 1.5 * Math.pow(x, 4) + 3 * x * x);
        }

        @Test
        void threePolynomials() {
            // x · (x - 2) · (x + 3) = x³ + x² - 6x: ∫ = x⁴/4 + x³/3 - 3x²
            assertValues(product(polynomial(1, 0), polynomial(1, -2), polynomial(1, 3)).integral(), POINTS,
                    x -> Math.pow(x, 4) / 4 + Math.pow(x, 3) / 3 - 3 * x * x);
        }

        @Test
        void onlyConstantFunctions() {
            // 2 · 5 = 10: ∫ = 10x, in x since no factor names a variable
            assertValues(product(constant(2), constant(5)).integral(), POINTS, x -> 10 * x);
        }

        @Test
        void zeroConstantGivesZero() {
            assertValues(product(constant(0), polynomial(1, 0, 1)).integral(), POINTS, x -> 0);
        }

        @Test
        void resultIsAPolynomialInsideACompositeNamedAfterTheFunction() {
            final CompositeFunction antiderivative = product(polynomial(1, 0), polynomial(1, 0)).integral();
            assertEquals("∫f", antiderivative.getFuncName());
            assertEquals(1, antiderivative.getPolynomialFactors().size());
            assertTrue(antiderivative.getPolynomialFactors().get(0).isIndefiniteIntegral());
        }
    }

    // ---------- a constant times one other function ----------

    @Nested
    class ConstantMultiples {

        @Test
        void constantTimesSine() {
            // ∫3 sin x = -3 cos x
            assertValues(product(constant(3), trig(TrigonometricFunctionType.SINE, polynomial(1, 0))).integral(), POINTS,
                    x -> -3 * Math.cos(x));
        }

        @Test
        void constantPolynomialTimesCosineOfALinearInner() {
            // ∫4 cos 2x = 2 sin 2x
            assertValues(product(polynomial(4), trig(TrigonometricFunctionType.COSINE, polynomial(2, 0))).integral(), POINTS,
                    x -> 2 * Math.sin(2 * x));
        }

        @Test
        void otherFunctionFirstThenConstant() {
            assertValues(product(trig(TrigonometricFunctionType.SINE, polynomial(1, 0)), constant(-2)).integral(), POINTS,
                    x -> 2 * Math.cos(x));
        }

        @Test
        void twoConstantsTimesAnAbsoluteValue() {
            // ∫2 · 1.5 · |x| = 3 · x|x|/2
            final AbsoluteValueFunction abs = AbsoluteValueFunction.builder()
                    .funcName("a").varName("x").innerFunction(polynomial(1, 0)).build();
            assertValues(product(constant(2), polynomial(1.5), abs).integral(), POINTS, x -> 1.5 * x * Math.abs(x));
        }

        @Test
        void constantTimesNaturalLog() {
            // ∫0.5 ln x = 0.5 (x ln x - x)
            final NaturalLogFunction ln = new NaturalLogFunction("l", "x", polynomial(1, 0));
            assertValues(product(constant(0.5), ln).integral(), new double[]{0.5, 1, 2, 5},
                    x -> 0.5 * (x * Math.log(x) - x));
        }

        @Test
        void singleFunctionFactor() {
            assertValues(product(trig(TrigonometricFunctionType.COSINE, polynomial(1, 0))).integral(), POINTS, Math::sin);
        }

        @Test
        void resultIsACompositeNamedAfterTheFunction() {
            final Function antiderivative = product(constant(3), trig(TrigonometricFunctionType.SINE, polynomial(1, 0))).integral();
            assertInstanceOf(CompositeFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
        }
    }

    // ---------- checks that hold for every supported product ----------

    @Nested
    class Checks {

        private CompositeFunction example(final int index) {
            final AbsoluteValueFunction abs = AbsoluteValueFunction.builder()
                    .funcName("a").varName("x").innerFunction(polynomial(2, -1)).build();
            return switch (index) {
                case 0 -> product(polynomial(1, 1), polynomial(1, -1));
                case 1 -> product(constant(3), polynomial(2, 0), polynomial(1, 0, 1));
                case 2 -> product(constant(3), trig(TrigonometricFunctionType.SINE, polynomial(1, 0)));
                case 3 -> product(polynomial(4), trig(TrigonometricFunctionType.COSINE, polynomial(2, 0)));
                default -> product(constant(-1.5), abs);
            };
        }

        @ParameterizedTest
        @CsvSource({"0", "1", "2", "3", "4"})
        void derivativeOfTheAntiderivativeIsTheFunction(final int index) {
            final CompositeFunction f = example(index);
            final Function antiderivative = f.integral();
            final double h = 1e-6;
            for (final double x : POINTS) {
                final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
                assertEquals(f.evaluate(x), slope, 1e-5 * Math.max(1, Math.abs(f.evaluate(x))), "at x = " + x);
            }
        }

        @ParameterizedTest
        @CsvSource({"0, -2, 1", "1, -1, 2", "2, 0, 3.14159", "3, -1, 1", "4, -1, 2"})
        void antiderivativeGivesTheDefiniteIntegral(final int index, final double lower, final double upper) {
            final CompositeFunction f = example(index);
            final Function antiderivative = f.integral();
            final double exact = antiderivative.evaluate(upper) - antiderivative.evaluate(lower);
            assertEquals(NumericIntegration.integrate(f, lower, upper), exact, 1e-8);
        }

        @Test
        void originalFunctionIsUnchanged() {
            final CompositeFunction f = product(constant(3), polynomial(2, 0), polynomial(1, 0, 1));
            f.integral();
            assertValues(f, POINTS, x -> 6 * x * x * x + 6 * x);
        }
    }

    // ---------- sums of products ----------

    @Nested
    class Sums {

        @Test
        void sumOfProductsIntegratesTermByTerm() {
            // x·x + 3 sin x: ∫ = x³/3 - 3 cos x
            final ComplexFunction sum = ComplexFunction.builder()
                    .funcName("s").varName("x")
                    .functions(List.of(
                            product(polynomial(1, 0), polynomial(1, 0)),
                            product(constant(3), trig(TrigonometricFunctionType.SINE, polynomial(1, 0)))))
                    .build();
            assertValues(sum.integral(), POINTS, x -> x * x * x / 3 - 3 * Math.cos(x));
        }

        @Test
        void sumWithAnUnsupportedTermThrows() {
            final ComplexFunction sum = ComplexFunction.builder()
                    .funcName("s").varName("x")
                    .functions(List.of(
                            product(polynomial(1, 0), polynomial(1, 0)),
                            product(polynomial(1, 0), trig(TrigonometricFunctionType.TANGENT, polynomial(1, 0)))))
                    .build();
            assertThrows(UnsupportedOperationException.class, sum::integral);
        }
    }

    // ---------- unsupported products ----------

    @Nested
    class Unsupported {

        @Test
        void polynomialTimesTangentThrows() {
            // x·sin x now integrates by parts (CompositeIntegrationByPartsTests); x·tan x does not
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> product(polynomial(1, 0), trig(TrigonometricFunctionType.TANGENT, polynomial(1, 0))).integral());
            assertTrue(e.getMessage().contains("constant times one other function"), e.getMessage());
        }

        @Test
        void productOfTwoNonPolynomialFunctionsThrows() {
            assertThrows(UnsupportedOperationException.class, () -> product(
                    trig(TrigonometricFunctionType.SINE, polynomial(1, 0)),
                    trig(TrigonometricFunctionType.COSINE, polynomial(1, 0))).integral());
        }

        @Test
        void constantTimesAFunctionWithoutAnIndefiniteIntegralThrows() {
            // ∫√(x² + 1) has no closed form here
            assertThrows(UnsupportedOperationException.class,
                    () -> product(constant(2), new SquareRootFunction("r", "x", polynomial(1, 0, 1))).integral());
        }

        @Test
        void definiteIntegralOfAnUnsupportedProductStillUsesTheNumericFallback() {
            // ∫_0^1 x·√(x² + 1) dx = (2√2 - 1) / 3
            assertEquals((2 * Math.sqrt(2) - 1) / 3,
                    product(polynomial(1, 0), new SquareRootFunction("r", "x", polynomial(1, 0, 1))).integral(0.0, 1.0),
                    1e-8);
        }
    }
}
