package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.LinearInequality;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.github.mjephter2.mathutils.calculus.univariate.equations.LinearEquationStepsTests.polynomial;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that a coefficient only known approximately, such as π or e², is solved with doubles
 * rather than read as an exact fraction of its long decimal.
 */
class ApproximateCoefficientsTests {

    private static final double PI = Math.PI;

    @Test
    void aLinearEquationWithAnApproximateCoefficientHasNoExactRoot() {
        final EquationSolution solution = new LinearEquation(polynomial(PI, -1), polynomial(0)).solve();
        assertEquals(Map.of(1 / PI, 1), solution.roots());
        assertTrue(solution.exactRoots().isEmpty());
        assertEquals("{" + (1 / PI) + "}", solution.toString());
        assertTrue(new LinearEquation(polynomial(2, -PI), polynomial(0)).solve().exactRoots().isEmpty());
    }

    @Test
    void theLinearStepsShowTheDecimal() {
        assertEquals(List.of(
                Step.of("linear.addConstant", "3.141592653589793x = 1", Map.of("c", "1")),
                Step.of("linear.divide", "x = 0.3183098861837907", Map.of("a", "3.141592653589793"))),
                new LinearEquation(polynomial(PI, -1), polynomial(0)).solveWithSteps().steps());
        assertEquals(List.of(Step.of("linear.divide", "x = 0", Map.of("a", "3.141592653589793"))),
                new LinearEquation(polynomial(PI, 0), polynomial(0)).solveWithSteps().steps());
    }

    @Test
    void aQuadraticWithAnApproximateCoefficientIsSolvedWithDoubles() {
        final EquationSolution two = new QuadraticEquation(polynomial(1, 0, -PI), polynomial(0)).solve();
        assertEquals(Map.of(-Math.sqrt(PI), 1, Math.sqrt(PI), 1), two.roots());
        assertTrue(two.exactRoots().isEmpty());
        assertEquals(Map.of(0.0, 2), new QuadraticEquation(polynomial(PI, 0, 0), polynomial(0)).solve().roots());
        assertEquals(EquationSolution.none(), new QuadraticEquation(polynomial(1, 0, PI), polynomial(0)).solve());
        assertTrue(new QuadraticEquation(polynomial(1, PI, 0), polynomial(0)).solve().exactRoots().isEmpty());
    }

    @Test
    void theQuadraticStepsShowDecimals() {
        final List<Step> two = new QuadraticEquation(polynomial(1, 0, -PI), polynomial(0)).solveWithSteps().steps();
        assertEquals(List.of(
                Step.of("quadratic.coefficients", "x^{2} - 3.141592653589793 = 0",
                        values("a", "1", "b", "0", "c", "-3.141592653589793")),
                Step.of("quadratic.discriminant", "\\Delta = b^{2} - 4ac = 0^{2} - 4 \\cdot 1 \\cdot \\left(-3.141592653589793"
                        + "\\right) = 12.566370614359172", values("Δ", "12.566370614359172")),
                Step.of("quadratic.formula",
                        "x = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{0 \\pm \\sqrt{12.566370614359172}}{2}"),
                Step.of("quadratic.roots", "x = -1.7724538509055159 \\text{ or } x = 1.7724538509055159",
                        values("x₁", "-1.7724538509055159", "x₂", "1.7724538509055159"))), two);
        final List<Step> doubleRoot = new QuadraticEquation(polynomial(PI, 0, 0), polynomial(0)).solveWithSteps().steps();
        assertEquals(Step.of("quadratic.doubleRoot", "x = \\frac{-b}{2a} = \\frac{0}{6.283185307179586} = 0"),
                doubleRoot.get(2));
        final List<Step> none = new QuadraticEquation(polynomial(1, 0, PI), polynomial(0)).solveWithSteps().steps();
        assertEquals("quadratic.noRealRoots", none.get(2).rule());
    }

    @Test
    void anInequalityWithAnApproximateCoefficientHasNoExactBounds() {
        for (final LinearInequality inequality : List.of(
                new LinearInequality(InequalityType.LESS_THAN, polynomial(PI, 0), polynomial(1)),
                new LinearInequality(InequalityType.LESS_THAN, polynomial(1, 0), polynomial(PI, 1)),
                new LinearInequality(InequalityType.LESS_THAN, polynomial(1, PI), polynomial(1)),
                new LinearInequality(InequalityType.LESS_THAN, polynomial(1, 0), polynomial(PI)))) {
            assertTrue(inequality.exactValues().isEmpty());
        }
        final LinearInequality inequality = new LinearInequality(InequalityType.LESS_THAN, polynomial(PI, 0), polynomial(1));
        assertEquals("(-∞, " + (1 / PI) + ")", inequality.solve().toString(inequality.exactValues()));
        assertTrue(new PolynomialInequality(InequalityType.LESS_THAN, polynomial(1, 0, -PI), polynomial(0))
                .exactValues().isEmpty());
    }

    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }
}
