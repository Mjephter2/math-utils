package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link PolynomialFunction#realRoots(PolynomialFunction)}.
 */
public class PolynomialRealRootsTests {

    private static final double DELTA = 1e-9;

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

    private static void assertRoots(final List<Double> expected, final PolynomialFunction polynomial) {
        final List<Double> actual = PolynomialFunction.realRoots(polynomial);
        assertEquals(expected.size(), actual.size(), "roots of " + polynomial + ": " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i), actual.get(i), DELTA, "roots of " + polynomial + ": " + actual);
        }
    }

    @Nested
    class LowDegree {

        @Test
        void nonzeroConstantHasNoRoots() {
            assertRoots(List.of(), polynomial(5));
            assertRoots(List.of(), polynomial(-0.5));
        }

        @Test
        void zeroPolynomialThrows() {
            assertThrows(ArithmeticException.class, () -> PolynomialFunction.realRoots(polynomial()));
            assertThrows(ArithmeticException.class, () -> PolynomialFunction.realRoots(polynomial(0, 0)));
        }

        @Test
        void linear() {
            assertRoots(List.of(2.0), polynomial(1, -2));
            assertRoots(List.of(-1.5), polynomial(2, 3));
            assertRoots(List.of(0.0), polynomial(-4, 0));
        }

        @Test
        void zeroRootIsNeverNegativeZero() {
            // -4x = 0 would give -0.0 from -0 / -4
            assertEquals(0, Double.compare(0.0, PolynomialFunction.realRoots(polynomial(-4, 0)).get(0)));
        }

        @Test
        void quadraticWithTwoRoots() {
            assertRoots(List.of(-2.0, 2.0), polynomial(1, 0, -4));
            assertRoots(List.of(1.0, 3.0), polynomial(1, -4, 3));
            assertRoots(List.of(-0.5, 1.0), polynomial(-2, 1, 1));
        }

        @Test
        void quadraticWithZeroAsARoot() {
            assertRoots(List.of(0.0, 3.0), polynomial(1, -3, 0));
        }

        @Test
        void quadraticWithADoubleRoot() {
            assertRoots(List.of(3.0), polynomial(1, -6, 9));
        }

        @Test
        void quadraticWithNoRealRoots() {
            assertRoots(List.of(), polynomial(1, 0, 1));
            assertRoots(List.of(), polynomial(2, 1, 5));
        }

        @Test
        void quadraticWithIrrationalRoots() {
            assertRoots(List.of(-Math.sqrt(2), Math.sqrt(2)), polynomial(1, 0, -2));
        }

        @Test
        void quadraticWithRootsOfVeryDifferentSizes() {
            // x² - 1e8 x + 1: the naive formula loses the small root to cancellation
            assertRoots(List.of(1e-8, 1e8), polynomial(1, -1e8, 1));
        }
    }

    @Nested
    class HigherDegree {

        @Test
        void cubicWithThreeRoots() {
            // (x + 2)(x - 1)(x - 3) = x³ - 2x² - 5x + 6
            assertRoots(List.of(-2.0, 1.0, 3.0), polynomial(1, -2, -5, 6));
        }

        @Test
        void cubicWithOneRealRoot() {
            // (x - 1)(x² + 1) = x³ - x² + x - 1
            assertRoots(List.of(1.0), polynomial(1, -1, 1, -1));
        }

        @Test
        void cubicWithADoubleRoot() {
            // (x - 1)²(x + 2) = x³ - 3x + 2
            assertRoots(List.of(-2.0, 1.0), polynomial(1, 0, -3, 2));
        }

        @Test
        void cubeHasOneTripleRoot() {
            assertRoots(List.of(0.0), polynomial(1, 0, 0, 0));
            // (x - 2)³ = x³ - 6x² + 12x - 8
            assertRoots(List.of(2.0), polynomial(1, -6, 12, -8));
        }

        @Test
        void cubeRootOfTwoIsIrrational() {
            assertRoots(List.of(Math.cbrt(2)), polynomial(1, 0, 0, -2));
        }

        @Test
        void quarticWithFourRoots() {
            // (x² - 1)(x² - 4) = x⁴ - 5x² + 4
            assertRoots(List.of(-2.0, -1.0, 1.0, 2.0), polynomial(1, 0, -5, 0, 4));
        }

        @Test
        void quarticWithNoRealRoots() {
            assertRoots(List.of(), polynomial(1, 0, 0, 0, 1));
            assertRoots(List.of(), polynomial(1, 0, 2, 0, 1));
        }

        @Test
        void quarticWithTwoDoubleRoots() {
            // (x² - 1)² = x⁴ - 2x² + 1
            assertRoots(List.of(-1.0, 1.0), polynomial(1, 0, -2, 0, 1));
        }

        @Test
        void quinticWithIrrationalRoots() {
            // x(x² - 2)(x² - 3) = x⁵ - 5x³ + 6x
            assertRoots(List.of(-Math.sqrt(3), -Math.sqrt(2), 0.0, Math.sqrt(2), Math.sqrt(3)),
                    polynomial(1, 0, -5, 0, 6, 0));
        }

        @Test
        void negativeLeadingCoefficient() {
            // -(x + 2)(x - 1)(x - 3) = -x³ + 2x² + 5x - 6
            assertRoots(List.of(-2.0, 1.0, 3.0), polynomial(-1, 2, 5, -6));
        }

        @Test
        void largeRootsAreInsideTheBound() {
            // (x - 100)(x + 50)(x - 0.5) = x³ - 50.5x² - 4975x + 2500
            assertRoots(List.of(-50.0, 0.5, 100.0), polynomial(1, -50.5, -4975, 2500));
        }

        @Test
        void hugeCoefficientsDoNotOverflow() {
            // x³ + 10¹²⁰ has the one root -10⁴⁰
            final List<Double> roots = PolynomialFunction.realRoots(polynomial(1, 0, 0, 1e120));
            assertEquals(1, roots.size(), "roots: " + roots);
            assertEquals(-1e40, roots.get(0), 1e40 * 1e-12);
        }

        @Test
        void tinyCoefficients() {
            // x³ - 10⁻¹²⁰ has the one root 10⁻⁴⁰
            final List<Double> roots = PolynomialFunction.realRoots(polynomial(1, 0, 0, -1e-120));
            assertEquals(1, roots.size(), "roots: " + roots);
            assertEquals(1e-40, roots.get(0), 1e-40 * 1e-12);
        }

        @Test
        void hugeRootsOfAQuartic() {
            // (x² - 10¹⁴⁰)(x² + 1) = x⁴ + (1 - 10¹⁴⁰)x² - 10¹⁴⁰, roots ±10⁷⁰
            final List<Double> roots = PolynomialFunction.realRoots(polynomial(1, 0, 1 - 1e140, 0, -1e140));
            assertEquals(2, roots.size(), "roots: " + roots);
            assertEquals(-1e70, roots.get(0), 1e70 * 1e-12);
            assertEquals(1e70, roots.get(1), 1e70 * 1e-12);
        }

        @Test
        void everyRootEvaluatesToZero() {
            final PolynomialFunction p = polynomial(3, -7, 0, 11, -2, -5);
            final List<Double> roots = PolynomialFunction.realRoots(p);
            assertTrue(roots.size() >= 1);
            for (final double root : roots) {
                assertEquals(0, p.evaluate(root), 1e-9);
            }
        }
    }

    @Test
    void termsWithTheSameExponentAreAdded() {
        // x + x - 4 = 2x - 4
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        terms.add(new PolynomialTerm(1, "x", 1));
        terms.add(new PolynomialTerm(1, "x", 1));
        terms.add(new PolynomialTerm(-4, "x", 0));
        assertRoots(List.of(2.0), new PolynomialFunction(terms, "p", "x"));
    }

    @Test
    void polynomialIsUnchanged() {
        final PolynomialFunction p = polynomial(1, -2, -5, 6);
        final String before = p.toString();
        PolynomialFunction.realRoots(p);
        assertEquals(before, p.toString());
    }
    /** {@return the product of x - r for every root r given, in the order given} */
    private static PolynomialFunction withRoots(final double... roots) {
        PolynomialFunction product = polynomial(1);
        for (final double root : roots) {
            product = product.multiplyBy(polynomial(1, -root));
        }
        return product;
    }

    @Nested
    class CloseRoots {

        @Test
        void twoRootsNextToACriticalPointAreBothFound() {
            // x³ - 3x + 2 - 10⁻¹² = (x - 1)²(x + 2) - 10⁻¹², with the roots 1 ± √(10⁻¹²/3)
            final double distance = Math.sqrt(1e-12 / 3);
            assertRoots(List.of(-2.0, 1 - distance, 1 + distance), polynomial(1, 0, -3, 2 - 1e-12));
        }

        @Test
        void rootsOfWholeCoefficientsThatNearlyTouch() {
            // (10⁶x - 10⁶ - 1)(10⁶x - 10⁶ + 1)(x + 1), with the roots 1 ± 10⁻⁶
            assertRoots(List.of(-1.0, 1 - 1e-6, 1 + 1e-6), polynomial(1e6, -1e6 - 1).multiplyBy(polynomial(1e6, -1e6 + 1))
                    .multiplyBy(polynomial(1, 1)));
        }

        @Test
        void repeatedRootsWithRoundedCoefficients() {
            assertRoots(List.of(-1.3), withRoots(-1.3, -1.3));
            assertRoots(List.of(-1.3, 0.0), withRoots(-1.3, -1.3, 0));
            assertRoots(List.of(1.0 / 3), withRoots(1.0 / 3, 1.0 / 3, 1.0 / 3));
            assertRoots(List.of(0.1, 0.7), withRoots(0.1, 0.1, 0.7, 0.7));
        }

        @Test
        void repeatedRootsWithWholeCoefficients() {
            // (x² - 2)³(x - 5)
            final PolynomialFunction square = polynomial(1, 0, -2);
            final List<Double> roots = PolynomialFunction.realRoots(
                    square.multiplyBy(square).multiplyBy(square).multiplyBy(polynomial(1, -5)));
            assertEquals(3, roots.size(), "roots: " + roots);
            assertEquals(-Math.sqrt(2), roots.get(0), 1e-12);
            assertEquals(Math.sqrt(2), roots.get(1), 1e-12);
            assertEquals(5, roots.get(2), 1e-12);
        }

        @Test
        void manyRepeatedWholeRoots() {
            assertRoots(List.of(-7.0, -4.0, -1.0, 2.0, 3.0, 6.0, 9.0),
                    withRoots(-7, -7, -7, -4, -4, -1, 2, 2, 2, 3, 3, 6, 9, 9));
        }

        @Test
        void valuesTooLargeForTwiceTheDigits() {
            // (x - 10¹⁰⁰)²(x + 10¹⁰⁰) = x³ - 10¹⁰⁰x² - 10²⁰⁰x + 10³⁰⁰
            final List<Double> roots = PolynomialFunction.realRoots(polynomial(1, -1e100, -1e200, 1e300));
            assertEquals(2, roots.size(), "roots: " + roots);
            assertEquals(-1e100, roots.get(0), 1e90);
            assertEquals(1e100, roots.get(1), 1e93);
        }
    }

    @Nested
    class HighDegree {

        @Test
        void everyRootOfAProductOfDegreeThirtyIsFound() {
            // the product of x³ - kx + 1 for k = 3 to 12, each with three real roots
            PolynomialFunction product = polynomial(1);
            final List<Double> expected = new ArrayList<>();
            for (int k = 3; k <= 12; k++) {
                final PolynomialFunction factor = polynomial(1, 0, -k, 1);
                product = product.multiplyBy(factor);
                expected.addAll(PolynomialFunction.realRoots(factor));
            }
            expected.sort(Double::compare);
            assertEquals(30, expected.size());
            assertRoots(expected, product);
        }

        @Test
        void manyWholeRoots() {
            // (x - 1)(x - 2)...(x - 15), then (x + 9)...(x - 9)
            assertRoots(IntStream.rangeClosed(1, 15).mapToObj(i -> (double) i).toList(),
                    withRoots(IntStream.rangeClosed(1, 15).asDoubleStream().toArray()));
            assertRoots(IntStream.rangeClosed(-9, 9).mapToObj(i -> (double) i).toList(),
                    withRoots(IntStream.rangeClosed(-9, 9).asDoubleStream().toArray()));
        }

        @Test
        void aDenseDegreeOfOneHundredIsSolvedQuickly() {
            final double[] coefficients = new double[101];
            Arrays.fill(coefficients, 1);
            // 1 + x + ... + x^100 has no real root, and times x - 1 it is x^101 - 1
            assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
                assertRoots(List.of(), polynomial(coefficients));
                assertRoots(List.of(1.0), polynomial(coefficients).multiplyBy(polynomial(1, -1)));
            });
        }

        /** xⁿ + a·x⁰ as a polynomial. */
        private PolynomialFunction power(final int n, final double constant) {
            return new PolynomialFunction(List.of(new PolynomialTerm(1, "x", n), new PolynomialTerm(constant, "x", 0)),
                    "p", "x");
        }

        @Test
        @Timeout(30)
        void aDegreeOfThreeThousandIsSolvedWithoutOverflowingTheStack() {
            final Thread worker = new Thread(null, () -> assertRoots(List.of(-1.0, 1.0), power(3000, -1)),
                    "small stack", 256 * 1024);
            final Throwable[] failure = new Throwable[1];
            worker.setUncaughtExceptionHandler((thread, error) -> failure[0] = error);
            worker.start();
            assertDoesNotThrow(() -> worker.join());
            assertNull(failure[0]);
        }

        @Test
        void anOddHighDegreeHasOneRealRoot() {
            assertRoots(List.of(-1.0), power(1001, 1));
        }

        @Test
        void anEvenHighDegreeAboveZeroHasNoRealRoot() {
            assertEquals(List.of(), PolynomialFunction.realRoots(power(500, 1)));
        }
    }

    @Nested
    class RootAtZero {

        @Test
        void aPolynomialWithoutAConstantTermHasTheRootZeroExactly() {
            assertEquals(List.of(-1.0, 0.0, 1.0), PolynomialFunction.realRoots(polynomial(1, 0, -1, 0)));
        }

        @Test
        void aPowerOfXHasOnlyTheRootZero() {
            assertEquals(List.of(0.0), PolynomialFunction.realRoots(polynomial(1, 0, 0, 0, 0, 0)));
            assertEquals(List.of(0.0), PolynomialFunction.realRoots(polynomial(1, 0, 0)));
        }

        @Test
        void aQuadraticWithoutAConstantTermHasTheRootZero() {
            assertEquals(List.of(0.0, 3.0), PolynomialFunction.realRoots(polynomial(1, -3, 0)));
        }

        @Test
        void aRootAtZeroRepeatedManyTimesIsZeroExactly() {
            // x^301 - x^2 = x^2 (x^299 - 1)
            final double[] coefficients = new double[302];
            coefficients[0] = 1;
            coefficients[299] = -1;
            assertEquals(List.of(0.0, 1.0), PolynomialFunction.realRoots(polynomial(coefficients)));
        }

        @Test
        void aHighDegreeWithAThousandfoldRootAtZero() {
            // x^3000 - x^1000 = x^1000 (x^2000 - 1)
            final PolynomialFunction p = new PolynomialFunction(
                    List.of(new PolynomialTerm(1, "x", 3000), new PolynomialTerm(-1, "x", 1000)), "p", "x");
            final List<Double> roots = PolynomialFunction.realRoots(p);
            assertEquals(3, roots.size(), "roots: " + roots);
            assertEquals(-1.0, roots.get(0), DELTA);
            assertEquals(0.0, roots.get(1));
            assertEquals(1.0, roots.get(2), DELTA);
        }

        @Test
        void aRootAtZeroIsNotNegativeZero() {
            assertEquals(List.of(0.0, 2.0), PolynomialFunction.realRoots(polynomial(-1, 2, 0)));
            assertEquals(1.0 / 0.0, 1.0 / PolynomialFunction.realRoots(polynomial(-1, 2, 0)).get(0));
        }
    }
}
