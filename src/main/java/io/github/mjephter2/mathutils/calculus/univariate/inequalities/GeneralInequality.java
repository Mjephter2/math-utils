package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.RealSet;

public final class GeneralInequality implements Inequality {

    private final UnivariateFunction leftSide;
    private final UnivariateFunction rightSide;
    private final InequalityType type;

    @Override
    public RealSet solve() {
        // If both sides are polynomials, solve as a polynomial inequality
        if (leftSide instanceof PolynomialFunction left && rightSide instanceof PolynomialFunction right) {
            return new PolynomialInequality(type, left, right).solve();
        }
        throw new UnsupportedOperationException("Unimplemented solver for provided inputs: " + this);
    }

    GeneralInequality(final UnivariateFunction leftSide, final UnivariateFunction rightSide, final InequalityType type) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
        this.type = type;
    }

    public static class GeneralInequalityBuilder {
        private UnivariateFunction leftSide;
        private UnivariateFunction rightSide;
        private InequalityType type;

        GeneralInequalityBuilder() {
        }

        /**
         * @return {@code this}.
         */
        public GeneralInequalityBuilder leftSide(final UnivariateFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public GeneralInequalityBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public GeneralInequalityBuilder type(final InequalityType type) {
            this.type = type;
            return this;
        }

        public GeneralInequality build() {
            return new GeneralInequality(this.leftSide, this.rightSide, this.type);
        }
    }

    public static GeneralInequalityBuilder builder() {
        return new GeneralInequalityBuilder();
    }

    public UnivariateFunction getLeftSide() {
        return this.leftSide;
    }

    public UnivariateFunction getRightSide() {
        return this.rightSide;
    }

    public InequalityType getType() {
        return this.type;
    }

    @Override
    public String toString() {
        return this.getLeftSide().formula() + " " + this.getType().getSymbol() + " " + this.getRightSide().formula();
    }
}
