package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * An equation whose sides are polynomials, or sums, products and quotients of polynomials, solved
 * over the real or the complex numbers: each side is written as one fraction, both sides are
 * multiplied by the denominators, and the roots of the polynomial equation left that make a
 * denominator 0 are thrown out. So 2/x + 3/(x + 1) = 1 becomes 5x + 2 = x² + x, whose roots 2 ± √6
 * both solve it, and 1/x = -x becomes 1 = -x², whose only roots are -i and i.
 */
final class FractionEquation {

    /** How far a root worked out numerically can be from the zero of a denominator that it is, relative to its size. */
    private static final double TOLERANCE = 1e-9;

    private final Fraction left;
    private final Fraction right;
    private final PolynomialFunction clearedLeft;
    private final PolynomialFunction clearedRight;
    private final List<PolynomialFunction> nonZero;
    private final String varName;

    private FractionEquation(final Fraction left, final Fraction right, final String varName) {
        this.left = left;
        this.right = right;
        final CommonDenominator common = CommonDenominator.of(left.denominator, right.denominator);
        this.clearedLeft = left.numerator.multiplyBy(common.firstFactor);
        this.clearedRight = right.numerator.multiplyBy(common.secondFactor);
        this.nonZero = joined(left.nonZero, right.nonZero);
        this.varName = varName;
    }

    /**
     * {@return the equation, or empty when a side is not made of polynomials alone}
     * @param left the left side
     * @param right the right side
     * @param varName the variable of the equation
     */
    static Optional<FractionEquation> of(final UnivariateFunction left, final UnivariateFunction right,
            final String varName) {
        final Optional<Fraction> leftFraction = Fraction.of(left, varName);
        final Optional<Fraction> rightFraction = Fraction.of(right, varName);
        return leftFraction.isPresent() && rightFraction.isPresent()
                ? Optional.of(new FractionEquation(leftFraction.get(), rightFraction.get(), varName))
                : Optional.empty();
    }

    /** {@return the real solutions: roots, or every number where no denominator is 0} */
    EquationSolution solve() {
        final EquationSolution cleared = new PolynomialEquation(this.clearedLeft, this.clearedRight).solve();
        if (isUndefinedEverywhere()) {
            return EquationSolution.none();
        } else if (!cleared.intervals().isEmpty()) {
            final double[] zeros = this.nonZero.stream().map(PolynomialFunction::realRoots).flatMap(List::stream)
                    .mapToDouble(Double::doubleValue).toArray();
            return EquationSolution.everywhereOn(cleared.intervals().difference(RealSet.ofValues(zeros)));
        }
        final Map<Double, PolynomialFunction> excluded = excluded(cleared);
        final Map<ExactValue, Integer> exact = new LinkedHashMap<>();
        final Map<Double, Integer> approximate = new TreeMap<>();
        cleared.roots().forEach((root, multiplicity) -> {
            final ExactValue value = cleared.exactValues().get(root);
            if (excluded.containsKey(root)) {
                return;
            }
            if (value != null) {
                exact.put(value, multiplicity);
            } else {
                approximate.put(root, multiplicity);
            }
        });
        return EquationSolution.ofExactValuesAndRoots(exact, approximate);
    }

    /** {@return the real roots of the cleared equation that make a denominator 0, each with that denominator} */
    private Map<Double, PolynomialFunction> excluded(final EquationSolution cleared) {
        final Map<Double, PolynomialFunction> excluded = new TreeMap<>();
        for (final PolynomialFunction denominator : this.nonZero) {
            final List<Double> zeros = PolynomialFunction.realRoots(denominator);
            for (final double root : cleared.roots().keySet()) {
                final boolean isZero = cleared.exactValues().get(root) instanceof ExactNumber number
                        ? denominator.evaluateExactly(number).signum() == 0
                        : zeros.stream().anyMatch(zero -> Math.abs(root - zero) <= TOLERANCE * Math.max(1, Math.abs(root)));
                if (isZero) {
                    excluded.putIfAbsent(root, denominator);
                }
            }
        }
        return excluded;
    }

    /**
     * {@return the real solutions and their steps: {@code fractionEquation.clearDenominator}, or
     * {@code fractionEquation.clearDenominators} for several, the steps of the polynomial equation left,
     * {@code fractionEquation.excluded} for each root that makes a
     * denominator 0, and, when there is one or every number but the zeros of the denominators is a
     * solution, {@code fractionEquation.solutions}} There are no steps when a denominator is 0 for
     * every number.
     */
    Solution<EquationSolution> solveWithSteps() {
        final EquationSolution answer = solve();
        if (isUndefinedEverywhere()) {
            return new Solution<>(answer, List.of());
        }
        final List<Step> steps = new ArrayList<>();
        steps.add(clearDenominator());
        steps.addAll(GeneralEquation.polynomialSteps(this.clearedLeft, this.clearedRight));
        final EquationSolution cleared = new PolynomialEquation(this.clearedLeft, this.clearedRight).solve();
        final Map<Double, PolynomialFunction> excluded = excluded(cleared);
        excluded.forEach((root, denominator) -> {
            final ExactValue value = cleared.exactValues().get(root);
            steps.add(excluded(value != null ? value.toLatex() : Latex.rounded(root),
                    value != null ? value.toString() : Latex.rounded(root), denominator));
        });
        if (!answer.intervals().isEmpty()) {
            steps.add(solutions(Latex.set(answer.intervals())));
        } else if (!excluded.isEmpty()) {
            steps.add(solutions(GeneralEquation.pointsLatex(answer)));
        }
        return new Solution<>(answer, steps);
    }

