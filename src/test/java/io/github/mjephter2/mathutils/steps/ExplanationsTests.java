package io.github.mjephter2.mathutils.steps;

import io.github.mjephter2.mathutils.calculus.univariate.equations.SquareRootEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.LinearInequality;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.NumberStrings;
import io.github.mjephter2.mathutils.differential.DifferentialEquation;
import io.github.mjephter2.mathutils.differential.DifferentialSystem;
import io.github.mjephter2.mathutils.differential.InitialConditions;
import io.github.mjephter2.mathutils.differential.LaplaceTransform;
import io.github.mjephter2.mathutils.differential.SystemConditions;
import io.github.mjephter2.mathutils.linalg.Matrix;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.SetExpressions;
import io.github.mjephter2.mathutils.sets.EquivalenceRelation;
import io.github.mjephter2.mathutils.sets.FiniteRelation;
import io.github.mjephter2.mathutils.sets.FiniteSet;
import io.github.mjephter2.mathutils.statistics.BinomialDistribution;
import io.github.mjephter2.mathutils.statistics.ChiSquaredDistribution;
import io.github.mjephter2.mathutils.statistics.ContinuousDistribution;
import io.github.mjephter2.mathutils.statistics.DataSet;
import io.github.mjephter2.mathutils.statistics.DiscreteDistribution;
import io.github.mjephter2.mathutils.statistics.ExponentialDistribution;
import io.github.mjephter2.mathutils.statistics.GeometricDistribution;
import io.github.mjephter2.mathutils.statistics.HypothesisTest;
import io.github.mjephter2.mathutils.statistics.NormalDistribution;
import io.github.mjephter2.mathutils.statistics.PairedData;
import io.github.mjephter2.mathutils.statistics.PoissonDistribution;
import io.github.mjephter2.mathutils.statistics.RegressionLine;
import io.github.mjephter2.mathutils.statistics.StudentTDistribution;
import io.github.mjephter2.mathutils.statistics.UniformDistribution;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import io.github.mjephter2.mathutils.parser.Functions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExplanationsTests {

    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static SquareRootFunction sqrt(final PolynomialFunction body) {
        return new SquareRootFunction("r", "x", body);
    }

    private static LogFunction log(final PolynomialFunction body) {
        return LogFunction.builder().funcName("l").varName("x").base(2).body(body).build();
    }

    /** Every step of a set of equations and inequalities that between them use every rule. */
    private static List<Step> stepsOfEveryRule() {
        final List<Step> steps = new ArrayList<>();
        final PolynomialFunction zero = polynomial(0);
        for (final double[] left : List.of(new double[]{3, 1}, new double[]{1, 0}, new double[]{5},
                new double[]{0})) {
            steps.addAll(new LinearEquation(polynomial(left), zero).solveWithSteps().steps());
        }
        steps.addAll(new LinearEquation(polynomial(3, 1), polynomial(1, 5)).solveWithSteps().steps());
        for (final double[] left : List.of(new double[]{2, 3, -2}, new double[]{1, -2, 1}, new double[]{1, 0, 1})) {
            steps.addAll(new QuadraticEquation(polynomial(left), zero).solveWithSteps().steps());
        }
        for (final double[] left : List.of(new double[]{1, 0, 1}, new double[]{0})) {
            steps.addAll(new QuadraticEquation(polynomial(left), zero).solveComplexWithSteps().steps());
        }
        for (final InequalityType type : List.of(InequalityType.LESS_THAN, InequalityType.GREATER_THAN)) {
            for (final double[] left : List.of(new double[]{2, 1}, new double[]{-2, 1}, new double[]{1, 0},
                    new double[]{0, 1})) {
                steps.addAll(new LinearInequality(type, polynomial(left), polynomial(3)).solveWithSteps().steps());
            }
            for (final double[] left : List.of(new double[]{1, 0, -4}, new double[]{1, 0, 1})) {
                steps.addAll(new PolynomialInequality(type, polynomial(left), polynomial(0)).solveWithSteps().steps());
            }
        }
        steps.addAll(new PolynomialInequality(InequalityType.LESS_THAN_OR_EQUAL_TO, polynomial(1, 0, 0), polynomial(4))
                .solveWithSteps().steps());
        for (final PolynomialFunction right : List.of(polynomial(1, 0), polynomial(1, 0, 0))) {
            steps.addAll(SquareRootEquation.builder().leftSide(sqrt(polynomial(1, 2))).rightSide(right).build()
                    .solveWithSteps().steps());
        }
        steps.addAll(SquareRootEquation.builder().leftSide(sqrt(polynomial(1, -5))).rightSide(sqrt(polynomial(-1, 1)))
                .build().solveWithSteps().steps());
        steps.addAll(SquareRootEquation.builder().leftSide(sqrt(polynomial(1, 0, 0))).rightSide(polynomial(1, 0))
                .build().solveWithSteps().steps());
        steps.addAll(LogEquation.builder().leftSide(log(polynomial(1, 1)))
                .rightSide(ConstantFunction.builder().funcName("c").value(3).build()).build().solveWithSteps().steps());
        for (final PolynomialFunction right : List.of(polynomial(2, -7), polynomial(1, -5))) {
            steps.addAll(LogEquation.builder().leftSide(log(polynomial(1, -5))).rightSide(log(right)).build()
                    .solveWithSteps().steps());
        }
        steps.addAll(Functions.solveEquationWithSteps("(x - 1)(x + 3) = 0")
                .steps());
        steps.addAll(Functions.solveEquationWithSteps("1/x - 2 = 0").steps());
        steps.addAll(Functions.solveEquationWithSteps("(x^2 - 1)/(x - 1) = 2").steps());
        steps.addAll(Functions.solveEquationWithSteps("2/x + 3/(x + 1) = 1").steps());
        steps.addAll(Functions.solveEquationWithSteps("(x - 2)*sqrt(x) = 0").steps());
        steps.addAll(Functions.solveEquationWithSteps("2^x = 8").steps());
        steps.addAll(Functions.solveEquationWithSteps("exp(-x) - x*exp(-x) = 0").steps());
        steps.addAll(Functions.solveEquationWithSteps("sqrt(x) + (x - 1)*(1/(x - 1)) = 2").steps());
        steps.addAll(Functions.solveEquationWithSteps("x^2 + 0*ln(x) = 4").steps());
        // Odd and even roots, and a raised equation that holds for every x
        steps.addAll(Functions.solveEquationWithSteps("x^(1/3) = 2").steps());
        steps.addAll(Functions.solveEquationWithSteps("x^(1/4) = x").steps());
        steps.addAll(Functions.solveEquationWithSteps("(x^4)^(1/4) = x").steps());
        // A power of x times an even root, raised and checked against the original
        steps.addAll(Functions.solveEquationWithSteps("x sqrt(x) = 2").steps());
        // Sin, cos and tan equal to a number, out of range and with a linear angle
        for (final String trigonometric : List.of("sin(x) = 1/2", "cos(x) = 2", "cos(2x) = -1/2")) {
            steps.addAll(Functions.solveEquationWithSteps(trigonometric).steps());
        }
        // A polynomial in a logarithm
        steps.addAll(Functions.solveEquationWithSteps("ln(x)^2 - 3ln(x) + 2 = 0").steps());
        for (final String absolute : List.of("abs(x - 3) = 2", "abs(x) = -1", "abs(x^2 - 4) = 0")) {
            steps.addAll(Functions.solveEquationWithSteps(absolute).steps());
        }
        // Taking a root is a substep of solving the logarithm's body
        steps.addAll(Functions.solveEquationWithSteps("ln(x^2) = 1").steps().get(1).substeps());
        steps.addAll(Functions.solveEquationWithSteps("ln(x^3) = 2").steps().get(1).substeps());
        // Euclid's algorithm, with signs, a 0, one number and several numbers ending at gcd 1
        steps.addAll(NumberStrings.gcdWithSteps("-1071", "462").steps());
        steps.addAll(NumberStrings.gcdWithSteps("0", "5").steps());
        steps.addAll(NumberStrings.gcdWithSteps("15").steps());
        steps.addAll(NumberStrings.gcdWithSteps("9", "4", "100").steps());
        // Row reduction with a column without a pivot, a swap, a scaling, a subtraction and an addition,
        // whose row operations are substeps of the pivot steps
        final double[][] full = {{1, 2, 3, 4}, {5, 6, 7, 8}, {9, 1, 2, 3}, {4, 5, 6, 7}};
        for (int size = 1; size <= 4; size++) {
            final double[][] rows = new double[size][];
            for (int i = 0; i < size; i++) {
                rows[i] = Arrays.copyOf(full[i], size);
            }
            for (final Step step : Matrix.of(rows).characteristicPolynomialWithSteps().steps()) {
                steps.add(step);
                steps.addAll(step.substeps());
            }
        }
        // Eigenvalues: 5 and 1 ± √2, the roots of λ³ = λ + 1, ±i twice, and a matrix too large to work out by hand
        for (final Matrix matrix : List.of(
                Matrix.of(new double[]{1, 2, 0}, new double[]{1, 1, 0}, new double[]{0, 0, 5}),
                Matrix.of(new double[]{0, 1, 0}, new double[]{0, 0, 1}, new double[]{1, 1, 0}),
                Matrix.of(new double[]{0, -1, 0, 0}, new double[]{1, 0, 0, 0}, new double[]{0, 0, 0, -1},
                        new double[]{0, 0, 1, 0}),
                Matrix.identity(30))) {
            steps.addAll(matrix.eigenvaluesWithSteps().steps());
        }
        // Diagonalization: with an exact inverse, with a decimal one, and with too few eigenvectors
        for (final Matrix matrix : List.of(
                Matrix.of(new double[]{3, 1}, new double[]{2, 2}),
                Matrix.of(new double[]{0, 1, 0}, new double[]{0, 0, 1}, new double[]{1, 1, 0}),
                Matrix.of(new double[]{3, 1}, new double[]{0, 3}))) {
            for (final Step step : matrix.diagonalizationWithSteps().steps()) {
                steps.add(step);
                steps.addAll(step.substeps());
            }
        }
        // Eigenvectors: one or two for an exact eigenvalue, and decimals for the roots of λ³ = λ + 1
        for (final Matrix matrix : List.of(
                Matrix.of(new double[]{2, 1, 1}, new double[]{1, 2, 1}, new double[]{1, 1, 2}),
                Matrix.of(new double[]{0, 1, 0}, new double[]{0, 0, 1}, new double[]{1, 1, 0}))) {
            for (final Step step : matrix.eigenspacesWithSteps().steps()) {
                steps.add(step);
                steps.addAll(step.substeps());
            }
        }
        for (final Step step : Matrix.of(new double[]{0, 0, 2, -4}, new double[]{0, 0, 0, 0},
                new double[]{0, 3, -1, 1}, new double[]{0, 6, 1, 2}).reducedRowEchelonFormWithSteps().steps()) {
            steps.add(step);
            steps.addAll(step.substeps());
        }
        // Set expressions: every operation, and a name alone
        steps.addAll(SetExpressions.evaluateWithSteps(
                "U = {1, 2, 3}; A = {1}; B = {2}; (A \u222a B - {3}) \u00d7 (A \u0394 B)' \u2229 P(A) \u222a A \u2229 B").steps());
        steps.addAll(SetExpressions.evaluateWithSteps("A = {1}; A").steps());
        for (final String conic : List.of("x^2 + y^2 - 4x + 6y = 3", "2x^2 + 2y^2 = 14", "9x^2 + 4y^2 - 18x + 16y = 11",
                "16x^2 - 9y^2 - 32x - 36y = 164", "x^2 + y^2 = 0", "x^2 = y^2", "x^2 + y^2 = -1",
                "y = 2x^2 - 12x + 19", "(x - 1)^2 = 0", "x^2 - 2x = 3", "x^2 - 2x = -3", "xy = 1", "x^2 + 2xy + y^2 = 0")) {
            steps.addAll(Functions.parseConic(conic).shapeWithSteps().steps());
        }
        // Data sets: an odd and an even count, with one mode, several modes, no mode and one different number
        for (final DataSet data : List.of(DataSet.of(1, 2, 2), DataSet.of(1, 1, 2, 2, 3, 4), DataSet.of(1, 2),
                DataSet.of(5))) {
            steps.addAll(data.meanWithSteps().steps());
            steps.addAll(data.medianWithSteps().steps());
            steps.addAll(data.modesWithSteps().steps());
            steps.addAll(data.rangeWithSteps().steps());
        }
        // The spread of a sample and a population, and quartiles with and without an outlier
        for (final DataSet data : List.of(DataSet.of(1, 2, 3, 4), DataSet.of(1, 2, 3, 4, 50))) {
            steps.addAll(data.populationStandardDeviationWithSteps().steps());
            steps.addAll(data.populationVarianceWithSteps().steps());
            steps.addAll(data.sampleVarianceWithSteps().steps());
            steps.addAll(data.interquartileRangeWithSteps().steps());
            steps.addAll(data.outliersWithSteps().steps());
        }
        steps.addAll(DataSet.of(1, 2, 3, 4, 5, 6, 7, 50).outliersWithSteps().steps());
        steps.addAll(new PairedData(DataSet.of(1, 2, 3), DataSet.of(1, 3, 2)).correlationWithSteps().steps());
        steps.addAll(new PairedData(DataSet.of(1, 2, 3), DataSet.of(1, 3, 2)).regressionLineWithSteps().steps());
        for (final HypothesisTest.Alternative alternative : HypothesisTest.Alternative.values()) {
            final PairedData pairs = new PairedData(DataSet.of(1, 2, 3), DataSet.of(1, 3, 2));
            addAll(steps, HypothesisTest.ofMeansWithSteps(pairs.x(), pairs.y(), alternative).steps());
            addAll(steps, HypothesisTest.ofCorrelationWithSteps(pairs, alternative).steps());
            addAll(steps, HypothesisTest.ofProportionWithSteps(1, 3, ExactNumber.fraction(1, 2), alternative).steps());
            addAll(steps, HypothesisTest.ofChangeWithSteps(pairs, alternative).steps());
            addAll(steps, HypothesisTest.ofMeanWithSteps(pairs.x(), ExactNumber.ONE, alternative).steps());
            addAll(steps, HypothesisTest.ofMeanWithSteps(pairs.x(), ExactNumber.ONE, ExactNumber.ONE, alternative)
                    .steps());
        }
        addAll(steps, HypothesisTest.ofCountsWithSteps(new long[] {1, 2}).steps());
        addAll(steps, HypothesisTest.ofTableWithSteps(new long[][] {{1, 2}, {3, 4}}).steps());
        steps.addAll(new RegressionLine(ExactNumber.ONE, ExactNumber.ONE).predictWithSteps(ExactNumber.ZERO).steps());
        // Counts: single values, sums, long sums, complements, and ranges that never or always hold
        final DiscreteDistribution rolls = new GeometricDistribution(0.5);
        for (final Solution<ExactValue> solution : List.of(
                new BinomialDistribution(40, 0.5).probabilityBetweenWithSteps(2, 3),
                new BinomialDistribution(40, 0.5).probabilityBetweenWithSteps(2, 30),
                new BinomialDistribution(40, 1).probabilityWithSteps(40),
                new BinomialDistribution(40, 1).probabilityWithSteps(3),
                new PoissonDistribution(2).probabilityAtLeastWithSteps(1),
                rolls.probabilityWithSteps(1), rolls.probabilityWithSteps(2), rolls.probabilityAtLeastWithSteps(2),
                rolls.probabilityAtMostWithSteps(2), rolls.probabilityBetweenWithSteps(2, 3))) {
            addAll(steps, solution.steps());
        }
        // Measurements: ranges on one side and between two ends, inside and beyond where X can be, and quantiles
        for (final ContinuousDistribution distribution : List.of(new UniformDistribution(0, 10),
                new ExponentialDistribution(4), new NormalDistribution(100, 15), new StudentTDistribution(4),
                new ChiSquaredDistribution(3))) {
            steps.addAll(distribution.probabilityAtMostWithSteps(-1).steps());
            steps.addAll(distribution.probabilityAtLeastWithSteps(-1).steps());
            steps.addAll(distribution.probabilityBetweenWithSteps(-1, 2).steps());
            steps.addAll(distribution.probabilityBetweenWithSteps(1, 2).steps());
            steps.addAll(distribution.probabilityAtLeastWithSteps(1).steps());
            steps.addAll(distribution.probabilityBetweenWithSteps(2, 1).steps());
            steps.addAll(distribution.probabilityBetweenWithSteps(2, 2).steps());
            steps.addAll(distribution.quantileWithSteps(0.9).steps());
            steps.addAll(distribution.quantileWithSteps(1).steps());
        }
        for (final String equation : List.of("y'' = 3y' - 2y + x + e^x", "y'' - 2y' + y = 0", "y'''' + 2y'' + y = 0",
                "y' = x^9", "y'' + y = 0")) {
            for (final Step step : DifferentialEquation.parse(equation).solveWithSteps().steps()) {
                steps.add(step);
                steps.addAll(step.substeps());
            }
        }
        steps.addAll(DifferentialEquation.parse("y'' + y = 0")
                .solveWithSteps(InitialConditions.parse("y(1) = 1, y'(1) = 2")).steps());
        steps.addAll(DifferentialEquation.parse("x*y' + 2y = x^2").solveWithSteps(InitialConditions.parse("y(1) = 0"))
                .steps());
        for (final String start : List.of("y(0) = 1", "y(0) = 0")) {
            steps.addAll(DifferentialEquation.parse("y' = x*y*(2 - y)").solveWithSteps(InitialConditions.parse(start))
                    .steps());
        }
        steps.addAll(DifferentialEquation.parse("y'' + 2y' + 5y = 0")
                .solveWithSteps(InitialConditions.parse("y(0) = 1, y'(0) = 0")).steps());
        for (final String function : List.of("0", "sin(t)^2 + sin(t) + t^2", "e^t*(1 + t + cos(t) + sin(t))", "t*cos(t)")) {
            steps.addAll(LaplaceTransform.ofWithSteps(function).steps());
        }
        for (final String transform : List.of("0", "1/(s^2 + 3s + 2)", "1/(2s + 1)", "1/(s^7*(s + 1))", "1/s", "1/(s^2 + 1)",
                "1/(s^2 + 2s + 2)", "1/(s^2 + 1)^2", "1/((s^2 - 2)*(s^2 - 3))")) {
            steps.addAll(LaplaceTransform.inverseWithSteps(transform).steps());
        }
        for (final String inequality : List.of("(x - 1)/(x + 2) <= 0", "1/(x^2 + 1) > 0", "x/x > 1", "1/(x - x) > 0",
                "0*ln(x) + 1/x > 1")) {
            steps.addAll(Functions.parseInequality(inequality).solveWithSteps().steps());
        }
        steps.addAll(DifferentialEquation.parse("y'' + y = 1")
                .solveWithLaplaceTransform(InitialConditions.parse("y(0) = 1, y'(0) = 0")).steps());
        steps.addAll(DifferentialSystem.parse("x' = x + 2y + 1, y' = 3x + 2y")
                .solveWithSteps(SystemConditions.parse("x(1) = 1, y(1) = 0")).steps());
        for (final String system : List.of("x' = 2x + y, y' = 2y", "x' = x, y' = y", "x' = -y, y' = x",
                "x' = y, y' = -x, z' = u, u' = x - z")) {
            steps.addAll(DifferentialSystem.parse(system).solveWithSteps().steps());
        }
        steps.addAll(DifferentialEquation.parse("y'' - 2y = 0")
                .solveWithSteps(InitialConditions.parse("y(0) = 1, y'(0) = sqrt(3)")).steps());
        // Every relation on {1, 2, 3}, which between them have and lack every property
        final FiniteSet<Integer> three = FiniteSet.of(1, 2, 3);
        three.cartesianProduct(three).subsets().forEach(pairs -> {
            final FiniteRelation<Integer, Integer> relation = FiniteRelation.of(three, three, pairs);
            steps.addAll(relation.isEquivalenceWithSteps().steps());
            steps.addAll(relation.isTotalOrderWithSteps().steps());
            steps.addAll(relation.isIrreflexiveWithSteps().steps());
            steps.addAll(relation.isBijectionWithSteps().steps());
            steps.addAll(relation.isSurjectiveWithSteps().steps());
            steps.addAll(relation.andThenWithSteps(relation).steps());
            steps.addAll(relation.transitiveClosureWithSteps().steps());
        });
        steps.addAll(EquivalenceRelation.by(three, x -> x % 2).classesWithSteps().steps());
        return steps;
    }

    /** Adds steps with their substeps at every depth. */
    private static void addAll(final List<Step> all, final List<Step> steps) {
        for (final Step step : steps) {
            all.add(step);
            addAll(all, step.substeps());
        }
    }

    @Test
    void valuesArePutIn() {
        assertEquals("Divide both sides by the coefficient 2.",
                Explanations.of(Step.of("linear.divide", "x = 2", Map.of("a", "2"))));
        final Map<String, String> values = new LinkedHashMap<>();
        values.put("a", "2");
        values.put("b", "3");
        values.put("c", "-2");
        assertEquals("Read the coefficients of ax² + bx + c = 0: a = 2, b = 3 and c = -2.",
                Explanations.of(Step.of("quadratic.coefficients", "", values)));
    }

    @Test
    void aNegativeConstantIsAddedToBothSides() {
        final List<Step> steps = new LinearEquation(polynomial(2, -6), polynomial(0)).solveWithSteps().steps();
        assertEquals("Add 6 to both sides, leaving only the variable term on the left.", Explanations.of(steps.get(0)));
        assertEquals("Subtract the constant 6 from both sides, leaving only the variable term on the left.",
                Explanations.of(new LinearEquation(polynomial(2, 6), polynomial(0)).solveWithSteps().steps().get(0)));
    }

    @Test
    void valuesWithUnicodeNames() {
        assertEquals("The two solutions, from smallest to largest, are -2 and 0.5.",
                Explanations.of(Step.of("quadratic.roots", "", Map.of("x₁", "-2", "x₂", "0.5"))));
    }

    @Test
    void valuesWithDollarSignsAndBackslashesAreKeptAsTheyAre() {
        assertEquals("Divide both sides by the coefficient $\\pi.",
                Explanations.of(Step.of("linear.divide", "", Map.of("a", "$\\pi"))));
    }

    @Test
    void wordingWithNoValues() {
        assertEquals("This is never true, so there is no solution.",
                Explanations.of(Step.of("equation.neverTrue", "x \\in \\varnothing")));
    }

    @Test
    void everyRuleTheSolversUseIsExplained() {
        final Set<String> used = new TreeSet<>();
        for (final Step step : stepsOfEveryRule()) {
            used.add(step.rule());
            // Explanations are plain text: every placeholder is filled and no LaTeX is left in them
            final String explanation = Explanations.of(step);
            // Set values are written with braces, such as {1, 2}, so only other rules are checked for them
            assertFalse(!step.rule().startsWith("sets.") && explanation.contains("{"), step.rule());
            assertFalse(explanation.contains("\\"), step.rule() + ": " + explanation);
        }
        assertEquals(new TreeSet<>(Explanations.rules()), used);
    }

    @Test
    void theMessageFileIsWrittenInAscii() throws IOException {
        try (InputStream in = Explanations.class.getResourceAsStream("explanations.properties")) {
            final byte[] bytes = in.readAllBytes();
            assertTrue(bytes.length > 0);
            for (final byte b : bytes) {
                assertTrue(b >= 0, "found a byte outside ASCII");
            }
        }
    }

    @Test
    void theRulesCannotBeChanged() {
        assertThrows(UnsupportedOperationException.class, () -> Explanations.rules().add("x"));
        assertTrue(Explanations.rules().contains("linear.divide"));
    }

    @Test
    void anUnknownRuleThrows() {
        assertThrows(IllegalArgumentException.class, () -> Explanations.of(Step.of("no.such.rule", "")));
    }

    @Test
    void aMissingValueThrows() {
        assertThrows(IllegalArgumentException.class, () -> Explanations.of(Step.of("linear.divide", "x = 2")));
    }

    @Test
    void aMissingStepThrows() {
        assertThrows(IllegalArgumentException.class, () -> Explanations.of(null));
    }
}
