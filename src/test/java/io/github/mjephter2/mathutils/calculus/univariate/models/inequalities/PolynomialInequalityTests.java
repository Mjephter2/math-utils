package io.github.mjephter2.mathutils.calculus.univariate.models.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.core.Range;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PolynomialInequalityTests {

    @Test
    public void linearInequalityTest() {
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "f", "x");
        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "g", "x");

        final PolynomialInequality inequality = new PolynomialInequality(InequalityType.GREATER_THAN, leftSide, rightSide);

        assertEquals(InequalityType.GREATER_THAN, inequality.getType());
        // The sides are reduced to left - right = 0; the polynomials passed in are unchanged
        assertEquals(leftSide.subtract(rightSide), inequality.getLeftSide());
        assertEquals(rightSide.subtract(rightSide), inequality.getRightSide());

        inequality.solve();
        List<Range> solution = inequality.getSolution().getIntervals();

        assertEquals(1, solution.size());
    }

    @Test
    public void polynomialInequalityTest() {
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(5)
                    .build());
        }}, "f", "x");
        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(1)
                    .build());
        }}, "g", "x");

        final PolynomialInequality inequality1 = new PolynomialInequality(InequalityType.GREATER_THAN, leftSide, rightSide);
        assertEquals(InequalityType.GREATER_THAN, inequality1.getType());
        // The sides are reduced to left - right = 0; the polynomials passed in are unchanged
        assertEquals(leftSide.subtract(rightSide), inequality1.getLeftSide());
        assertEquals(rightSide.subtract(rightSide), inequality1.getRightSide());
        assertEquals(5, inequality1.getDegree());

        inequality1.solve();
        List<Range> solution = inequality1.getSolution().getIntervals();

        assertEquals(2, solution.size());
        assertTrue(solution.contains(new Range(1.0, Double.POSITIVE_INFINITY, false, false)));
        assertTrue(solution.contains(new Range(-1.0, 0.0, false, false)));

        final PolynomialInequality inequality2 = new PolynomialInequality(InequalityType.LESS_THAN, leftSide, rightSide);
        assertEquals(InequalityType.LESS_THAN, inequality2.getType());
        // The sides are reduced to left - right = 0; the polynomials passed in are unchanged
        assertEquals(leftSide.subtract(rightSide), inequality2.getLeftSide());
        assertEquals(rightSide.subtract(rightSide), inequality2.getRightSide());

        inequality2.solve();
        List<Range> solution2 = inequality2.getSolution().getIntervals();

        assertEquals(2, solution2.size());
        assertTrue(solution2.contains(new Range(Double.NEGATIVE_INFINITY, -1.0, false, false)));
        assertTrue(solution2.contains(new Range(0.0, 1.0, false, false)));

        assertThrows(IllegalArgumentException.class, () -> new PolynomialInequality(InequalityType.LESS_THAN, null, rightSide));
        assertThrows(IllegalArgumentException.class, () -> new PolynomialInequality(InequalityType.LESS_THAN, leftSide, null));
    }

    @Test
    public void exceptionsTest() {
        final PolynomialFunction nonNullSide = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(2.0)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "f", "x");

        assertThrows(IllegalArgumentException.class, () -> new PolynomialInequality(InequalityType.GREATER_THAN, nonNullSide, null));
        assertThrows(IllegalArgumentException.class, () -> new PolynomialInequality(InequalityType.GREATER_THAN, null, nonNullSide));
    }

    @Test
    public void sidesPassedInAreUnchanged() {
        // x² > x reduces to x² - x > 0 without changing the two polynomials passed in
        final PolynomialFunction leftSide = new PolynomialFunction(new LinkedList<>() {{
            add(new PolynomialTerm(1, "x", 2));
        }}, "f", "x");
        final PolynomialFunction rightSide = new PolynomialFunction(new LinkedList<>() {{
            add(new PolynomialTerm(1, "x", 1));
        }}, "g", "x");

        final PolynomialInequality inequality = new PolynomialInequality(InequalityType.GREATER_THAN, leftSide, rightSide);
        inequality.solve();

        assertEquals("f(x) = x²", leftSide.toString());
        assertEquals("g(x) = x", rightSide.toString());
        assertEquals("f(x) = x² - x", inequality.getLeftSide().toString());
    }
}
