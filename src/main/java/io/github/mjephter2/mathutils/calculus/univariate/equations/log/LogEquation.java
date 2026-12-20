package io.github.mjephter2.mathutils.calculus.univariate.equations.log;

import io.github.mjephter2.mathutils.calculus.univariate.equations.Equation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * An equation log_b(p) = right side, solved by undoing the logarithm:
 * <ul>
 *   <li>log_b(p) = c, for a constant c: p = b^c;</li>
 *   <li>log_b(p) = log_b(q), with the same base: p = q.</li>
 * </ul>
 * Every candidate is checked in the original equation and kept only when both sides are defined
 * there (each logarithm's body is positive) and equal: ln(x²) = ln(2 - x) gives -2 and 1, while
 * ln(x - 5) = ln(2x - 7) gives nothing, since its only candidate 2 makes x - 5 negative.
 * <p>
 * The bodies can be polynomials, constants or products of those. The solution lists each root
 * with its multiplicity. When p = q holds for every x, the solution is the intervals where
 * p &gt; 0, as in {@link GeneralEquation}.
 * </p>
 */
public class LogEquation implements Equation {

    private final LogFunction leftSide;
    private final UnivariateFunction rightSide;

    /**
     * @throws UnsupportedOperationException for a base that is not positive or is 1, logarithms
     * of different bases, a right side that is neither a constant nor a logarithm, or a body that
     * is not a polynomial, a constant or a product of those
     */
    @Override
    public EquationSolution solve() {
        final double base = this.leftSide.getBase();
        if (!(base > 0) || base == 1) {
            throw new UnsupportedOperationException("A logarithm needs a positive base other than 1, not " + base);
        }
        final String varName = this.leftSide.getVarName();
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);

        final PolynomialFunction other;
        if (this.rightSide instanceof LogFunction rightLog) {
            if (rightLog.getBase() != base) {
                throw new UnsupportedOperationException("LogEquation only solves logarithms of the same base, not "
                        + base + " and " + rightLog.getBase());
            }
            // log_b(p) = log_b(q)  ⇔  p = q with p > 0
            other = asPolynomial(rightLog.getBody(), varName);
        } else {
            // log_b(p) = c  ⇔  p = b^c
            final PolynomialFunction right = asPolynomial(this.rightSide, varName);
            if (right.getDegree() > 0) {
                throw new UnsupportedOperationException("LogEquation only solves a logarithm equal to a constant or to"
                        + " another logarithm, not to " + this.rightSide.formula());
            }
            other = PolynomialFunction.constant(power(base, right.evaluate(0.0)), "b^c", varName);
        }

        final boolean holdsEverywhere = body.subtract(other).isZeroFunction();
        if (holdsEverywhere) {
            final PolynomialInequality positive = new PolynomialInequality(InequalityType.GREATER_THAN,
                    body, PolynomialFunction.constant(0, "zero", varName));
            return EquationSolution.everywhereOn(positive.solve());
        }

        final EquationSolution candidates = new PolynomialEquation(body, other).solve();
        final Map<Double, Integer> roots = new HashMap<>();
        final Map<ExactNumber, Integer> exactRoots = new HashMap<>();
        candidates.roots().forEach((root, multiplicity) -> {
            final ExactNumber exact = candidates.exactRoots().get(root);
            final Optional<ExactNumber> bodyValue = exactBody(body, exact);
            if (bodyValue.map(value -> value.signum() > 0).orElseGet(() -> this.holdsAt(root))) {
                roots.put(root, multiplicity);
                if (exact != null) {
                    exactRoots.put(exact, multiplicity);
                }
            }
        });
        return exactRoots.size() == roots.size() ? EquationSolution.ofExactRoots(exactRoots)
                : EquationSolution.ofRoots(roots);
    }

    /**
     * Solves the equation as {@link #solve()} does and records each step, written as LaTeX.
     * The steps, each named by its rule:
     * <ol>
     *   <li>{@code logEquation.undoLog}: log_b(p) = c becomes p = b^c (values {@code base},
     *   {@code exponent}, {@code power}); or {@code logEquation.equalBodies}: log_b(p) = log_b(q)
     *   becomes p = q;</li>
     *   <li>{@code logEquation.solveBodies}: the candidates, the solutions of that polynomial
     *   equation; its substeps are the steps of {@link QuadraticEquation#solveWithSteps()} when it
     *   has degree 2 or less;</li>
     *   <li>for each candidate, from smallest to largest, {@code logEquation.checkKept} when p is
     *   positive there, or {@code logEquation.checkUndefined} when it is not, so the logarithm is
     *   undefined (values {@code candidate} and {@code body});</li>
     *   <li>{@code logEquation.solutions}: the candidates that passed the check.</li>
     * </ol>
     * When p = q holds for every x, the second step is {@code logEquation.identity} instead,
     * showing p &gt; 0, where both logarithms are defined, and no candidates are checked.
     * Step values are plain text; the LaTeX is in each step's {@code latex}.
     * @return the solution and its steps
     * @throws UnsupportedOperationException as {@link #solve()} does
     */
    public Solution<EquationSolution> solveWithSteps() {
        final EquationSolution answer = solve();
        final String varName = this.leftSide.getVarName();
        final String x = Latex.variable(varName);
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);
        final List<Step> steps = new ArrayList<>();

        final PolynomialFunction other;
        if (this.rightSide instanceof LogFunction rightLog) {
            other = asPolynomial(rightLog.getBody(), varName);
            steps.add(Step.of("logEquation.equalBodies", body.toLatex() + " = " + other.toLatex()));
        } else {
            final double base = this.leftSide.getBase();
            final double exponent = asPolynomial(this.rightSide, varName).evaluate(0.0);
            final double power = power(base, exponent);
            other = PolynomialFunction.constant(power, "b^c", varName);
            final String baseText = this.leftSide instanceof NaturalLogFunction ? "e" : Latex.number(base);
            // A right side such as ln(4) is read as 1.3862943611198906, so it is written as the logarithm again
            // power(...) gives a whole number for such an exponent, so the exponent is the logarithm of that number
            final boolean logOfWhole = exponent != Math.rint(exponent) && power == Math.rint(power);
            final boolean natural = this.leftSide instanceof NaturalLogFunction;
            final Map<String, String> values = new LinkedHashMap<>();
            values.put("base", baseText);
            values.put("exponent", logOfWhole ? logText(natural, base, power) : Latex.plainNumber(exponent));
            values.put("power", Latex.plainNumber(power));
            final String exponentLatex = logOfWhole ? logLatex(natural, base, power) : Latex.number(exponent);
            steps.add(Step.of("logEquation.undoLog", body.toLatex() + " = " + baseText + "^{"
                    + exponentLatex + "} = " + Latex.number(power), values));
        }

        if (body.subtract(other).isZeroFunction()) {
            steps.add(Step.of("logEquation.identity", body.toLatex() + " > 0"));
            steps.add(Step.of("logEquation.solutions", x + " \\in " + Latex.set(answer.solutionSet())));
            return new Solution<>(answer, steps);
        }

        final PolynomialEquation bodies = new PolynomialEquation(body, other);
        final EquationSolution bodySolution = bodies.solve();
        final Map<Double, ExactNumber> exact = bodySolution.exactRoots();
        final List<Double> candidates = bodySolution.roots().keySet().stream().sorted().toList();
        final List<Step> bodySteps = bodies.getDegree() <= 2
                ? new QuadraticEquation(body, other).solveWithSteps().steps()
                : List.of();
        steps.add(new Step("logEquation.solveBodies", x + " \\in " + pointSet(candidates, exact), Map.of(),
                bodySteps));

        for (final double candidate : candidates) {
            final Optional<ExactNumber> exactBody = exactBody(body, exact.get(candidate));
            final Map<String, String> values = new LinkedHashMap<>();
            values.put("variable", varName);
            final String candidateLatex;
            final String bodyLatex;
            final boolean kept;
            if (exactBody.isPresent()) {
                final double bodyValue = exactBody.get().doubleValue();
                values.put("candidate", Latex.approximate(exact.get(candidate)));
                values.put("body", Latex.about(bodyValue));
                candidateLatex = " = " + Latex.approximateLatex(exact.get(candidate));
                bodyLatex = Latex.rounded(bodyValue);
                kept = exactBody.get().signum() > 0;
            } else {
                final double bodyValue = body.evaluate(candidate);
                values.put("candidate", Latex.about(candidate));
                values.put("body", Latex.about(bodyValue));
                candidateLatex = (Latex.isShort(candidate) ? " = " : " \\approx ") + Latex.rounded(candidate);
                bodyLatex = Latex.rounded(bodyValue);
                kept = holdsAt(candidate);
            }
            steps.add(Step.of(kept ? "logEquation.checkKept" : "logEquation.checkUndefined",
                    x + candidateLatex + ": \\quad " + bodyLatex + (kept ? " > 0" : " \\le 0"), values));
        }
        steps.add(Step.of("logEquation.solutions",
                x + " \\in " + pointSet(answer.roots().keySet().stream().sorted().toList(), answer.exactRoots())));
        return new Solution<>(answer, steps);
    }

    /** {@return the logarithm of a whole number as plain text, such as ln(4), log(4) or log₂(4)} */
    private static String logText(final boolean natural, final double base, final double number) {
        final String argument = "(" + Latex.number(number) + ")";
        if (natural) {
            return "ln" + argument;
        } else if (base == 10) {
            return "log" + argument;
        }
        final String baseText = Latex.number(base);
        final StringBuilder subscript = new StringBuilder();
        for (final char digit : baseText.toCharArray()) {
            if (!Character.isDigit(digit)) {
                return "log_" + baseText + argument;
            }
            subscript.append((char) ('\u2080' + (digit - '0')));
        }
        return "log" + subscript + argument;
    }

    /** {@return the logarithm of a whole number as LaTeX, such as \ln 4, \log 4 or \log_{2} 4} */
    private static String logLatex(final boolean natural, final double base, final double number) {
        final String name = natural ? "\\ln" : base == 10 ? "\\log" : "\\log_{" + Latex.number(base) + "}";
        return name + " " + Latex.number(number);
    }

    /**
     * {@return b^c, or the whole number whose base-b logarithm is exactly c when b^c misses it only by
     * rounding} A right side such as ln(4) is read as the number 1.3862943611198906, and e to that
     * power is 3.9999999999999996, so the whole number 4 is checked for first.
     */
    private static double power(final double base, final double exponent) {
        final double estimate = Math.pow(base, exponent);
        final double rounded = Math.rint(estimate);
        return rounded > 0 && Math.log(rounded) / Math.log(base) == exponent ? rounded : estimate;
    }

    /**
     * {@return a finite set of numbers written as LaTeX, such as \{-1, 2\} or \{-\sqrt{2}\}, or
     * \varnothing; a number is written exactly when its exact value is known}
     */
    private static String pointSet(final List<Double> points, final Map<Double, ExactNumber> exact) {
        if (points.isEmpty()) {
            return "\\varnothing";
        }
        return points.stream().map(point -> exact.containsKey(point) ? exact.get(point).toLatex() : Latex.number(point))
                .collect(Collectors.joining(", ", "\\{", "\\}"));
    }

    /**
     * {@return the body of the logarithm at a candidate, worked out exactly; nothing when the
     * candidate is not known exactly}
     */
    private static Optional<ExactNumber> exactBody(final PolynomialFunction body, final ExactNumber candidate) {
        return candidate == null ? Optional.empty() : Optional.of(body.evaluateExactly(candidate));
    }

    /**
     * {@return whether the equation holds at a candidate x} The candidate solves p = q (or p = b^c), so the
     * two sides agree wherever the left logarithm is defined, that is where p(x) &gt; 0.
     */
    private boolean holdsAt(final double x) {
        return Double.isFinite(this.leftSide.evaluate(x));
    }

    /** {@return the function as a polynomial: a polynomial, a constant, or a product of those} */
    private static PolynomialFunction asPolynomial(final UnivariateFunction function, final String varName) {
        if (function instanceof PolynomialFunction polynomial) {
            return polynomial;
        } else if (function instanceof ConstantFunction constant) {
            return PolynomialFunction.constant(constant.getValue(), constant.getFuncName(), varName);
        } else if (function instanceof CompositeFunction product) {
            final Optional<PolynomialFunction> polynomial = product.asPolynomial();
            if (polynomial.isPresent()) {
                return polynomial.get();
            }
        }
        throw new UnsupportedOperationException("LogEquation only solves logarithms of polynomials, constants and their"
                + " products, not of " + function.getClass().getSimpleName());
    }

    LogEquation(final LogFunction leftSide, final UnivariateFunction rightSide) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Builds a {@link LogEquation} one value at a time; see {@link LogEquation#builder()}.
     */
    public static class LogEquationBuilder {
        private LogFunction leftSide;
        private UnivariateFunction rightSide;

        LogEquationBuilder() {
        }

        /**
         * Sets the left side.
         * @param leftSide the left side
         * @return this builder
         */
        public LogEquationBuilder leftSide(final LogFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * Sets the right side.
         * @param rightSide the right side
         * @return this builder
         */
        public LogEquationBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * {@return a new {@link LogEquation} with the values set on this builder}
         */
        public LogEquation build() {
            return new LogEquation(this.leftSide, this.rightSide);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static LogEquationBuilder builder() {
        return new LogEquationBuilder();
    }

    /**
     * {@return the left side}
     */
    public LogFunction getLeftSide() {
        return this.leftSide;
    }

    /**
     * {@return the right side}
     */
    public UnivariateFunction getRightSide() {
        return this.rightSide;
    }

    @Override
    public String toString() {
        return this.getLeftSide().formula() + " = " + this.getRightSide().formula();
    }
}
