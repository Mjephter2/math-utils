package io.github.mjephter2.mathutils.calculus.univariate.inequalities;


import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.logging.Logger;

/**
 * An inequality between two polynomials of degree 1 or less, such as 2x + 1 {@code <} x + 4.
 */
public final class LinearInequality implements Inequality {

    private static final Logger LOGGER = Logger.getLogger(LinearInequality.class.getName());

    private final InequalityType type;
    private final PolynomialFunction leftSide;
    private final PolynomialFunction rightSide;

    /**
     * The inequality left (type) right between two polynomials of degree 1 or less.
     * @param type the comparison between the sides
     * @param leftSide the left side
     * @param rightSide the right side
     * @throws IllegalArgumentException when a side is null or has a degree above 1
     */
    public LinearInequality(final InequalityType type, final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        if (leftSide == null || rightSide == null) {
            throw new IllegalArgumentException("Null argument(s) passed.");
        }

        if (leftSide.getTerms().stream().anyMatch(term -> term.getExponent() > 1) ||
                rightSide.getTerms().stream().anyMatch(term -> term.getExponent() > 1)) {
            throw new IllegalArgumentException("Invalid degree(s) passed.");
        }

        this.type = type;
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Solves the inequality. Both sides are reduced to slope · x  (type)  constant, with
     * slope = (left x coefficient) - (right x coefficient) and
     * constant = (right constant) - (left constant). Either side may be the zero polynomial,
     * which has no terms (as in x ≥ 0).
     * <ul>
     *   <li>slope 0: the inequality 0 (type) constant holds for every x or for none.</li>
     *   <li>otherwise: x (type) constant / slope, with the type reversed when the slope is
     *   negative. NOT_EQUAL_TO gives every number except constant / slope.</li>
     *   <li>EQUAL_TO is an equation rather than an inequality: it is solved as one (the single
     *   point constant / slope, every x or none when the slope is 0) and a warning is logged.</li>
     * </ul>
     */
    @Override
    public RealSet solve() {
        final double slope = coefficient(this.leftSide, 1) - coefficient(this.rightSide, 1);
        final double constant = coefficient(this.rightSide, 0) - coefficient(this.leftSide, 0);

        if (this.type == InequalityType.EQUAL_TO) {
            LOGGER.warning(() -> "Inequality " + this + " presented as equality; solving it as an equation.");
        }

        if (slope == 0) {
            final boolean holds = switch (this.type) {
                case LESS_THAN -> 0 < constant;
                case LESS_THAN_OR_EQUAL_TO -> 0 <= constant;
                case GREATER_THAN -> 0 > constant;
                case GREATER_THAN_OR_EQUAL_TO -> 0 >= constant;
                case NOT_EQUAL_TO -> 0 != constant;
                case EQUAL_TO -> 0 == constant;
            };
            return holds ? RealSet.all() : RealSet.empty();
        }

        final double bound = constant / slope + 0.0;
        // Dividing by a negative slope flips the inequality (= and ≠ have no direction to flip)
        final InequalityType solvedType = slope < 0
                && this.type != InequalityType.NOT_EQUAL_TO && this.type != InequalityType.EQUAL_TO
                ? InequalityType.reverse(this.type)
                : this.type;
        return switch (solvedType) {
            case LESS_THAN -> RealSet.of(Range.lessThan(bound));
            case LESS_THAN_OR_EQUAL_TO -> RealSet.of(Range.atMost(bound));
            case GREATER_THAN -> RealSet.of(Range.greaterThan(bound));
            case GREATER_THAN_OR_EQUAL_TO -> RealSet.of(Range.atLeast(bound));
            case NOT_EQUAL_TO -> RealSet.ofValues(bound).complement();
            case EQUAL_TO -> RealSet.ofValues(bound);
        };
    }

    /** {@return the sum of a side's coefficients for the given exponent (0 when it has none)} */
    private static double coefficient(final PolynomialFunction side, final int exponent) {
        return side.getTerms().stream()
                .filter(term -> term.getExponent() == exponent)
                .mapToDouble(PolynomialTerm::getCoefficient)
                .sum();
    }

    @Override
    public String toString() {
        return this.leftSide.formula() + " " +  this.type.getSymbol() + " " + this.rightSide.formula();
    }

    /**
     * {@return the type}
     */
    public InequalityType getType() {
        return this.type;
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
}
