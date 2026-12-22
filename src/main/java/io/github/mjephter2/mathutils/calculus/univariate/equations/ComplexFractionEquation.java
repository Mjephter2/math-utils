package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An equation whose sides are polynomials, or sums, products and quotients of polynomials, solved
 * over the complex numbers: each side is written as one fraction, both sides are multiplied by the
 * denominators, and the roots of the polynomial equation left that make a denominator 0 are thrown
 * out. So 1/x = -x becomes 1 = -x², whose roots -i and i both solve it.
 */
final class ComplexFractionEquation {

    /** How far a root worked out numerically can be from the zero of a denominator that it is, relative to its size. */
    private static final double TOLERANCE = 1e-9;

    private final Fraction left;
    private final Fraction right;
    private final PolynomialFunction clearedLeft;
    private final PolynomialFunction clearedRight;
    private final List<PolynomialFunction> nonZero;
    private final String varName;

    private ComplexFractionEquation(final Fraction left, final Fraction right, final String varName) {
        this.left = left;
        this.right = right;
        final boolean shared = left.denominator.equals(right.denominator);
        this.clearedLeft = shared ? left.numerator : left.numerator.multiplyBy(right.denominator);
        this.clearedRight = shared ? right.numerator : right.numerator.multiplyBy(left.denominator);
        this.nonZero = joined(left.nonZero, right.nonZero);
        this.varName = varName;
    }

    /**
     * {@return the equation, or empty when a side is not made of polynomials alone}
     * @param left the left side
     * @param right the right side
     * @param varName the variable of the equation
     */
    static Optional<ComplexFractionEquation> of(final UnivariateFunction left, final UnivariateFunction right,
            final String varName) {
        final Optional<Fraction> leftFraction = Fraction.of(left, varName);
        final Optional<Fraction> rightFraction = Fraction.of(right, varName);
        return leftFraction.isPresent() && rightFraction.isPresent()
                ? Optional.of(new ComplexFractionEquation(leftFraction.get(), rightFraction.get(), varName))
                : Optional.empty();
    }

    /**
     * {@return the solution}
     * @throws UnsupportedOperationException when every number but the zeros of a denominator is one
     */
    ComplexSolution solve() {
        final ComplexSolution cleared = new PolynomialEquation(this.clearedLeft, this.clearedRight).solveComplex();
        if (isUndefinedEverywhere()) {
            return ComplexSolution.none();
        } else if (cleared.isEveryNumber()) {
            if (this.nonZero.isEmpty()) {
                return cleared;
            }
            throw new UnsupportedOperationException("Every complex number solves the equation except where a "
                    + "denominator is 0, which a ComplexSolution cannot hold");
        }
        final Map<ComplexNumber, PolynomialFunction> excluded = excluded(cleared);
        final Map<ComplexNumber, Integer> kept = new LinkedHashMap<>(cleared.roots());
        kept.keySet().removeAll(excluded.keySet());
        return ComplexSolution.ofRoots(kept);
    }

    /** {@return whether a denominator is 0 for every number, as in 1/(x - x)} */
    private boolean isUndefinedEverywhere() {
        return this.nonZero.stream().anyMatch(PolynomialFunction::isZeroFunction);
    }

    /** {@return the roots of the cleared equation that make a denominator 0, each with that denominator} */
    private Map<ComplexNumber, PolynomialFunction> excluded(final ComplexSolution cleared) {
        final Map<ComplexNumber, PolynomialFunction> excluded = new LinkedHashMap<>();
        for (final PolynomialFunction denominator : this.nonZero) {
            final PolynomialFunction zero = PolynomialFunction.constant(0, "z", this.varName);
            final Map<ComplexNumber, Integer> zeros = new PolynomialEquation(denominator, zero).solveComplex().roots();
            for (final ComplexNumber root : cleared.roots().keySet()) {
                if (zeros.keySet().stream().anyMatch(other -> same(root, other))) {
                    excluded.putIfAbsent(root, denominator);
                }
            }
        }
        return excluded;
    }

    /** {@return whether two roots are the same number: equal when both are exact, else within the tolerance} */
    private static boolean same(final ComplexNumber root, final ComplexNumber other) {
        return root.isExact() && other.isExact() ? root.equals(other)
                : root.subtract(other).modulus() <= TOLERANCE * Math.max(1, root.modulus());
    }

