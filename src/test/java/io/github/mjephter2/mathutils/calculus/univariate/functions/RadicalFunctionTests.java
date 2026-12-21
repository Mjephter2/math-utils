package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.Range;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class RadicalFunctionTests {

    @Test
    public void builderTest() {
        final PolynomialFunction innerFunc = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "innerFunc", "x");

        final RadicalFunction func = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(3)
                .body(innerFunc)
                .build();

        assertEquals("f(x) = [3.0]√(2x²)", func.toString());

        assertEquals("f", func.getFuncName());
        assertEquals("x", func.getVarName());
        assertEquals(3, func.getRootIndex());
        assertEquals(innerFunc, func.getBody());
        assertEquals(FunctionType.RADICAL, func.getFuncType());

        final UnivariateFunction copy = func.withName("copy");
        assertEquals("copy(x) = [3.0]√(2x²)", copy.toString());
    }

    @Test
    public void evaluateTest() {
        final PolynomialFunction innerFunc = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "innerFunc", "x");

        final RadicalFunction func = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(3)
                .body(innerFunc)
                .build();

        // ∛(2x²): rootIndex 3 is a cube root
        assertEquals(Math.cbrt(2), func.evaluate(1.0), 0.0);
        assertEquals(2.0, func.evaluate(2.0), 0.0);
    }

    @Test
    public void domainTests() {
        final PolynomialFunction innerFunc1 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "innerFunc", "x");
        final PolynomialFunction innerFunc2 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(3)
                    .build());
        }}, "innerFunc", "x");

        final RadicalFunction func1 = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(3)
                .body(innerFunc1)
                .build();
        final RadicalFunction func2 = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(2)
                .body(innerFunc2)
                .build();

        assertEquals("f(x) = [3.0]√(2x²)", func1.toString());
        assertEquals("f(x) = [2.0]√(2x³)", func2.toString());

        assertEquals("f", func1.getFuncName());
        assertEquals("x", func1.getVarName());
        assertEquals(3, func1.getRootIndex());
        assertEquals(innerFunc1, func1.getBody());
        assertEquals(FunctionType.RADICAL, func1.getFuncType());

        assertEquals("f", func2.getFuncName());
        assertEquals("x", func2.getVarName());
        assertEquals(2, func2.getRootIndex());
        assertEquals(innerFunc2, func2.getBody());
        assertEquals(FunctionType.RADICAL, func2.getFuncType());

        final List<Range> domain1 = func1.getDomain().getIntervals();
        final List<Range> domain2 = func2.getDomain().getIntervals();
        assertEquals(1, domain1.size());
        assertEquals(1, domain2.size());
        assertEquals(Range.all(), domain1.get(0));
        assertEquals(Range.allPositive(true), domain2.get(0));
    }

    @Test
    public void simplifyTest() {
        final ConstantFunction innerFunc1 = new ConstantFunction("innerFunc", 9.0);
        final PolynomialFunction innerFunc2 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "innerFunc", "x");

        final RadicalFunction func1 = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(2)
                .body(innerFunc1)
                .build();

        final RadicalFunction func2 = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(4)
                .body(innerFunc2)
                .build();

        assertEquals("f(x) = [2.0]√(9)", func1.toString());
        assertEquals("f() = 3", func1.simplify().toString());

        assertEquals("f(x) = [4.0]√(2x²)", func2.toString());
        assertEquals("f(x) = [4.0]√(2x²)", func2.simplify().toString());
    }

    @Test
    public void derivativeTests() {
        final PolynomialFunction innerFunc1 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "innerFunc", "x");
        final PolynomialFunction innerFunc2 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(3)
                    .build());
        }}, "innerFunc", "x");

        final RadicalFunction func1 = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(3)
                .body(innerFunc1)
                .build();
        final RadicalFunction func2 = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(2)
                .body(innerFunc2)
                .build();

        assertEquals("f(x) = [3.0]√(2x²)", func1.toString());
        assertEquals("f(x) = [2.0]√(2x³)", func2.toString());

        assertEquals("f", func1.getFuncName());
        assertEquals("x", func1.getVarName());
        assertEquals(3, func1.getRootIndex());
        assertEquals(innerFunc1, func1.getBody());
        assertEquals(FunctionType.RADICAL, func1.getFuncType());

        assertEquals("f", func2.getFuncName());
        assertEquals("x", func2.getVarName());
        assertEquals(2, func2.getRootIndex());
        assertEquals(innerFunc2, func2.getBody());
        assertEquals(FunctionType.RADICAL, func2.getFuncType());

        final UnivariateFunction derivative1 = func1.derivative();
        final UnivariateFunction derivative2 = func2.derivative();
        // (ⁿ√g)' = (ⁿ√g · g' · 1/n) / g
        assertEquals("f'(x) = ( ( 0.33 )( 4x )( [3.0]√(2x²) ) ) / ( 2x² )", derivative1.toString());
        assertEquals("f'(x) = ( ( 0.5 )( 6x² )( [2.0]√(2x³) ) ) / ( 2x³ )", derivative2.toString());
    }

    @Test
    public void exceptionsTest() {
        final PolynomialFunction innerFunc = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "innerFunc", "x");

        final RadicalFunction func = RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(3)
                .body(innerFunc)
                .build();

        // ∫ ∛(2x²) dx = (3/5)·x·∛(2x²)
        assertEquals(0.6 * 2 * Math.cbrt(8), func.integral().evaluate(2), 1e-12);
        final RadicalFunction sumBody = RadicalFunction.builder().funcName("f").varName("x").rootIndex(3)
                .body(innerFunc.add(PolynomialFunction.constant(1, "c", "x"))).build();
        assertThrows(UnsupportedOperationException.class, () -> sumBody.integral());
        // The definite integral now has a numeric fallback; see DefiniteIntegralFallbackTests.
    }

    @Test
    public void squareRootTests() {
        final PolynomialFunction innerFunc = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "innerFunc", "x");

        final SquareRootFunction func = new SquareRootFunction("f", "x", innerFunc);

        assertEquals("f(x) = ²√(2x²)", func.toString());
    }
}
