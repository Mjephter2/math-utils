package io.github.mjephter2.mathutils.calculus.univariate.models.equations;

import io.github.mjephter2.mathutils.calculus.univariate.models.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        equation.solve();
        final HashMap<Range, Integer> solution = equation.getSolutions();
        assertEquals(2, solution.size());
//        final Set<Range> solutionRanges = solution.keySet();
//        assertTrue(solutionRanges.contains(Range.singleton(-2.0)));
//        assertTrue(solutionRanges.contains(Range.singleton(1.0)));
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

        equation.solve();
        final HashMap<Range, Integer> solution = equation.getSolutions();
        final Set<Range> solutionRanges = solution.keySet();

        assertEquals(1, solution.size());
        assertTrue(solutionRanges.stream().anyMatch(range -> range.equals(Range.singleton(-2.0))));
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
        equation.solve();

        final HashMap<Range, Integer> expectedSolution = new HashMap<>(){{
            put(Range.all(), -1);
        }};
        assertEquals(expectedSolution.keySet().size(), equation.getSolutions().keySet().size());

        assertEquals(Arrays.stream(
                expectedSolution.keySet().toArray()).toArray()[0],
                Arrays.stream(equation.getSolutions().keySet().toArray()).toArray()[0]);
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
        eq.solve();

        assertEquals(3, eq.getSolutions().size());
        assertTrue(eq.getSolutions().keySet().stream().anyMatch(range -> range.equals(Range.singleton(-1.0))));
        assertTrue(eq.getSolutions().keySet().stream().anyMatch(range -> range.equals(Range.singleton(0.0))));
        assertTrue(eq.getSolutions().keySet().stream().anyMatch(range -> range.equals(Range.singleton(1.0))));

        final Double[] expected = {-1.0, 0.0, 1.0};
        final Double[] actual = eq.solutionRangeToDouble().keySet().toArray(new Double[0]);
        for (double d : expected) {
            assertTrue(Arrays.asList(actual).contains(d));
        }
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
        equation.solve();

        assertEquals("f(x) = x² + 2x", lhs.toString());
        assertEquals("g(x) = x + 6", rhs.toString());
        assertEquals("f(x) = x² + x - 6", equation.getLeftSide().toString());
        assertEquals(Set.of(-3.0, 2.0), equation.solutionRangeToDouble().keySet());
    }
}
