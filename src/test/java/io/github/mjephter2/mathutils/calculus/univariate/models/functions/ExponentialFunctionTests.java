package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ExponentialFunctionTests {

    @Test
    public void builder_tests() {
        final ExponentialFunction expFunc = exponentialFuncSample().get(0); // f(x) = 2^(2x^2 + x)

        assertEquals(1.0, expFunc.evaluate(0.0), 0);
        assertEquals(8.0, expFunc.evaluate(1.0), 0);

        assertEquals(FunctionType.EXPONENTIAL, expFunc.getFuncType());
        // 2^(2x² + x) is defined for every x; see ExponentialDomainTests
        assertEquals(RealSet.of(Range.all()), expFunc.getDomain());
        assertEquals(2, expFunc.getBase(), 0);
        assertEquals("f", expFunc.getFuncName());
        assertEquals("x", expFunc.getVarName());
    }

    @Test
    public void exceptions_test() {
        final ExponentialFunction func = ExponentialFunction.builder().build();

        // The builder default base is 0, which getRange does not support; see ExponentialRangeTests
        assertThrows(UnsupportedOperationException.class, func::getRange);
        assertThrows(UnsupportedOperationException.class, func::integral);
        // The definite integral now has a numeric fallback; see DefiniteIntegralFallbackTests.
    }

    @Test
    public void derivative_test() {
        final ExponentialFunction func = exponentialFuncSample().get(0); // f(x) = 2^(2x^2 + x)

        final CompositeFunction derivative =  (CompositeFunction) func.derivative();

        assertEquals(FunctionType.OTHER, derivative.getFuncType());
        assertEquals("f'", derivative.getFuncName());
        assertEquals("x", derivative.getVarName());

        assertEquals("f'(x) = ( 1 )( 0.6931 )( 4x + 1 )( 2.0^(2x² + x) )", derivative.toString());
    }

    @Test
    public void limit_test() {
        final ExponentialFunction func = exponentialFuncSample().get(1); // f(x) = 3^(2x^2 + x)

        assertEquals(1.0, func.limit(0.0), 0);
        assertEquals(27.0, func.limit(1.0), 0);

        assertEquals(new PolynomialFunction(new LinkedList<>() {{
            add(PolynomialTerm.builder()
                    .varName("x")
                    .coefficient(1)
                    .exponent(1)
                    .build());
            add(PolynomialTerm.builder()
                    .varName("x")
                    .coefficient(2)
                    .exponent(2)
                    .build());
        }}, "f", "x").toString(), func.getExponent().toString());
    }

    private List<ExponentialFunction> exponentialFuncSample() {
        return List.of(
                ExponentialFunction.builder()
                        .base(2)
                        .funcName("f")
                        .varName("x")
                        .exponent(new PolynomialFunction(new LinkedList<>() {{
                            add(PolynomialTerm.builder()
                                    .varName("x")
                                    .coefficient(1)
                                    .exponent(1)
                                    .build());
                            add(PolynomialTerm.builder()
                                    .varName("x")
                                    .coefficient(2)
                                    .exponent(2)
                                    .build());
                        }}, "f", "x"))
                        .build(),
                ExponentialFunction.builder()
                        .base(3.0)
                        .funcName("f")
                        .varName("x")
                        .exponent(new PolynomialFunction(new LinkedList<>() {{
                            add(PolynomialTerm.builder()
                                    .varName("x")
                                    .coefficient(1)
                                    .exponent(1)
                                    .build());
                            add(PolynomialTerm.builder()
                                    .varName("x")
                                    .coefficient(2)
                                    .exponent(2)
                                    .build());
                        }}, "f", "x"))
                        .build(),
                ExponentialFunction.builder()
                        .base(2)
                        .funcName("f")
                        .varName("x")
                        .exponent(ConstantFunction.builder()
                                .funcName("exp")
                                .value(5)
                                .build())
                        .build());
    }

    @Test
    public void simplify_test() {
        final ExponentialFunction func1 = exponentialFuncSample().get(0); // f(x) = 2^(2x^2 + x)
        final ExponentialFunction func2 = exponentialFuncSample().get(2); // f(x) = 2^(5)

        assertEquals("f(x) = 2.0^(2x² + x)", func1.simplify().printFunc());
        assertEquals("f(null) = 32", func2.simplify().printFunc());
    }

    @Test
    public void equals_tests() {
        final ExponentialFunction func1 = exponentialFuncSample().get(0); // f(x) = 2^(2x^2 + x)
        final ExponentialFunction func2 = exponentialFuncSample().get(1); // f(x) = 3^(2x^2 + x)
        final ExponentialFunction func3 = ExponentialFunction.builder()
                .base(2.0)
                .funcName("f")
                .varName("x")
                .exponent(new PolynomialFunction(new LinkedList<>() {{
                    add(PolynomialTerm.builder()
                            .varName("x")
                            .coefficient(1)
                            .exponent(1)
                            .build());
                    add(PolynomialTerm.builder()
                            .varName("x")
                            .coefficient(2)
                            .exponent(2)
                            .build());
                }}, "f", "x"))
                .build();
        final ExponentialFunction func4 = func1;

        assertEquals(func1.evaluate(2.0), func3.evaluate(2.0), 0);
        assertEquals(func1, func3);
        assertEquals(func1, func4);
        assertNotEquals(func1, func2);
        assertNotEquals(func1, ConstantFunction.builder().value(2).build());
    }
}
