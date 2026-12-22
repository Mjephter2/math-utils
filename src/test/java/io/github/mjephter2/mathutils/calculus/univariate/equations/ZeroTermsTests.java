package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.GeneralInequality;
import io.github.mjephter2.mathutils.internal.ZeroTerms;
import io.github.mjephter2.mathutils.parser.FormulaWriter;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that a part that is 0 wherever it is defined, such as 0/x or 0·ln(x), adds nothing to a
 * function's values but still leaves out the numbers where it is not defined.
 */
class ZeroTermsTests {

    private static final UnivariateFunction ZERO = new ConstantFunction("c", 0);

    private static Solution<EquationSolution> steps(final String text) {
        return Functions.parseEquation(text).solveWithSteps();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "0/x                  | (-∞, 0) ∪ (0, ∞)",
        "(x - x)/x            | (-∞, 0) ∪ (0, ∞)",
        "0/(x - 2) + x        | (-∞, 2) ∪ (2, ∞)",
        "0/(x^2 + 1)          | (-∞, ∞)",
        "0/(x - x)            | ∅",
        "1/(0/x)              | ∅",
        "0*(1/x)              | (-∞, 0) ∪ (0, ∞)",
        "(1/x)*0*(x - 1)      | (-∞, 0) ∪ (0, ∞)",
        "ln(x)*0              | (0, ∞)",
        "0*sqrt(x)            | [0, ∞)",
        "0*x                  | (-∞, ∞)",
        "0*exp(x)             | (-∞, ∞)",
        "(1/x)^0              | (-∞, 0) ∪ (0, ∞)",
        "ln(x)^0              | (0, ∞)",
        "x^0                  | (-∞, ∞)",
        "sin(x)^0             | (-∞, ∞)",
    })
    void parsedFunctionKeepsItsDomain(final String text, final String domain) {
        assertEquals(domain, Functions.parseUnivariate(text).getDomain().toString());
    }

    @ParameterizedTest
    @CsvSource({"0/x, 0", "0*ln(x), 0", "x + 0/x, 3", "ln(x)^0, 1", "2^(0/x), 1", "0*(1/sin(x)), 0"})
    void valuesWhereDefined(final String text, final double value) {
        assertEquals(value, Functions.parseUnivariate(text).evaluate(3));
    }

    @Test
    void zeroTimesAFunctionDefinedEverywhereIsAConstant() {
        assertInstanceOf(ConstantFunction.class, Functions.parseUnivariate("0*exp(x)"));
        assertInstanceOf(ConstantFunction.class, Functions.parseUnivariate("exp(x)*0"));
        assertInstanceOf(ConstantFunction.class, Functions.parseUnivariate("exp(x)^0"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        // fractions of polynomials
        "0/x = 0                      | (-∞, 0) ∪ (0, ∞)",
        "x*0/x = 0                    | (-∞, 0) ∪ (0, ∞)",
        "0/(x - 2) = 0                | (-∞, 2) ∪ (2, ∞)",
        "0/(x*(x - 1)) = 0/x          | (-∞, 0) ∪ (0, 1) ∪ (1, ∞)",
        "0/(x^2 + 1) = 0              | (-∞, ∞)",
        "0/(x - x) = 0                | ∅",
        "0/x = 1                      | ∅",
        "0/x = x                      | ∅",
        "x + 0/x = 0                  | ∅",
        "x + 0/x = 2                  | {2}",
        "(1/x)^0 = 1                  | (-∞, 0) ∪ (0, ∞)",
        // other functions
        "0*ln(x) = 0                  | (0, ∞)",
        "0 = 0*ln(x)                  | (0, ∞)",
        "0*ln(x) = 1                  | ∅",
        "0*sqrt(x) = 0                | [0, ∞)",
        "0*x*sqrt(x) = 0              | [0, ∞)",
        "0/ln(x) = 0                  | (0, 1) ∪ (1, ∞)",
        "0*ln(x) = 0*sqrt(x - 5)      | [5, ∞)",
        "ln(x)^0 = 1                  | (0, ∞)",
        "x^2 + 0*ln(x) = 4            | {2}",
        "x^2 = 4 + 0*ln(x)            | {2}",
        "0*ln(x) + 0*sqrt(x) + x = 3  | {3}",
        "ln(x) + 0*sqrt(x) = 1        | {e}",
        "2*ln(x) + 0*sqrt(x) = 2      | {e}",
        "ln(x) + 0*sqrt(x - 2) = 0    | ∅",
        "1/x + 0*ln(x) = 2            | {1/2}",
        "x + 1/x + 0*ln(x) = 2        | {1 (×2)}",
        "sin(x) + 0*exp(x) = 0        | {kπ : k ∈ ℤ}",
        // inside products and fractions
        "0*(1/x) = 0                  | (-∞, 0) ∪ (0, ∞)",
        "0*(1/(1 + 1/x)) = 1          | ∅",
        "x*(0*ln(x) + 1) - x^2 = 0    | {1}",
        "(0*ln(x) + x)/ln(x) = 0      | ∅",
    })
    void solutionsAreWhereEveryPartIsDefined(final String text, final String answer) {
        assertEquals(answer, Functions.parseEquation(text).solve().toString());
        final Solution<EquationSolution> solved = steps(text);
        assertEquals(answer, solved.result().toString());
        solved.steps().forEach(step -> assertEquals(false, Explanations.of(step).isBlank()));
    }

    @Test
    void stepsLeaveOutTheZeroTermsThenKeepWhatIsDefined() {
        final List<Step> steps = steps("x^2 + 0*ln(x) = 4").steps();
        assertEquals(Step.of("equation.zeroTerms", "x^{2} = 4"), steps.get(0));
        assertEquals(Step.of("equation.whereDefined", "x \\in \\{2\\}"), steps.get(steps.size() - 1));
    }

    @Test
    void stepsOfAnIdentityEndWithTheDomain() {
        assertEquals(List.of(Step.of("equation.zeroTerms", "0 = 0"), Step.of("linear.noVariable", "0 = 0"),
                Step.of("equation.alwaysTrue", "x \\in \\mathbb{R}"),
                Step.of("equation.whereDefined", "x \\in (0, \\infty)")), steps("0*ln(x) = 0").steps());
    }

    @Test
    void stepsStopWhenEverySolutionIsKept() {
        assertEquals(List.of("equation.zeroTerms", "linear.addConstant"),
                steps("x + 0*ln(x) - 3 = 0").steps().stream().map(Step::rule).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "sin(x) + 0*ln(x) = 0", // kπ only for k above 0
        "sin(x) + x*(1/x) = 1", // kπ only for k other than 0
        "0*(1/sin(x)) = 0",     // the zeros of sin(x) are not taken out of a domain
    })
    void unsupported(final String text) {
        final GeneralEquation equation = Functions.parseEquation(text);
        assertThrows(UnsupportedOperationException.class, equation::solve);
        assertThrows(UnsupportedOperationException.class, equation::solveWithSteps);
    }

    @Test
    void numbersTooSmallForADoubleWhenMultipliedOut() {
        // 1e-200·(1e-200·√x + 1e-200·ln(x)), whose terms multiply out to 1e-400, twice
        final UnivariateFunction product = Functions.parseUnivariate("1e-200*(1e-200*sqrt(x) + 1e-200*ln(x))");
        final CompositeFunction term = new CompositeFunction("t", List.of(product));
        final GeneralEquation equation = new GeneralEquation(new ComplexFunction("s", "x", List.of(term, term)), ZERO);
        assertThrows(UnsupportedOperationException.class, equation::solve);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "0/x <= 0             | (-∞, 0) ∪ (0, ∞)",
        "0 >= 0/x             | (-∞, 0) ∪ (0, ∞)",
        "0/x > 0              | ∅",
        "0*ln(x) < 1          | (0, ∞)",
        "0/x + x > 1          | (1, ∞)",
        "x^2 + 0/x < 2        | (-√2, 0) ∪ (0, √2)",
        "x <= 0/(x - 1) + 3   | (-∞, 1) ∪ (1, 3]",
        "x > 0*ln(x) - 1      | (0, ∞)",
    })
    void inequalities(final String text, final String answer) {
        final GeneralInequality inequality = Functions.parseInequality(text);
        assertEquals(answer, inequality.solve().toString(inequality.exactValues()));
    }

    @Test
    void inequalityWithMoreThanPolynomialsLeft() {
        final GeneralInequality inequality = Functions.parseInequality("ln(x) + 0/x > 0");
        assertThrows(UnsupportedOperationException.class, inequality::solve);
        assertThrows(UnsupportedOperationException.class, inequality::exactValues);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "0/x                        | 0",
        "x + 0/x + 1                | x + 1",
        "0/x + 0*ln(x)              | 0",
        "ln(x) + 0/x                | ln(x)",
        "2*ln(x) + 0/x              | 2*ln(x)",
        "ln(x) + sqrt(x) + 0/x      | ln(x) + sqrt(x)",
        "0*(0*ln(x) + 0/x)          | 0",
        "(0/x)*(1/x)                | 0",
        "(0*ln(x))/x                | 0",
        "sqrt(x)*(0*ln(x) + 0/x)    | 0",
    })
    void leaveOut(final String text, final String rest) {
        final Optional<UnivariateFunction> left = ZeroTerms.leaveOut(Functions.parseUnivariate(text), "x");
        assertEquals(rest, FormulaWriter.text(left.orElseThrow()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "5", "x - x", "x + 1", "1/x", "ln(x)", "x*ln(x)", "ln(x) + sqrt(x)", "sin(0/x)"})
    void nothingToLeaveOut(final String text) {
        assertEquals(Optional.empty(), ZeroTerms.leaveOut(Functions.parseUnivariate(text), "x"));
    }

    @Test
    void whatIsLeftIsAPolynomialWhenItsTermsAre() {
        assertInstanceOf(PolynomialFunction.class,
                ZeroTerms.leaveOut(Functions.parseUnivariate("x + 0/x + 1"), "x").orElseThrow());
    }

    @Test
    void manyZeroTermsAreLeftOutQuickly() {
        final CompositeFunction zero = new CompositeFunction("p", List.of(Functions.parseUnivariate("ln(x)"), ZERO));
        final ComplexFunction sum = new ComplexFunction("s", "x", Collections.nCopies(10_000, zero));
        assertTimeoutPreemptively(Duration.ofSeconds(10), () ->
                assertEquals("(0, ∞)", new GeneralEquation(sum, ZERO).solve().toString()));
    }
}
