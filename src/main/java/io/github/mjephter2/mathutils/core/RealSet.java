package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.internal.StringUtils;
import io.github.mjephter2.mathutils.sets.FiniteSet;
import io.github.mjephter2.mathutils.sets.MathSet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * An immutable set of real numbers: a union of intervals and single values, such as
 * (-∞, 0) ∪ (0, ∞) or [0, 1) ∪ {2}. It is what a function's domain and range are made of.
 *
 * <p>The set is kept in one canonical form: its intervals are sorted, and no two of them overlap
 * or meet at a bound either includes, so [0, 1) and [1, 2] are stored as [0, 2]. Two sets with
 * the same values are therefore equal however they were built.
 *
 * <p>It shares the set operations of {@link MathSet} with
 * {@link FiniteSet}.
 */
public final class RealSet implements MathSet<Double, RealSet> {

    private static final RealSet EMPTY = new RealSet(List.of());
    private static final RealSet ALL = new RealSet(List.of(Range.all()));

    /**
     * Sorted intervals that neither overlap nor touch at an included bound.
     */
    private final List<Range> intervals;

    private RealSet(final List<Range> canonicalIntervals) {
        this.intervals = List.copyOf(canonicalIntervals);
    }

    /**
     * {@return the set with no values}
     */
    public static RealSet empty() {
        return EMPTY;
    }

    /**
     * {@return every real number, (-∞, ∞)}
     */
    public static RealSet all() {
        return ALL;
    }

    /**
     * The values in any of the given intervals.
     * @param intervals - the intervals, in any order; they may overlap
     * @return the union of the intervals
     */
    public static RealSet of(final Range... intervals) {
        return of(Arrays.asList(intervals));
    }

    /**
     * The values in any of the given intervals.
     * @param intervals - the intervals, in any order; they may overlap
     * @return the union of the intervals, or the empty set for no intervals
     * @throws IllegalArgumentException when an interval is null
     */
    public static RealSet of(final Collection<Range> intervals) {
        if (intervals.stream().anyMatch(interval -> interval == null)) {
            throw new IllegalArgumentException("A RealSet cannot hold a null interval");
        }
        if (intervals.isEmpty()) {
            return EMPTY;
        }
        return new RealSet(Range.union(new ArrayList<>(intervals)));
    }

    /**
     * The set holding just the given values.
     * @param values - finite values, in any order; repeats are ignored
     * @return the set {values}, or the empty set for no values
     * @throws IllegalArgumentException when a value is infinite or NaN
     */
    public static RealSet ofValues(final double... values) {
        return of(Arrays.stream(values).mapToObj(Range::singleton).toList());
    }

    /**
     * {@return the intervals of this set, sorted, none overlapping or touching at an included bound}
     * The list cannot be changed.
     */
    public List<Range> getIntervals() {
        return this.intervals;
    }

    /**
     * {@return whether this set has no values}
     */
    @Override
    public boolean isEmpty() {
        return this.intervals.isEmpty();
    }

    /**
     * {@return whether this set is every real number}
     */
    public boolean isAll() {
        return this.equals(ALL);
    }

    /**
     * {@return whether the value is in this set} NaN and infinite values never are.
     * @param value the value to look for
     */
    public boolean contains(final double value) {
        return Double.isFinite(value) && this.intervals.stream().anyMatch(interval -> interval.includes(value));
    }

    /**
     * {@return whether the value is in this set} Null, NaN and infinite values never are.
     */
    @Override
    public boolean contains(final Double value) {
        return value != null && this.contains(value.doubleValue());
    }

    /**
     * {@return whether every value of the other set is in this set} The empty set is in every set.
     * The same as {@link #isSupersetOf}.
     * @param other the other set
     */
    public boolean containsAll(final RealSet other) {
        return other.difference(this).isEmpty();
    }

    /**
     * {@return whether every value of this set is in the other set: A ⊆ B}
     */
    @Override
    public boolean isSubsetOf(final RealSet other) {
        return other.containsAll(this);
    }

    /**
     * {@return whether this set is a subset of the other set and not equal to it: A ⊂ B}
     */
    @Override
    public boolean isProperSubsetOf(final RealSet other) {
        return this.isSubsetOf(other) && !this.equals(other);
    }

    /**
     * {@return whether every value of the other set is in this set: A ⊇ B} The same as {@link #containsAll}.
     */
    @Override
    public boolean isSupersetOf(final RealSet other) {
        return this.containsAll(other);
    }

    /**
     * {@return whether this set is a superset of the other set and not equal to it: A ⊃ B}
     */
    @Override
    public boolean isProperSupersetOf(final RealSet other) {
        return other.isProperSubsetOf(this);
    }

    /**
     * {@return whether this set and the other set have no value in common: A ∩ B = ∅}
     */
    @Override
    public boolean isDisjointFrom(final RealSet other) {
        return this.intersection(other).isEmpty();
    }

