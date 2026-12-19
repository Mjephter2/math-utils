package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the default {@link UnivariateFunction#integral(double, double)}, which falls back to
 * {@link NumericIntegration} for function types without an exact antiderivative.
 */
public class DefiniteIntegralFallbackTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-8;

    // ---------- builders ----------

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static PolynomialFunction x() {
        return polynomial(1, 0);
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final UnivariateFunction inner) {
        return TrigonometricFunction.builder()
                .funcName("f")
                .varName("x")
                .trigonometricFunctionType(type)
                .innerFunction(inner)
                .build();
    }

    private static ExponentialFunction exponential(final double base, final UnivariateFunction exponent) {
        return ExponentialFunction.builder()
                .funcName("f")
                .varName("x")
                .base(base)
                .exponent(exponent)
                .build();
    }

    private static LogFunction log(final double base, final UnivariateFunction body) {
        return LogFunction.builder()
                .funcName("f")
                .varName("x")
                .base(base)
                .body(body)
                .build();
    }

    private static RationalFunction rational(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder()
                .funcName("f")
                .varName("x")
                .numerator(numerator)
                .denominator(denominator)
                .build();
    }

    private static AbsoluteValueFunction abs(final UnivariateFunction inner) {
        return AbsoluteValueFunction.builder()
                .funcName("f")
                .varName("x")
                .innerFunction(inner)
                .build();
    }

    // ---------- per function type ----------

    @Nested
    class Trigonometric {

        @Test
        void sineOverHalfPeriod() {
            assertEquals(2.0, trig(TrigonometricFunctionType.SINE, x()).integral(0, Math.PI), ALLOWED_ERROR);
        }

        @Test
        void sineOverFullPeriodIsZero() {
            assertEquals(0.0, trig(TrigonometricFunctionType.SINE, x()).integral(0, 2 * Math.PI), ALLOWED_ERROR);
        }

        @Test
        void cosineOfScaledArgument() {
            // ∫_0^1 cos(3x) dx = sin(3) / 3
            assertEquals(Math.sin(3) / 3,
                    trig(TrigonometricFunctionType.COSINE, polynomial(3, 0)).integral(0, 1), ALLOWED_ERROR);
        }

        @Test
        void tangentAwayFromAsymptote() {
            // ∫_0^(π/4) tan(x) dx = ln(√2)
            assertEquals(Math.log(Math.sqrt(2)),
                    trig(TrigonometricFunctionType.TANGENT, x()).integral(0, Math.PI / 4), ALLOWED_ERROR);
        }

        @Test
        void secant() {
            // ∫_0^(π/4) sec(x) dx = ln(sec + tan) = ln(√2 + 1)
            assertEquals(Math.log(Math.sqrt(2) + 1),
                    trig(TrigonometricFunctionType.SECANT, x()).integral(0, Math.PI / 4), ALLOWED_ERROR);
        }

        @Test
        void cosecantAtZeroThrows() {
            // csc(0) = 1/sin(0) is infinite
            assertThrows(ArithmeticException.class,
                    () -> trig(TrigonometricFunctionType.COSECANT, x()).integral(0, 1));
        }

        @Test
        void sineOfQuadraticArgument() {
            // ∫_0^√π sin(x²) dx has no elementary antiderivative (Fresnel integral) ≈ 0.894831469484145
            assertEquals(0.894831469484145,
                    trig(TrigonometricFunctionType.SINE, polynomial(1, 0, 0)).integral(0, Math.sqrt(Math.PI)), ALLOWED_ERROR);
        }
    }

    @Nested
    class Exponential {

        @Test
        void naturalBase() {
            // ∫_0^1 e^x dx = e - 1
            assertEquals(Math.E - 1, exponential(Math.E, x()).integral(0, 1), ALLOWED_ERROR);
        }

        @Test
        void baseTwo() {
            // ∫_0^3 2^x dx = (8 - 1) / ln 2
            assertEquals(7 / Math.log(2), exponential(2, x()).integral(0, 3), ALLOWED_ERROR);
        }

        @Test
        void decayingExponential() {
            // ∫_0^2 (1/2)^x dx = (1 - 1/4) / ln 2
            assertEquals(0.75 / Math.log(2), exponential(0.5, x()).integral(0, 2), ALLOWED_ERROR);
        }

        @Test
        void gaussianHasNoElementaryAntiderivative() {
            // ∫_-6^6 e^(-x²) dx ≈ √π
            assertEquals(Math.sqrt(Math.PI), exponential(Math.E, polynomial(-1, 0, 0)).integral(-6, 6), ALLOWED_ERROR);
        }
    }

    @Nested
    class Logarithmic {

        @Test
        void naturalLog() {
            // ∫_1^e ln(x) dx = [x ln x - x] = 1
            final NaturalLogFunction ln = new NaturalLogFunction("f", "x", x());
            assertEquals(1.0, ln.integral(1, Math.E), ALLOWED_ERROR);
        }

        @Test
        void baseTenLog() {
            // ∫_1^10 log₁₀(x) dx = (10 ln 10 - 9) / ln 10
            assertEquals((10 * Math.log(10) - 9) / Math.log(10), log(10, x()).integral(1, 10), ALLOWED_ERROR);
        }

        @Test
        void logOfZeroThrows() {
            // ln(0) is -∞
            assertThrows(ArithmeticException.class, () -> new NaturalLogFunction("f", "x", x()).integral(0, 1));
        }

        @Test
        void logOfNegativeThrows() {
            assertThrows(ArithmeticException.class, () -> log(10, x()).integral(-2, -1));
        }
    }

    @Nested
    class Radical {

        @Test
        void squareRoot() {
            // ∫_0^4 √x dx = (2/3) * 8 = 16/3
            assertEquals(16.0 / 3, new SquareRootFunction("f", "x", x()).integral(0, 4), ALLOWED_ERROR);
        }

        @Test
        void squareRootOfShiftedArgument() {
            // ∫_0^3 √(x + 1) dx = (2/3)(8 - 1) = 14/3
            assertEquals(14.0 / 3, new SquareRootFunction("f", "x", polynomial(1, 1)).integral(0, 3), ALLOWED_ERROR);
        }

        @Test
        void squareRootOfNegativeThrows() {
            assertThrows(ArithmeticException.class,
                    () -> new SquareRootFunction("f", "x", x()).integral(-1, 1));
        }
    }

    @Nested
    class Rational {

        @Test
        void oneOverX() {
            // ∫_1^e 1/x dx = 1
            assertEquals(1.0, rational(polynomial(1), x()).integral(1, Math.E), ALLOWED_ERROR);
        }

        @Test
        void arctangentShape() {
            // ∫_0^1 1/(1 + x²) dx = π/4
            assertEquals(Math.PI / 4, rational(polynomial(1), polynomial(1, 0, 1)).integral(0, 1), ALLOWED_ERROR);
        }

        @Test
        void polynomialOverPolynomial() {
            // (x² - 1)/(x - 1) = x + 1 away from x = 1: ∫_2^4 = [x²/2 + x] = 12 - 4 = 8
            assertEquals(8.0, rational(polynomial(1, 0, -1), polynomial(1, -1)).integral(2, 4), ALLOWED_ERROR);
        }

        @Test
        void poleInsideIntervalThrows() {
            // 1/x at x = 0 (the midpoint of [-1, 1])
            assertThrows(ArithmeticException.class, () -> rational(polynomial(1), x()).integral(-1, 1));
        }

        @Test
        void poleAtBoundThrows() {
            assertThrows(ArithmeticException.class, () -> rational(polynomial(1), x()).integral(0, 1));
        }
    }

    @Nested
    class AbsoluteValue {

        @Test
        void absOfX() {
            // ∫_-2^3 |x| dx = 2 + 4.5
            assertEquals(6.5, abs(x()).integral(-2, 3), ALLOWED_ERROR);
        }

        @Test
        void absOfShiftedLinear() {
            // ∫_0^4 |x - 1| dx = 0.5 + 4.5 = 5
            assertEquals(5.0, abs(polynomial(1, -1)).integral(0, 4), ALLOWED_ERROR);
        }

        @Test
        void absOfQuadraticWithTwoKinks() {
            // ∫_-2^2 |x² - 1| dx = 2 * (∫_0^1 (1 - x²) + ∫_1^2 (x² - 1)) = 2 * (2/3 + 4/3) = 4
            assertEquals(4.0, abs(polynomial(1, 0, -1)).integral(-2, 2), ALLOWED_ERROR);
        }

        @Test
        void absOfSine() {
            // ∫_0^2π |sin x| dx = 4
            assertEquals(4.0, abs(trig(TrigonometricFunctionType.SINE, x())).integral(0, 2 * Math.PI), ALLOWED_ERROR);
        }
    }

    @Nested
    class PieceWise {

        /** f(x) = x² for x ≤ 0, x - 1 for x > 0. */
        private PieceWiseFunction sample() {
            final Map<UnivariateFunction, Range> pieces = new LinkedHashMap<>();
            pieces.put(polynomial(1, 0, 0), Range.atMost(0.0));
            pieces.put(polynomial(1, -1), Range.greaterThan(0.0));
            return new PieceWiseFunction("f", "x", pieces);
        }

        @Test
        void withinOnePiece() {
            // ∫_-3^-1 x² dx = 26/3
            assertEquals(26.0 / 3, sample().integral(-3, -1), ALLOWED_ERROR);
        }

        @Test
        void acrossTheBreakpoint() {
            // ∫_-1^0 x² + ∫_0^2 (x - 1) = 1/3 + 0 = 1/3, with a jump at x = 0
            assertEquals(1.0 / 3, sample().integral(-1, 2), ALLOWED_ERROR);
        }

        @Test
        void undefinedRegionPassesOnTheFunctionsException() {
            // x on [0, 1] and 5 on [3, 4]; undefined on the gap (1, 3)
            final Map<UnivariateFunction, Range> pieces = new LinkedHashMap<>();
            pieces.put(x(), Range.closed(0.0, 1.0));
            pieces.put(polynomial(5), Range.closed(3.0, 4.0));
            final PieceWiseFunction partial = new PieceWiseFunction("f", "x", pieces);
            assertEquals(0.5, partial.integral(0, 1), ALLOWED_ERROR);
            assertEquals(5.0, partial.integral(3, 4), ALLOWED_ERROR);
            assertThrows(IllegalArgumentException.class, () -> partial.integral(0, 2));
        }
    }

    @Nested
    class Composite {

        @Test
        void productOfPolynomialAndSine() {
            // ∫_0^π x sin(x) dx = π
            final CompositeFunction f = new CompositeFunction("f", List.of(x(), trig(TrigonometricFunctionType.SINE, x())));
            assertEquals(Math.PI, f.integral(0, Math.PI), ALLOWED_ERROR);
        }

        @Test
        void productOfPolynomialAndExponential() {
            // ∫_0^1 x e^x dx = 1
            final CompositeFunction f = new CompositeFunction("f", List.of(x(), exponential(Math.E, x())));
            assertEquals(1.0, f.integral(0, 1), ALLOWED_ERROR);
        }
    }

    @Nested
    class Complex {

        @Test
        void sumOfCompositeTermsUsesEachTermsIntegral() {
            // x·sin(x) + x·e^x over [0, 1]: (sin 1 - cos 1) + 1
            final ComplexFunction f = ComplexFunction.builder()
                    .funcName("f")
                    .varName("x")
                    .functions(List.of(
                            new CompositeFunction("a", List.of(x(), trig(TrigonometricFunctionType.SINE, x()))),
                            new CompositeFunction("b", List.of(x(), exponential(Math.E, x())))))
                    .build();
            assertEquals(Math.sin(1) - Math.cos(1) + 1, f.integral(0, 1), ALLOWED_ERROR);
        }
    }

    // ---------- behaviour shared by every function type ----------

    static Stream<Arguments> fallbackFunctions() {
        return Stream.of(
                Arguments.of("sin(x)", trig(TrigonometricFunctionType.SINE, x())),
                Arguments.of("2^x", exponential(2, x())),
                Arguments.of("log10(x + 2)", log(10, polynomial(1, 2))),
                Arguments.of("√(x + 2)", new SquareRootFunction("f", "x", polynomial(1, 2))),
                Arguments.of("1/(1 + x²)", rational(polynomial(1), polynomial(1, 0, 1))),
                Arguments.of("|x|", abs(x())),
                Arguments.of("x·cos(x)", new CompositeFunction("f", List.of(x(), trig(TrigonometricFunctionType.COSINE, x()))))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void matchesNumericIntegration(final String label, final UnivariateFunction f) {
        assertEquals(NumericIntegration.integrate(f, -1, 1.5), f.integral(-1, 1.5), 0.0);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void equalBoundsGiveZero(final String label, final UnivariateFunction f) {
        assertEquals(0.0, f.integral(0.7, 0.7), 0.0);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void reversedBoundsNegate(final String label, final UnivariateFunction f) {
        assertEquals(-f.integral(-1, 1.5), f.integral(1.5, -1), ALLOWED_ERROR);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void intervalsAreAdditive(final String label, final UnivariateFunction f) {
        assertEquals(f.integral(-1, 1.5), f.integral(-1, 0.2) + f.integral(0.2, 1.5), ALLOWED_ERROR);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void infiniteBoundsAreRejected(final String label, final UnivariateFunction f) {
        assertThrows(IllegalArgumentException.class, () -> f.integral(0, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> f.integral(Double.NEGATIVE_INFINITY, 0));
        assertThrows(IllegalArgumentException.class, () -> f.integral(Double.NaN, 0));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void noLongerUnsupported(final String label, final UnivariateFunction f) {
        assertDoesNotThrow(() -> f.integral(0, 1));
    }

    // ---------- exact overrides are still used ----------

    @Nested
    class ExactOverridesStillApply {

        @Test
        void polynomialUsesExactAntiderivative() {
            // Exact to the last bit, which the numeric fallback would not guarantee.
            assertEquals(1.0 / 3, polynomial(1, 0, 0).integral(0, 1), 0.0);
        }

        @Test
        void constantUsesExactFormula() {
            final ConstantFunction c = ConstantFunction.builder().funcName("c").value(2.5).build();
            assertEquals(10.0, c.integral(1, 5), 0.0);
        }
    }
}
