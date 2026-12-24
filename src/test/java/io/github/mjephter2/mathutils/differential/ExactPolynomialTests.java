package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExactPolynomialTests {

    private static ExactPolynomial polynomial(final int... coefficients) {
        return new ExactPolynomial(Arrays.stream(coefficients).mapToObj(ExactNumber::of).toList());
    }

    @Test
    void leavesOutZerosAboveTheDegree() {
        assertEquals(1, polynomial(3, 2, 0, 0).degree());
        assertEquals(List.of(), polynomial(0, 0).coefficients());
        assertEquals(ExactNumber.ZERO, polynomial(3, 2).coefficient(7));
    }

    @Test
    void multipliesByZero() {
        assertEquals(ExactPolynomial.ZERO, polynomial(1, 2).times(ExactPolynomial.ZERO));
        assertEquals(ExactPolynomial.ZERO, ExactPolynomial.ZERO.times(polynomial(1, 2)));
    }

    @Test
    void dividesWithARemainder() {
        final ExactPolynomial.Division division = polynomial(5, 0, 1).divide(polynomial(1, 1));
        assertEquals(polynomial(-1, 1), division.quotient());
        assertEquals(polynomial(6), division.remainder());
    }

    @Test
    void findsTheCommonFactor() {
        // (x - 1)(x + 2) and 2(x - 1)(x + 5)
        assertEquals(polynomial(-1, 1), polynomial(-2, 1, 1).commonFactor(polynomial(-10, 8, 2)));
        assertEquals(ExactPolynomial.ONE, polynomial(1, 1).commonFactor(polynomial(2, 1)));
    }

    @Test
    void findsTheInverseForAModulus() {
        final ExactPolynomial modulus = polynomial(1, 0, 1).power(3);
        final ExactPolynomial value = polynomial(2, 3, 0, 1);
        assertEquals(ExactPolynomial.ONE, value.times(value.inverse(modulus)).divide(modulus).remainder());
    }
}
