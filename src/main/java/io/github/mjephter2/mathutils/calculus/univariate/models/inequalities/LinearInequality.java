package io.github.mjephter2.mathutils.calculus.univariate.models.inequalities;


import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;


/**
 * Class representing an inequality
 */
@Getter
public class LinearInequality implements Inequality {

    private static final Logger LOGGER = Logger.getLogger(LinearInequality.class.getName());

    private InequalityType type;
    private PolynomialFunction leftSide;
    private PolynomialFunction rightSide;
    private List<Range> solution;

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
    public void solve() {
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
                default -> throw new IllegalArgumentException("Unsupported inequality type " + this.type);
            };
            this.solution = holds ? Collections.singletonList(Range.all()) : Collections.emptyList();
            return;
        }

        final double bound = constant / slope + 0.0;
        // Dividing by a negative slope flips the inequality (= and ≠ have no direction to flip)
        final InequalityType solvedType = slope < 0
                && this.type != InequalityType.NOT_EQUAL_TO && this.type != InequalityType.EQUAL_TO
                ? InequalityType.reverse(this.type)
                : this.type;
        this.solution = switch (solvedType) {
            case LESS_THAN -> Collections.singletonList(Range.lessThan(bound));
            case LESS_THAN_OR_EQUAL_TO -> Collections.singletonList(Range.atMost(bound));
            case GREATER_THAN -> Collections.singletonList(Range.greaterThan(bound));
            case GREATER_THAN_OR_EQUAL_TO -> Collections.singletonList(Range.atLeast(bound));
            case NOT_EQUAL_TO -> Range.allExcept(bound);
            case EQUAL_TO -> Collections.singletonList(Range.singleton(bound));
            default -> throw new IllegalArgumentException("Unsupported inequality type " + solvedType);
        };
    }

    /** The sum of a side's coefficients for the given exponent (0 when it has none). */
    private static double coefficient(final PolynomialFunction side, final int exponent) {
        return side.getTerms().stream()
                .filter(term -> term.getExponent() == exponent)
                .mapToDouble(PolynomialTerm::getCoefficient)
                .sum();
    }

    public String toString() {
        return this.leftSide.printBody() + " " +  this.type.getSymbol() + " " + this.rightSide.printBody();
    }
}
