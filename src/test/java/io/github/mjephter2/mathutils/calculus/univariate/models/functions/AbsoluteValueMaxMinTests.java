package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the whole-domain max and min of absolute values, the default absolute value function
 * and equality.
 */
public class AbsoluteValueMaxMinTests {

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

    private static AbsoluteValueFunction abs(final Function inner) {
        return abs(inner, "x");
    }

    private static AbsoluteValueFunction abs(final Function inner, final String varName) {
        return AbsoluteValueFunction.builder().funcName("f").varName(varName).innerFunction(inner).build();
    }

    @Test
    void maxAndMinOfAbsX() {
        // |x| ranges over [0, ∞): the min was ∞ (the smaller of |∞| and |-∞|)
        final AbsoluteValueFunction f = abs(polynomial(1, 0));

        assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
        assertEquals(0.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinOfInnerFunctionCrossingZero() {
        // |x² - 4| ranges over [0, ∞): the min was 4 (the smaller of |∞| and |-4|)
        final AbsoluteValueFunction f = abs(polynomial(1, 0, -4));

        assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
        assertEquals(0.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinOfPositiveInnerFunction() {
        // |x² + 1| ranges over [1, ∞)
        final AbsoluteValueFunction f = abs(polynomial(1, 0, 1));

        assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
        assertEquals(1.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinOfBoundedInnerFunction() {
        // |sin x| ranges over [0, 1]: the min was 1
        final TrigonometricFunction sine = TrigonometricFunction.builder().funcName("g").varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE).innerFunction(polynomial(1, 0)).build();
        final AbsoluteValueFunction f = abs(sine);

        assertEquals(1.0, f.getMaxValue(), DELTA);
        assertEquals(0.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinOfNegativeInnerFunction() {
        // |-x² - 2| ranges over [2, ∞)
        final AbsoluteValueFunction f = abs(polynomial(-1, 0, -2));

        assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
        assertEquals(2.0, f.getMinValue(), DELTA);
    }

    @Test
    void defaultFunctionIsAbsOfDefaultPolynomial() {
        final AbsoluteValueFunction f = assertInstanceOf(AbsoluteValueFunction.class, AbsoluteValueFunction.defaultFunction());

        assertEquals("DefaultAbsoluteValueFunction", f.getFuncName());
        assertEquals("x", f.getVarName());
        assertEquals(PolynomialFunction.defaultFunc(), f.getInnerFunction());
    }

    @Test
    void equalsComparesVariableAndInnerFunction() {
        final AbsoluteValueFunction f = abs(polynomial(1, 0));

        assertTrue(f.equals(f));
        assertTrue(f.equals(abs(polynomial(1, 0))));
        assertFalse(f.equals(abs(polynomial(1, 0), "y")));
        assertFalse(f.equals(abs(polynomial(2, 0))));
        assertFalse(f.equals(polynomial(1, 0)));
    }
}