    /**
     * {@return the values in this set, the other set, or both}
     */
    @Override
    public RealSet union(final RealSet other) {
        final List<Range> combined = new ArrayList<>(this.intervals);
        combined.addAll(other.intervals);
        return of(combined);
    }

    /**
     * {@return the values in both this set and the other set}
     */
    @Override
    public RealSet intersection(final RealSet other) {
        return new RealSet(Range.intersection(this.intervals, other.intervals));
    }

    /**
     * {@return the values in this set that are not in the other set}
     */
    @Override
    public RealSet difference(final RealSet other) {
        return this.intersection(other.complement());
    }

    /**
     * {@return the values in exactly one of this set and the other set: A △ B, which is (A \ B) ∪ (B \ A)}
     */
    @Override
    public RealSet symmetricDifference(final RealSet other) {
        return this.difference(other).union(other.difference(this));
    }

    /**
     * {@return the values of a universe that are not in this set: U \ A} {@link #complement()} is the
     * complement in every real number.
     * @throws IllegalArgumentException when this set has a value outside the universe
     */
    @Override
    public RealSet complementIn(final RealSet universe) {
        if (!this.isSubsetOf(universe)) {
            throw new IllegalArgumentException(this + " is not a subset of the universe " + universe);
        }
        return universe.difference(this);
    }

    /**
     * {@return the real numbers not in this set} The complement of the empty set is every real number,
     * and the other way round.
     */
    public RealSet complement() {
        final List<Range> gaps = new ArrayList<>();
        double gapStart = Double.NEGATIVE_INFINITY;
        boolean includeGapStart = false;
        for (final Range interval : this.intervals) {
            final double lower = interval.getLowerBound();
            // Intervals are sorted and apart, so lower is never below gapStart. When they are equal,
            // the gap is the single value there, and only when neither side includes it.
            if (lower > gapStart || includeGapStart) {
                gaps.add(new Range(gapStart, lower, includeGapStart, !interval.isIncludeLowerBound()));
            }
            gapStart = interval.getUpperBound();
            includeGapStart = !interval.isIncludeUpperBound();
        }
        if (gapStart < Double.POSITIVE_INFINITY) {
            gaps.add(new Range(gapStart, Double.POSITIVE_INFINITY, includeGapStart, false));
        }
        return new RealSet(gaps);
    }

    /**
     * {@return the least upper bound: the largest upper bound, whether or not it is included}
     * [0, 1) ∪ {2} gives 2, and [0, ∞) gives +∞.
     * @throws ArithmeticException when the set is empty
     */
    public double supremum() {
        return Range.supremum(this.intervals);
    }

    /**
     * {@return the greatest lower bound: the smallest lower bound, whether or not it is included}
     * (0, 1] gives 0, and (-∞, 0) gives -∞.
     * @throws ArithmeticException when the set is empty
     */
    public double infimum() {
        return Range.infimum(this.intervals);
    }

    /**
     * Two sets are equal when they hold the same values.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof RealSet set && this.intervals.equals(set.intervals);
    }

    @Override
    public int hashCode() {
        return this.intervals.hashCode();
    }

    /**
     * {@return the set in interval notation, such as "(-∞, 0) ∪ {1} ∪ [2, 3]", or "∅" when it is empty}
     */
    @Override
    public String toString() {
        return toString(Map.of());
    }

    /**
     * {@return the set written as {@link #toString()} writes it, with each bound that has an exact
     * value written exactly, such as {@code (-√2, √2)} or {@code [1/3, ∞)}}
     * @param exactValues the exact value of each bound that has one, keyed by the bound; never null
     * @throws NullPointerException when the map is null
     */
    public String toString(final Map<Double, ? extends ExactValue> exactValues) {
        if (exactValues == null) {
            throw new NullPointerException("The exact values cannot be null");
        }
        if (this.intervals.isEmpty()) {
            return "∅";
        }
        return this.intervals.stream().map(interval -> print(interval, exactValues))
                .collect(StringUtils.joining(" ∪ "));
    }

    private static String print(final Range interval, final Map<Double, ? extends ExactValue> exactValues) {
        if (interval.getLowerBound() == interval.getUpperBound()) {
            return "{" + printBound(interval.getLowerBound(), exactValues) + "}";
        }
        return (interval.isIncludeLowerBound() ? "[" : "(") + printBound(interval.getLowerBound(), exactValues) + ", "
                + printBound(interval.getUpperBound(), exactValues) + (interval.isIncludeUpperBound() ? "]" : ")");
    }

    private static String printBound(final double bound, final Map<Double, ? extends ExactValue> exactValues) {
        if (bound == Double.POSITIVE_INFINITY) {
            return "∞";
        } else if (bound == Double.NEGATIVE_INFINITY) {
            return "-∞";
        }
        final ExactValue exact = exactValues.get(bound + 0.0);
        return exact != null ? exact.toString() : Double.toString(bound + 0.0);
    }
}
