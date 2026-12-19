package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class LinearEquationsTests {

    @Test
    public void linear_equation_solution_zero() {
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(5.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "f", "x");

        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(5.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "f", "x");

        final LinearEquation linearEquation = new LinearEquation(leftSide, rightSide);
        assertEquals(EquationSolution.everywhereOn(RealSet.all()), linearEquation.solve());
    }

    @Test
    public void linear_equation_success_no_reduce() {
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(5.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "f", "x");

        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(15.0)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");

        final LinearEquation linearEquation = new LinearEquation(leftSide, rightSide);

        assertEquals(EquationSolution.ofRoots(Map.of(3.0, 1)), linearEquation.solve());
    }

    @Test
    public void linear_equation_success_reduce() {
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(4.0)
                    .varName("x")
                    .exponent(1)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(-15.0)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");

        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(-1.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "f", "x");

        final LinearEquation linearEquation = new LinearEquation(leftSide, rightSide);

        // The sides are reduced to left - right = 0; the polynomials passed in are unchanged
        assertEquals(leftSide.subtract(rightSide), linearEquation.getLeftSide());
        assertEquals(rightSide.subtract(rightSide), linearEquation.getRightSide());

        assertEquals(EquationSolution.ofRoots(Map.of(3.0, 1)), linearEquation.solve());
    }

    @Test
    public void linear_equation_exceptions() {
        final PolynomialFunction func1 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(-1.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "f", "x");

        final PolynomialFunction func2 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(-1.0)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "f", "x");

        assertThrows(IllegalArgumentException.class, () -> new LinearEquation(null, func1));
        assertThrows(IllegalArgumentException.class, () -> new LinearEquation(func1, null));

        assertThrows(IllegalArgumentException.class, () -> new LinearEquation(func1, func2));
    }

    @Test
    public void linear_equation_no_solution() {
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(0.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "f", "x");

        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(5.0)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");

        final LinearEquation linearEquation = new LinearEquation(leftSide, rightSide);

        assertEquals(EquationSolution.none(), linearEquation.solve());
    }
}
