package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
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
     * double root has multiplicity 2, and no real root gives no solution. The roots are worked out
     * exactly (see {@link EquationSolution#exactRoots()}), so that x² = 2 has the roots -√2 and √2
     * and 3x² = x has the roots 0 and 1/3.
     */
    @Override
    public EquationSolution solve() {
        final double a = coefficient(this.getLeftSide(), 2);
        if (a == 0) {
            return new LinearEquation(this.getLeftSide(), this.getRightSide()).solve();
        }
        final double b = coefficient(this.getLeftSide(), 1);
        final double c = coefficient(this.getLeftSide(), 0);
        if (Double.isFinite(a) && Double.isFinite(b) && Double.isFinite(c)) {
            return EquationSolution.ofExactRoots(exactRoots(this.getLeftSide()));
        }
        // A coefficient that is not finite never gives Δ = 0, so there is no double root to find.
        final double discriminant = Math.pow(b, 2) - 4 * a * c;
        final Map<Double, Integer> roots = new HashMap<>();
        if (discriminant > 0) {
            roots.put((-b + Math.sqrt(discriminant)) / (2 * a), 1);
            roots.put((-b - Math.sqrt(discriminant)) / (2 * a), 1);
        }
        return EquationSolution.ofRoots(roots);
    }

    /** {@return the discriminant b² - 4ac of a·x² + b·x + c, worked out exactly} */
    private static ExactNumber discriminant(final PolynomialFunction left) {
        final ExactNumber a = exactCoefficient(left, 2);
        final ExactNumber b = exactCoefficient(left, 1);
        final ExactNumber c = exactCoefficient(left, 0);
        return b.multiply(b).subtract(ExactNumber.of(4).multiply(a).multiply(c));
    }

    /**
     * {@return the exact roots of a·x² + b·x + c = 0, a not 0, each mapped to its multiplicity:
     * (-b ± √Δ) / 2a}
     */
    private static Map<ExactNumber, Integer> exactRoots(final PolynomialFunction left) {
        final ExactNumber twoA = ExactNumber.of(2).multiply(exactCoefficient(left, 2));
        final ExactNumber minusB = exactCoefficient(left, 1).negate();
        final ExactNumber discriminant = discriminant(left);
        final Map<ExactNumber, Integer> roots = new HashMap<>();
        if (discriminant.signum() == 0) {
            roots.put(minusB.divide(twoA), 2);
        } else if (discriminant.signum() > 0) {
            final ExactNumber root = discriminant.sqrt().orElseThrow();
            roots.put(minusB.add(root).divide(twoA), 1);
            roots.put(minusB.subtract(root).divide(twoA), 1);
        }
        return roots;
    }

    /**
     * Solves the equation as {@link #solve()} does and records each step, written as LaTeX.
     * The steps, each named by its rule:
     * <ol>
     *   <li>{@code equation.moveTermsLeft}: every term moves to the left, giving
     *   a·x² + b·x + c = 0, unless the right side was already 0;</li>
     *   <li>{@code quadratic.coefficients}: a, b and c are read off (values {@code a}, {@code b},
     *   {@code c});</li>
     *   <li>{@code quadratic.discriminant}: Δ = b² - 4ac is worked out exactly (value {@code Δ});</li>
     *   <li>then, by the sign of Δ: {@code quadratic.noRealRoots} when Δ &lt; 0;
     *   {@code quadratic.doubleRoot} when Δ = 0, giving x = -b / 2a; or
     *   {@code quadratic.formula}, the quadratic formula with the numbers put in, then
     *   {@code quadratic.simplifyRoot}, √Δ simplified (as in √8 = 2√2 or √16 = 4) when it is not
     *   already as simple as it gets, and last {@code quadratic.roots}, the two exact roots, smaller
     *   first as the answer lists them (values {@code x₁}, {@code x₂}), when Δ &gt; 0.</li>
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

        final ExactNumber discriminant = discriminant(left);
        steps.add(Step.of("quadratic.discriminant", "\\Delta = b^{2} - 4ac = " + factor(b) + "^{2} - 4 \\cdot "
                + factor(a) + " \\cdot " + factor(c) + " = " + discriminant.toLatex(),
                values("Δ", discriminant)));

        final String twoA = Latex.number(2 * a);
        final List<ExactNumber> roots = exactRoots(left).keySet().stream()
                .sorted((first, second) -> Double.compare(first.doubleValue(), second.doubleValue()))
                .toList();
        if (discriminant.signum() < 0) {
            steps.add(Step.of("quadratic.noRealRoots", "\\Delta < 0 \\Rightarrow " + x + " \\in \\varnothing"));
        } else if (discriminant.signum() == 0) {
            steps.add(Step.of("quadratic.doubleRoot", x + " = \\frac{-b}{2a} = \\frac{" + Latex.number(-b) + "}{"
                    + twoA + "} = " + roots.get(0).toLatex()));
        } else {
            final String radical = "\\sqrt{" + discriminant.toLatex() + "}";
            steps.add(Step.of("quadratic.formula", x + " = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{"
                    + Latex.number(-b) + " \\pm " + radical + "}{" + twoA + "}"));
            final String simplified = discriminant.sqrt().orElseThrow().toLatex();
            if (!simplified.equals(radical)) {
                steps.add(Step.of("quadratic.simplifyRoot", radical + " = " + simplified));
            }
            steps.add(Step.of("quadratic.roots", x + " = " + roots.get(0).toLatex() + " \\text{ or } " + x + " = "
                    + roots.get(1).toLatex(), values("x₁", roots.get(0), "x₂", roots.get(1))));
        }
        return new Solution<>(solve(), steps);
    }
}
