package io.github.mjephter2.mathutils.calculus.univariate.models.equations;

import io.github.mjephter2.mathutils.calculus.univariate.models.equations.log_equations.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.log_equations.NaturalLogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link LogEquation#solve()}: log_b(p) = c and log_b(p) = log_b(q), with candidates
 * outside the domain removed.
 */
public class LogEquationCasesTests {

    private static final double DELTA = 1e-9;

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static LogFunction log(final double base, final Function body) {
        return LogFunction.builder().funcName("l").varName("x").base(base).body(body).build();
    }

    private static NaturalLogFunction ln(final Function body) {
        return new NaturalLogFunction("l", "x", body);
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static HashMap<Range, Integer> solve(final LogFunction left, final Function right) {
        final LogEquation equation = LogEquation.builder().leftSide(left).rightSide(right).build();
        equation.solve();
        return equation.getSolutions();
    }

    private static void assertSolutions(final HashMap<Range, Integer> solutions, final double... expected) {
        final TreeMap<Double, Integer> points = new TreeMap<>();
        for (final Map.Entry<Range, Integer> entry : solutions.entrySet()) {
            assertEquals(entry.getKey().getLowerBound(), entry.getKey().getUpperBound(), "a single point: " + solutions);
            points.put(entry.getKey().getLowerBound(), entry.getValue());
        }
        assertEquals(expected.length, points.size(), "solutions: " + points);
        int i = 0;
        for (final double root : points.keySet()) {
            assertEquals(expected[i++], root, DELTA, "solutions: " + points);
        }
    }

    @Nested
    class EqualToAConstant {

        @Test
        void commonLogOfLinear() {
            // log₁₀(x) = 2: x = 100
            assertSolutions(solve(log(10, polynomial(1, 0)), constant(2)), 100);
        }

        @Test
        void naturalLogOfLinear() {
            // ln(2x - 1) = 0: 2x - 1 = 1, x = 1
            assertSolutions(solve(ln(polynomial(2, -1)), constant(0)), 1);
        }

        @Test
        void quadraticBodyWithTwoSolutions() {
            // log₂(x² - 1) = 3: x² - 1 = 8, x = ±3
            assertSolutions(solve(log(2, polynomial(1, 0, -1)), constant(3)), -3, 3);
        }

        @Test
        void negativeConstant() {
            // log₂(x) = -2: x = 1/4
            assertSolutions(solve(log(2, polynomial(1, 0)), constant(-2)), 0.25);
        }

        @Test
        void baseBelowOne() {
            // log_½(x) = 3: x = 1/8
            assertSolutions(solve(log(0.5, polynomial(1, 0)), constant(3)), 0.125);
        }

        @Test
        void constantPolynomialRightSide() {
            // log₃(x + 1) = 2 written with a degree-0 polynomial: x + 1 = 9, x = 8
            assertSolutions(solve(log(3, polynomial(1, 1)), polynomial(2)), 8);
        }

        @Test
        void bodyWithNoRealSolution() {
            // ln(x² + 5) = 0: x² + 5 = 1 has no real root
            assertSolutions(solve(ln(polynomial(1, 0, 5)), constant(0)));
        }

        @Test
        void productBody() {
            // log₁₀((x - 1)(x + 1)) = 0: x² - 1 = 1, x = ±√2
            assertSolutions(solve(log(10, product(polynomial(1, -1), polynomial(1, 1))), constant(0)),
                    -Math.sqrt(2), Math.sqrt(2));
        }

        @Test
        void naturalLogEquationClass() {
            // ln(x) = 1 through NaturalLogEquation: x = e
            final NaturalLogEquation equation = new NaturalLogEquation(ln(polynomial(1, 0)), constant(1));
            equation.solve();
            assertSolutions(equation.getSolutions(), Math.E);
        }
    }

    @Nested
    class EqualToALogarithm {

        @Test
        void bothCandidatesValid() {
            // ln(x²) = ln(2 - x): x² + x - 2 = 0 gives -2 and 1, both bodies positive there
            assertSolutions(solve(ln(polynomial(1, 0, 0)), ln(polynomial(-1, 2))), -2, 1);
        }

        @Test
        void candidateOutsideTheDomain() {
            // ln(x - 5) = ln(2x - 7): x = 2, where x - 5 < 0
            assertSolutions(solve(ln(polynomial(1, -5)), ln(polynomial(2, -7))));
        }

        @Test
        void candidateInsideTheDomain() {
            // log₂(3x - 2) = log₂(x + 4): x = 3
            assertSolutions(solve(log(2, polynomial(3, -2)), log(2, polynomial(1, 4))), 3);
        }

        @Test
        void oneCandidateDroppedOneKept() {
            // ln(x² - 4) = ln(3x): x² - 3x - 4 = 0 gives -1 and 4; at -1 both bodies are negative
            assertSolutions(solve(ln(polynomial(1, 0, -4)), ln(polynomial(3, 0))), 4);
        }

        @Test
        void sameBodyHoldsWherePositive() {
            // ln(x - 2) = ln(x - 2) holds wherever x - 2 > 0
            assertEquals(Map.of(Range.greaterThan(2), -1), solve(ln(polynomial(1, -2)), ln(polynomial(1, -2))));
        }

        @Test
        void sameConstantBody() {
            // log₂(4) = 2 holds for every x
            assertEquals(Map.of(Range.all(), -1), solve(log(2, constant(4)), constant(2)));
        }

        @Test
        void constantsThatDisagree() {
            // log₂(4) = 3 never holds
            assertEquals(Map.of(), solve(log(2, constant(4)), constant(3)));
        }
    }

    @Nested
    class Unsupported {

        @Test
        void differentBases() {
            assertThrows(UnsupportedOperationException.class,
                    () -> solve(log(2, polynomial(1, 0)), log(10, polynomial(1, 0))));
        }

        @Test
        void nonConstantPolynomialRightSide() {
            // log₂(x) = x has no closed form
            assertThrows(UnsupportedOperationException.class, () -> solve(log(2, polynomial(1, 0)), polynomial(1, 0)));
        }

        @Test
        void squareRootBody() {
            assertThrows(UnsupportedOperationException.class,
                    () -> solve(ln(new SquareRootFunction("r", "x", polynomial(1, 0))), constant(1)));
        }

        @Test
        void badBases() {
            assertThrows(UnsupportedOperationException.class, () -> solve(log(1, polynomial(1, 0)), constant(1)));
            assertThrows(UnsupportedOperationException.class, () -> solve(log(0, polynomial(1, 0)), constant(1)));
            assertThrows(UnsupportedOperationException.class, () -> solve(log(-2, polynomial(1, 0)), constant(1)));
        }
    }
}
