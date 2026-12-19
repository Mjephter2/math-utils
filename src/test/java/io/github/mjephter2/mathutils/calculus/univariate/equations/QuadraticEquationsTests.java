package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class QuadraticEquationsTests {

    @Test
    public void quadratic_equation_success() {
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "f", "x");

        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");

        final QuadraticEquation quadraticEquation = new QuadraticEquation(leftSide, rightSide);

        // The sides are reduced to left - right = 0; the polynomials passed in are unchanged
        assertEquals(leftSide.subtract(rightSide), quadraticEquation.getLeftSide());
        assertEquals(rightSide.subtract(rightSide), quadraticEquation.getRightSide());

        assertEquals(Map.of(-1.0, 1, 1.0, 1), quadraticEquation.solve().roots());
    }

    @Test
    public void quadratic_equation_success_reduce() {
        final PolynomialFunction func1 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2.0)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "f", "x");

        final PolynomialFunction func2 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(0)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "f", "x");

        final QuadraticEquation quadraticEquation = new QuadraticEquation(func1, func2);

        assertEquals(Map.of(-1.0, 1, 1.0, 1), quadraticEquation.solve().roots());
    }

    @Test
    public void quadratic_equation_no_solution() {
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "f", "x");

        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(-1.0)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");

        final QuadraticEquation quadraticEquation = new QuadraticEquation(leftSide, rightSide);
        assertEquals(EquationSolution.none(), quadraticEquation.solve());
    }

    @Test
    public void quadratic_equation_null_argument() {
        assertThrows(IllegalArgumentException.class, () -> new QuadraticEquation(null, new PolynomialFunction(new LinkedList<>(), "f", "x")));

        assertThrows(IllegalArgumentException.class, () -> new QuadraticEquation(new PolynomialFunction(new LinkedList<>(), "f", "x"), null));
    }

    @Test
    public void linear_equation_discriminant_zero() {
        final PolynomialFunction func1 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(2)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(2.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "f", "x");

        final PolynomialFunction func2 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(-1.0)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "f", "x");

        final QuadraticEquation quadraticEquation = new QuadraticEquation(func1, func2);

        assertEquals(Map.of(-1.0, 2), quadraticEquation.solve().roots());
    }

    @Test
    public void linear_equation_exceptions() {
        final PolynomialFunction func1 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(3)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(2.0)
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

        assertThrows(IllegalArgumentException.class, () -> new QuadraticEquation(null, func1));
        assertThrows(IllegalArgumentException.class, () -> new QuadraticEquation(func1, null));

        assertThrows(IllegalArgumentException.class, () -> new QuadraticEquation(func1, func2));
    }
}
