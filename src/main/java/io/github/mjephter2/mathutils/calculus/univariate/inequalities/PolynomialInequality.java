package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * An inequality between two polynomials. It is stored as left - right compared with 0.
 */
public final class PolynomialInequality implements Inequality {

    private static final Logger LOGGER = Logger.getLogger(PolynomialInequality.class.getName());

    private final PolynomialFunction leftSide;
    private final PolynomialFunction rightSide;
    private final InequalityType type;
    private final int degree;

    /**
     * The inequality left (type) right, stored as left - right (type) 0.
     * @param type the comparison between the sides
     * @param leftSide the left side
     * @param rightSide the right side
     * @throws IllegalArgumentException when a side is null
     */
    public PolynomialInequality(final InequalityType type, final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        if (leftSide == null || rightSide == null) {
            throw new IllegalArgumentException("Null argument(s) passed.");
        }

        this.type = type;
        // Move everything to the left side: left - right (type) 0. The polynomials passed in are unchanged.
        this.leftSide = leftSide.subtract(rightSide);
        this.rightSide = rightSide.subtract(rightSide);
        this.degree = computeDegree();
    }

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
     * Solves left - right (type) 0. Degree 0 and 1 go to {@link LinearInequality}. A higher degree
     * uses the real roots of left - right ({@link PolynomialFunction#realRoots}): the polynomial
     * keeps one sign between two neighbouring roots, so each gap is kept or not from its sign at
     * one point inside, and each root (where the polynomial is 0) is kept for ≤, ≥ and =.
     * Neighbouring kept pieces are joined, so x² ≥ 0 gives (-∞, ∞) and x² - 4 ≥ 0 gives
     * (-∞, -2] ∪ [2, ∞). EQUAL_TO is an equation rather than an inequality: it gives the roots,
     * and a warning is logged.
     */
    @Override
    public RealSet solve() {
        // A linear left side is solved as a linear inequality
        if (this.degree <= 1) {
            return new LinearInequality(this.type, this.leftSide, this.rightSide).solve();
        }

        if (this.type == InequalityType.EQUAL_TO) {
            LOGGER.warning(() -> "Inequality " + this.leftSide + " = 0 presented as equality; solving it as an equation.");
        }

        final List<Double> roots = PolynomialFunction.realRoots(this.leftSide);

        // The pieces of the real line in order: gap, root, gap, root, ..., gap
        final List<Range> pieces = new ArrayList<>();
        final List<Boolean> kept = new ArrayList<>();
        double previous = Double.NEGATIVE_INFINITY;
        for (final double root : roots) {
            pieces.add(Range.open(previous, root));
            kept.add(holds(Math.signum(this.leftSide.evaluate(pointInside(previous, root)))));
            pieces.add(Range.closed(root, root));
            kept.add(holds(0));
            previous = root;
        }
        pieces.add(Range.open(previous, Double.POSITIVE_INFINITY));
        kept.add(holds(Math.signum(this.leftSide.evaluate(pointInside(previous, Double.POSITIVE_INFINITY)))));

        // Kept pieces that meet (a gap and its kept root) join into one interval
        final List<Range> result = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            if (kept.get(i)) {
                result.add(pieces.get(i));
            }
        }
        return RealSet.of(result);
    }

    /** {@return whether a value of left - right with this sign (-1, 0 or 1) satisfies the inequality} */
    private boolean holds(final double sign) {
        return switch (this.type) {
            case LESS_THAN -> sign < 0;
            case LESS_THAN_OR_EQUAL_TO -> sign <= 0;
            case GREATER_THAN -> sign > 0;
            case GREATER_THAN_OR_EQUAL_TO -> sign >= 0;
            case NOT_EQUAL_TO -> sign != 0;
            case EQUAL_TO -> sign == 0;
        };
    }

    /** {@return a point strictly between two neighbouring roots, either of which may be infinite} */
    private static double pointInside(final double low, final double high) {
        if (Double.isInfinite(low) && Double.isInfinite(high)) {
            return 0;
        } else if (Double.isInfinite(low)) {
            return high - 1;
        } else if (Double.isInfinite(high)) {
            return low + 1;
        }
        return (low + high) / 2;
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
     * {@return the type}
     */
    public InequalityType getType() {
        return this.type;
    }

    /**
     * {@return the degree}
     */
    public int getDegree() {
        return this.degree;
    }

    @Override
    public String toString() {
        return this.getLeftSide().formula() + " " + this.getType().getSymbol() + " " + this.getRightSide().formula();
    }
}
