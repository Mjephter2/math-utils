package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.equations.ComplexSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
     * double root has multiplicity 2, and no real root gives no solution. When a, b and c are known
     * exactly (see {@link ExactNumber#recognize(double)}) the roots are worked out exactly (see
     * {@link EquationSolution#exactRoots()}), so that x² = 2 has the roots -√2 and √2 and 3x² = x
     * has the roots 0 and 1/3; otherwise they are worked out with doubles.
     */
    @Override
    public EquationSolution solve() {
        final double a = coefficient(this.getLeftSide(), 2);
        if (a == 0) {
            return new LinearEquation(this.getLeftSide(), this.getRightSide()).solve();
        }
        final Optional<Coefficients> exact = Coefficients.of(this.getLeftSide());
        if (exact.isPresent()) {
            return EquationSolution.ofExactRoots(exact.get().roots());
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
     * Solves a·x² + b·x + c = 0 over the complex numbers. When the discriminant Δ = b² - 4ac is
     * negative, the roots are the pair (-b ± i√(-Δ)) / 2a, each with multiplicity 1, so x² + 1 = 0
     * gives -i and i and x² + 2x + 5 = 0 gives -1 - 2i and -1 + 2i; otherwise they are the real roots
     * {@link #solve()} gives. They are exact when a, b and c are known exactly.
     * @return the roots; no root or every number for an equation without the variable, such as 1 = 0
     * or x² = x²
     * @since 2.0.0
     */
    @Override
    public ComplexSolution solveComplex() {
        final EquationSolution real = solve();
        if (!real.intervals().isEmpty()) {
            return ComplexSolution.everyNumber();
        }
        final Map<ComplexNumber, Integer> roots = new HashMap<>();
        real.roots().forEach((root, multiplicity) -> {
            final ExactValue exact = real.exactValues().get(root);
            roots.put(exact != null ? ComplexNumber.of(exact, ExactNumber.ZERO) : ComplexNumber.approximate(root, 0),
                    multiplicity);
        });
        if (roots.isEmpty() && this.getDegree() == 2) {
            final ComplexNumber root = upperRoot();
            roots.put(root.conjugate(), 1);
            roots.put(root, 1);
        }
        return ComplexSolution.ofRoots(roots);
    }

    /** {@return √Δ = i√(-Δ), for a negative discriminant Δ; exact when a, b and c are known exactly} */
    private ComplexNumber rootOfDiscriminant() {
        final double a = coefficient(this.getLeftSide(), 2);
        final double b = coefficient(this.getLeftSide(), 1);
        final double c = coefficient(this.getLeftSide(), 0);
        return Coefficients.of(this.getLeftSide())
                .map(exact -> ComplexNumber.of(ExactNumber.ZERO, exact.discriminant().negate().sqrt().orElseThrow()))
                .orElseGet(() -> ComplexNumber.I.multiply(ComplexNumber.approximate(Math.sqrt(4 * a * c - b * b), 0)));
    }

    /** {@return the one of the roots (-b ± √Δ) / 2a above the real axis, for a negative discriminant Δ} */
    private ComplexNumber upperRoot() {
        final ComplexNumber minusB = ComplexNumber.of(-coefficient(this.getLeftSide(), 1), 0);
        final ComplexNumber twoA = ComplexNumber.of(2 * coefficient(this.getLeftSide(), 2), 0);
        final ComplexNumber root = minusB.add(rootOfDiscriminant()).divide(twoA);
        return root.imaginary() < 0 ? root.conjugate() : root;
    }

    /** The coefficients a, b and c of a·x² + b·x + c, a not 0, known exactly. */
    record Coefficients(ExactNumber a, ExactNumber b, ExactNumber c) {

        /** {@return the coefficients of a·x² + b·x + c, when all three are known exactly} */
        static Optional<Coefficients> of(final PolynomialFunction left) {
            final Optional<ExactNumber> a = exactCoefficient(left, 2);
            final Optional<ExactNumber> b = exactCoefficient(left, 1);
            final Optional<ExactNumber> c = exactCoefficient(left, 0);
            return a.isPresent() && b.isPresent() && c.isPresent()
                    ? Optional.of(new Coefficients(a.get(), b.get(), c.get())) : Optional.empty();
        }

        /** {@return the discriminant b² - 4ac} */
        ExactNumber discriminant() {
            return this.b.multiply(this.b).subtract(ExactNumber.of(4).multiply(this.a).multiply(this.c));
        }

        /** {@return the roots (-b ± √Δ) / 2a, each mapped to its multiplicity} */
        Map<ExactNumber, Integer> roots() {
            final ExactNumber twoA = ExactNumber.of(2).multiply(this.a);
            final ExactNumber minusB = this.b.negate();
            final ExactNumber discriminant = discriminant();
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

        /** {@return the two roots (-b ± √Δ) / 2a, complex when Δ is negative, for a Δ other than 0} */
        List<ComplexNumber> complexRoots() {
            final ExactNumber discriminant = discriminant();
            final ComplexNumber root = discriminant.signum() > 0
                    ? ComplexNumber.of(discriminant.sqrt().orElseThrow(), ExactNumber.ZERO)
                    : ComplexNumber.of(ExactNumber.ZERO, discriminant.negate().sqrt().orElseThrow());
            final ComplexNumber minusB = ComplexNumber.of(this.b.negate(), ExactNumber.ZERO);
            final ComplexNumber twoA = ComplexNumber.of(ExactNumber.of(2).multiply(this.a), ExactNumber.ZERO);
            return List.of(minusB.subtract(root).divide(twoA), minusB.add(root).divide(twoA));
        }

        /** {@return the roots from smallest to largest} */
        List<ExactNumber> sortedRoots() {
            return roots().keySet().stream()
                    .sorted((first, second) -> Double.compare(first.doubleValue(), second.doubleValue()))
                    .toList();
        }
    }

    /**
     * Solves the equation as {@link #solve()} does and records each step, written as LaTeX.
     * The steps, each named by its rule:
     * <ol>
     *   <li>{@code equation.moveTermsLeft}: every term moves to the left, giving
     *   a·x² + b·x + c = 0, unless the right side was already 0;</li>
     *   <li>{@code quadratic.coefficients}: a, b and c are read off (values {@code a}, {@code b},
     *   {@code c});</li>
     *   <li>{@code quadratic.discriminant}: Δ = b² - 4ac is worked out, exactly when a, b and c
     *   are known exactly (value {@code Δ});</li>
     *   <li>then, by the sign of Δ: {@code quadratic.noRealRoots} when Δ &lt; 0;
     *   {@code quadratic.doubleRoot} when Δ = 0, giving x = -b / 2a; or
     *   {@code quadratic.formula}, the quadratic formula with the numbers put in, then
     *   {@code quadratic.simplifyRoot}, √Δ simplified (as in √8 = 2√2 or √16 = 4) when it is not
     *   already as simple as it gets and Δ is known exactly, and last {@code quadratic.roots}, the two
     *   roots, exact when Δ is, smaller
     *   first as the answer lists them (values {@code x₁}, {@code x₂}), when Δ &gt; 0.</li>
     * </ol>
     * Without an x² term the equation is linear, and the steps after the first are those of
     * {@link LinearEquation#solveWithSteps()}.
     * @return the solution and its steps
     */
    public Solution<EquationSolution> solveWithSteps() {
        return new Solution<>(solve(), steps(false));
    }

    /**
     * Solves the equation as {@link #solveComplex()} does and records each step, written as LaTeX.
     * The steps are those of {@link #solveWithSteps()}, except that when Δ &lt; 0 the discriminant is
     * followed by:
     * <ol>
     *   <li>{@code quadratic.complexFormula}, the quadratic formula with the numbers put in;</li>
     *   <li>{@code quadratic.imaginaryRoot}, √Δ written with i, as in √(-16) = i√16 = 4i;</li>
     *   <li>{@code quadratic.complexRoots}, the two roots in the order the answer lists them (values
     *   {@code x₁}, {@code x₂});</li>
     * </ol>
     * and that an equation every number solves ends with {@code equation.alwaysTrueComplex}.
     * @return the solution and its steps
     * @since 2.0.0
     */
    public Solution<ComplexSolution> solveComplexWithSteps() {
        final ComplexSolution solution = solveComplex();
        final List<Step> steps = steps(true);
        if (solution.isEveryNumber()) {
            steps.set(steps.size() - 1, Step.of("equation.alwaysTrueComplex", variableLatex() + " \\in \\mathbb{C}"));
        }
        return new Solution<>(solution, steps);
    }

    /**
     * {@return the steps that solve the equation}
     * @param complex whether a negative discriminant gives complex roots rather than no solution
     */
    private List<Step> steps(final boolean complex) {
        final List<Step> steps = new ArrayList<>();
        addMoveTermsLeftStep(steps);
        final String x = variableLatex();
        final PolynomialFunction left = this.getLeftSide();
        final double a = coefficient(left, 2);
        if (a == 0) {
            LinearEquation.addSteps(left, x, steps);
            return steps;
        }
        final double b = coefficient(left, 1);
        final double c = coefficient(left, 0);
        steps.add(Step.of("quadratic.coefficients", left.toLatex() + " = 0", values("a", a, "b", b, "c", c)));

        final Optional<Coefficients> exact = Coefficients.of(left);
        final double approximate = Math.pow(b, 2) - 4 * a * c;
        final Optional<ExactNumber> exactDiscriminant = exact.map(Coefficients::discriminant);
        final int sign = exactDiscriminant.map(ExactNumber::signum).orElse((int) Math.signum(approximate));
        final String discriminant = exactDiscriminant.map(ExactNumber::toLatex).orElseGet(() -> Latex.number(approximate));
        steps.add(Step.of("quadratic.discriminant", "\\Delta = b^{2} - 4ac = " + factor(b) + "^{2} - 4 \\cdot "
                + factor(a) + " \\cdot " + factor(c) + " = " + discriminant,
                exactDiscriminant.isPresent() ? values("Δ", exactDiscriminant.get()) : values("Δ", approximate)));

        final String twoA = Latex.number(2 * a);
        if (sign < 0 && complex) {
            addComplexSteps(discriminant, Latex.number(-b), twoA, steps);
        } else if (sign < 0) {
            steps.add(Step.of("quadratic.noRealRoots", "\\Delta < 0 \\Rightarrow " + x + " \\in \\varnothing"));
        } else if (sign == 0) {
            final String root = exact.map(e -> e.sortedRoots().get(0).toLatex()).orElseGet(() -> Latex.number(-b / (2 * a)));
            steps.add(Step.of("quadratic.doubleRoot", x + " = \\frac{-b}{2a} = \\frac{" + Latex.number(-b) + "}{"
                    + twoA + "} = " + root));
        } else {
            final String radical = "\\sqrt{" + discriminant + "}";
            steps.add(Step.of("quadratic.formula", x + " = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{"
                    + Latex.number(-b) + " \\pm " + radical + "}{" + twoA + "}"));
            if (exact.isPresent()) {
                final String simplified = exactDiscriminant.get().sqrt().orElseThrow().toLatex();
                if (!simplified.equals(radical)) {
                    steps.add(Step.of("quadratic.simplifyRoot", radical + " = " + simplified));
                }
                final List<ExactNumber> roots = exact.get().sortedRoots();
                steps.add(Step.of("quadratic.roots", x + " = " + roots.get(0).toLatex() + " \\text{ or } " + x + " = "
                        + roots.get(1).toLatex(), values("x₁", roots.get(0), "x₂", roots.get(1))));
            } else {
                final double first = (-b + Math.sqrt(approximate)) / (2 * a);
                final double second = (-b - Math.sqrt(approximate)) / (2 * a);
                final double smaller = Math.min(first, second);
                final double larger = Math.max(first, second);
                steps.add(Step.of("quadratic.roots", x + " = " + Latex.number(smaller) + " \\text{ or } " + x + " = "
                        + Latex.number(larger), values("x₁", smaller, "x₂", larger)));
            }
        }
        return steps;
    }

    /** Adds the steps after a negative discriminant that give the two complex roots. */
    private void addComplexSteps(final String discriminant, final String minusB, final String twoA,
                                 final List<Step> steps) {
        final String x = variableLatex();
        final String radical = "\\sqrt{" + discriminant + "}";
        steps.add(Step.of("quadratic.complexFormula", x + " = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{"
                + minusB + " \\pm " + radical + "}{" + twoA + "}"));
        // A negative number starts with its sign, so what follows is its absolute value
        final String withI = "i\\sqrt{" + discriminant.substring(1) + "}";
        final String simplified = rootOfDiscriminant().toLatex();
        steps.add(Step.of("quadratic.imaginaryRoot", radical + " = " + withI
                + (simplified.equals(withI) ? "" : " = " + simplified)));
        final ComplexNumber upper = upperRoot();
        final ComplexNumber lower = upper.conjugate();
        steps.add(Step.of("quadratic.complexRoots", x + " = " + lower.toLatex() + " \\text{ or } " + x + " = "
                + upper.toLatex(), values("x₁", lower, "x₂", upper)));
    }
}
