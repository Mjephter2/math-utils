package io.github.mjephter2.mathutils.calculus.univariate.models.inequalities;

import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;

@Getter
public class PolynomialInequality implements Inequality {

    private static final Logger LOGGER = Logger.getLogger(PolynomialInequality.class.getName());

    private PolynomialFunction leftSide;
    private PolynomialFunction rightSide;
    private InequalityType type;
    private int degree;
    private List<Range> solution;

    public PolynomialInequality(final InequalityType type, final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        if (leftSide == null || rightSide == null) {
            throw new IllegalArgumentException("Null argument(s) passed.");
        }

        this.type = type;
        this.leftSide = leftSide;
        this.rightSide = rightSide;

        this.reduce();
    }

    /** Moves everything to the left side: left - right (type) 0. The polynomials passed in are unchanged. */
    protected void reduce() {
        this.leftSide = this.leftSide.subtract(this.rightSide);
        this.rightSide = this.rightSide.subtract(this.rightSide);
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
    public void solve() {
        // This may be redundant
        this.reduce();

        // If both sides are linear equations, solve as a linear inequality
        if (leftSide.getDegree() <= 1 && rightSide.getDegree() <= 1) {
            final LinearInequality linearInequality = new LinearInequality(this.type, this.leftSide, this.rightSide);
            linearInequality.solve();
            this.solution = linearInequality.getSolution();
            return;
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

        // Join each run of kept pieces into one range
        final List<Range> result = new ArrayList<>();
        int i = 0;
        while (i < pieces.size()) {
            if (!kept.get(i)) {
                i++;
                continue;
            }
            final Range first = pieces.get(i);
            while (i + 1 < pieces.size() && kept.get(i + 1)) {
                i++;
            }
            final Range last = pieces.get(i);
            result.add(new Range(first.getLowerBound(), last.getUpperBound(),
                    first.isIncludeLowerBound(), last.isIncludeUpperBound()));
            i++;
        }
        this.solution = result;
    }

    /** Whether a value of left - right with this sign (-1, 0 or 1) satisfies the inequality. */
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

    /** A point strictly between two neighbouring roots, either of which may be infinite. */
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
}
