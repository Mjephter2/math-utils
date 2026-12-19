package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * An equation √p = q, solved by squaring both sides. Squaring can add false solutions (where
 * √p = -q), so every candidate is checked in the original equation and kept only when both sides
 * are defined there and equal: √(x + 2) = x gives 2 but not -1.
 * <p>
 * The body p and the right side q can each be a polynomial, a constant, or a product of
 * polynomials and constants. The right side can also be the square root of one of those, when
 * the equation becomes p = q.
 * </p>
 * <p>
 * The solution lists each root with its multiplicity in the squared equation. When the squared
 * equation holds for every x (as for √(x²) = x), the solution is the intervals where the original
 * equation holds, as in {@link GeneralEquation}.
 * </p>
 */
public final class SquareRootEquation implements Equation {

    private static final double TOLERANCE = 1e-9;

    private final SquareRootFunction leftSide;
    private final UnivariateFunction rightSide;

    /**
     * @throws UnsupportedOperationException when the body or the right side is not one of the
     * supported kinds
     */
    @Override
    public EquationSolution solve() {
        final String varName = this.leftSide.getVarName();
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);

        final PolynomialFunction squaredLeft;
        final PolynomialFunction squaredRight;
        // Where the original equation holds when the squared one holds for every x
        final PolynomialFunction mustBeNonNegative;
        if (this.rightSide instanceof SquareRootFunction rightRoot) {
            // √p = √q  ⇔  p = q with p ≥ 0
            squaredLeft = body;
            squaredRight = asPolynomial(rightRoot.getBody(), varName);
            mustBeNonNegative = body;
        } else {
            // √p = q  ⇔  p = q² with q ≥ 0
            final PolynomialFunction right = asPolynomial(this.rightSide, varName);
            squaredLeft = body;
            squaredRight = right.power(2);
            mustBeNonNegative = right;
        }

        final boolean squaredHoldsEverywhere = squaredLeft.subtract(squaredRight).isZeroFunction();
        if (squaredHoldsEverywhere) {
            final PolynomialInequality holds = new PolynomialInequality(InequalityType.GREATER_THAN_OR_EQUAL_TO,
                    mustBeNonNegative, PolynomialFunction.constant(0, "zero", varName));
            return EquationSolution.everywhereOn(holds.solve());
        }

        final Map<Double, Integer> roots = new HashMap<>();
        new PolynomialEquation(squaredLeft, squaredRight).solve().roots().forEach((root, multiplicity) -> {
            if (this.holdsAt(root)) {
                roots.put(root, multiplicity);
            }
        });
        return EquationSolution.ofRoots(roots);
    }

    /** {@return whether both sides are defined and equal at x} */
    private boolean holdsAt(final double x) {
        final double left = this.leftSide.evaluate(x);
        final double right = this.rightSide.evaluate(x);
        // a NaN on either side makes the comparison false
        return Math.abs(left - right) <= TOLERANCE * Math.max(1, Math.abs(left));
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
        throw new UnsupportedOperationException("Square root equations are only solved for polynomials, constants and"
                + " their products and square roots, not " + function.getClass().getSimpleName());
    }

    SquareRootEquation(final SquareRootFunction leftSide, final UnivariateFunction rightSide) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Builds a {@link SquareRootEquation} one value at a time; see {@link SquareRootEquation#builder()}.
     */
    public static class SquareRootEquationBuilder {
        private SquareRootFunction leftSide;
        private UnivariateFunction rightSide;

        SquareRootEquationBuilder() {
        }

        /**
         * Sets the left side.
         * @param leftSide the left side
         * @return this builder
         */
        public SquareRootEquationBuilder leftSide(final SquareRootFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * Sets the right side.
         * @param rightSide the right side
         * @return this builder
         */
        public SquareRootEquationBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * {@return a new {@link SquareRootEquation} with the values set on this builder}
         */
        public SquareRootEquation build() {
            return new SquareRootEquation(this.leftSide, this.rightSide);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static SquareRootEquationBuilder builder() {
        return new SquareRootEquationBuilder();
    }

    /**
     * {@return the left side}
     */
    public SquareRootFunction getLeftSide() {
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
