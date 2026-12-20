package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link SquareRootEquation#solve()}: √p = q solved by squaring, with the false
 * solutions that squaring adds removed.
 */
public class SquareRootEquationCasesTests {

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

    private static SquareRootFunction sqrt(final UnivariateFunction body) {
        return new SquareRootFunction("r", "x", body);
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static EquationSolution solve(final SquareRootFunction left, final UnivariateFunction right) {
        final SquareRootEquation equation = SquareRootEquation.builder().leftSide(left).rightSide(right).build();
        return equation.solve();
    }

    private static void assertSolutions(final EquationSolution solutions, final double... expected) {
        assertTrue(solutions.intervals().isEmpty(), "single points only: " + solutions);
        final Map<Double, Integer> points = solutions.roots();
        assertEquals(expected.length, points.size(), "solutions: " + points);
        int i = 0;
        for (final double root : points.keySet()) {
            assertEquals(expected[i++], root, DELTA, "solutions: " + points);
        }
    }

    @Nested
    class PolynomialRightSide {

        @Test
        void oneTrueAndOneFalseSolution() {
            // √(x + 2) = x: x + 2 = x² gives -1 and 2; at -1 the right side is -1 < 0
            assertSolutions(solve(sqrt(polynomial(1, 2)), polynomial(1, 0)), 2);
        }

        @Test
        void bothSquaredSolutionsAreTrue() {
            // √(5x - 4) = x: 5x - 4 = x² gives 1 and 4, both true
            assertSolutions(solve(sqrt(polynomial(5, -4)), polynomial(1, 0)), 1, 4);
        }

        @Test
        void onlyFalseSolutions() {
            // √x = -x - 2: x = (x + 2)² has no real root anyway; √(x²) = x - 2 gives 1, which is false
            assertSolutions(solve(sqrt(polynomial(1, 0)), polynomial(-1, -2)));
            assertSolutions(solve(sqrt(polynomial(1, 0, 0)), polynomial(1, -2)));
        }

        @Test
        void rightSideZeroAtTheSolution() {
            // √(x - 3) = x - 3: x - 3 = (x - 3)² gives 3 and 4, both true
            assertSolutions(solve(sqrt(polynomial(1, -3)), polynomial(1, -3)), 3, 4);
        }

        @Test
        void quadraticBody() {
            // √(x² + 9) = x + 1: x² + 9 = x² + 2x + 1 gives 4
            assertSolutions(solve(sqrt(polynomial(1, 0, 9)), polynomial(1, 1)), 4);
        }

        @Test
        void doubleRootKeepsItsMultiplicity() {
            // √(2x - 1) = x: 2x - 1 = x² is (x - 1)² = 0, so 1 twice
            final EquationSolution solutions = solve(sqrt(polynomial(2, -1)), polynomial(1, 0));
            assertEquals(EquationSolution.ofRoots(Map.of(1.0, 2)), solutions);
        }
    }

    @Nested
    class ConstantSides {

        @Test
        void constantRightSide() {
            // √(x - 1) = 3: x = 10
            assertSolutions(solve(sqrt(polynomial(1, -1)), constant(3)), 10);
        }

        @Test
        void negativeConstantRightSideHasNoSolution() {
            // √(x - 1) = -3: squaring gives x = 10, but a root is never negative
            assertSolutions(solve(sqrt(polynomial(1, -1)), constant(-3)));
        }

        @Test
        void constantBody() {
            // √4 = x - 2: (x - 2)² = 4 gives 0 and 4; at 0 the right side is -2
            assertSolutions(solve(sqrt(constant(4)), polynomial(1, -2)), 4);
        }

        @Test
        void zeroRightSide() {
            // √(x² - 4) = 0: x = ±2
            assertSolutions(solve(sqrt(polynomial(1, 0, -4)), constant(0)), -2, 2);
        }
    }

    @Nested
    class SquareRootRightSide {

        @Test
        void bothSidesDefined() {
            // √(x²) = √x: x² = x gives 0 and 1
            assertSolutions(solve(sqrt(polynomial(1, 0, 0)), sqrt(polynomial(1, 0))), 0, 1);
        }

        @Test
        void solutionOutsideTheDomain() {
            // √(x - 5) = √(2x - 7): x - 5 = 2x - 7 gives 2, where x - 5 < 0
            assertSolutions(solve(sqrt(polynomial(1, -5)), sqrt(polynomial(2, -7))));
        }

        @Test
        void solutionInsideTheDomain() {
            // √(3x - 2) = √(x + 4): x = 3
            assertSolutions(solve(sqrt(polynomial(3, -2)), sqrt(polynomial(1, 4))), 3);
        }
    }

    @Nested
    class Products {

        @Test
        void productBody() {
            // √((x + 1)(x - 1)) = x + 1: x² - 1 = x² + 2x + 1 gives -1, where both sides are 0
            assertSolutions(solve(sqrt(product(polynomial(1, 1), polynomial(1, -1))), polynomial(1, 1)), -1);
        }

        @Test
        void productRightSide() {
            // √(x + 3) = 2 · x: x + 3 = 4x² gives (4x + 3)(x - 1) = 0, so 1 or -3/4;
            // at -3/4 the right side is -3/2
            assertSolutions(solve(sqrt(polynomial(1, 3)), product(constant(2), polynomial(1, 0))), 1);
        }
    }

    @Nested
    class EveryX {

        @Test
        void squareRootOfASquareEqualsTheLinearPart() {
            // √((x - 1)²) = x - 1 holds wherever x - 1 ≥ 0
            assertEquals(EquationSolution.everywhereOn(RealSet.of(Range.atLeast(1))), solve(sqrt(polynomial(1, -2, 1)), polynomial(1, -1)));
        }

        @Test
        void sameRootOnBothSides() {
            // √(2x + 6) = √(2x + 6) holds wherever 2x + 6 ≥ 0
            assertEquals(EquationSolution.everywhereOn(RealSet.of(Range.atLeast(-3))), solve(sqrt(polynomial(2, 6)), sqrt(polynomial(2, 6))));
        }

        @Test
        void constantsThatAgree() {
            // √9 = 3 holds for every x
            assertEquals(EquationSolution.everywhereOn(RealSet.of(Range.all())), solve(sqrt(constant(9)), constant(3)));
        }

        @Test
        void constantsThatDisagree() {
            // √9 = -3 never holds
            assertEquals(EquationSolution.none(), solve(sqrt(constant(9)), constant(-3)));
        }
    }

    @Nested
    class Unsupported {

        @Test
        void trigonometricRightSide() {
            final TrigonometricFunction sine = TrigonometricFunction.builder().funcName("s").varName("x")
                    .trigonometricFunctionType(TrigonometricFunctionType.SINE).innerFunction(polynomial(1, 0)).build();
            assertThrows(UnsupportedOperationException.class, () -> solve(sqrt(polynomial(1, 0)), sine));
        }

        @Test
        void logarithmicBody() {
            assertThrows(UnsupportedOperationException.class,
                    () -> solve(sqrt(new NaturalLogFunction("l", "x", polynomial(1, 0))), polynomial(1, 0)));
        }

        @Test
        void squareRootOfANonPolynomialOnTheRight() {
            assertThrows(UnsupportedOperationException.class,
                    () -> solve(sqrt(polynomial(1, 0)), sqrt(new NaturalLogFunction("l", "x", polynomial(1, 0)))));
        }
    }

    @Test
    void aRootAtZeroOfAHighDegreeBodyIsZeroExactly() {
        // √(x^301) = x squares to x^301 = x^2
        final LinkedList<PolynomialTerm> terms = new LinkedList<>(List.of(new PolynomialTerm(1, "x", 301)));
        final EquationSolution solution = solve(sqrt(new PolynomialFunction(terms, "p", "x")), polynomial(1, 0));
        assertEquals(Map.of(0.0, 2, 1.0, 1), solution.roots());
    }
}
