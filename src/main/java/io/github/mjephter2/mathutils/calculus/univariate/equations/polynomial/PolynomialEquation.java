package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.equations.ComplexSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.Equation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Class representing a polynomial equation.
 */
public class PolynomialEquation implements Equation {

    private final PolynomialFunction leftSide;
    private final PolynomialFunction rightSide;
    private final PolynomialFunction givenRightSide;
    private final int degree;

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
        this.givenRightSide = right;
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
     * Solves left - right = 0, giving each root with its multiplicity. Degrees 1 and 2 use {@link LinearEquation} and {@link QuadraticEquation}.
     * A higher degree with coefficients known exactly gets its rational roots exactly, and the
     * roots of what is left exactly when that is linear, quadratic or a·xⁿ + c, so x³ - 2x gives
     * -√2, 0 and √2 and x³ = 2 gives 2^(1/3). Otherwise it uses {@link PolynomialFunction#realRoots},
     * and a root's multiplicity is the
     * number of derivatives (starting from the polynomial itself) that are 0 there: x³ - x² gives
     * 0 twice and 1 once. Degree 0 has no solution, unless both sides are equal, when every x is a
     * solution.
     */
    @Override
    public EquationSolution solve() {
        if (this.degree == 0) {
            return this.leftSide.isZeroFunction() ? EquationSolution.everywhereOn(RealSet.all()) : EquationSolution.none();
        } else if (this.degree == 1) {
            return new LinearEquation(this.leftSide, this.rightSide).solve();
        } else if (this.degree == 2) {
            return new QuadraticEquation(this.leftSide, this.rightSide).solve();
        }
        final Optional<EquationSolution> exact = ExactPolynomialRoots.solve(this.leftSide);
        if (exact.isPresent()) {
            return exact.get();
        }
        final Map<Double, Integer> roots = new HashMap<>();
        for (final double root : PolynomialFunction.realRoots(this.leftSide)) {
            roots.put(root, multiplicity(this.leftSide, root));
        }
        return EquationSolution.ofRoots(roots);
    }

    /**
     * Solves left - right = 0 over the complex numbers, giving every root with its multiplicity, so
     * a polynomial of degree n has n roots counted that way: x³ = 8 gives -1 - i√3, -1 + i√3 and 2.
     * Degrees 1 and 2 are solved as {@link QuadraticEquation#solveComplex()} does.
     *
     * <p>When the coefficients are known exactly (see {@link ExactNumber#recognize(double)}), so are
     * the multiplicities, and these roots are given exactly:
     * <ul>
     *   <li>fractions, and the roots of quadratic factors with fractions as coefficients, such as
     *   x² + x + 1 in x⁵ + x + 1;</li>
     *   <li>the roots of a·xⁿ + c whose parts have an exact form, as all have for n = 3, 4 and 6;</li>
     *   <li>the roots of a·x²ᵏ + b·xᵏ + c when those of a·y² + b·y + c have exact k-th roots.</li>
     * </ul>
     * Any other root is worked out numerically and has doubles as parts.
     * @return the roots; no root or every number for an equation without the variable, such as 1 = 0
     * or x³ = x³
     * @since 2.0.0
     */
    public ComplexSolution solveComplex() {
        return this.degree <= 2 ? new QuadraticEquation(this.leftSide, this.rightSide).solveComplex()
                : ComplexSolution.ofRoots(ComplexPolynomialRoots.solve(this.leftSide));
    }

    /**
     * {@return how many times a root repeats: the number of derivatives p, p', p'', ..} that are 0 at it,
     * each within a tolerance relative to the size of its terms there.
     */
    static int multiplicity(final PolynomialFunction polynomial, final double root) {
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

    /** {@return the sum of the coefficients of the polynomial's terms with the given exponent} */
    static double coefficient(final PolynomialFunction polynomial, final int exponent) {
        return polynomial.getTerms().stream()
                .filter(term -> term.getExponent() == exponent)
                .mapToDouble(PolynomialTerm::getCoefficient)
                .sum();
    }

    /**
     * {@return the sum of the coefficients of the polynomial's terms with the given exponent, as
     * the exact number it stands for, or nothing when that cannot be told (see
     * {@link ExactNumber#recognize(double)})}
     * @param polynomial the polynomial
     * @param exponent the exponent
     */
    static Optional<ExactNumber> exactCoefficient(final PolynomialFunction polynomial, final int exponent) {
        return ExactNumber.recognize(coefficient(polynomial, exponent));
    }

    /**
     * Adds the step that moves every term to the left side, giving left - right = 0, written as
     * LaTeX such as {@code 2x - 4 = 0} (rule {@code equation.moveTermsLeft}). Nothing is added
     * when the right side was already 0.
     * @param steps the steps to add to
     */
    void addMoveTermsLeftStep(final List<Step> steps) {
        if (!this.givenRightSide.isZeroFunction()) {
            steps.add(Step.of("equation.moveTermsLeft", this.leftSide.toLatex() + " = 0"));
        }
    }

    /** {@return the variable written as LaTeX} */
    String variableLatex() {
        return Latex.variable(this.leftSide.getVarName());
    }

    /**
     * {@return a coefficient times a power of the variable, written as LaTeX: 1 and -1 are left
     * out, as in {@code x}, {@code -x} or {@code 3x}}
     * @param coefficient the coefficient; not 0
     * @param power the variable or its power, written as LaTeX
     */
    static String term(final double coefficient, final String power) {
        if (coefficient == 1) {
            return power;
        }
        return (coefficient == -1 ? "-" : Latex.number(coefficient)) + power;
    }

    /**
     * {@return named values written as plain text, in the order given: a double as {@link Latex#plainNumber(double)}
     * writes it and an exact or complex number as its {@code toString()}, such as {@code √2} or {@code 2i}}
     * @param namesAndValues each name followed by its value, a {@link Double}, an {@link ExactNumber}
     * or a {@link io.github.mjephter2.mathutils.core.ComplexNumber}
     */
    static Map<String, String> values(final Object... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            final Object value = namesAndValues[i + 1];
            values.put((String) namesAndValues[i], value instanceof Double number ? Latex.plainNumber(number)
                    : value.toString());
        }
        return values;
    }

    /**
     * {@return a number written as {@link Latex#number(double)} does, in parentheses when it is negative
     * or a fraction, as in (-2) or (1/3), so that it can be multiplied or squared}
     */
    static String factor(final double value) {
        final String number = Latex.number(value);
        return value < 0 || number.contains("\\frac") ? "\\left(" + number + "\\right)" : number;
    }

    /**
     * {@return the left side}
     */
    public PolynomialFunction getLeftSide() {
        return this.leftSide;
    }

    /**
     * {@return the right side}
     */
    public PolynomialFunction getRightSide() {
        return this.rightSide;
    }

    /**
     * {@return the degree}
     */
    public int getDegree() {
        return this.degree;
    }

    @Override
    public String toString() {
        return this.getLeftSide().formula() + " = " + this.getRightSide().formula();
    }
}
