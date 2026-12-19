package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the parts of {@link ConstantFunction}, {@link UnivariateFunction} and {@link Variable} not
 * covered elsewhere: a constant's derivative by name, its max and min, the zero function, the
 * default derivative by variable name, and a null variable name.
 */
public class ConstantAndDefaultMethodsTests {

    private static final double DELTA = 1e-12;

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    @Test
    void derivativeOfAConstantByAnyVariableIsZero() {
        assertEquals(0, constant(7).derivative("x").evaluate(0.0), DELTA);
        assertEquals(0, constant(7).derivative("y").evaluate(0.0), DELTA);
    }

    @Test
    void maxAndMinOfAConstantAreItsValue() {
        assertEquals(-2.5, constant(-2.5).getMaxValue(), DELTA);
        assertEquals(-2.5, constant(-2.5).getMinValue(), DELTA);
    }

    @Test
    void zeroFunctionIsZeroEverywhere() {
        final UnivariateFunction zero = ConstantFunction.zeroFunction();

        assertEquals("ZeroFunction", zero.getFuncName());
        assertEquals(0, zero.evaluate(0.0), DELTA);
        assertEquals(0, zero.evaluate(5.0), DELTA);
    }

    @Test
    void derivativeByItsOwnVariableIsTheDerivative() {
        // d/dx ln x = 1/x
        final UnivariateFunction ln = new NaturalLogFunction("ln", "x", new PolynomialFunction(List.of(new PolynomialTerm(1, "x", 1)), "p", "x"));

        assertEquals(0.5, ln.derivative("x").evaluate(2.0), DELTA);
    }

    @Test
    void derivativeByAnotherVariableIsZero() {
        // ln x does not change with y
        final UnivariateFunction ln = new NaturalLogFunction("ln", "x", new PolynomialFunction(List.of(new PolynomialTerm(1, "x", 1)), "p", "x"));
        final UnivariateFunction derivative = ln.derivative("y");

        assertTrue(derivative instanceof ConstantFunction);
        assertEquals(0, derivative.evaluate(0.0), DELTA);
    }

    @Test
    void constantRangeIsItsValue() {
        assertEquals(RealSet.of(Range.singleton(4.0)), constant(4).getRange());
    }

    @Test
    void nullVariableNameThrows() {
        assertThrows(NullPointerException.class, () -> new Variable(null));
    }
}
