package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class PolynomialEquationTests {

    @Test
    public void solve_quadratic_test() {
        final PolynomialFunction lhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(1)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");
        final PolynomialFunction rhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(-1)
                    .varName("x")
                    .exponent(2)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(3)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "g", "x");

        final PolynomialEquation equation = new PolynomialEquation(lhs, rhs);

        assertEquals("x² + x - 2 = 0.0", equation.print());

        // The sides are reduced to left - right = 0; the polynomials passed in are unchanged
        assertEquals(lhs.subtract(rhs), equation.getLeftSide());
        assertEquals(rhs.subtract(rhs), equation.getRightSide());
        assertEquals(2, equation.getDegree());

        assertEquals(Map.of(-2.0, 1, 1.0, 1), equation.solve().roots());
    }

    @Test
    public void solve_linear_test() {
        final PolynomialFunction lhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(1)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");
        final PolynomialFunction rhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(-1)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "g", "x");

        final PolynomialEquation equation = new PolynomialEquation(lhs, rhs);

        // The sides are reduced to left - right = 0; the polynomials passed in are unchanged
        assertEquals(lhs.subtract(rhs), equation.getLeftSide());
        assertEquals(rhs.subtract(rhs), equation.getRightSide());
        assertEquals(1, equation.getDegree());

        assertEquals(EquationSolution.ofRoots(Map.of(-2.0, 1)), equation.solve());
    }

    @Test
    public void equalLhsRhsTests() {
        final PolynomialFunction lhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(1)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");
        final PolynomialFunction rhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(1)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");

        final GeneralEquation equation = GeneralEquation.builder()
                .leftSide(lhs)
                .rightSide(rhs)
                .build();
        assertEquals(EquationSolution.everywhereOn(RealSet.all()), equation.solve());
    }

    @Test
    public void higher_degree_test() {
        final PolynomialFunction lhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(5)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(4)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(-1)
                    .varName("x")
                    .exponent(3)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(-1)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "f", "x", false); // f(x) = x⁵ + x⁴ - x³ - x²
        final PolynomialFunction rhs = new PolynomialFunction(new LinkedList<>(), "g", "x");

        final PolynomialEquation eq = new PolynomialEquation(lhs, rhs);
        assertEquals(List.of(-1.0, 0.0, 1.0), List.copyOf(eq.solve().roots().keySet()));
    }

    @Test
    public void exceptions_null_lhs_test() {
        final PolynomialFunction rhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(-1)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "g", "x");

        assertThrows(IllegalArgumentException.class, () ->new PolynomialEquation(null, rhs));
    }

    @Test
    public void exceptions_null_rhs_test() {
        final PolynomialFunction lhs = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(1)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(1)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");

        assertThrows(IllegalArgumentException.class, () -> new PolynomialEquation(lhs, null));
    }

    @Test
    public void sidesPassedInAreUnchanged() {
        // x² + 2x = x + 6 reduces to x² + x - 6 = 0 without changing the two polynomials passed in
        final PolynomialFunction lhs = new PolynomialFunction(new LinkedList<>() {{
            add(new PolynomialTerm(1, "x", 2));
            add(new PolynomialTerm(2, "x", 1));
        }}, "f", "x");
        final PolynomialFunction rhs = new PolynomialFunction(new LinkedList<>() {{
            add(new PolynomialTerm(1, "x", 1));
            add(new PolynomialTerm(6, "x", 0));
        }}, "g", "x");

        final PolynomialEquation equation = new PolynomialEquation(lhs, rhs);
        final EquationSolution solution = equation.solve();

        assertEquals("f(x) = x² + 2x", lhs.toString());
        assertEquals("g(x) = x + 6", rhs.toString());
        assertEquals("f(x) = x² + x - 6", equation.getLeftSide().toString());
        assertEquals(Set.of(-3.0, 2.0), solution.roots().keySet());
    }
}
