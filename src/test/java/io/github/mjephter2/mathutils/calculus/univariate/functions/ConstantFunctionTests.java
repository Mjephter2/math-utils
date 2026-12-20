package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.Range;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class ConstantFunctionTests {

    @Test
    public void builder_test() {
        final ConstantFunction constantFunction = ConstantFunction.builder()
                .funcName("f")
                .value(1.0)
                .build();

        assertEquals("f", constantFunction.getFuncName());
        assertEquals(1.0, constantFunction.getValue(), 0.0);
        assertNull(constantFunction.getVarName());
        assertEquals(FunctionType.CONSTANT, constantFunction.getFuncType());
        assertEquals(Range.all(), constantFunction.getDomain().getIntervals().get(0));
        assertEquals(Range.singleton(1.0), constantFunction.getRange().getIntervals().get(0));
        assertEquals(1.0, constantFunction.evaluate(1000.0), 0.0);

        assertEquals("f() = 1", constantFunction.toString());

        final ConstantFunction simplified = (ConstantFunction) constantFunction.simplify();
        assertEquals("f() = 1", simplified.toString());

        assertEquals(constantFunction, simplified);
        assertNotEquals(constantFunction, ConstantFunction.builder()
                .funcName("g")
                .value(2.0)
                .build());
        assertNotEquals(constantFunction, new PolynomialFunction(new LinkedList<>(), "f", "x"));
    }

    @Test
    public void derivative_test() {
        final ConstantFunction constantFunction = ConstantFunction.builder()
                .funcName("f")
                .value(1.0)
                .build();

        final ConstantFunction derivative = (ConstantFunction) constantFunction.derivative();
        assertEquals("f'() = 0", derivative.toString());
    }

    @Test
    public void integral_test() {
        final ConstantFunction constantFunction = ConstantFunction.builder()
                .funcName("f")
                .value(1.0)
                .build();

        final PolynomialFunction integral = (PolynomialFunction) constantFunction.integral("x");
        assertEquals("∫f(x) = x", integral.toString());
    }

    @Test
    public void def_integral_test() {
        final ConstantFunction constantFunction = ConstantFunction.builder()
                .funcName("f")
                .value(1.0)
                .build();

        assertEquals(1.0, constantFunction.integral(0.0, 1.0), 0.0);
    }

    @Test
    public void no_arg_integral_test() {
        final ConstantFunction constantFunction = ConstantFunction.builder()
                .funcName("f")
                .value(1.0)
                .build();

        // ∫1 = x, in the default variable x (more cases in ConstantIntegralTests)
        assertEquals(2.5, constantFunction.integral().evaluate(2.5));
    }

    @Test
    public void deep_copy_test() {
        final ConstantFunction constantFunction = ConstantFunction.builder()
                .funcName("f")
                .value(1.0)
                .build();

        final ConstantFunction copy = (ConstantFunction) constantFunction.withName("fCopy");
        assertEquals("fCopy() = 1", copy.toString());
    }

    @Test
    public void limit_test() {
        final ConstantFunction constantFunction = ConstantFunction.builder()
                .funcName("f")
                .value(1.0)
                .build();

        assertEquals(1.0, constantFunction.limit(1000.0), 0.0);
    }

    @Test
    public void formula_writes_a_zero_before_the_point_for_values_below_one() {
        assertEquals("0.25", ConstantFunction.builder().funcName("c").value(0.25).build().formula());
        assertEquals("-0.5", ConstantFunction.builder().funcName("c").value(-0.5).build().formula());
        assertEquals("0.01", ConstantFunction.builder().funcName("c").value(0.0083).build().formula());
        assertEquals("0", ConstantFunction.builder().funcName("c").value(0).build().formula());
        assertEquals("2.5", ConstantFunction.builder().funcName("c").value(2.5).build().formula());
    }
}
