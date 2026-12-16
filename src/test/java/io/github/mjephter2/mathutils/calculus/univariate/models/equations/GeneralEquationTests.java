package io.github.mjephter2.mathutils.calculus.univariate.models.equations;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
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
 * Tests for {@link GeneralEquation#solve()}, which hands each kind of equation to its solver.
 */
public class GeneralEquationTests {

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

    private static SquareRootFunction sqrt(final Function body) {
        return new SquareRootFunction("r", "x", body);
    }

    private static NaturalLogFunction ln(final Function body) {
        return new NaturalLogFunction("l", "x", body);
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder().funcName("s").varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE).innerFunction(polynomial(1, 0)).build();
    }

    private static HashMap<Range, Integer> solve(final Function left, final Function right) {
        final GeneralEquation equation = GeneralEquation.builder().leftSide(left).rightSide(right).build();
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
    class Polynomials {

        @Test
        void polynomialAndPolynomial() {
            // x² = x + 2: -1 and 2 (this used to return no solutions: the equation was never solved)
            assertSolutions(solve(polynomial(1, 0, 0), polynomial(1, 2)), -1, 2);
        }

        @Test
        void polynomialAndConstant() {
            // 2x + 1 = 7: x = 3
            assertSolutions(solve(polynomial(2, 1), constant(7)), 3);
        }

        @Test
        void constantAndPolynomial() {
            // 9 = x²: ±3
            assertSolutions(solve(constant(9), polynomial(1, 0, 0)), -3, 3);
        }

        @Test
        void productOfPolynomials() {
            // (x - 1)(x + 4) = 0: 1 and -4
            assertSolutions(solve(product(polynomial(1, -1), polynomial(1, 4)), constant(0)), -4, 1);
        }

        @Test
        void productOnTheRight() {
            // 6 = 2 · (x + 1): x = 2
            assertSolutions(solve(constant(6), product(constant(2), polynomial(1, 1))), 2);
        }

        @Test
        void multiplicityIsKept() {
            // x² - 2x + 1 = 0: 1 twice
            assertEquals(Map.of(Range.singleton(1.0), 2), solve(polynomial(1, -2, 1), constant(0)));
        }
    }

    @Nested
    class EqualSides {

        @Test
        void equalPolynomialsHoldEverywhere() {
            assertEquals(Map.of(Range.all(), -1), solve(polynomial(1, 1), polynomial(1, 1)));
        }

        @Test
        void equalSquareRootsHoldOnTheirDomain() {
            // √x = √x holds for x ≥ 0 only
            assertEquals(Map.of(Range.atLeast(0), -1), solve(sqrt(polynomial(1, 0)), sqrt(polynomial(1, 0))));
        }

        @Test
        void equalLogsHoldOnTheirDomain() {
            // ln x = ln x holds for x > 0 only
            assertEquals(Map.of(Range.greaterThan(0), -1), solve(ln(polynomial(1, 0)), ln(polynomial(1, 0))));
        }
    }

    @Nested
    class Logarithms {

        @Test
        void logOnTheLeft() {
            // log₁₀(x) = 2: 100
            final LogFunction log = LogFunction.builder().funcName("l").varName("x").base(10).body(polynomial(1, 0)).build();
            assertSolutions(solve(log, constant(2)), 100);
        }

        @Test
        void logOnTheRight() {
            // 1 = ln(x): e
            assertSolutions(solve(constant(1), ln(polynomial(1, 0))), Math.E);
        }

        @Test
        void logOnBothSides() {
            // ln(3x - 2) = ln(x + 4): 3
            assertSolutions(solve(ln(polynomial(3, -2)), ln(polynomial(1, 4))), 3);
        }
    }

    @Nested
    class SquareRoots {

        @Test
        void squareRootOnTheLeft() {
            // √(x + 2) = x: 2 (-1 is dropped)
            assertSolutions(solve(sqrt(polynomial(1, 2)), polynomial(1, 0)), 2);
        }

        @Test
        void squareRootOnTheRight() {
            // x = √(x + 2): 2
            assertSolutions(solve(polynomial(1, 0), sqrt(polynomial(1, 2))), 2);
        }

        @Test
        void squareRootEqualToAConstant() {
            // 3 = √(x - 1): 10
            assertSolutions(solve(constant(3), sqrt(polynomial(1, -1))), 10);
        }
    }

    @Nested
    class Unsupported {

        @Test
        void trigonometric() {
            assertThrows(UnsupportedOperationException.class, () -> solve(sine(), constant(0.5)));
        }

        @Test
        void exponential() {
            final ExponentialFunction twoToTheX = ExponentialFunction.builder()
                    .funcName("e").varName("x").base(2).exponent(polynomial(1, 0)).build();
            assertThrows(UnsupportedOperationException.class, () -> solve(twoToTheX, constant(8)));
        }

        @Test
        void productWithANonPolynomialFactor() {
            assertThrows(UnsupportedOperationException.class, () -> solve(product(polynomial(1, 0), sine()), constant(0)));
        }

        @Test
        void logEqualToANonConstant() {
            // ln x = x: LogEquation does not solve it
            assertThrows(UnsupportedOperationException.class, () -> solve(ln(polynomial(1, 0)), polynomial(1, 0)));
        }
    }
}
