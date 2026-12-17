package io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations;

import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.Equation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.HashMap;
import java.util.stream.Stream;

/**
 * Class representing a polynomial equation.
 */
@Getter
public class PolynomialEquation implements Equation {

    private final PolynomialFunction leftSide;
    private final PolynomialFunction rightSide;
    private int degree;
    HashMap<Range, Integer> solutions;

    /**
     * Constructs a PolynomialEquation with provided left and right side expressions.
     * Automatically reduces the right side to zero.
     * @param left - left side of the equation
     * @param right - right side of the equation
     */
    public PolynomialEquation(final PolynomialFunction left, final PolynomialFunction right) {
        if (left == null || right == null) {
            throw new IllegalArgumentException("Null argument(s) passed.");
        }
        // Reduce the right side to zero: left - right = 0. The polynomials passed in are unchanged.
        this.leftSide = left.subtract(right);
        this.rightSide = right.subtract(right);
        this.solutions = new HashMap<>();
        this.degree = computeDegree();
    }

    /**
     * Computes the degree of the polynomial equation.
     */
    private int computeDegree() {
        return Stream.of(this.leftSide.getTerms(), this.rightSide.getTerms())
                .map(terms -> terms.stream()
                        .mapToInt(PolynomialTerm::getExponent)
                        .max()
                        .orElse(0))
                .max(Integer::compareTo)
                .orElse(0);
    }

    /**
     * Solves left - right = 0. The solutions map each root, as a single-point range, to its
     * multiplicity. Degrees 1 and 2 use {@link LinearEquation} and {@link QuadraticEquation}.
     * A higher degree uses {@link PolynomialFunction#realRoots}, and a root's multiplicity is the
     * number of derivatives (starting from the polynomial itself) that are 0 there: x³ - x² gives
     * 0 twice and 1 once. Degree 0 has no solution, unless both sides are equal, when every x is a
     * solution: {@link Range#all()} mapped to -1, as in {@code GeneralEquation}.
     */
    @Override
    public void solve() {
        if (this.degree == 0) {
            this.solutions = new HashMap<>();
            if (this.leftSide.isZeroFunction()) {
                this.solutions.put(Range.all(), -1);
            }
        } else if (this.degree == 1) {
            final LinearEquation linearEquation =  new LinearEquation(this.leftSide, this.rightSide);
            linearEquation.solve();
            this.solutions = linearEquation.getSolutions();
        } else if (this.degree == 2) {
            final QuadraticEquation quadraticEquation = new QuadraticEquation(this.leftSide, this.rightSide);
            quadraticEquation.solve();
            this.solutions = new HashMap<>(quadraticEquation.getSolutions());
        } else {
            this.solutions = new HashMap<>();
            for (final double root : PolynomialFunction.realRoots(this.leftSide)) {
                this.solutions.put(Range.singleton(root), multiplicity(this.leftSide, root));
            }
        }
    }

    /**
     * How many times a root repeats: the number of derivatives p, p', p'', ... that are 0 at it,
     * each within a tolerance relative to the size of its terms there.
     */
    private static int multiplicity(final PolynomialFunction polynomial, final double root) {
        final int degree = polynomial.getDegree();
        int count = 0;
        for (int k = 0; k < degree; k++) {
            double value = 0;
            double scale = 0;
            for (final PolynomialTerm term : polynomial.getTerms()) {
                final int exponent = term.getExponent();
                if (exponent < k) {
                    continue;
                }
                double factor = term.getCoefficient();
                for (int j = 0; j < k; j++) {
                    factor *= exponent - j;
                }
                final double termValue = factor * Math.pow(root, exponent - k);
                value += termValue;
                scale += Math.abs(termValue);
            }
            if (Math.abs(value) > 1e-9 * Math.max(1, scale)) {
                break;
            }
            count++;
        }
        return Math.max(count, 1);
    }

    /** The sum of the coefficients of the polynomial's terms with the given exponent. */
    static double coefficient(final PolynomialFunction polynomial, final int exponent) {
        return polynomial.getTerms().stream()
                .filter(term -> term.getExponent() == exponent)
                .mapToDouble(PolynomialTerm::getCoefficient)
                .sum();
    }

    public HashMap<Double, Integer> solutionRangeToDouble() {
        final HashMap<Double, Integer> result = new HashMap<>();
        for (Range range : this.solutions.keySet()) {
            result.put(range.getLowerBound(), this.solutions.get(range));
        }
        return result;
    }
}
