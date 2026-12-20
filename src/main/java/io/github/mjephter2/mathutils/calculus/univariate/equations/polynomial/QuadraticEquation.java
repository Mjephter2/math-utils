package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Class representing a quadratic equation.
 */
public final class QuadraticEquation extends PolynomialEquation {

    /**
     * The equation left = right between two polynomials.
     * @param leftSide the left side
     * @param rightSide the right side
     */
    public QuadraticEquation(final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        super(leftSide, rightSide);

        if (this.getDegree() > 2) {
            throw new IllegalArgumentException("Invalid degree(s) passed.");
        }
    }

    /**
     * Solves a·x² + b·x + c = 0, the equation with every term moved to the left. Without an x²
     * term it is solved as a {@link LinearEquation}. Two distinct real roots each have multiplicity 1, a
     * double root has multiplicity 2, and no real root gives no solution.
     */
    @Override
    public EquationSolution solve() {
        final double a = coefficient(this.getLeftSide(), 2);
        if (a == 0) {
            return new LinearEquation(this.getLeftSide(), this.getRightSide()).solve();
        }
        final double b = coefficient(this.getLeftSide(), 1);
        final double c = coefficient(this.getLeftSide(), 0);

        final double discriminant = Math.pow(b, 2) - 4 * a * c;

        final Map<Double, Integer> roots = new HashMap<>();
        if (discriminant > 0) {
            roots.put((-b + Math.sqrt(discriminant)) / (2 * a), 1);
            roots.put((-b - Math.sqrt(discriminant)) / (2 * a), 1);
        } else if (discriminant == 0) {
            roots.put(-b / (2 * a), 2);
        }
        return EquationSolution.ofRoots(roots);
    }
    /**
     * Solves the equation as {@link #solve()} does and records each step, written as LaTeX.
     * The steps, each named by its rule:
     * <ol>
     *   <li>{@code equation.moveTermsLeft}: every term moves to the left, giving
     *   a·x² + b·x + c = 0, unless the right side was already 0;</li>
     *   <li>{@code quadratic.coefficients}: a, b and c are read off (values {@code a}, {@code b},
     *   {@code c});</li>
     *   <li>{@code quadratic.discriminant}: Δ = b² - 4ac is worked out (value {@code Δ});</li>
     *   <li>then, by the sign of Δ: {@code quadratic.noRealRoots} when Δ &lt; 0;
     *   {@code quadratic.doubleRoot} when Δ = 0, giving x = -b / 2a; or
     *   {@code quadratic.formula}, the quadratic formula with the numbers put in, followed by
     *   {@code quadratic.roots}, the two roots, smaller first as the answer lists them
     *   (values {@code x₁}, {@code x₂}),
     *   when Δ &gt; 0.</li>
     * </ol>
     * Without an x² term the equation is linear, and the steps after the first are those of
     * {@link LinearEquation#solveWithSteps()}.
     * @return the solution and its steps
     */
    public Solution<EquationSolution> solveWithSteps() {
        final List<Step> steps = new ArrayList<>();
        addMoveTermsLeftStep(steps);
        final String x = variableLatex();
        final PolynomialFunction left = this.getLeftSide();
        final double a = coefficient(left, 2);
        if (a == 0) {
            LinearEquation.addSteps(left, x, steps);
            return new Solution<>(solve(), steps);
        }
        final double b = coefficient(left, 1);
        final double c = coefficient(left, 0);
        steps.add(Step.of("quadratic.coefficients", left.toLatex() + " = 0", values("a", a, "b", b, "c", c)));

        final double discriminant = Math.pow(b, 2) - 4 * a * c;
        steps.add(Step.of("quadratic.discriminant", "\\Delta = b^{2} - 4ac = " + factor(b) + "^{2} - 4 \\cdot "
                + factor(a) + " \\cdot " + factor(c) + " = " + Latex.number(discriminant),
                values("Δ", discriminant)));

        final String twoA = Latex.number(2 * a);
        if (discriminant < 0) {
            steps.add(Step.of("quadratic.noRealRoots", "\\Delta < 0 \\Rightarrow " + x + " \\in \\varnothing"));
        } else if (discriminant == 0) {
            steps.add(Step.of("quadratic.doubleRoot", x + " = \\frac{-b}{2a} = \\frac{" + Latex.number(-b) + "}{"
                    + twoA + "} = " + Latex.number(-b / (2 * a))));
        } else {
            final double larger = Math.max((-b + Math.sqrt(discriminant)) / (2 * a), (-b - Math.sqrt(discriminant)) / (2 * a));
            final double smaller = Math.min((-b + Math.sqrt(discriminant)) / (2 * a), (-b - Math.sqrt(discriminant)) / (2 * a));
            steps.add(Step.of("quadratic.formula", x + " = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{"
                    + Latex.number(-b) + " \\pm \\sqrt{" + Latex.number(discriminant) + "}}{" + twoA + "}"));
            steps.add(Step.of("quadratic.roots", x + " = " + Latex.number(smaller) + " \\text{ or } " + x + " = "
                    + Latex.number(larger), values("x₁", smaller, "x₂", larger)));
        }
        return new Solution<>(solve(), steps);
    }
}
