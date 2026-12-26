package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.internal.ZeroTerms;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An inequality between any two univariate functions. For now it can be solved when each side is
 * made of polynomials alone: a polynomial, or a sum, product or quotient of them, such as
 * (x - 1)/(x + 2) &lt;= 0 or 1/x &lt; x. Terms that are 0 wherever they are defined, such as
 * 0&middot;ln(x), may be added to them. Only numbers where both sides are defined are solutions.
 */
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
        final Optional<FractionInequality> fraction = FractionInequality.of(leftSide, rightSide, type);
        if (fraction.isPresent()) {
            return fraction.get().solve();
        }
        final Optional<GeneralInequality> withoutZeros = withoutZeroTerms();
        if (withoutZeros.isPresent()) {
            return withoutZeros.get().solve().intersection(leftSide.getDomain()).intersection(rightSide.getDomain());
        }
        throw new UnsupportedOperationException("Unimplemented solver for provided inputs: " + this);
    }

    /**
     * {@return the exact value of each finite bound of {@link #solve()}'s answer that has one,
     * keyed by the bound as it appears there, as {@link PolynomialInequality#exactValues()} gives
     * them, such as -√2 and √2 for x² &lt; 2, or -√2, 0 and √2 for 1/x &lt; x/2}
     * @throws UnsupportedOperationException when a side is not made of polynomials alone, as
     * {@link #solve()} does
     */
    public Map<Double, ExactValue> exactValues() {
        if (leftSide instanceof PolynomialFunction left && rightSide instanceof PolynomialFunction right) {
            return new PolynomialInequality(type, left, right).exactValues();
        }
        final Optional<FractionInequality> fraction = FractionInequality.of(leftSide, rightSide, type);
        if (fraction.isPresent()) {
            return fraction.get().exactValues();
        }
        final Optional<GeneralInequality> withoutZeros = withoutZeroTerms();
        if (withoutZeros.isPresent()) {
            final List<ExactValue> known = new ArrayList<>(withoutZeros.get().exactValues().values());
            known.addAll(ExactBounds.domainValuesOf(List.of(leftSide, rightSide)));
            return ExactBounds.valuesOf(solve(), known);
        }
        throw new UnsupportedOperationException("Unimplemented solver for provided inputs: " + this);
    }

    /**
     * {@return the inequality without the terms that are 0 wherever they are defined, such as 0/x,
     * when a side has one}
     */
    private Optional<GeneralInequality> withoutZeroTerms() {
        final Optional<UnivariateFunction> left = ZeroTerms.leaveOut(leftSide, leftSide.getVarName());
        final Optional<UnivariateFunction> right = ZeroTerms.leaveOut(rightSide, rightSide.getVarName());
        return left.isEmpty() && right.isEmpty() ? Optional.empty()
                : Optional.of(new GeneralInequality(left.orElse(leftSide), right.orElse(rightSide), type));
    }

    GeneralInequality(final UnivariateFunction leftSide, final UnivariateFunction rightSide, final InequalityType type) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
        this.type = type;
    }

    /**
     * Builds a {@link GeneralInequality} one value at a time; see {@link GeneralInequality#builder()}.
     */
    public static class GeneralInequalityBuilder {
        private UnivariateFunction leftSide;
        private UnivariateFunction rightSide;
        private InequalityType type;

        GeneralInequalityBuilder() {
        }

        /**
         * Sets the left side.
         * @param leftSide the left side
         * @return this builder
         */
        public GeneralInequalityBuilder leftSide(final UnivariateFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * Sets the right side.
         * @param rightSide the right side
         * @return this builder
         */
        public GeneralInequalityBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * Sets the type.
         * @param type the type
         * @return this builder
         */
        public GeneralInequalityBuilder type(final InequalityType type) {
            this.type = type;
            return this;
        }

        /**
         * {@return a new {@link GeneralInequality} with the values set on this builder}
         */
        public GeneralInequality build() {
            return new GeneralInequality(this.leftSide, this.rightSide, this.type);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static GeneralInequalityBuilder builder() {
        return new GeneralInequalityBuilder();
    }

    /**
     * {@return the left side}
     */
    public UnivariateFunction getLeftSide() {
        return this.leftSide;
    }

    /**
     * {@return the right side}
     */
    public UnivariateFunction getRightSide() {
        return this.rightSide;
    }

    /**
     * {@return the type}
     */
    public InequalityType getType() {
        return this.type;
    }

    @Override
    public String toString() {
        return this.getLeftSide().formula() + " " + this.getType().getSymbol() + " " + this.getRightSide().formula();
    }
}
