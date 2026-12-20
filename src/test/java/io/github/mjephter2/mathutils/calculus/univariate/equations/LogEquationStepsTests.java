package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.log.NaturalLogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import io.github.mjephter2.mathutils.steps.Explanations;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link LogEquation#solveWithSteps()}.
 */
class LogEquationStepsTests {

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

    private static LogFunction log(final double base, final UnivariateFunction body) {
        return LogFunction.builder().funcName("l").varName("x").base(base).body(body).build();
    }

    private static NaturalLogFunction ln(final UnivariateFunction body) {
        return new NaturalLogFunction("l", "x", body);
    }

    private static LogEquation equation(final LogFunction left, final UnivariateFunction right) {
        return LogEquation.builder().leftSide(left).rightSide(right).build();
    }

    private static List<Step> steps(final LogFunction left, final UnivariateFunction right) {
        return equation(left, right).solveWithSteps().steps();
    }

    /** Values in the order given: name, value, name, value, ... */
    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }

    @Test
    void aLogarithmEqualToAConstantIsUndone() {
        // log_2(x + 1) = 3
        assertEquals(List.of(
                Step.of("logEquation.undoLog", "x + 1 = 2^{3} = 8", values("base", "2", "exponent", "3", "power", "8")),
                new Step("logEquation.solveBodies", "x \\in \\{7\\}", Map.of(),
                        new QuadraticEquation(polynomial(1, 1), polynomial(8)).solveWithSteps().steps()),
                Step.of("logEquation.checkKept", "x = 7: \\quad \\log_{2}\\left(8\\right) = 3",
                        values("variable", "x", "candidate", "7", "check", "log₂(8) = 3")),
                Step.of("logEquation.solutions", "x \\in \\{7\\}")),
                steps(log(2, polynomial(1, 1)), constant(3)));
    }

    @Test
    void aNaturalLogarithmHasBaseE() {
        // ln(x) = 0
        final List<Step> steps = new NaturalLogEquation(ln(polynomial(1, 0)), constant(0)).solveWithSteps().steps();
        assertEquals(Step.of("logEquation.undoLog", "x = e^{0} = 1", values("base", "e", "exponent", "0", "power", "1")),
                steps.get(0));
        assertEquals(Step.of("logEquation.solutions", "x \\in \\{1\\}"), steps.get(steps.size() - 1));
    }

    @Test
    void twoLogarithmsOfTheSameBaseCompareTheirBodies() {
        // ln(x²) = ln(2 - x)
        final List<Step> steps = steps(ln(polynomial(1, 0, 0)), ln(polynomial(-1, 2)));
        assertEquals(Step.of("logEquation.equalBodies", "x^{2} = -x + 2"), steps.get(0));
        assertEquals("x \\in \\{-2, 1\\}", steps.get(1).latex());
        assertEquals(Step.of("logEquation.checkKept", "x = -2: \\quad \\ln\\left(4\\right) = \\ln\\left(4\\right)",
                        values("variable", "x", "candidate", "-2", "check", "ln(4) = ln(4)")),
                steps.get(2));
        assertEquals(Step.of("logEquation.checkKept", "x = 1: \\quad \\ln\\left(1\\right) = \\ln\\left(1\\right)",
                        values("variable", "x", "candidate", "1", "check", "ln(1) = ln(1)")),
                steps.get(3));
        assertEquals(Step.of("logEquation.solutions", "x \\in \\{-2, 1\\}"), steps.get(4));
    }

    @Test
    void aCandidateOutsideTheDomainIsRejected() {
        // ln(x - 5) = ln(2x - 7): the candidate 2 makes x - 5 negative
        final List<Step> steps = steps(ln(polynomial(1, -5)), ln(polynomial(2, -7)));
        assertEquals(Step.of("logEquation.checkUndefined", "x = 2: \\quad -3 \\le 0",
                values("variable", "x", "candidate", "2", "body", "-3")), steps.get(2));
        assertEquals(Step.of("logEquation.solutions", "x \\in \\varnothing"), steps.get(3));
    }

    @Test
    void anIdentityHoldsWhereTheLogarithmIsDefined() {
        // ln(x) = ln(x)
        assertEquals(List.of(
                Step.of("logEquation.equalBodies", "x = x"),
                Step.of("logEquation.identity", "x > 0"),
                Step.of("logEquation.solutions", "x \\in (0, \\infty)")),
                steps(ln(polynomial(1, 0)), ln(polynomial(1, 0))));
    }

    @Test
    void anEquationWithoutCandidatesLeavesNothingToCheck() {
        // log_10(x² + 2) = 0 gives x² + 2 = 1
        final List<Step> steps = steps(log(10, polynomial(1, 0, 2)), constant(0));
        assertEquals(List.of("logEquation.undoLog", "logEquation.solveBodies", "logEquation.solutions"),
                steps.stream().map(Step::rule).toList());
        assertEquals("x \\in \\varnothing", steps.get(2).latex());
    }

    @Test
    void anEquationAboveDegreeTwoHasNoSubsteps() {
        // log_2(x³ + x) = 1 gives x³ + x = 2, whose root 1 is found exactly but with no steps
        final List<Step> steps = steps(log(2, polynomial(1, 0, 1, 0)), constant(1));
        assertEquals(Step.of("logEquation.solveBodies", "x \\in \\{1\\}"), steps.get(1));
    }

    @Test
    void anEquationAboveDegreeTwoWithADecimalRootIsCheckedWithRoundedValues() {
        // ln(x³ + x) = 1 gives x³ + x = e, whose root is only known as a decimal
        final List<Step> steps = steps(ln(polynomial(1, 0, 1, 0)), constant(1));
        assertEquals(List.of(), steps.get(1).substeps());
        assertEquals("logEquation.checkKept", steps.get(2).rule());
        assertEquals("about 1.1595", steps.get(2).values().get("candidate"));
        // ln(πx³) = ln(πx) gives πx³ = πx, with decimal candidates -1, 0 and 1
        final List<String> rules = steps(ln(polynomial(Math.PI, 0, 0, 0)), ln(polynomial(Math.PI, 0))).stream()
                .map(Step::rule).toList();
        assertEquals(List.of("logEquation.equalBodies", "logEquation.solveBodies", "logEquation.checkUndefined",
                "logEquation.checkUndefined", "logEquation.checkKept", "logEquation.solutions"), rules);
    }

    @Test
    void aCubeIsSolvedByTakingItsCubeRoot() {
        // log_2(x³) = 3 gives x³ = 8
        final List<Step> steps = steps(log(2, polynomial(1, 0, 0, 0)), constant(3));
        assertEquals(new Step("logEquation.solveBodies", "x \\in \\{2\\}", Map.of(),
                List.of(Step.of("power.oddRoot", "x = 2", Map.of("root", "cube root")))), steps.get(1));
        assertEquals(Step.of("logEquation.solutions", "x \\in \\{2\\}"), steps.get(3));
    }

    @Test
    void anEquationSolveRejectsIsRejectedTheSameWay() {
        assertThrows(UnsupportedOperationException.class,
                () -> equation(log(2, polynomial(1, 0)), log(3, polynomial(1, 0))).solveWithSteps());
    }

    @Test
    void manyEquationsGiveTheSameSolutionAsSolve() {
        for (int c = -2_000; c <= 2_000; c++) {
            final LogEquation equation = equation(log(2, polynomial(1, c)), constant(3));
            final Solution<EquationSolution> solution = equation.solveWithSteps();
            assertEquals(equation.solve(), solution.result());
            assertEquals("logEquation.solutions", solution.steps().get(solution.steps().size() - 1).rule());
        }
    }

    @Test
    void aHighDegreeBodyIsSolved() {
        final double[] coefficients = new double[301];
        coefficients[0] = 1;
        coefficients[300] = 1;
        // log_2(x^300 + 1) = 1 gives x^300 + 1 = 2, with candidates -1 and 1
        final List<Step> steps = steps(log(2, polynomial(coefficients)), constant(1));
        assertEquals(Step.of("logEquation.solutions", "x \\in \\{-1, 1\\}"), steps.get(steps.size() - 1));
    }

    @Test
    void theChecksNameTheEquationsOwnVariable() {
        // ln(t - 5) = ln(2t - 7): the only candidate, t = 2, is outside the domain
        final PolynomialFunction left = new PolynomialFunction(
                List.of(new PolynomialTerm(1, "t", 1), new PolynomialTerm(-5, "t", 0)), "p", "t");
        final PolynomialFunction right = new PolynomialFunction(
                List.of(new PolynomialTerm(2, "t", 1), new PolynomialTerm(-7, "t", 0)), "q", "t");
        final List<Step> steps = equation(new NaturalLogFunction("l", "t", left),
                new NaturalLogFunction("m", "t", right)).solveWithSteps().steps();
        final Step check = steps.get(steps.size() - 2);
        assertEquals("logEquation.checkUndefined", check.rule());
        assertEquals("t", check.values().get("variable"));
        assertEquals("Check t = 2: the expression inside the logarithm is -3, which is not positive, "
                + "so the logarithm is undefined and it is not a solution.", Explanations.of(check));
    }

    @Test
    void aLogarithmOfAWholeNumberOnTheRightGivesWholeNumberRoots() {
        // ln(x^2) = ln(4), with ln(4) read as the number 1.3862943611198906
        final Solution<EquationSolution> solution = equation(ln(polynomial(1, 0, 0)), constant(Math.log(4)))
                .solveWithSteps();
        assertEquals(List.of(-2.0, 2.0), List.copyOf(solution.result().roots().keySet()));
        assertEquals("4", solution.steps().get(0).values().get("power"));
    }

    @Test
    void aParsedLogarithmOfAWholeNumberGivesWholeNumberRoots() {
        assertEquals(List.of(-2.0, 2.0),
                List.copyOf(Functions.parseEquation("ln(x^2) = ln(4)").solve().roots().keySet()));
    }

    @Test
    void everyWholeNumberUpTo10000IsFoundExactlyInBases2AndEAnd10() {
        for (int n = 1; n <= 10_000; n++) {
            assertEquals(Map.of((double) n, 1), equation(ln(polynomial(1, 0)), constant(Math.log(n))).solve().roots(),
                    "ln, n = " + n);
            for (final double base : new double[] {2, 10}) {
                final double exponent = Math.log(n) / Math.log(base);
                assertEquals(Map.of((double) n, 1),
                        equation(log(base, polynomial(1, 0)), constant(exponent)).solve().roots(),
                        "base " + base + ", n = " + n);
            }
        }
    }

    @Test
    void aFirstPowerIsWrittenAsTheBaseItself() {
        // ln(x) = 1, log_2(x + 1) = 1 and log_2.5(x) = 1
        assertEquals(Step.of("logEquation.undoLog", "x = e \\approx 2.7183",
                values("base", "e", "exponent", "1", "power", "about 2.7183")),
                equation(ln(polynomial(1, 0)), constant(1)).solveWithSteps().steps().get(0));
        assertEquals(Step.of("logEquation.undoLog", "x + 1 = 2", values("base", "2", "exponent", "1", "power", "2")),
                steps(log(2, polynomial(1, 1)), constant(1)).get(0));
        assertEquals("x = 2.5", steps(log(2.5, polynomial(1, 0)), constant(1)).get(0).latex());
    }

    @Test
    void aPowerThatIsNotAWholeNumberIsKeptAsItIs() {
        // ln(x) = 1 and log_2(x) = 0.5
        assertEquals(Map.of(Math.E, 1), equation(ln(polynomial(1, 0)), constant(1)).solve().roots());
        assertEquals(Map.of(Math.sqrt(2), 1), equation(log(2, polynomial(1, 0)), constant(0.5)).solve().roots());
    }

    @Test
    void aFoldedLogarithmOfAWholeNumberIsWrittenAsALogarithm() {
        // ln(x^2) = ln(4), with ln(4) read as the number 1.3862943611198906
        final Step undo = steps(ln(polynomial(1, 0, 0)), constant(Math.log(4))).get(0);
        assertEquals(Step.of("logEquation.undoLog", "x^{2} = e^{\\ln 4} = 4",
                values("base", "e", "exponent", "ln(4)", "power", "4")), undo);
        assertEquals("Undo the logarithm: log base e of the expression equals ln(4) exactly when the expression "
                + "equals e to the power ln(4), which is 4.", Explanations.of(undo));
    }

    @Test
    void eachBaseWritesItsOwnLogarithm() {
        final Step ten = steps(log(10, polynomial(1, 0)), constant(Math.log(5) / Math.log(10))).get(0);
        assertEquals("log(5)", ten.values().get("exponent"));
        assertEquals("x = 10^{\\log 5} = 5", ten.latex());
        final Step two = steps(log(2, polynomial(1, 0)), constant(Math.log(5) / Math.log(2))).get(0);
        assertEquals("log\u2082(5)", two.values().get("exponent"));
        assertEquals("x = 2^{\\log_{2} 5} = 5", two.latex());
        final Step twelve = steps(log(12, polynomial(1, 0)), constant(Math.log(5) / Math.log(12))).get(0);
        assertEquals("log\u2081\u2082(5)", twelve.values().get("exponent"));
        final Step fraction = steps(log(2.5, polynomial(1, 0)), constant(Math.log(5) / Math.log(2.5))).get(0);
        assertEquals("log_2.5(5)", fraction.values().get("exponent"));
    }

    @Test
    void aWholeOrUnmatchedExponentIsWrittenAsANumber() {
        // log(x - 1) = 2 and ln(x) = 0.5
        assertEquals("2", steps(log(10, polynomial(1, -1)), constant(2)).get(0).values().get("exponent"));
        assertEquals("0.5", steps(ln(polynomial(1, 0)), constant(0.5)).get(0).values().get("exponent"));
    }

    @Test
    void theLogarithmOfEveryWholeNumberUpTo10000IsWrittenBack() {
        for (int n = 2; n <= 10_000; n++) {
            final Step undo = steps(ln(polynomial(1, 0)), constant(Math.log(n))).get(0);
            assertEquals("ln(" + n + ")", undo.values().get("exponent"), "n = " + n);
            assertEquals(String.valueOf(n), undo.values().get("power"), "n = " + n);
        }
    }
}
