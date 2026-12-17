package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;

import java.util.LinkedList;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class AbsoluteValueFunctionTests {

    @Test
    public void createAbsoluteValueFunction() {
        final AbsoluteValueFunction f = AbsoluteValueFunction.builder()
                .funcName("f")
                .varName("x")
                .innerFunction(ConstantFunction.builder()
                        .funcName("g")
                        .value(5.0)
                        .build())
                .build();

        assertEquals("f(x) = | 5 |", f.printFunc());
        assertEquals(ConstantFunction.builder()
                .funcName("g")
                .value(5.0)
                .build(), f.getInnerFunction());
        assertEquals("f", f.getFuncName());
        assertEquals("x", f.getVarName());
        assertEquals(FunctionType.ABSOLUTE_VALUE, f.getFuncType());
        assertEquals(Range.all(), f.getDomain().get(0));

        assertEquals(5.0, f.evaluate(0.0));
    }

    @Test
    public void getRangeTest() {
        final PolynomialFunction innerFunc = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2.0)
                    .varName("x")
                    .exponent(3)
                    .build());
        }}, "i", "x");

        final AbsoluteValueFunction f = AbsoluteValueFunction.builder()
                .funcName("f")
                .varName("x")
                .innerFunction(innerFunc)
                .build();

        assertEquals(Range.atLeast(0.0), f.getRange().get(0));
    }

    @Test
    public void exceptionTests() {
        final AbsoluteValueFunction f = AbsoluteValueFunction.builder()
                .funcName("f")
                .varName("x")
                .innerFunction(ConstantFunction.builder()
                        .funcName("g")
                        .value(5.0)
                        .build())
                .build();

        // |5| = 5, so ∫ = 5x; see AbsoluteValueIntegralTests
        assertEquals(10.0, f.integral().evaluate(2.0), 1e-12);
        // |5| over [1, 2] = 5 (numeric fallback)
        assertEquals(5.0, f.integral(1.0, 2.0), 1e-9);
        // |5| → 5 (numeric fallback)
        assertEquals(5.0, f.limit(1.0), 1e-9);
    }

    @Test
    public void deepCopyTest() {
        final PolynomialFunction innerFunc = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2.0)
                    .varName("x")
                    .exponent(3)
                    .build());
        }}, "i", "x");


        final AbsoluteValueFunction f = AbsoluteValueFunction.builder()
                .funcName("f")
                .varName("x")
                .innerFunction(innerFunc)
                .build();
        final AbsoluteValueFunction fCopy = (AbsoluteValueFunction) f.deepCopy("g");

        assertEquals("f(x) = | 2x³ |", f.printFunc());
        assertEquals("g(x) = | 2x³ |", fCopy.printFunc());

    }
}
