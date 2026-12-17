package io.github.mjephter2.mathutils.calculus.multivariate.models;

import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.Variable;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for multivariate constant functions: construction, name validation, evaluation,
 * derivatives and arithmetic with other constants and with non-constant functions.
 */
public class ConstantFunctionTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");

    private static ConstantFunction constant(final double value, final String name) {
        return new ConstantFunction(value, name, false);
    }

    private static PolynomialFunction polynomial() {
        return new PolynomialFunction("P", List.of(X), false,
                List.of(new PolynomialTerm(Map.of(X, 1.0), 2.0)));
    }

    @Test
    public void constructor_setsFields() {
        final ConstantFunction c = new ConstantFunction(3.5, "c", true);

        assertEquals(3.5, c.getValue());
        assertEquals("c", c.getFuncName());
        assertEquals(FunctionType.CONSTANT, c.getFunctionType());
        assertTrue(c.getIsIndefiniteIntegral());
        assertTrue(c.getVariableSet().isEmpty());
        assertFalse(c.getIsEval());
        assertNull(c.getEvalValues());
    }

    @Test
    public void constructor_withEvalValues_marksEvaluated() {
        final Map<Variable, Double> values = Map.of(X, 1.0);
        final ConstantFunction c = new ConstantFunction(2.0, "c", false, values);

        assertEquals(2.0, c.getValue());
        assertEquals("c", c.getFuncName());
        assertFalse(c.getIsIndefiniteIntegral());
        assertTrue(c.getIsEval());
        assertEquals(values, c.getEvalValues());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"1c", "9"})
    public void constructor_invalidName_throws(final String name) {
        final IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> new ConstantFunction(1.0, name, false));
        assertEquals("Function Name cannot be empty and must start with a letter!", e.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"1c", "9"})
    public void constructorWithEvalValues_invalidName_throws(final String name) {
        assertThrows(IllegalArgumentException.class,
                () -> new ConstantFunction(1.0, name, false, Map.of(X, 1.0)));
    }

    @Test
    public void containsVariable_isAlwaysFalse() {
        final ConstantFunction c = constant(4, "c");

        assertFalse(c.containsVariable(X));
        assertFalse(c.containsVariable(Variable.ALL));
    }

    @Test
    public void isConstant_isTrue() {
        assertTrue(constant(4, "c").isConstant());
    }

    @Test
    public void simplify_leavesValueUnchanged() {
        final ConstantFunction c = constant(4, "c");
        c.simplify();

        assertEquals(4.0, c.getValue());
    }

    @Test
    public void evaluate_returnsValueForAnyInput() {
        final ConstantFunction c = constant(-7, "c");

        assertEquals(-7.0, c.evaluate(Map.of()));
        assertEquals(-7.0, c.evaluate(Map.of(X, 3.0, Y, -2.0)));
    }

    @Test
    public void partialEvaluate_keepsValueAndRecordsValues() {
        final Map<Variable, Double> values = Map.of(X, 5.0);
        final Function result = new ConstantFunction(6.0, "c", true).partialEvaluate(values);

        final ConstantFunction c = assertInstanceOf(ConstantFunction.class, result);
        assertEquals(6.0, c.getValue());
        assertEquals("c", c.getFuncName());
        assertTrue(c.getIsIndefiniteIntegral());
        assertTrue(c.getIsEval());
        assertEquals(values, c.getEvalValues());
    }

    @Test
    public void partialDerivative_isZero() {
        final Function result = new ConstantFunction(6.0, "c", true).partialDerivative(X);

        final ConstantFunction derivative = assertInstanceOf(ConstantFunction.class, result);
        assertEquals(0.0, derivative.getValue());
        assertEquals("c'", derivative.getFuncName());
        assertTrue(derivative.getIsIndefiniteIntegral());
    }

    @Test
    public void add_constant() {
        final ConstantFunction sum = assertInstanceOf(ConstantFunction.class,
                constant(2, "a").add(constant(3, "b")));

        assertEquals(5.0, sum.getValue());
        assertEquals("(a + b)", sum.getFuncName());
    }

    @Test
    public void add_nonConstant_throws() {
        final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                () -> constant(2, "a").add(polynomial()));
        assertEquals("Unable to add a constant to a non-constant function: "
                + PolynomialFunction.class.getName() + "!", e.getMessage());
    }

    @Test
    public void subtract_constant() {
        final ConstantFunction difference = assertInstanceOf(ConstantFunction.class,
                constant(2, "a").substract(constant(3, "b")));

        assertEquals(-1.0, difference.getValue());
        assertEquals("(a - b)", difference.getFuncName());
    }

    @Test
    public void subtract_nonConstant_throws() {
        final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                () -> constant(2, "a").substract(polynomial()));
        assertEquals("Unable to substract a constant from a non-constant function: "
                + PolynomialFunction.class.getName() + "!", e.getMessage());
    }

    @Test
    public void multiply_constant() {
        final ConstantFunction product = assertInstanceOf(ConstantFunction.class,
                constant(2, "a").multiply(constant(3, "b")));

        assertEquals(6.0, product.getValue());
        assertEquals("(a * b)", product.getFuncName());
    }

    @Test
    public void multiply_nonConstant_throws() {
        final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                () -> constant(2, "a").multiply(polynomial()));
        assertEquals("Unable to multiply a constant with a non-constant function: "
                + PolynomialFunction.class.getName() + "!", e.getMessage());
    }

    @Test
    public void divide_constant() {
        final ConstantFunction quotient = assertInstanceOf(ConstantFunction.class,
                constant(3, "a").divide(constant(2, "b")));

        assertEquals(1.5, quotient.getValue());
        assertEquals("(a / b)", quotient.getFuncName());
    }

    @Test
    public void divide_byZeroConstant_isInfinite() {
        final ConstantFunction quotient = assertInstanceOf(ConstantFunction.class,
                constant(3, "a").divide(constant(0, "b")));

        assertEquals(Double.POSITIVE_INFINITY, quotient.getValue());
    }

    @Test
    public void divide_nonConstant_throws() {
        final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                () -> constant(2, "a").divide(polynomial()));
        assertEquals("Unable to divide a constant by a non-constant function: "
                + PolynomialFunction.class.getName() + "!", e.getMessage());
    }

    @Test
    public void arithmetic_keepsLeftOperandsIndefiniteIntegralFlag() {
        final ConstantFunction left = new ConstantFunction(1.0, "a", true);

        assertTrue(((ConstantFunction) left.add(constant(1, "b"))).getIsIndefiniteIntegral());
        assertTrue(((ConstantFunction) left.substract(constant(1, "b"))).getIsIndefiniteIntegral());
        assertTrue(((ConstantFunction) left.multiply(constant(1, "b"))).getIsIndefiniteIntegral());
        assertTrue(((ConstantFunction) left.divide(constant(1, "b"))).getIsIndefiniteIntegral());
    }
}
