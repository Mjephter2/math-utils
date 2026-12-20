package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;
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
 * An equation √p = q, solved by squaring both sides. Squaring can add false solutions (where
 * √p = -q), so every candidate is checked in the original equation and kept only when both sides
 * are defined there and equal: √(x + 2) = x gives 2 but not -1.
 * <p>
 * The body p and the right side q can each be a polynomial, a constant, or a product of
 * polynomials and constants. The right side can also be the square root of one of those, when
 * the equation becomes p = q.
 * </p>
 * <p>
 * The solution lists each root with its multiplicity in the squared equation. When the squared
 * equation holds for every x (as for √(x²) = x), the solution is the intervals where the original
 * equation holds, as in {@link GeneralEquation}.
 * </p>
 */
public final class SquareRootEquation implements Equation {

    private static final double TOLERANCE = 1e-9;

    private final SquareRootFunction leftSide;
    private final UnivariateFunction rightSide;

    /**
     * @throws UnsupportedOperationException when the body or the right side is not one of the
     * supported kinds
     */
    @Override
    public EquationSolution solve() {
        final String varName = this.leftSide.getVarName();
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);

        final PolynomialFunction squaredLeft;
        final PolynomialFunction squaredRight;
        // Where the original equation holds when the squared one holds for every x
        final PolynomialFunction mustBeNonNegative;
        if (this.rightSide instanceof SquareRootFunction rightRoot) {
            // √p = √q  ⇔  p = q with p ≥ 0
            squaredLeft = body;
            squaredRight = asPolynomial(rightRoot.getBody(), varName);
            mustBeNonNegative = body;
        } else {
            // √p = q  ⇔  p = q² with q ≥ 0
            final PolynomialFunction right = asPolynomial(this.rightSide, varName);
            squaredLeft = body;
            squaredRight = right.power(2);
            mustBeNonNegative = right;
        }

        final boolean squaredHoldsEverywhere = squaredLeft.subtract(squaredRight).isZeroFunction();
        if (squaredHoldsEverywhere) {
            final PolynomialInequality holds = new PolynomialInequality(InequalityType.GREATER_THAN_OR_EQUAL_TO,
                    mustBeNonNegative, PolynomialFunction.constant(0, "zero", varName));
            return EquationSolution.everywhereOn(holds.solve());
        }

