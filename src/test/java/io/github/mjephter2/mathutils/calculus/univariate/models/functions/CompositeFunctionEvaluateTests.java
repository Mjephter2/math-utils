package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link CompositeFunction#evaluate(Double...)}: the product of every factor,
 * including constant factors and factors of "other" function types.
 */
public class CompositeFunctionEvaluateTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-12;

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

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static TrigonometricFunction sin() {
        return TrigonometricFunction.builder()
                .funcName("s")
                .varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(x())
                .build();
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    // ---------- constant factors ----------

    @Nested
    class ConstantFactors {

        @ParameterizedTest
        @ValueSource(doubles = {-2.0, -0.5, 0.0, 0.7, 1.0, 3.0})
        void constantTimesSine(final double x) {
            // 2 · sin(x) used to evaluate as sin(x)
            assertEquals(2 * Math.sin(x), product(constant(2), sin()).evaluate(x), ALLOWED_ERROR);
        }

        @Test
        void constantTimesPolynomial() {
            // -3 · (x² + 1) at x = 2 → -15
            assertEquals(-15.0, product(constant(-3), polynomial(1, 0, 1)).evaluate(2.0), ALLOWED_ERROR);
        }

        @Test
        void severalConstantsAreMultipliedTogether() {
            // 2 · 5 · 0.5 · x at x = 3 → 15
            assertEquals(15.0, product(constant(2), constant(5), constant(0.5), x()).evaluate(3.0), ALLOWED_ERROR);
        }

        @Test
        void constantOrderDoesNotMatter() {
            assertEquals(
                    product(constant(4), x()).evaluate(1.5),
                    product(x(), constant(4)).evaluate(1.5),
                    ALLOWED_ERROR);
        }

        @Test
        void zeroConstantMakesEverythingZero() {
            assertEquals(0.0, product(constant(0), sin(), polynomial(1, 0, 1)).evaluate(1.2), ALLOWED_ERROR);
        }

        @Test
        void constantsOnly() {
            assertEquals(-6.0, product(constant(2), constant(-3)).evaluate(10.0), ALLOWED_ERROR);
        }

        @Test
        void oneConstantIsNeutral() {
            assertEquals(Math.sin(0.4), product(constant(1), sin()).evaluate(0.4), ALLOWED_ERROR);
        }
    }

    // ---------- "other" factors ----------

    @Nested
    class OtherFactors {

        @Test
        void naturalLog() {
            // x · ln(x) at x = e → e
            final NaturalLogFunction ln = new NaturalLogFunction("l", "x", x());
            assertEquals(Math.E, product(x(), ln).evaluate(Math.E), ALLOWED_ERROR);
        }

        @Test
        void baseTenLog() {
            // x² · log₁₀(x) at x = 100 → 20000
            final LogFunction log10 = LogFunction.builder()
                    .funcName("l")
                    .varName("x")
                    .base(10)
                    .body(x())
                    .build();
            assertEquals(20000.0, product(polynomial(1, 0, 0), log10).evaluate(100.0), 1e-9);
        }

        @Test
        void absoluteValue() {
            // x · |x - 3| at x = 1 → 2
            final AbsoluteValueFunction abs = AbsoluteValueFunction.builder()
                    .funcName("a")
                    .varName("x")
                    .innerFunction(polynomial(1, -3))
                    .build();
            assertEquals(2.0, product(x(), abs).evaluate(1.0), ALLOWED_ERROR);
        }

        @Test
        void nestedComposite() {
            // x · (2 · sin(x)) at x = π/2 → π
            final CompositeFunction inner = product(constant(2), sin());
            assertEquals(Math.PI, product(x(), inner).evaluate(Math.PI / 2), ALLOWED_ERROR);
        }

        @Test
        void otherFactorAloneWithConstant() {
            // 3 · ln(x) at x = e² → 6
            final NaturalLogFunction ln = new NaturalLogFunction("l", "x", x());
            assertEquals(6.0, product(constant(3), ln).evaluate(Math.E * Math.E), 1e-12);
        }
    }

    // ---------- factor types that already worked stay correct ----------

    @Nested
    class ExistingFactorTypes {

        @Test
        void polynomialTimesSine() {
            assertEquals(1.5 * Math.sin(1.5), product(x(), sin()).evaluate(1.5), ALLOWED_ERROR);
        }

        @Test
        void squareRootTimesPolynomial() {
            // √x · (x + 1) at x = 4 → 10
            assertEquals(10.0, product(new SquareRootFunction("r", "x", x()), polynomial(1, 1)).evaluate(4.0), ALLOWED_ERROR);
        }

        @Test
        void exponentialTimesRational() {
            // e^x · 1/(x + 1) at x = 1 → e/2
            final ExponentialFunction exp = ExponentialFunction.builder()
                    .funcName("e")
                    .varName("x")
                    .base(Math.E)
                    .exponent(x())
                    .build();
            final RationalFunction rat = RationalFunction.builder()
                    .funcName("q")
                    .varName("x")
                    .numerator(polynomial(1))
                    .denominator(polynomial(1, 1))
                    .build();
            assertEquals(Math.E / 2, product(exp, rat).evaluate(1.0), ALLOWED_ERROR);
        }

        @Test
        void everyFactorTypeTogether() {
            // 2 · x · √x · e^x · 1/(x+1) · sin(x) · ln(x) at x = 2
            final double at = 2.0;
            final CompositeFunction f = product(
                    constant(2),
                    x(),
                    new SquareRootFunction("r", "x", x()),
                    ExponentialFunction.builder().funcName("e").varName("x").base(Math.E).exponent(x()).build(),
                    RationalFunction.builder().funcName("q").varName("x")
                            .numerator(polynomial(1)).denominator(polynomial(1, 1)).build(),
                    sin(),
                    new NaturalLogFunction("l", "x", x()));
            final double expected = 2 * at * Math.sqrt(at) * Math.exp(at) / (at + 1) * Math.sin(at) * Math.log(at);
            assertEquals(expected, f.evaluate(at), 1e-11);
        }
    }

    // ---------- factor lists that were never set ----------

    @Nested
    class UnsetFactorLists {

        @Test
        void builderWithOnlySomeListsSet() {
            // Only polynomial factors given; the other lists are null and must be skipped.
            final CompositeFunction f = CompositeFunction.builder()
                    .funcName("f")
                    .varName("x")
                    .polynomialFactors(List.of(x(), polynomial(1, 1)))
                    .build();
            // x · (x + 1) at x = 3 → 12
            assertEquals(12.0, f.evaluate(3.0), ALLOWED_ERROR);
        }

        @Test
        void sixArgumentConstructorLeavesConstantsAndOthersUnset() {
            final CompositeFunction f = new CompositeFunction(
                    "f", List.of(x()), List.of(), List.of(), List.of(), List.of(sin()));
            assertEquals(2 * Math.sin(2), f.evaluate(2.0), ALLOWED_ERROR);
        }

        @Test
        void noFactorsAtAllIsTheEmptyProduct() {
            final CompositeFunction f = CompositeFunction.builder().funcName("f").varName("x").build();
            assertEquals(1.0, f.evaluate(5.0), ALLOWED_ERROR);
        }
    }

    // ---------- consequences elsewhere in the library ----------

    @Nested
    class Consequences {

        @Test
        void definiteIntegralNowSeesTheConstant() {
            // ∫_0^π 2 · sin(x) dx = 4 (used to give 2)
            assertEquals(4.0, product(constant(2), sin()).integral(0, Math.PI), 1e-8);
        }

        @Test
        void definiteIntegralWithLogFactor() {
            // ∫_1^e x · ln(x) dx = (e² + 1) / 4
            final NaturalLogFunction ln = new NaturalLogFunction("l", "x", x());
            assertEquals((Math.E * Math.E + 1) / 4, product(x(), ln).integral(1, Math.E), 1e-8);
        }

        @Test
        void printedFormStillListsTheConstant() {
            final String printed = product(constant(2), sin()).printFunc();
            assertTrue(printed.contains("2"), printed);
            assertTrue(printed.contains("sin"), printed);
        }
    }
}
