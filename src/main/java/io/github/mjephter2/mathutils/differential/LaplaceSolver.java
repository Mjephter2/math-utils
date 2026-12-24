package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.RationalReader.Fraction;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Solves a linear differential equation with constant coefficients and starting values at 0 with the Laplace
 * transform, and shows the work. The transform Y of the solution y solves A(s)·Y = I(s) + F(s), where A is the
 * characteristic polynomial, I comes from the starting values, and F is the transform of the right side.
 */
final class LaplaceSolver {

    /** The letters that partial fractions use for unknown numbers. */
    private static final String UNKNOWNS = "ABCDFGHJK";

    private final DifferentialEquation equation;
    private final List<ExactNumber> coefficients;
    private final ExponentialPolynomial rightSide;
    private final List<ExactNumber> values;
    /** The variable of the transforms. */
    private final String variable;
    /** The name of the transform of the solution. */
    private final String name;
    private final List<RationalTerm> transformed;
    /** I(s). */
    private final ExactPolynomial starting;
    private final InverseLaplace inverse;

    private LaplaceSolver(final DifferentialEquation equation, final List<ExactNumber> coefficients,
                          final ExponentialPolynomial rightSide, final List<ExactNumber> values, final String variable,
                          final String name, final List<RationalTerm> transformed, final ExactPolynomial starting,
                          final InverseLaplace inverse) {
        this.equation = equation;
        this.coefficients = coefficients;
        this.rightSide = rightSide;
        this.values = values;
        this.variable = variable;
        this.name = name;
        this.transformed = transformed;
        this.starting = starting;
        this.inverse = inverse;
    }

    /**
     * {@return the solver, or nothing when the transform of the solution has no exact partial fractions}
     * @param equation the equation
     * @param coefficients a_0 to a_n
     * @param rightSide the right side
     * @param values the starting values at 0 of the function and its derivatives, n of them
     * @throws ArithmeticException when two different square roots meet
     */
    static Optional<LaplaceSolver> of(final DifferentialEquation equation, final List<ExactNumber> coefficients,
                                      final ExponentialPolynomial rightSide, final List<ExactNumber> values) {
        final String function = equation.functionName();
        final String variable = Stream.of("s", "p", "z").filter(letter -> !letter.equals(function)
                && !letter.equals(equation.variableName())).findFirst().orElseThrow();
        final String name = Stream.of(function.toUpperCase(Locale.ROOT), "Y", "X", "W").filter(letter ->
                !letter.equals(function) && !letter.equals(equation.variableName()) && !UNKNOWNS.contains(letter))
                .findFirst().orElseThrow();
        final List<RationalTerm> transformed = LaplaceTransform.terms(rightSide);
        ExactPolynomial starting = ExactPolynomial.ZERO;
        for (int order = 1; order < coefficients.size(); order++) {
            starting = starting.plus(startingPart(values, order).times(coefficients.get(order)));
        }
        Fraction right = new Fraction(starting, ExactPolynomial.ONE);
        for (final RationalTerm term : transformed) {
            right = right.plus(Fraction.of(term));
        }
        final Fraction whole = right.over(new ExactPolynomial(coefficients));
        final ExactPolynomial fromStart = starting;
        return InverseLaplace.of(whole, variable, equation.variableName()).map(inverse -> new LaplaceSolver(equation,
                coefficients, rightSide, values, variable, name, transformed, fromStart, inverse));
    }

    /** {@return what the starting values take away from sᵏ·Y in the transform of the k-th derivative} */
    private static ExactPolynomial startingPart(final List<ExactNumber> values, final int order) {
        final List<ExactNumber> part = new ArrayList<>();
        for (int i = order - 1; i >= 0; i--) {
            part.add(values.get(i));
        }
        return new ExactPolynomial(part);
    }

    /** {@return the solution} */
    DifferentialSolution solution() {
        return new DifferentialSolution(ExpressionParser.parseRelation(this.equation.functionName() + " = "
                + this.inverse.text()), List.of());
    }

