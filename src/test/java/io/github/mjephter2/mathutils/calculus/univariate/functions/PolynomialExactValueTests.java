package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link PolynomialFunction#evaluateExactly(ExactNumber)}.
 */
class PolynomialExactValueTests {

    private static final ExactNumber ROOT2 = ExactNumber.of(2L).sqrt().orElseThrow();

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    @Test
    void valuesAtFractionsAndSquareRootsAreExact() {
        assertEquals(ExactNumber.ZERO, polynomial(1, 0, -2).evaluateExactly(ROOT2));
        assertEquals(ExactNumber.fraction(-1, 12), polynomial(12, -10, 2).evaluateExactly(ExactNumber.fraction(5, 12)));
        // x³ - x at 1 + √2: (7 + 5√2) - (1 + √2) = 6 + 4√2
        assertEquals(ExactNumber.of(6L).add(ExactNumber.of(4L).multiply(ROOT2)),
                polynomial(1, 0, -1, 0).evaluateExactly(ExactNumber.ONE.add(ROOT2)));
    }

    @Test
    void coefficientsAreReadAsTheNumbersTheyStandFor() {
        assertEquals(ExactNumber.ONE, polynomial(1.0 / 3, 0).evaluateExactly(ExactNumber.of(3L)));
        assertEquals(ExactNumber.ZERO, polynomial().evaluateExactly(ROOT2));
    }

    @Test
    void aHighDegreeIsQuick() {
        final double[] coefficients = new double[201];
        coefficients[0] = 1;
        // x^200 at √2 is 2^100
        assertEquals(ExactNumber.of(new BigDecimal(BigInteger.TWO.pow(100))),
                polynomial(coefficients).evaluateExactly(ROOT2));
    }

    @Test
    void badInputsThrow() {
        assertThrows(IllegalArgumentException.class, () -> polynomial(1, 0).evaluateExactly(null));
        assertThrows(IllegalArgumentException.class, () -> polynomial(Double.NaN, 0).evaluateExactly(ROOT2));
    }
}