    /**
     * {@return the solution and its steps: those of the polynomial equation when neither side has a
     * denominator; otherwise {@code fractionEquation.clearDenominator}, the steps of the polynomial
     * equation left, and, when a root makes a denominator 0, {@code fractionEquation.excluded} for
     * each such root and {@code fractionEquation.solutions}} There are no steps when a denominator is
     * 0 for every number.
     */
    Solution<ComplexSolution> solveWithSteps() {
        final ComplexSolution answer = solve();
        if (isUndefinedEverywhere()) {
            return new Solution<>(answer, List.of());
        }
        final String cleared = this.clearedLeft.toLatex() + " = " + this.clearedRight.toLatex();
        final List<Step> steps = new ArrayList<>();
        if (!this.left.isPolynomial || !this.right.isPolynomial) {
            steps.add(Step.of("fractionEquation.clearDenominator", cleared));
        }
        final PolynomialEquation equation = new PolynomialEquation(this.clearedLeft, this.clearedRight);
        if (equation.getDegree() <= 2) {
            steps.addAll(new QuadraticEquation(this.clearedLeft, this.clearedRight).solveComplexWithSteps().steps());
        }
        final Map<ComplexNumber, PolynomialFunction> excluded = excluded(equation.solveComplex());
        final String x = Latex.variable(this.varName);
        excluded.forEach((root, denominator) -> steps.add(Step.of("fractionEquation.excluded",
                x + " = " + root.toLatex() + " \\Rightarrow " + denominator.toLatex() + " = 0",
                Map.of("variable", this.varName, "candidate", root.toString()))));
        if (!excluded.isEmpty()) {
            steps.add(Step.of("fractionEquation.solutions", x + " \\in " + answer.toLatex()));
        }
        return new Solution<>(answer, steps);
    }

    /** {@return the polynomials of both lists, each once} */
    private static List<PolynomialFunction> joined(final List<PolynomialFunction> first,
            final List<PolynomialFunction> second) {
        final List<PolynomialFunction> all = new ArrayList<>(first);
        second.stream().filter(polynomial -> !all.contains(polynomial)).forEach(all::add);
        return all;
    }

    /**
     * A function written as one fraction of polynomials.
     * @param numerator the numerator
     * @param denominator the denominator
     * @param nonZero the polynomials, other than numbers that are not 0, that are 0 where the
     * function is undefined: more than the denominator, as 1/(1/x) is x but undefined at 0
     * @param isPolynomial whether the function was a polynomial to begin with
     */
    private record Fraction(PolynomialFunction numerator, PolynomialFunction denominator,
            List<PolynomialFunction> nonZero, boolean isPolynomial) {

        /** {@return the function as one fraction, or empty when it is not made of polynomials alone} */
        static Optional<Fraction> of(final UnivariateFunction function, final String varName) {
            final Optional<PolynomialFunction> polynomial = GeneralEquation.asPolynomial(function, varName);
            if (polynomial.isPresent()) {
                return Optional.of(new Fraction(polynomial.get(), number(1, varName), List.of(), true));
            } else if (function instanceof RationalFunction fraction) {
                return of(fraction.getNumerator(), varName)
                        .flatMap(top -> of(fraction.getDenominator(), varName).map(top::over));
            } else if (function instanceof CompositeFunction product) {
                final List<UnivariateFunction> factors = new ArrayList<>();
                final PolynomialFunction coefficient = number(ZeroProduct.flatten(product, factors), varName);
                Optional<Fraction> total = Optional.of(new Fraction(coefficient, number(1, varName), List.of(), false));
                for (final UnivariateFunction factor : factors) {
                    total = total.flatMap(all -> of(factor, varName).map(all::times));
                }
                return total;
            } else if (function instanceof ComplexFunction sum) {
                Optional<Fraction> total = Optional.of(new Fraction(number(0, varName), number(1, varName), List.of(), false));
                for (final CompositeFunction term : sum.getFunctions()) {
                    total = total.flatMap(all -> of(term, varName).map(all::plus));
                }
                return total;
            }
            return Optional.empty();
        }

        private static PolynomialFunction number(final double value, final String varName) {
            return PolynomialFunction.constant(value, "c", varName);
        }

        private Fraction plus(final Fraction other) {
            final List<PolynomialFunction> either = joined(this.nonZero, other.nonZero);
            if (this.denominator.equals(other.denominator)) {
                return new Fraction(this.numerator.add(other.numerator), this.denominator, either, false);
            }
            return new Fraction(this.numerator.multiplyBy(other.denominator).add(other.numerator.multiplyBy(this.denominator)),
                    this.denominator.multiplyBy(other.denominator), either, false);
        }

        private Fraction times(final Fraction other) {
            return new Fraction(this.numerator.multiplyBy(other.numerator),
                    this.denominator.multiplyBy(other.denominator), joined(this.nonZero, other.nonZero), false);
        }

        private Fraction over(final Fraction other) {
            final boolean isNumber = other.numerator.getDegree() == 0 && !other.numerator.isZeroFunction();
            return new Fraction(this.numerator.multiplyBy(other.denominator),
                    this.denominator.multiplyBy(other.numerator), joined(joined(this.nonZero, other.nonZero),
                            isNumber ? List.of() : List.of(other.numerator)), false);
        }
    }
}
