package io.github.mjephter2.mathutils.calculus.univariate.models.equations;

import io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link PolynomialEquation#solve()}: every real root with its multiplicity, for degree 3
 * and up (from the real roots of left - right), and for degree 0.
 */
public class PolynomialEquationRootsTests {

    private static final double DELTA = 1e-7;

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

    /** The roots of left = right, sorted, each with its multiplicity. */
    private static TreeMap<Double, Integer> roots(final PolynomialFunction left, final PolynomialFunction right) {
        final PolynomialEquation equation = new PolynomialEquation(left, right);
        equation.solve();
        final TreeMap<Double, Integer> roots = new TreeMap<>();
        for (final Map.Entry<Range, Integer> entry : equation.getSolutions().entrySet()) {
            assertEquals(entry.getKey().getLowerBound(), entry.getKey().getUpperBound(), "a root is a single point");
            roots.put(entry.getKey().getLowerBound(), entry.getValue());
        }
        return roots;
    }

    private static TreeMap<Double, Integer> roots(final PolynomialFunction p) {
        return roots(p, polynomial(0));
    }

    /** Expected roots and multiplicities as root, multiplicity, root, multiplicity, ... */
    private static void assertRoots(final TreeMap<Double, Integer> actual, final double... rootsAndMultiplicities) {
        assertEquals(rootsAndMultiplicities.length / 2, actual.size(), "roots: " + actual);
        int i = 0;
        for (final Map.Entry<Double, Integer> entry : actual.entrySet()) {
            assertEquals(rootsAndMultiplicities[i], entry.getKey(), DELTA, "roots: " + actual);
            assertEquals((int) rootsAndMultiplicities[i + 1], entry.getValue(), "multiplicity in " + actual);
            i += 2;
        }
    }

    @Nested
    class Cubics {

        @Test
        void irrationalCubeRoot() {
            // x³ - 2 = 0: only ∛2 (used to give 0)
            assertRoots(roots(polynomial(1, 0, 0, -2)), Math.cbrt(2), 1);
        }

        @Test
        void threeRoots() {
            // x³ - x = x(x - 1)(x + 1)
            assertRoots(roots(polynomial(1, 0, -1, 0)), -1, 1, 0, 1, 1, 1);
        }

        @Test
        void oneRealRootAndTwoComplex() {
            // x³ - x² + x - 1 = (x - 1)(x² + 1): only 1 (used to add 0 too)
            assertRoots(roots(polynomial(1, -1, 1, -1)), 1, 1);
        }

        @Test
        void doubleRoot() {
            // x³ - x² = x²(x - 1)
            assertRoots(roots(polynomial(1, -1, 0, 0)), 0, 2, 1, 1);
        }

        @Test
        void tripleRootAtZero() {
            // x³ = 0
            assertRoots(roots(polynomial(1, 0, 0, 0)), 0, 3);
        }

        @Test
        void tripleRootAwayFromZero() {
            // (x - 1)³ = x³ - 3x² + 3x - 1
            assertRoots(roots(polynomial(1, -3, 3, -1)), 1, 3);
        }

        @Test
        void nonIntegerRoots() {
            // (2x - 1)(x + 3)(x - 4) = 2x³ - 3x² - 23x + 12
            assertRoots(roots(polynomial(2, -3, -23, 12)), -3, 1, 0.5, 1, 4, 1);
        }
    }

    @Nested
    class HigherDegrees {

        @Test
        void quarticWithFourRoots() {
            // x⁴ - 5x² + 4 = (x² - 1)(x² - 4) (used to add 0 too)
            assertRoots(roots(polynomial(1, 0, -5, 0, 4)), -2, 1, -1, 1, 1, 1, 2, 1);
        }

        @Test
        void quarticWithNoRealRoots() {
            // x⁴ + 1 has no real root
            assertRoots(roots(polynomial(1, 0, 0, 0, 1)));
        }

        @Test
        void quarticWithTwoDoubleRoots() {
            // (x² - 1)² = x⁴ - 2x² + 1
            assertRoots(roots(polynomial(1, 0, -2, 0, 1)), -1, 2, 1, 2);
        }

        @Test
        void quinticWithARepeatedRoot() {
            // x⁵ - x³ = x³(x - 1)(x + 1)
            assertRoots(roots(polynomial(1, 0, -1, 0, 0, 0)), -1, 1, 0, 3, 1, 1);
        }
    }

    @Nested
    class BothSides {

        @Test
        void cubicEqualToAConstant() {
            // x³ = 8: x = 2
            assertRoots(roots(polynomial(1, 0, 0, 0), polynomial(8)), 2, 1);
        }

        @Test
        void cubicEqualToAQuadratic() {
            // x³ = x²: x²(x - 1) = 0
            assertRoots(roots(polynomial(1, 0, 0, 0), polynomial(1, 0, 0)), 0, 2, 1, 1);
        }
    }

    @Nested
    class DegreeZero {

        @Test
        void nonzeroConstantHasNoSolution() {
            // 5 = 0
            assertRoots(roots(polynomial(5)));
        }

        @Test
        void equalSidesAreSolvedByEveryX() {
            // x³ + 1 = x³ + 1 reduces to 0 = 0: every x, as Range.all() mapped to -1
            final PolynomialEquation equation = new PolynomialEquation(polynomial(1, 0, 0, 1), polynomial(1, 0, 0, 1));
            equation.solve();
            final HashMap<Range, Integer> expected = new HashMap<>();
            expected.put(Range.all(), -1);
            assertEquals(expected, equation.getSolutions());
        }
    }
}
