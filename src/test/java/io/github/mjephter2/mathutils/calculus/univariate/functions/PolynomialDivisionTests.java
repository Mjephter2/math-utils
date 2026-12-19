package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialDivision;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolynomialDivisionTests {

    /** The polynomial with these coefficients, highest power first. */
    private static PolynomialFunction polynomial(final double... coefficients) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        for (int i = 0; i < coefficients.length; i++) {
            if (coefficients[i] != 0) {
                terms.add(new PolynomialTerm(coefficients[i], "x", coefficients.length - 1 - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    @Test
    void exactDivisionLeavesAZeroRemainder() {
        // (x² - 1) / (x - 1) = x + 1
        final PolynomialDivision division = polynomial(1, 0, -1).divideBy(polynomial(1, -1));
        assertEquals(polynomial(1, 1).toString(false), division.quotient().toString(false));
        assertTrue(division.remainder().isZeroFunction());
    }

    @Test
    void quotientTimesDivisorPlusRemainderIsTheDividend() {
        // (2x³ + 3x + 5) / (x² + 1) = 2x remainder x + 5
        final PolynomialFunction dividend = polynomial(2, 0, 3, 5);
        final PolynomialFunction divisor = polynomial(1, 0, 1);
        final PolynomialDivision division = dividend.divideBy(divisor);
        assertEquals(polynomial(2, 0).toString(false), division.quotient().toString(false));
        assertEquals(polynomial(1, 5).toString(false), division.remainder().toString(false));
        assertEquals(dividend.toString(false),
                division.quotient().multiplyBy(divisor).add(division.remainder()).toString(false));
    }

    @Test
    void divisorOfHigherDegreeGivesAZeroQuotient() {
        final PolynomialDivision division = polynomial(1, 1).divideBy(polynomial(1, 0, 0));
        assertTrue(division.quotient().isZeroFunction());
        assertEquals(polynomial(1, 1).toString(false), division.remainder().toString(false));
    }

    @Test
    void highDegreeDivisionIsExact() {
        // (x^400 - 1) / (x - 1) = x^399 + x^398 + ... + 1
        final double[] coefficients = new double[401];
        coefficients[0] = 1;
        coefficients[400] = -1;
        final PolynomialDivision division = polynomial(coefficients).divideBy(polynomial(1, -1));
        assertEquals(400, division.quotient().getTerms().size());
        assertTrue(division.quotient().getTerms().stream().allMatch(term -> term.getCoefficient() == 1));
        assertTrue(division.remainder().isZeroFunction());
    }

    @Test
    void recordsWithTheSamePartsAreEqual() {
        final PolynomialFunction q = polynomial(1, 1);
        final PolynomialFunction r = polynomial(3);
        assertEquals(new PolynomialDivision(q, r), new PolynomialDivision(q, r));
        assertEquals(q, new PolynomialDivision(q, r).quotient());
        assertEquals(r, new PolynomialDivision(q, r).remainder());
    }

    @Test
    void nullPartsAreRejected() {
        final PolynomialFunction p = polynomial(1);
        assertThrows(IllegalArgumentException.class, () -> new PolynomialDivision(null, p));
        assertThrows(IllegalArgumentException.class, () -> new PolynomialDivision(p, null));
    }

    @Test
    void factorsCannotBeChanged() {
        assertThrows(UnsupportedOperationException.class, () -> polynomial(1, 0, -1).factor().clear());
        assertThrows(UnsupportedOperationException.class, () -> polynomial(1, 1).factor().clear());
    }
}