    /** {@return the step that multiplies both sides by the denominators, worded for one or for several} */
    private Step clearDenominator() {
        final String cleared = this.clearedLeft.toLatex() + " = " + this.clearedRight.toLatex();
        return this.nonZero.size() > 1 ? Step.of("fractionEquation.clearDenominators", cleared)
                : Step.of("fractionEquation.clearDenominator", cleared);
    }

    private Step excluded(final String rootLatex, final String root, final PolynomialFunction denominator) {
        return Step.of("fractionEquation.excluded",
                Latex.variable(this.varName) + " = " + rootLatex + " \\Rightarrow " + denominator.toLatex() + " = 0",
                Map.of("variable", this.varName, "candidate", root));
    }

    private Step solutions(final String answerLatex) {
        return Step.of("fractionEquation.solutions", Latex.variable(this.varName) + " \\in " + answerLatex);
    }

    /**
     * {@return the solution over the complex numbers}
     * @throws UnsupportedOperationException when every number but the zeros of a denominator is one
     */
    ComplexSolution solveComplex() {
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
     * {@return the solution over the complex numbers and its steps: those of the polynomial equation when neither side has a
     * denominator; otherwise {@code fractionEquation.clearDenominator}, or
     * {@code fractionEquation.clearDenominators} for several, the steps of the polynomial equation left, and, when a root makes a denominator 0, {@code fractionEquation.excluded} for
     * each such root and {@code fractionEquation.solutions}} There are no steps when a denominator is
     * 0 for every number.
     */
    Solution<ComplexSolution> solveComplexWithSteps() {
        final ComplexSolution answer = solveComplex();
        if (isUndefinedEverywhere()) {
            return new Solution<>(answer, List.of());
        }
        final List<Step> steps = new ArrayList<>();
        if (!this.left.isPolynomial || !this.right.isPolynomial) {
            steps.add(clearDenominator());
        }
        final PolynomialEquation equation = new PolynomialEquation(this.clearedLeft, this.clearedRight);
        if (equation.getDegree() <= 2) {
            steps.addAll(new QuadraticEquation(this.clearedLeft, this.clearedRight).solveComplexWithSteps().steps());
        }
        final Map<ComplexNumber, PolynomialFunction> excluded = excluded(equation.solveComplex());
        excluded.forEach((root, denominator) -> steps.add(excluded(root.toLatex(), root.toString(), denominator)));
        if (!excluded.isEmpty()) {
            steps.add(solutions(answer.toLatex()));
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
     * A polynomial that two denominators both divide: the larger one when the other divides it, so x²
     * for x and x², else their product.
     * @param denominator the common denominator
     * @param firstFactor what the first denominator is multiplied by to give it
     * @param secondFactor what the second denominator is multiplied by to give it
     */
    private record CommonDenominator(PolynomialFunction denominator, PolynomialFunction firstFactor,
            PolynomialFunction secondFactor) {

        static CommonDenominator of(final PolynomialFunction first, final PolynomialFunction second) {
            final PolynomialFunction one = PolynomialFunction.constant(1, "c", first.getVarName());
            return quotient(second, first).map(factor -> new CommonDenominator(second, factor, one))
                    .or(() -> quotient(first, second).map(factor -> new CommonDenominator(first, one, factor)))
                    .orElseGet(() -> new CommonDenominator(first.multiplyBy(second), second, first));
        }

        /** {@return dividend / divisor, when it is a polynomial that gives exactly the dividend times the divisor} */
        private static Optional<PolynomialFunction> quotient(final PolynomialFunction dividend, final PolynomialFunction divisor) {
            if (divisor.isZeroFunction()) {
                return Optional.empty();
            }
            final int degree = divisor.getDegree();
            PolynomialFunction quotient = PolynomialFunction.constant(0, "q", dividend.getVarName());
            PolynomialFunction rest = dividend;
            for (int k = dividend.getDegree() - degree; k >= 0; k--) {
                final PolynomialFunction term = new PolynomialFunction(List.of(new PolynomialTerm(
                        coefficient(rest, k + degree) / coefficient(divisor, degree), dividend.getVarName(), k)),
                        "q", dividend.getVarName());
                quotient = quotient.add(term);
                rest = rest.subtract(term.multiplyBy(divisor));
            }
            return quotient.multiplyBy(divisor).equals(dividend) ? Optional.of(quotient) : Optional.empty();
        }

        private static double coefficient(final PolynomialFunction polynomial, final int exponent) {
            return polynomial.getTerms().stream().filter(term -> term.getExponent() == exponent)
                    .mapToDouble(PolynomialTerm::getCoefficient).sum();
        }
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
            final CommonDenominator common = CommonDenominator.of(this.denominator, other.denominator);
            return new Fraction(this.numerator.multiplyBy(common.firstFactor).add(other.numerator.multiplyBy(common.secondFactor)),
                    common.denominator, either, false);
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
