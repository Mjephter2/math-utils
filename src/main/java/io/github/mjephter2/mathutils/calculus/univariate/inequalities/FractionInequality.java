package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.ExactBounds;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * An inequality whose sides are polynomials, or sums, products and quotients of polynomials, such
 * as (x - 1)/(x + 2) &lt;= 0. Which side is larger can only change where the sides are equal or
 * where a denominator is 0, so those points cut the real line into intervals that are each kept or
 * not from one point inside.
 */
final class FractionInequality {

    /** How far two points worked out numerically can be from each other and still be the same, relative to their size. */
    private static final double TOLERANCE = 1e-9;

    private static final UnivariateFunction ZERO = new ConstantFunction("z", 0);

    private final UnivariateFunction left;
    private final UnivariateFunction right;
    private final InequalityType type;
    private final List<UnivariateFunction> denominators = new ArrayList<>();

    private FractionInequality(final UnivariateFunction left, final UnivariateFunction right, final InequalityType type) {
        this.left = left;
        this.right = right;
        this.type = type;
        addDenominators(left, this.denominators);
        addDenominators(right, this.denominators);
    }

    /** {@return the inequality, or empty when a side is not made of polynomials alone} */
    static Optional<FractionInequality> of(final UnivariateFunction left, final UnivariateFunction right,
            final InequalityType type) {
        return isMadeOfPolynomials(left) && isMadeOfPolynomials(right)
                ? Optional.of(new FractionInequality(left, right, type)) : Optional.empty();
    }

    /** {@return whether the function is a polynomial, or a sum, product or quotient of polynomials} */
    private static boolean isMadeOfPolynomials(final UnivariateFunction function) {
        if (function instanceof RationalFunction fraction) {
            return isMadeOfPolynomials(fraction.getNumerator()) && isMadeOfPolynomials(fraction.getDenominator());
        } else if (function instanceof CompositeFunction product) {
            return product.getRadicalFactors().isEmpty() && product.getExponentialFunctions().isEmpty()
                    && product.getTrigonometricFunctions().isEmpty()
                    && Stream.concat(product.getRationalFunctions().stream(), product.getOthers().stream())
                            .allMatch(FractionInequality::isMadeOfPolynomials);
        } else if (function instanceof ComplexFunction sum) {
            return sum.getFunctions().stream().allMatch(FractionInequality::isMadeOfPolynomials);
        }
        return function instanceof PolynomialFunction || function instanceof ConstantFunction;
    }

    /** {@return the numbers where both sides are defined and the inequality holds} */
    RealSet solve() {
        final List<Point> gaps = new ArrayList<>();
        for (final UnivariateFunction denominator : this.denominators) {
            final EquationSolution zeros = whereEqual(denominator, ZERO);
            if (!zeros.intervals().isEmpty()) {
                // 0 wherever it is defined, so the side is defined nowhere
                return RealSet.empty();
            }
            addNew(gaps, zeros);
        }
        final EquationSolution equal = whereEqual(this.left, this.right);
        if (!equal.intervals().isEmpty()) {
            return this.type.holds(0) ? equal.intervals() : RealSet.empty();
        }
        final List<Point> points = new ArrayList<>(gaps);
        addNew(points, equal);
        final List<Double> roots = points.subList(gaps.size(), points.size()).stream().map(Point::value).toList();

        final List<Range> kept = new ArrayList<>();
        double previous = Double.NEGATIVE_INFINITY;
        for (final double point : points.stream().map(Point::value).sorted().toList()) {
            addIfKept(kept, previous, point);
            if (this.type.holds(0) && roots.contains(point)) {
                kept.add(Range.singleton(point));
            }
            previous = point;
        }
        addIfKept(kept, previous, Double.POSITIVE_INFINITY);
        return RealSet.of(kept);
    }

    /**
     * {@return the exact value of each finite bound of {@link #solve()}'s answer that has one, keyed
     * by the bound as it appears there}
     */
    Map<Double, ExactValue> exactValues() {
        final List<ExactValue> known = new ArrayList<>(whereEqual(this.left, this.right).exactValues().values());
        this.denominators.forEach(denominator -> known.addAll(whereEqual(denominator, ZERO).exactValues().values()));
        return ExactBounds.valuesOf(solve(), known);
    }

    /** Adds every denominator in the function, also those inside a numerator or another denominator. */
    private static void addDenominators(final UnivariateFunction function, final List<UnivariateFunction> denominators) {
        if (function instanceof RationalFunction fraction) {
            denominators.add(fraction.getDenominator());
            addDenominators(fraction.getNumerator(), denominators);
            addDenominators(fraction.getDenominator(), denominators);
        } else if (function instanceof CompositeFunction product) {
            product.getRationalFunctions().forEach(factor -> addDenominators(factor, denominators));
            product.getOthers().forEach(factor -> addDenominators(factor, denominators));
        } else if (function instanceof ComplexFunction sum) {
            sum.getFunctions().forEach(term -> addDenominators(term, denominators));
        }
    }

    /** {@return where two functions made of polynomials are equal} */
    private static EquationSolution whereEqual(final UnivariateFunction first, final UnivariateFunction second) {
        return GeneralEquation.builder().leftSide(first).rightSide(second).build().solve();
    }

    /** Adds the roots of the solution that are not among the points yet. */
    private static void addNew(final List<Point> points, final EquationSolution solution) {
        for (final double root : solution.roots().keySet()) {
            final Point point = new Point(root, solution.exactValues().get(root));
            if (points.stream().noneMatch(point::isSameAs)) {
                points.add(point);
            }
        }
    }

    /**
     * A number where the comparison can change.
     * @param value the number
     * @param exact its exact value, or null when only the double is known
     */
    private record Point(double value, ExactValue exact) {

        /** {@return whether both stand for the same number: equal when both are exact, else within the tolerance} */
        boolean isSameAs(final Point other) {
            return this.exact != null && other.exact != null ? this.exact.equals(other.exact)
                    : Math.abs(this.value - other.value) <= TOLERANCE * Math.max(1, Math.abs(this.value));
        }
    }

    /** Adds the open interval between two neighbouring points when the inequality holds inside it. */
    private void addIfKept(final List<Range> kept, final double from, final double to) {
        if (this.type.holds(signAt(PolynomialInequality.pointInside(from, to)))) {
            kept.add(Range.open(from, to));
        }
    }

    /**
     * {@return the sign of left - right at a point, from the exact values of the sides there when
     * they have them, so that sides that are nearly equal are still told apart}
     */
    private double signAt(final double point) {
        final ExactNumber x = ExactNumber.of(point);
        return this.left.exactValueAt(x).orElse(null) instanceof ExactNumber leftValue
                && this.right.exactValueAt(x).orElse(null) instanceof ExactNumber rightValue
                ? leftValue.subtract(rightValue).signum()
                : Math.signum(this.left.evaluate(point) - this.right.evaluate(point));
    }
}
