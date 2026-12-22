package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.github.mjephter2.mathutils.calculus.univariate.equations.LinearEquationStepsTests.polynomial;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link QuadraticEquation#solveComplex()} and {@link QuadraticEquation#solveComplexWithSteps()}.
 */
class QuadraticComplexRootsTests {

    private static QuadraticEquation equation(final double... coefficientsHighToLow) {
        return new QuadraticEquation(polynomial(coefficientsHighToLow), polynomial(0));
    }

    private static String roots(final double... coefficientsHighToLow) {
        return equation(coefficientsHighToLow).solveComplex().toString();
    }

    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }

    // ---- roots ----

    @Test
    void aNegativeDiscriminantGivesAPairOfConjugates() {
        assertEquals("{-i, i}", roots(1, 0, 1));
        assertEquals("{-1 - 2i, -1 + 2i}", roots(1, 2, 5));
        assertEquals("{-1/2 - i√3/2, -1/2 + i√3/2}", roots(1, 1, 1));
        assertEquals("{-i√2, i√2}", roots(1, 0, 2));
        assertEquals("{1/3 - i√2/3, 1/3 + i√2/3}", roots(3, -2, 1));
    }

    @Test
    void aNegativeLeadingCoefficientKeepsTheOrder() {
        assertEquals("{-1 - 2i, -1 + 2i}", roots(-1, -2, -5));
        assertEquals("{-i, i}", roots(-2, 0, -2));
    }

    @Test
    void bothSidesCanHoldTerms() {
        assertEquals("{1 - i, 1 + i}",
                new QuadraticEquation(polynomial(1, 0, 3), polynomial(2, 1)).solveComplex().toString());
    }

    @Test
    void solvesAnEquationReadFromText() {
        final PolynomialFunction left = (PolynomialFunction) Functions.parseUnivariate("x^2");
        final PolynomialFunction right = (PolynomialFunction) Functions.parseUnivariate("2x - 2");
        final QuadraticEquation equation = new QuadraticEquation(left, right);
        assertEquals(EquationSolution.none(), equation.solve());
        assertEquals("{1 - i, 1 + i}", equation.solveComplex().toString());
    }

    @Test
    void realRootsStayAsTheyAre() {
        assertEquals("{-√2, √2}", roots(1, 0, -2));
        assertEquals("{3 (×2)}", roots(1, -6, 9));
        assertEquals("{1/3}", roots(0, 3, -1));
        assertTrue(equation(1, 0, -2).solveComplex().roots().keySet().stream().allMatch(ComplexNumber::isReal));
    }

    @Test
    void equationsWithoutTheVariable() {
        assertEquals(ComplexSolution.everyNumber(), equation(0).solveComplex());
        assertEquals(ComplexSolution.none(), equation(5).solveComplex());
    }

    @Test
    void approximateCoefficientsGiveDoubles() {
        final double root = Math.sqrt(Math.PI);
        final List<ComplexNumber> pair = List.copyOf(equation(1, 0, Math.PI).solveComplex().roots().keySet());
        assertEquals(0, pair.get(1).real());
        assertEquals(root, pair.get(1).imaginary(), 1e-12);
        assertEquals(pair.get(0), pair.get(1).conjugate());
        assertFalse(pair.get(1).isExact());
        final List<ComplexNumber> real = List.copyOf(equation(1, 0, -Math.PI).solveComplex().roots().keySet());
        assertEquals(-root, real.get(0).real(), 1e-12);
        assertTrue(real.get(0).isReal());
        assertFalse(real.get(0).isExact());
    }

    /**
     * Every equation with whole coefficients from -8 to 8 and a not 0: each root solves it, the
     * multiplicities add up to 2, and the roots multiply to c/a and add up to -b/a.
     */
    @Test
    void theRootsSolveTheEquation() {
        for (int a = -8; a <= 8; a++) {
            for (int b = -8; b <= 8 && a != 0; b++) {
                for (int c = -8; c <= 8; c++) {
                    final Map<ComplexNumber, Integer> roots = equation(a, b, c).solveComplex().roots();
                    ComplexNumber sum = ComplexNumber.ZERO;
                    ComplexNumber product = ComplexNumber.ONE;
                    int count = 0;
                    for (final Map.Entry<ComplexNumber, Integer> root : roots.entrySet()) {
                        final ComplexNumber z = root.getKey();
                        assertTrue(z.isExact());
                        final ComplexNumber value = ComplexNumber.of(a, 0).multiply(z).add(ComplexNumber.of(b, 0))
                                .multiply(z).add(ComplexNumber.of(c, 0));
                        assertEquals(ComplexNumber.ZERO, value);
                        for (int k = 0; k < root.getValue(); k++) {
                            sum = sum.add(z);
                            product = product.multiply(z);
                            count++;
                        }
                    }
                    assertEquals(2, count);
                    assertEquals(ComplexNumber.of(-b, 0).divide(ComplexNumber.of(a, 0)), sum);
                    assertEquals(ComplexNumber.of(c, 0).divide(ComplexNumber.of(a, 0)), product);
                }
            }
        }
    }

    // ---- steps ----

    @Test
    void stepsForAPairOfConjugates() {
        final Solution<ComplexSolution> solution = equation(1, 2, 5).solveComplexWithSteps();
        assertEquals(List.of(
                Step.of("quadratic.coefficients", "x^{2} + 2x + 5 = 0", values("a", "1", "b", "2", "c", "5")),
                Step.of("quadratic.discriminant", "\\Delta = b^{2} - 4ac = 2^{2} - 4 \\cdot 1 \\cdot 5 = -16",
                        values("Δ", "-16")),
                Step.of("quadratic.complexFormula",
                        "x = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{-2 \\pm \\sqrt{-16}}{2}"),
                Step.of("quadratic.imaginaryRoot", "\\sqrt{-16} = i\\sqrt{16} = 4i"),
                Step.of("quadratic.complexRoots", "x = -1 - 2i \\text{ or } x = -1 + 2i",
                        values("x₁", "-1 - 2i", "x₂", "-1 + 2i"))), solution.steps());
        assertEquals("{-1 - 2i, -1 + 2i}", solution.result().toString());
    }

    @Test
    void aRootThatIsAlreadySimpleIsWrittenOnce() {
        final List<Step> steps = equation(1, 1, 1).solveComplexWithSteps().steps();
        assertEquals(Step.of("quadratic.imaginaryRoot", "\\sqrt{-3} = i\\sqrt{3}"), steps.get(3));
        assertEquals("x = -\\frac{1}{2} - \\frac{i\\sqrt{3}}{2} \\text{ or } x = -\\frac{1}{2} + \\frac{i\\sqrt{3}}{2}",
                steps.get(4).latex());
    }

    @Test
    void stepsWithAFractionAsDiscriminant() {
        final List<Step> steps = equation(1, 0.5, 1).solveComplexWithSteps().steps();
        assertEquals("\\sqrt{-\\frac{15}{4}} = i\\sqrt{\\frac{15}{4}} = \\frac{i\\sqrt{15}}{2}", steps.get(3).latex());
    }

    @Test
    void stepsWithApproximateCoefficients() {
        final List<Step> steps = equation(1, 0, Math.PI).solveComplexWithSteps().steps();
        assertEquals(5, steps.size());
        assertTrue(steps.get(3).latex().startsWith("\\sqrt{-12.56637061435917"));
        assertTrue(steps.get(3).latex().endsWith("i"));
        assertEquals("quadratic.complexRoots", steps.get(4).rule());
    }

    @Test
    void stepsForRealRootsAreThoseOfTheRealSolver() {
        for (final double[] coefficients : List.of(new double[]{2, 3, -2}, new double[]{1, -2, 1},
                new double[]{3, -1}, new double[]{5})) {
            final QuadraticEquation equation = equation(coefficients);
            assertEquals(equation.solveWithSteps().steps(), equation.solveComplexWithSteps().steps());
        }
    }

    @Test
    void anEquationEveryNumberSolves() {
        final Solution<ComplexSolution> solution = equation(0).solveComplexWithSteps();
        assertEquals(List.of(Step.of("linear.noVariable", "0 = 0"),
                Step.of("equation.alwaysTrueComplex", "x \\in \\mathbb{C}")), solution.steps());
        assertTrue(solution.result().isEveryNumber());
    }
}
