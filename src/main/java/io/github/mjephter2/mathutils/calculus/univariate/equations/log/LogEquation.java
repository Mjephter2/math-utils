package io.github.mjephter2.mathutils.calculus.univariate.equations.log;

import io.github.mjephter2.mathutils.calculus.univariate.equations.Equation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * An equation log_b(p) = right side, solved by undoing the logarithm:
 * <ul>
 *   <li>log_b(p) = c, for a constant c: p = b^c;</li>
 *   <li>log_b(p) = log_b(q), with the same base: p = q.</li>
 * </ul>
 * Every candidate is checked in the original equation and kept only when both sides are defined
 * there (each logarithm's body is positive) and equal: ln(x²) = ln(2 - x) gives -2 and 1, while
 * ln(x - 5) = ln(2x - 7) gives nothing, since its only candidate 2 makes x - 5 negative.
 * <p>
 * The bodies can be polynomials, constants or products of those. The solution lists each root
 * with its multiplicity. When p = q holds for every x, the solution is the intervals where
 * p &gt; 0, as in {@link GeneralEquation}.
 * </p>
 */
public class LogEquation implements Equation {

    private final LogFunction leftSide;
    private final UnivariateFunction rightSide;

    /**
     * @throws UnsupportedOperationException for a base that is not positive or is 1, logarithms
     * of different bases, a right side that is neither a constant nor a logarithm, or a body that
     * is not a polynomial, a constant or a product of those
     */
    @Override
    public EquationSolution solve() {
        final double base = this.leftSide.getBase();
        if (!(base > 0) || base == 1) {
            throw new UnsupportedOperationException("A logarithm needs a positive base other than 1, not " + base);
        }
        final String varName = this.leftSide.getVarName();
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);

        final PolynomialFunction other;
        if (this.rightSide instanceof LogFunction rightLog) {
            if (rightLog.getBase() != base) {
                throw new UnsupportedOperationException("LogEquation only solves logarithms of the same base, not "
                        + base + " and " + rightLog.getBase());
            }
            // log_b(p) = log_b(q)  ⇔  p = q with p > 0
            other = asPolynomial(rightLog.getBody(), varName);
        } else {
            // log_b(p) = c  ⇔  p = b^c
            final PolynomialFunction right = asPolynomial(this.rightSide, varName);
            if (right.getDegree() > 0) {
                throw new UnsupportedOperationException("LogEquation only solves a logarithm equal to a constant or to"
                        + " another logarithm, not to " + this.rightSide.formula());
            }
            other = PolynomialFunction.constant(Math.pow(base, right.evaluate(0.0)), "b^c", varName);
        }

        final boolean holdsEverywhere = body.subtract(other).isZeroFunction();
        if (holdsEverywhere) {
            final PolynomialInequality positive = new PolynomialInequality(InequalityType.GREATER_THAN,
                    body, PolynomialFunction.constant(0, "zero", varName));
            return EquationSolution.everywhereOn(positive.solve());
        }

        final Map<Double, Integer> roots = new HashMap<>();
        new PolynomialEquation(body, other).solve().roots().forEach((root, multiplicity) -> {
            if (this.holdsAt(root)) {
                roots.put(root, multiplicity);
            }
        });
        return EquationSolution.ofRoots(roots);
    }

    /**
     * {@return whether the equation holds at a candidate x} The candidate solves p = q (or p = b^c), so the
     * two sides agree wherever the left logarithm is defined, that is where p(x) &gt; 0.
     */
    private boolean holdsAt(final double x) {
        return Double.isFinite(this.leftSide.evaluate(x));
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
        throw new UnsupportedOperationException("LogEquation only solves logarithms of polynomials, constants and their"
                + " products, not of " + function.getClass().getSimpleName());
    }

    LogEquation(final LogFunction leftSide, final UnivariateFunction rightSide) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Builds a {@link LogEquation} one value at a time; see {@link LogEquation#builder()}.
     */
    public static class LogEquationBuilder {
        private LogFunction leftSide;
        private UnivariateFunction rightSide;

        LogEquationBuilder() {
        }

        /**
         * Sets the left side.
         * @param leftSide the left side
         * @return this builder
         */
        public LogEquationBuilder leftSide(final LogFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * Sets the right side.
         * @param rightSide the right side
         * @return this builder
         */
        public LogEquationBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * {@return a new {@link LogEquation} with the values set on this builder}
         */
        public LogEquation build() {
            return new LogEquation(this.leftSide, this.rightSide);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static LogEquationBuilder builder() {
        return new LogEquationBuilder();
    }

    /**
     * {@return the left side}
     */
    public LogFunction getLeftSide() {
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
