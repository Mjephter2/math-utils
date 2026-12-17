package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the parts of the univariate {@link PolynomialFunction} and {@link PolynomialTerm}
 * not covered elsewhere: null arguments, terms written as "x" and "- x", {@code degExists}, factoring
 * with a factor that has no rational root, a root counted once where the polynomial nearly
 * touches 0, and the range over an interval on either side of the only critical point.
 */
public class PolynomialRemainingCasesTests {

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

    @Nested
    class NullArguments {

        @Test
        void nullTermsThrow() {
            assertThrows(NullPointerException.class, () -> new PolynomialFunction(null, "p", "x"));
            assertThrows(NullPointerException.class, () -> new PolynomialFunction(null, "p", "x", false));
        }

        @Test
        void nullNameThrows() {
            assertThrows(NullPointerException.class, () -> new PolynomialFunction(List.of(), null, "x"));
            assertThrows(NullPointerException.class, () -> new PolynomialFunction(List.of(), null, "x", false));
        }

        @Test
        void nullVariableThrows() {
            assertThrows(NullPointerException.class, () -> new PolynomialFunction(List.of(), "p", null));
            assertThrows(NullPointerException.class, () -> new PolynomialFunction(List.of(), "p", null, false));
        }
    }

    @Test
    void minusXWithNoCoefficientIsMinusOneX() {
        final PolynomialTerm term = PolynomialTerm.from("- x", "x");

        assertEquals(-1, term.getCoefficient());
        assertEquals(1, term.getExponent());
    }

    @Nested
    class DegExists {

        @Test
        void termWithTheSameExponentIsFound() {
            // 3x² + 1 has an x² term, whatever the coefficient asked with
            final PolynomialTerm found = polynomial(3, 0, 1).degExists(new PolynomialTerm(5, "x", 2));

            assertEquals(3, found.getCoefficient());
            assertEquals(2, found.getExponent());
        }

        @Test
        void missingExponentGivesNull() {
            assertNull(polynomial(3, 0, 1).degExists(new PolynomialTerm(5, "x", 1)));
        }
    }

    @Test
    void factorKeepsAFactorWithNoRationalRoot() {
        // x³ - x² + x - 1 = (x - 1)(x² + 1)
        final HashMap<PolynomialFunction, Integer> factors = polynomial(1, -1, 1, -1).factor();

        assertTrue(factors.containsKey(polynomial(1, -1)), "factors: " + factors.keySet());
        assertTrue(factors.containsKey(polynomial(1, 0, 1)), "factors: " + factors.keySet());
        assertEquals(1, factors.get(polynomial(1, -1)));
        assertEquals(1, factors.get(polynomial(1, 0, 1)));
    }

    @Test
    void factorWithDecimalCoefficientsTakesOutOnlyThePowerOfX() {
        // 0.5x² + 1.5x: gcd is only for whole numbers, so the common factor is x, not 0.5x
        final HashMap<PolynomialFunction, Integer> factors = polynomial(0.5, 1.5, 0).factor();

        assertTrue(factors.containsKey(polynomial(1, 0)), "factors: " + factors.keySet());
        assertEquals(1, factors.get(polynomial(1, 0)));
    }

    @Test
    void rootWhereThePolynomialNearlyTouchesZeroIsCountedOnce() {
        // x³ - 3x + 2 - 10⁻¹² = (x - 1)²(x + 2) - 10⁻¹²: the two roots next to 1 are within
        // rounding of 1, so 1 is one root, and -2 the other
        final List<Double> roots = PolynomialFunction.realRoots(polynomial(1, 0, -3, 2 - 1e-12));

        assertEquals(2, roots.size(), "roots: " + roots);
        assertEquals(-2, roots.get(0), 1e-9);
        assertEquals(1, roots.get(1), 1e-5);
    }

    @Test
    void rangeRightOfTheCriticalPoint() {
        // x² on [1, 3]: the critical point 0 is outside, so the values run from 1 to 9
        final List<Range> range = polynomial(1, 0, 0).getRange(new Range(1.0, 3.0, true, true));

        assertEquals(1, range.size());
        assertEquals(1, range.get(0).getLowerBound(), DELTA);
        assertEquals(9, range.get(0).getUpperBound(), DELTA);
    }

    @Test
    void xWithNoSignOrCoefficientIsOneX() {
        final PolynomialTerm term = PolynomialTerm.from("x", "x");

        assertEquals(1, term.getCoefficient());
        assertEquals(1, term.getExponent());
    }

    @Test
    void rangeLeftOfTheCriticalPoint() {
        // x² on [-3, -1]: the critical point 0 is outside, so the values run from 1 to 9
        final List<Range> range = polynomial(1, 0, 0).getRange(new Range(-3.0, -1.0, true, true));

        assertEquals(1, range.size());
        assertEquals(1, range.get(0).getLowerBound(), DELTA);
        assertEquals(9, range.get(0).getUpperBound(), DELTA);
        assertTrue(range.get(0).isIncludeLowerBound());
        assertTrue(range.get(0).isIncludeUpperBound());
    }
}