        final Map<Double, Integer> roots = new HashMap<>();
        new PolynomialEquation(squaredLeft, squaredRight).solve().roots().forEach((root, multiplicity) -> {
            if (this.holdsAt(root)) {
                roots.put(root, multiplicity);
            }
        });
        return EquationSolution.ofRoots(roots);
    }

    /**
     * Solves the equation as {@link #solve()} does and records each step, written as LaTeX.
     * The steps, each named by its rule:
     * <ol>
     *   <li>{@code sqrtEquation.square}: both sides are squared, giving p = q²; or
     *   {@code sqrtEquation.squareBothRoots} for √p = √q, giving p = q;</li>
     *   <li>{@code sqrtEquation.solveSquared}: the candidates, the solutions of the squared
     *   equation; its substeps are the steps of {@link QuadraticEquation#solveWithSteps()} when
     *   the squared equation has degree 2 or less;</li>
     *   <li>for each candidate, from smallest to largest, {@code sqrtEquation.checkKept} or
     *   {@code sqrtEquation.checkRejected}: both sides of the original equation at the candidate
     *   (values {@code candidate}, {@code left} and {@code right}); or
     *   {@code sqrtEquation.checkUndefined} when a square root there is of a negative number
     *   (values {@code candidate} and {@code body});</li>
     *   <li>{@code sqrtEquation.solutions}: the solutions that passed the check.</li>
     * </ol>
     * When the squared equation holds for every x, the second step is
     * {@code sqrtEquation.identity} instead, showing the condition (q &ge; 0, or p &ge; 0 for
     * √p = √q) under which the original equation holds, and no candidates are checked.
     * @return the solution and its steps
     */
    public Solution<EquationSolution> solveWithSteps() {
        final String varName = this.leftSide.getVarName();
        final String x = Latex.variable(varName);
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);
        final EquationSolution answer = solve();
        final List<Step> steps = new ArrayList<>();

        final PolynomialFunction squaredRight;
        final PolynomialFunction mustBeNonNegative;
        if (this.rightSide instanceof SquareRootFunction rightRoot) {
            squaredRight = asPolynomial(rightRoot.getBody(), varName);
            mustBeNonNegative = body;
            steps.add(Step.of("sqrtEquation.squareBothRoots", body.toLatex() + " = " + squaredRight.toLatex()));
        } else {
            final PolynomialFunction right = asPolynomial(this.rightSide, varName);
            squaredRight = right.power(2);
            mustBeNonNegative = right;
            steps.add(Step.of("sqrtEquation.square", body.toLatex() + " = " + squaredRight.toLatex()));
        }

        final PolynomialEquation squared = new PolynomialEquation(body, squaredRight);
        if (body.subtract(squaredRight).isZeroFunction()) {
            steps.add(Step.of("sqrtEquation.identity", mustBeNonNegative.toLatex() + " \\ge 0"));
            steps.add(Step.of("sqrtEquation.solutions", x + " \\in " + Latex.set(answer.solutionSet())));
            return new Solution<>(answer, steps);
        }

        final List<Double> candidates = squared.solve().roots().keySet().stream().sorted().toList();
        final List<Step> squaredSteps = squared.getDegree() <= 2
                ? new QuadraticEquation(body, squaredRight).solveWithSteps().steps()
                : List.of();
        steps.add(new Step("sqrtEquation.solveSquared", x + " \\in " + pointSet(candidates), Map.of(), squaredSteps));

        for (final double candidate : candidates) {
            steps.add(check(x, body, candidate));
        }
        steps.add(Step.of("sqrtEquation.solutions",
                x + " \\in " + pointSet(answer.roots().keySet().stream().sorted().toList())));
        return new Solution<>(answer, steps);
    }

    /** {@return the step checking one candidate in the original equation} */
    private Step check(final String x, final PolynomialFunction body, final double candidate) {
        final Map<String, String> values = new LinkedHashMap<>();
        values.put("variable", this.leftSide.getVarName());
        values.put("candidate", Latex.number(candidate));
        final String at = x + " = " + values.get("candidate") + ": \\quad ";
        // A candidate makes p = q² (or p = q for √p = √q), so only p can be negative there
        final double bodyValue = body.evaluate(candidate);
        if (bodyValue < 0) {
            values.put("body", Latex.number(bodyValue));
            return Step.of("sqrtEquation.checkUndefined", at + values.get("body") + " < 0", values);
        }
        final String leftRoot = "\\sqrt{" + Latex.number(bodyValue) + "}";
        final boolean kept = holdsAt(candidate);
        final String sign = kept ? " = " : " \\ne ";
        final String shown;
        if (this.rightSide instanceof SquareRootFunction rightRoot) {
            // Both sides are square roots: shown unevaluated, as \sqrt{7} = \sqrt{7}. Values are plain text.
            final String rightBody = Latex.number(rightRoot.getBody().evaluate(candidate));
            values.put("left", "\u221A" + Latex.number(bodyValue));
            values.put("right", "\u221A" + rightBody);
            shown = leftRoot + sign + "\\sqrt{" + rightBody + "}";
        } else {
            values.put("left", Latex.number(this.leftSide.evaluate(candidate)));
            values.put("right", Latex.number(this.rightSide.evaluate(candidate)));
            shown = leftRoot + " = " + values.get("left") + sign + values.get("right");
        }
        return Step.of(kept ? "sqrtEquation.checkKept" : "sqrtEquation.checkRejected", at + shown, values);
    }

    /** {@return a finite set of numbers written as LaTeX, such as \{-1, 2\}, or \varnothing} */
    private static String pointSet(final List<Double> points) {
        if (points.isEmpty()) {
            return "\\varnothing";
        }
        return points.stream().map(Latex::number).collect(Collectors.joining(", ", "\\{", "\\}"));
    }

    /** {@return whether both sides are defined and equal at x} */
    private boolean holdsAt(final double x) {
        final double left = this.leftSide.evaluate(x);
        final double right = this.rightSide.evaluate(x);
        // a NaN on either side makes the comparison false
        return Math.abs(left - right) <= TOLERANCE * Math.max(1, Math.abs(left));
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
        throw new UnsupportedOperationException("Square root equations are only solved for polynomials, constants and"
                + " their products and square roots, not " + function.getClass().getSimpleName());
    }

    SquareRootEquation(final SquareRootFunction leftSide, final UnivariateFunction rightSide) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Builds a {@link SquareRootEquation} one value at a time; see {@link SquareRootEquation#builder()}.
     */
    public static class SquareRootEquationBuilder {
        private SquareRootFunction leftSide;
        private UnivariateFunction rightSide;

        SquareRootEquationBuilder() {
        }

        /**
         * Sets the left side.
         * @param leftSide the left side
         * @return this builder
         */
        public SquareRootEquationBuilder leftSide(final SquareRootFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * Sets the right side.
         * @param rightSide the right side
         * @return this builder
         */
        public SquareRootEquationBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * {@return a new {@link SquareRootEquation} with the values set on this builder}
         */
        public SquareRootEquation build() {
            return new SquareRootEquation(this.leftSide, this.rightSide);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static SquareRootEquationBuilder builder() {
        return new SquareRootEquationBuilder();
    }

    /**
     * {@return the left side}
     */
    public SquareRootFunction getLeftSide() {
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
