package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Class representing a linear equation.
 */
public final class LinearEquation extends PolynomialEquation {

    /**
     * The equation left = right, where left - right has a degree of at most 1.
     * @param leftSide the left side
     * @param rightSide the right side
     * @throws IllegalArgumentException if a side is null, or if left - right has a degree above 1
     */
    public LinearEquation(final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        super(leftSide, rightSide);

        if (this.getDegree() > 1) {
            throw new IllegalArgumentException("Invalid degree(s) passed.");
        }
    }

    /**
     * Solves a·x + c = 0, the equation with every term moved to the left. One root -c/a when a is
     * not 0, worked out exactly (see {@link EquationSolution#exactRoots()}), so that 3x = 1 has
     * the root 1/3; otherwise every x when c is 0, and no solution when it is not.
     */
    @Override
    public EquationSolution solve() {
        final double a = coefficient(this.getLeftSide(), 1);
        final double c = coefficient(this.getLeftSide(), 0);
        if (a != 0) {
            return Double.isFinite(a) && Double.isFinite(c)
                    ? EquationSolution.ofExactRoots(Map.of(root(a, c), 1))
                    : EquationSolution.ofRoots(Map.of(-c / a, 1));
        }
        return c == 0 ? EquationSolution.everywhereOn(RealSet.all()) : EquationSolution.none();
    }

    /**
     * Solves the equation as {@link #solve()} does and records each step, written as LaTeX.
     * The steps, each named by its rule:
     * <ol>
     *   <li>{@code equation.moveTermsLeft}: every term moves to the left, giving a·x + c = 0,
     *   unless the right side was already 0;</li>
     *   <li>{@code linear.moveConstant} (c subtracted from both sides, when c &gt; 0) or
     *   {@code linear.addConstant} (-c added to both sides, when c &lt; 0): c moves to the right,
     *   giving a·x = -c, when a is not 0 (value {@code c}, the number subtracted or added, which
     *   is never negative);</li>
     *   <li>{@code linear.divide}: both sides are divided by a, giving x = -c/a, when a is not 1
     *   (value {@code a}).</li>
     * </ol>
     * When a is 0 the steps are {@code linear.noVariable}, showing c = 0 when the first step does
     * not already show it, then
     * {@code equation.alwaysTrue} (every x solves it) or {@code equation.neverTrue} (none does).
     * An equation that already reads x = 0 gets the single step {@code equation.solved}.
     * @return the solution and its steps
     */
    public Solution<EquationSolution> solveWithSteps() {
        final List<Step> steps = new ArrayList<>();
        addMoveTermsLeftStep(steps);
        addSteps(this.getLeftSide(), variableLatex(), steps);
        return new Solution<>(solve(), steps);
    }

    /** {@return the exact root -c / a of ax + c = 0} */
    private static ExactNumber root(final double a, final double c) {
        return ExactNumber.of(c).negate().divide(ExactNumber.of(a));
    }

    /**
     * Adds the steps that solve a·x + c = 0, from the step after the terms are moved left.
     * @param left the left side, a·x + c
     * @param variable the variable written as LaTeX
     * @param steps the steps to add to
     */
    static void addSteps(final PolynomialFunction left, final String variable, final List<Step> steps) {
        final double a = coefficient(left, 1);
        final double c = coefficient(left, 0);
        if (a == 0) {
            if (steps.isEmpty()) {
                steps.add(Step.of("linear.noVariable", Latex.number(c) + " = 0"));
            }
            steps.add(c == 0
                    ? Step.of("equation.alwaysTrue", variable + " \\in \\mathbb{R}")
                    : Step.of("equation.neverTrue", variable + " \\in \\varnothing"));
            return;
        }
        if (c != 0) {
            steps.add(Step.of(c > 0 ? "linear.moveConstant" : "linear.addConstant",
                    term(a, variable) + " = " + Latex.number(-c), values("c", Math.abs(c))));
        }
        if (a != 1) {
            steps.add(Step.of("linear.divide", variable + " = " + root(a, c).toLatex(), values("a", a)));
        }
        if (steps.isEmpty()) {
            steps.add(Step.of("equation.solved", variable + " = " + root(a, c).toLatex()));
        }
    }
}
