package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that {@link RadicalFunction#getRootIndex()} is the n of a real nth root:
 * rootIndex 2 is a square root and rootIndex 3 is a cube root.
 */
public class RadicalRootTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-12;

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "g", "x");
    }

    private static RadicalFunction root(final double rootIndex, final UnivariateFunction body) {
        return RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(rootIndex)
                .body(body)
                .build();
    }

    /** Central difference of f at x, accurate to about 1e-9 for the smooth functions used here. */
    private static double slope(final UnivariateFunction f, final double x) {
        final double h = 1e-5;
        return (f.evaluate(x + h) - f.evaluate(x - h)) / (2 * h);
    }

    // ---------- root index validation ----------

    @Nested
    class Validation {

        @ParameterizedTest
        @ValueSource(doubles = {0, 1, 1.5, 2.5, -2, -3, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        void rootIndexThatIsNotAWholeNumberOfAtLeastTwoIsRejected(final double rootIndex) {
            final IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> root(rootIndex, polynomial(1, 0)));
            assertTrue(e.getMessage().contains("whole number of at least 2"), e.getMessage());
        }

        @ParameterizedTest
        @ValueSource(doubles = {2, 3, 4, 5, 10})
        void wholeRootIndexIsAccepted(final double rootIndex) {
            assertEquals(rootIndex, root(rootIndex, polynomial(1, 0)).getRootIndex());
        }

        @Test
        void builderWithoutARootIndexIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> RadicalFunction.builder().build());
        }

        @Test
        void squareRootFunctionHasRootIndexTwo() {
            assertEquals(2, new SquareRootFunction("f", "x", polynomial(1, 0)).getRootIndex());
        }

        @Test
        void defaultFunctionIsASquareRoot() {
            assertEquals(2, ((RadicalFunction) RadicalFunction.defaultFunc()).getRootIndex());
        }
    }

    // ---------- nthRoot helper ----------

    @Nested
    class NthRoot {

        @ParameterizedTest(name = "{1}√({0}) = {2}")
        @CsvSource({
                "9, 2, 3",
                "0.25, 2, 0.5",
                "8, 3, 2",
                "-8, 3, -2",
                "27, 3, 3",
                "-27, 3, -3",
                "-0.125, 3, -0.5",
                "16, 4, 2",
                "81, 4, 3",
                "32, 5, 2",
                "-32, 5, -2",
                "1000000, 6, 10",
                "-2187, 7, -3",
                "1, 9, 1",
                "-1, 9, -1",
        })
        void perfectPowersAreExact(final double value, final double n, final double expected) {
            assertEquals(expected, RadicalFunction.nthRoot(value, n), 0.0);
        }

        @ParameterizedTest(name = "{1}√({0})")
        @CsvSource({"2, 2", "10, 3", "-10, 3", "10, 5", "0.3, 4", "123456, 7"})
        void otherValuesRaisedBackToTheNthPowerGiveTheValue(final double value, final double n) {
            assertEquals(value, Math.pow(RadicalFunction.nthRoot(value, n), n), Math.abs(value) * 1e-14);
        }

        @ParameterizedTest(name = "{1}√({0}) is NaN")
        @CsvSource({"-1, 2", "-4, 2", "-16, 4", "-0.5, 6", "-Infinity, 2"})
        void evenRootOfANegativeValueIsNaN(final double value, final double n) {
            assertTrue(Double.isNaN(RadicalFunction.nthRoot(value, n)));
        }

        @Test
        void zeroAndInfinitiesPassThrough() {
            assertEquals(0.0, RadicalFunction.nthRoot(0.0, 2), 0.0);
            assertEquals(0.0, RadicalFunction.nthRoot(0.0, 3), 0.0);
            assertEquals(Double.POSITIVE_INFINITY, RadicalFunction.nthRoot(Double.POSITIVE_INFINITY, 2));
            assertEquals(Double.POSITIVE_INFINITY, RadicalFunction.nthRoot(Double.POSITIVE_INFINITY, 3));
            assertEquals(Double.NEGATIVE_INFINITY, RadicalFunction.nthRoot(Double.NEGATIVE_INFINITY, 3));
        }

        @Test
        void nanStaysNaN() {
            assertTrue(Double.isNaN(RadicalFunction.nthRoot(Double.NaN, 2)));
            assertTrue(Double.isNaN(RadicalFunction.nthRoot(Double.NaN, 3)));
        }

        @Test
        void invalidRootIndexIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> RadicalFunction.nthRoot(8, 1));
            assertThrows(IllegalArgumentException.class, () -> RadicalFunction.nthRoot(8, 2.5));
        }
    }

    // ---------- evaluate and simplify ----------

    @Nested
    class Evaluate {

        @ParameterizedTest(name = "∛({0}) = {1}")
        @CsvSource({"-27, -3", "-8, -2", "-1, -1", "0, 0", "1, 1", "8, 2", "27, 3", "1000, 10"})
        void cubeRootOfX(final double x, final double expected) {
            assertEquals(expected, root(3, polynomial(1, 0)).evaluate(x), 0.0);
        }

        @ParameterizedTest(name = "√({0}) = {1}")
        @CsvSource({"0, 0", "1, 1", "4, 2", "2.25, 1.5", "100, 10"})
        void squareRootOfX(final double x, final double expected) {
            assertEquals(expected, root(2, polynomial(1, 0)).evaluate(x), 0.0);
            assertEquals(expected, new SquareRootFunction("f", "x", polynomial(1, 0)).evaluate(x), 0.0);
        }

        @ParameterizedTest
        @ValueSource(doubles = {-0.01, -1, -4})
        void squareRootOfANegativeBodyIsNaN(final double x) {
            assertTrue(Double.isNaN(root(2, polynomial(1, 0)).evaluate(x)));
            assertTrue(Double.isNaN(root(4, polynomial(1, 0)).evaluate(x)));
        }

        @Test
        void fifthRootOfALinearBody() {
            // ⁵√(2x - 1): at x = -15.5 the body is -32
            final RadicalFunction f = root(5, polynomial(2, -1));
            assertEquals(-2.0, f.evaluate(-15.5), 0.0);
            assertEquals(1.0, f.evaluate(1.0), 0.0);
            assertEquals(2.0, f.evaluate(16.5), 0.0);
        }

        @Test
        void fourthRootOfAQuadraticBody() {
            // ∜(x² + 15): at x = ±1 the body is 16
            final RadicalFunction f = root(4, polynomial(1, 0, 15));
            assertEquals(2.0, f.evaluate(1.0), 0.0);
            assertEquals(2.0, f.evaluate(-1.0), 0.0);
        }

        @Test
        void simplifyOfAConstantBodyTakesTheRoot() {
            assertEquals(-3.0, root(3, new ConstantFunction("c", -27.0, false)).simplify().evaluate(0.0), 0.0);
            assertEquals(3.0, root(2, new ConstantFunction("c", 9.0, false)).simplify().evaluate(0.0), 0.0);
            assertEquals(2.0, root(4, new ConstantFunction("c", 16.0, false)).simplify().evaluate(0.0), 0.0);
        }

        @Test
        void withNameKeepsTheRootIndex() {
            final RadicalFunction copy = (RadicalFunction) root(3, polynomial(1, 0)).withName("h");
            assertEquals(3, copy.getRootIndex());
            assertEquals(-2.0, copy.evaluate(-8.0), 0.0);
        }
    }

    // ---------- domain, range and limit ----------

    @Nested
    class DomainAndRange {

        @Test
        void oddRootOfAPolynomialIsDefinedEverywhere() {
            assertEquals(RealSet.of(Range.all()), root(3, polynomial(1, 0)).getDomain());
            assertEquals(RealSet.of(Range.all()), root(5, polynomial(1, 0, -4)).getDomain());
        }

        @Test
        void evenRootOfALinearBodyIsDefinedWhereTheBodyIsNonNegative() {
            assertEquals(RealSet.of(Range.atLeast(0)), root(2, polynomial(1, 0)).getDomain());
            assertEquals(RealSet.of(Range.atLeast(0.5)), root(2, polynomial(2, -1)).getDomain());
            assertEquals(RealSet.of(Range.atMost(2)), root(4, polynomial(-1, 2)).getDomain());
            assertEquals(RealSet.of(Range.atLeast(0)), new SquareRootFunction("f", "x", polynomial(1, 0)).getDomain());
        }

        @Test
        void evenRootOfAConstantBody() {
            assertEquals(RealSet.of(Range.all()), root(2, polynomial(4)).getDomain());
            assertEquals(RealSet.of(Range.all()), root(2, polynomial(0)).getDomain());
            assertEquals(RealSet.empty(), root(2, polynomial(-1)).getDomain());
        }

        @Test
        void evenRootOfANonPolynomialBodyIsUnsupported() {
            final TrigonometricFunction sine = TrigonometricFunction.builder()
                    .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                    .innerFunction(polynomial(1, 0)).build();
            assertThrows(UnsupportedOperationException.class, () -> root(2, sine).getDomain());
        }

        @Test
        void rangeOfEvenRootIsNonNegativeAndOddRootIsAll() {
            assertEquals(RealSet.of(Range.allPositive(true)), root(2, polynomial(1, 0)).getRange());
            assertEquals(RealSet.of(Range.allPositive(true)), root(4, polynomial(1, 0)).getRange());
            assertEquals(RealSet.of(Range.all()), root(3, polynomial(1, 0)).getRange());
        }

        @Test
        void limits() {
            assertEquals(-2.0, root(3, polynomial(1, 0)).limit(-8), 0.0);
            assertEquals(0.0, root(2, polynomial(1, 0)).limit(0), 0.0);
            assertEquals(3.0, root(2, polynomial(1, 0)).limit(9), 0.0);
            assertTrue(Double.isNaN(root(2, polynomial(1, 0)).limit(-1)));
        }
    }

    // ---------- derivative ----------

    @Nested
    class Derivative {

        @ParameterizedTest(name = "(∛x)'' at x = {0}")
        @ValueSource(doubles = {-8, -1, -0.5, 0.5, 1, 2, 8})
        void cubeRootOfX(final double x) {
            final RadicalFunction f = root(3, polynomial(1, 0));
            // (∛x)' = 1 / (3 ∛x²)
            final double expected = 1 / (3 * Math.cbrt(x * x));
            assertEquals(expected, f.derivative().evaluate(x), 1e-12);
            assertEquals(expected, slope(f, x), 1e-8);
        }

        @ParameterizedTest(name = "√(2x + 1)'' at x = {0}")
        @ValueSource(doubles = {0, 0.5, 1, 4, 12})
        void squareRootOfALinearBody(final double x) {
            final UnivariateFunction f = new SquareRootFunction("f", "x", polynomial(2, 1));
            // (√(2x + 1))' = 1 / √(2x + 1)
            assertEquals(1 / Math.sqrt(2 * x + 1), f.derivative().evaluate(x), 1e-12);
        }

        @ParameterizedTest(name = "∜(x² + 1)'' at x = {0}")
        @ValueSource(doubles = {-2, -0.5, 0.5, 3})
        void fourthRootOfAQuadraticBody(final double x) {
            final RadicalFunction f = root(4, polynomial(1, 0, 1));
            assertEquals(slope(f, x), f.derivative().evaluate(x), 1e-8);
        }

        @ParameterizedTest(name = "⁵√(x³ - 2)'' at x = {0}")
        @ValueSource(doubles = {-1, 0.5, 2, 3})
        void fifthRootThroughANegativeBody(final double x) {
            // x³ - 2 is negative for x < ∛2, so this checks the odd root keeps its sign
            final RadicalFunction f = root(5, polynomial(1, 0, 0, -2));
            assertEquals(slope(f, x), f.derivative().evaluate(x), 1e-8);
        }

        @Test
        void derivativeWhereTheBodyIsZeroIsNaN() {
            // vertical tangent of ∛x at 0
            assertTrue(Double.isNaN(root(3, polynomial(1, 0)).derivative().evaluate(0.0)));
        }

        @Test
        void constantBodyHasZeroDerivative() {
            final UnivariateFunction derivative = root(3, new ConstantFunction("c", 8.0, false)).derivative();
            assertInstanceOf(PolynomialFunction.class, derivative);
            assertEquals(0.0, derivative.evaluate(5.0), 0.0);
        }

        @Test
        void derivativeIsNamedFPrime() {
            assertEquals("f'", root(3, polynomial(1, 0)).derivative().getFuncName());
        }

        @Test
        void derivativeLeavesTheOriginalUnchanged() {
            final RadicalFunction f = root(3, polynomial(1, 0));
            final String before = f.printFunc();
            f.derivative();
            assertEquals(before, f.printFunc());
            assertEquals(-2.0, f.evaluate(-8.0), ALLOWED_ERROR);
        }
    }
}