    /** {@return the steps that lead to it} */
    List<Step> steps() {
        final String function = this.equation.functionName();
        final List<Step> steps = new ArrayList<>();
        final String standard = LinearSolver.standardForm(function, this.equation.variableName(), this.coefficients,
                this.rightSide);
        if (!standard.equals(this.equation.toLatex())) {
            steps.add(Step.of("differential.standardForm", standard));
        }
        final List<WrittenTerm> left = new ArrayList<>();
        for (int order = this.coefficients.size() - 1; order >= 0; order--) {
            final ExactNumber coefficient = this.coefficients.get(order);
            if (coefficient.signum() == 0) {
                continue;
            }
            if (order == 0) {
                left.add(new WrittenTerm(coefficient, this.name));
                continue;
            }
            final String transform = derivative(order);
            left.add(new WrittenTerm(coefficient, transform.contains(" ") ? "(" + transform + ")" : transform));
            steps.add(Step.of("laplace.derivative", LaplaceTransform.transformOf(EquationReader.derivativeLatex(
                    Latex.variable(function), order)) + " = " + general(order) + " = " + LaplaceTransform.latex(transform),
                    Map.of("Y", this.name, "y", function)));
        }
        final String right = RationalTerm.sum(this.transformed, this.variable);
        if (!this.transformed.isEmpty()) {
            final String text = SolutionText.sum(SolutionText.terms(this.rightSide, this.equation.variableName()));
            steps.add(new Step("laplace.rightSide", LaplaceTransform.transformOf(LaplaceTransform.latex(text)) + " = "
                    + LaplaceTransform.latex(right), Map.of(), LaplaceTransform.steps(this.rightSide,
                    this.equation.variableName(), this.variable)));
        }
        final String both = LaplaceTransform.latex(SolutionText.sum(left)) + " = " + LaplaceTransform.latex(right);
        steps.add(Step.of("laplace.bothSides", both));
        final String collected = LaplaceTransform.latex("(" + RationalTerm.polynomial(this.coefficients, this.variable) + ")*"
                + this.name) + " = " + LaplaceTransform.latex(collected(right));
        if (!collected.equals(both)) {
            steps.add(Step.of("laplace.collect", collected, Map.of("Y", this.name)));
        }
        final String fraction = LaplaceTransform.latex(this.inverse.factored());
        steps.add(Step.of("laplace.solveFor", Latex.variable(this.name) + " = " + fraction, Map.of("Y", this.name)));
        steps.add(new Step("laplace.back", Latex.variable(function) + " = " + InverseLaplace.inverseOf(fraction) + " = "
                + LaplaceTransform.latex(this.inverse.text()), Map.of("Y", this.name), this.inverse.steps(fraction)));
        return steps;
    }

    /** {@return the transform of a derivative with the starting values in it, such as s^2*Y - s - 2} */
    private String derivative(final int order) {
        final ExactPolynomial part = startingPart(this.values, order).times(ExactNumber.of(-1));
        return SolutionText.power(this.variable, order) + "*" + this.name + (part.isZero() ? ""
                : added(RationalTerm.polynomial(part.coefficients(), this.variable)));
    }

    /** {@return the transform of a derivative for any starting values as LaTeX, such as s²Y - s·y(0) - y'(0)} */
    private String general(final int order) {
        final StringBuilder general = new StringBuilder(LaplaceTransform.latex(SolutionText.power(this.variable, order) + "*"
                + this.name));
        for (int i = 0; i < order; i++) {
            final String power = SolutionText.power(this.variable, order - 1 - i);
            general.append(" - ").append(power.isEmpty() ? "" : LaplaceTransform.latex(power) + " \\cdot ")
                    .append(EquationReader.derivativeLatex(Latex.variable(this.equation.functionName()), i))
                    .append("\\left(0\\right)");
        }
        return general.toString();
    }

    /** {@return the right side with the part of the starting values added} */
    private String collected(final String right) {
        if (this.starting.isZero()) {
            return right;
        }
        final String part = RationalTerm.polynomial(this.starting.coefficients(), this.variable);
        return this.transformed.isEmpty() ? part : right + added(part);
    }

    /** {@return the text that adds a sum to what stands before it} */
    private static String added(final String sum) {
        return sum.startsWith("-") ? " - " + sum.substring(1) : " + " + sum;
    }
}
