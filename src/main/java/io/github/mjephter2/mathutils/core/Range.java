package io.github.mjephter2.mathutils.core;


import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An immutable interval of real numbers, such as [0, 1), (-∞, 2] or the single value [3, 3].
 * Bounds are never null or NaN, the lower bound is never above the upper bound, an infinite bound
 * is never included, and a range always holds at least one value.
 */
public final class Range implements Comparable<Range> {

    /**
     * The lower bound of the range
     */
    private final double lowerBound;
    /**
     * Whether the lower bound is included in the range
     */
    private final boolean includeLowerBound;

    /**
     * The upper bound of the range
     */
    private final double upperBound;
    /**
     * Whether the upper bound is included in the range
     */
    private final boolean includeUpperBound;

    /**
     * Constructs a range of numbers
     * @param lowerBound - the lower bound of the range
     * @param upperBound - the upper bound of the range
     * @param includeLowerBound - whether the lower bound is included in the range
     * @param includeUpperBound - whether the upper bound is included in the range
     */
    public Range(final double lowerBound, final double upperBound, final boolean includeLowerBound, final boolean includeUpperBound) {
        if (validatedBounds(lowerBound, upperBound, includeLowerBound, includeUpperBound)) {
            this.lowerBound = lowerBound;
            this.upperBound = upperBound;
            this.includeLowerBound = includeLowerBound;
            this.includeUpperBound = includeUpperBound;
        } else {
            throw new IllegalArgumentException("Invalid bounds values provided");
        }
    }

    private static boolean validatedBounds(final double lowerBound, final double upperBound, final boolean includeLowerBound, final boolean includeUpperBound) {
        if (Double.isNaN(lowerBound) || Double.isNaN(upperBound)) {
            return false;
        }
        if ((includeLowerBound && Double.isInfinite(lowerBound)) || (includeUpperBound && Double.isInfinite(upperBound))) {
            return false;
        }
        final int comparison = Double.compare(lowerBound + 0.0, upperBound + 0.0);
        return comparison < 0 || (comparison == 0 && includeLowerBound && includeUpperBound);
    }

    /**
     * Returns a range of all numbers equal or greater than a specified lower bound
     * @param lowerBound - the lower bound of the range
     * @return a range of all numbers equal or greater than the lower bound
     */
    public static Range atLeast(final double lowerBound) {
        return new Range(lowerBound, Double.POSITIVE_INFINITY, true, false);
    }

    /**
     * Returns a range of all numbers strictly greater than a specified lower bound
     * @param lowerBound - the lower bound of the range
     * @return a range of all numbers strictly greater than the lower bound
     */
    public static Range greaterThan(final double lowerBound) {
        return new Range(lowerBound, Double.POSITIVE_INFINITY, false, false);
    }

    /**
     * Returns a range of all numbers less than or equal to a specified upper bound
     * @param upperBound - the upper bound of the range
     * @return a range of all numbers less than or equal to the upper bound
     */
    public static Range atMost(final double upperBound) {
        return new Range(Double.NEGATIVE_INFINITY, upperBound, false, true);
    }

    /**
     * Returns a range of all numbers strictly less than a specified upper bound
     * @param upperBound - the upper bound of the range
     * @return a range of all numbers strictly less than the upper bound
     */
    public static Range lessThan(final double upperBound) {
        return new Range(Double.NEGATIVE_INFINITY, upperBound, false, false);
    }

    /**
     * Returns a range of all numbers between two bounds
     * @param lowerBound - the lower bound of the range
     * @param upperBound - the upper bound of the range
     * @return a range of all numbers between the lower and upper bounds
     */
    public static Range open(final double lowerBound, final double upperBound) {
        return new Range(lowerBound, upperBound, false, false);
    }

    /**
     * Returns a range of all numbers between two bounds, including the bounds
     * @param lowerBound - the lower bound of the range
     * @param upperBound - the upper bound of the range
     * @return a range of all numbers between the lower and upper bounds
     */
    public static Range closed(final double lowerBound, final double upperBound) {
        return new Range(lowerBound, upperBound, true, true);
    }

    /**
     * Returns a range of all numbers between two bounds, including the upper bound
     * @param lowerBound - the lower bound of the range
     * @param upperBound - the upper bound of the range
     * @return a range of all numbers between the lower and upper bounds, including the upper bound
     */
    public static Range openClosed(final double lowerBound, final double upperBound) {
        return new Range(lowerBound, upperBound, false, true);
    }

    /**
     * Returns a range of all numbers between two bounds, including the lower bound
     * @param lowerBound - the lower bound of the range
     * @param upperBound - the upper bound of the range
     * @return a range of all numbers between the lower and upper bounds, including the lower bound
     */
    public static Range closedOpen(final double lowerBound, final double upperBound) {
        return new Range(lowerBound, upperBound, true, false);
    }

    /**
     * {@return the range of all real numbers, (-∞, ∞)}
     */
    public static Range all() {
        return new Range(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, false, false);
    }

    /**
     * Returns a range that only consists of a single value
     * @param value - the value to include
     * @return a range that includes the value
     */
    public static Range singleton(final double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Value to except cannot be infinite or invalid");
        }
        return new Range(value, value, true, true);
    }

    /**
     * Returns a range that includes all positive numbers
     * @param includeZero - whether to include zero in the range
     * @return a range that includes all positive numbers except maybe zero
     */
    public static Range allPositive(final boolean includeZero) {
        return new Range(0.0, Double.POSITIVE_INFINITY, includeZero, false);
    }

    /**
     * Returns a range that includes all negative numbers
     * @param includeZero - whether to include zero in the range
     * @return a range that includes all negative numbers except maybe zero
     */
    public static Range allNegative(final boolean includeZero) {
        return new Range(Double.NEGATIVE_INFINITY, 0.0, false, includeZero);
    }

    /**
     * The values |r| for r in the range.
     * <ul>
     *   <li>A range with no negative values is returned as is.</li>
     *   <li>A range with no positive values is mirrored: (a, b] becomes [-b, -a).</li>
     *   <li>A range around 0 becomes [0, m], where m is the larger of |lower| and |upper|. m is
     *   included when the bound it comes from is included (either bound when |lower| = |upper|).</li>
     * </ul>
     * @param range - the range to take the absolute value of
     * @return the absolute values of the range
     */
    public static Range abs(final Range range) {
        if (range.getLowerBound() >= 0) {
            return range;
        } else if (range.getUpperBound() <= 0) {
            // + 0.0 turns -0.0 into 0.0
            return new Range(-range.getUpperBound() + 0.0, -range.getLowerBound(), range.isIncludeUpperBound(), range.isIncludeLowerBound());
        } else {
            final double negativeSide = -range.getLowerBound();
            final double positiveSide = range.getUpperBound();
            final boolean includeMax;
            if (negativeSide > positiveSide) {
                includeMax = range.isIncludeLowerBound();
            } else if (positiveSide > negativeSide) {
                includeMax = range.isIncludeUpperBound();
            } else {
                includeMax = range.isIncludeLowerBound() || range.isIncludeUpperBound();
            }
            return new Range(0.0, Math.max(negativeSide, positiveSide), true, includeMax);
        }
    }

    /**
     * The values r · factor for r in the range. A negative factor swaps the bounds, and 0
     * gives {0}.
     * @param range - the range to scale
     * @param factor - the number to multiply by
     * @return the scaled range
     */
    public static Range multiply(final Range range, final double factor) {
        if (factor == 0) {
            return Range.singleton(0.0);
        }
        final double lower = range.lowerBound * factor + 0.0;
        final double upper = range.upperBound * factor + 0.0;
        return factor > 0
                ? new Range(lower, upper, range.includeLowerBound, range.includeUpperBound)
                : new Range(upper, lower, range.includeUpperBound, range.includeLowerBound);
    }

    /**
     * The values r + shift for r in the range.
     * @param range - the range to shift
     * @param shift - the number to add
     * @return the shifted range
     */
    public static Range add(final Range range, final double shift) {
        return new Range(range.lowerBound + shift + 0.0, range.upperBound + shift + 0.0,
                range.includeLowerBound, range.includeUpperBound);
    }

    /**
     * Returns whether this range includes a value
     * @param value - the value to check
     * @return true when the value is included in this range
     *       false otherwise
     */
    public boolean includes(final double value) {
        if (value == Double.POSITIVE_INFINITY) {
            return this.upperBound == Double.POSITIVE_INFINITY;
        } else if (value == Double.NEGATIVE_INFINITY) {
            return this.lowerBound == Double.NEGATIVE_INFINITY;
        }

        return (this.includeLowerBound ? (value >= this.lowerBound) : (value > this.lowerBound)) &&
                (this.includeUpperBound ? (value <= this.upperBound) : (value < this.upperBound));
    }

    /**
     * Returns whether this range includes all the values in another range.
     * Each bound of the other range must lie inside this range, or be equal to this range's bound
     * and be excluded from the other range whenever it is excluded from this one,
     * so (0, 1) includes (0, 1) but not [0, 1).
     * @param other - the other range to check values against
     * @return true when all values of @other are included in this range
     *        false otherwise
     */
    public boolean includes(final Range other) {
        final int lowerComparison = compareBounds(this.lowerBound, other.lowerBound);
        final boolean lowerInside = lowerComparison < 0
                || (lowerComparison == 0 && (this.includeLowerBound || !other.includeLowerBound));
        final int upperComparison = compareBounds(this.upperBound, other.upperBound);
        final boolean upperInside = upperComparison > 0
                || (upperComparison == 0 && (this.includeUpperBound || !other.includeUpperBound));
        return lowerInside && upperInside;
    }

    /**
     * Compares two bounds by value, so -0.0 and 0.0 are equal (Double.compareTo orders -0.0 first).
     */
    private static int compareBounds(final double first, final double second) {
        return first == second ? 0 : (first < second ? -1 : 1);
    }

    /**
     * The values in both lists of ranges. An empty list means no values, so it gives an empty
     * result.
     *
     * <p>Each list is first merged with {@link #union(List)} into sorted ranges that neither
     * overlap nor touch. One pass then walks both lists together, always moving past the range
     * that ends first, so the time grows with n log n for n ranges rather than with n².
     * @param first - one set of values, as a list of ranges
     * @param second - the other set of values, as a list of ranges
     * @return the common values, as sorted ranges that neither overlap nor touch
     */
    static List<Range> intersection(final List<Range> first, final List<Range> second) {
        final List<Range> a = union(first);
        final List<Range> b = union(second);
        final List<Range> overlaps = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < a.size() && j < b.size()) {
            final Range left = a.get(i);
            final Range right = b.get(j);
            final Range overlap = left.intersection(right);
            if (overlap != null) {
                overlaps.add(overlap);
            }
            // The range that ends first cannot meet anything further along the other list.
            // When both end at the same value, one that leaves it out ends first.
            final int upperComparison = compareBounds(left.upperBound, right.upperBound);
            if (upperComparison < 0 || (upperComparison == 0 && !left.includeUpperBound)) {
                i++;
            } else {
                j++;
            }
        }
        return overlaps;
    }

    /**
     * The values in any of the ranges, as sorted ranges that neither overlap nor touch.
     * Ranges that overlap, or that meet at a bound one of them includes (such as (-∞, 0) and
     * [0, ∞)), are merged into one; ranges that meet at a bound neither includes (such as
     * (-∞, 0) and (0, ∞)) stay apart.
     * @param ranges - the ranges to merge
     * @return the merged ranges, sorted by lower bound
     */
    static List<Range> union(final List<Range> ranges) {
        final List<Range> sorted = new ArrayList<>(ranges);
        sorted.sort((a, b) -> {
            final int byLower = compareBounds(a.lowerBound, b.lowerBound);
            if (byLower != 0) {
                return byLower;
            }
            return Boolean.compare(b.includeLowerBound, a.includeLowerBound);
        });
        final List<Range> merged = new ArrayList<>();
        for (final Range next : sorted) {
            if (merged.isEmpty()) {
                merged.add(next);
                continue;
            }
            final Range last = merged.get(merged.size() - 1);
            final int gap = compareBounds(next.lowerBound, last.upperBound);
            final boolean joins = gap < 0 || (gap == 0 && (last.includeUpperBound || next.includeLowerBound));
            if (!joins) {
                merged.add(next);
                continue;
            }
            final int upperComparison = compareBounds(next.upperBound, last.upperBound);
            final double upper = upperComparison > 0 ? next.upperBound : last.upperBound;
            final boolean includeUpper = upperComparison > 0 ? next.includeUpperBound
                    : upperComparison < 0 ? last.includeUpperBound
                    : last.includeUpperBound || next.includeUpperBound;
            merged.set(merged.size() - 1, new Range(last.lowerBound, upper, last.includeLowerBound, includeUpper));
        }
        return merged;
    }

    /**
     * Returns the overlap of this range with another range.
     * The overlap starts at the larger lower bound and ends at the smaller upper bound.
     * A bound shared by both ranges is included only when both ranges include it.
     * @param other - the other range to check for overlap
     * @return the common range between this range and the other range,
     *       or null when the ranges have no value in common
     */
    public Range intersection(final Range other) {
        final int lowerComparison = compareBounds(this.lowerBound, other.lowerBound);
        final double lower = lowerComparison >= 0 ? this.lowerBound : other.lowerBound;
        final boolean includeLower = lowerComparison > 0 ? this.includeLowerBound
                : lowerComparison < 0 ? other.includeLowerBound
                : this.includeLowerBound && other.includeLowerBound;

        final int upperComparison = compareBounds(this.upperBound, other.upperBound);
        final double upper = upperComparison <= 0 ? this.upperBound : other.upperBound;
        final boolean includeUpper = upperComparison < 0 ? this.includeUpperBound
                : upperComparison > 0 ? other.includeUpperBound
                : this.includeUpperBound && other.includeUpperBound;

        final int boundsComparison = compareBounds(lower, upper);
        if (boundsComparison > 0 || (boundsComparison == 0 && !(includeLower && includeUpper))) {
            return null;
        }
        return new Range(lower, upper, includeLower, includeUpper);
    }

    /**
     * Returns whether this range and another range can be merged into one range: they share at
     * least one value, or they meet at a bound that one of them includes (such as [0, 1) and
     * [1, 2]). Ranges that meet at a bound neither includes (such as (0, 1) and (1, 2)) do not.
     * The check is symmetric, and a range inside another (such as [2, 3] in [0, 10]) overlaps it.
     * @param other - the other range to check for overlap
     * @return true when the ranges overlap or touch at an included bound
     *       false otherwise
     */
    public boolean overlaps(final Range other) {
        return union(List.of(this, other)).size() == 1;
    }

    /**
     * Returns a string representation of this range, with whole bounds written without ".0"
     * @return a string of the form `Range::[lowerBound --> upperBound]`, such as `Range::[0 --> 2.5]`
     */
    @Override
    public String toString() {
        return "Range::" + (includeLowerBound ? "[" : "(") +
                printBound(this.lowerBound) + " --> " + printBound(this.upperBound) +
                (this.includeUpperBound ? "]" : ")");
    }

    private String printBound(final double value) {
        if (value == Double.POSITIVE_INFINITY) {
            return "∞";
        } else if (value == Double.NEGATIVE_INFINITY) {
            return "-∞";
        }

        return StringUtils.number(value);
    }

    /**
     * Orders ranges by lower bound, then included lower bound first, then upper bound, then
     * included upper bound first. Bounds compare by value, so -0.0 and 0.0 are the same bound.
     */
    @Override
    public int compareTo(final Range other) {
        if (this == other) return 0;

        final int byLower = compareBounds(this.lowerBound, other.lowerBound);
        if (byLower != 0) {
            return byLower;
        } else if (this.includeLowerBound != other.includeLowerBound) {
            return this.includeLowerBound ? -1 : 1;
        }
        final int byUpper = compareBounds(this.upperBound, other.upperBound);
        if (byUpper != 0) {
            return byUpper;
        } else if (this.includeUpperBound != other.includeUpperBound) {
            return this.includeUpperBound ? -1 : 1;
        } else {
            return 0;
        }
    }

    /**
     * The least upper bound of a union of ranges: the largest upper bound, whether or not it is
     * included. [0, 1) ∪ [2, 5] gives 5, (-∞, 0) ∪ (0, ∞) gives +∞, and [0, 1) gives 1.
     * @param ranges - the ranges, in any order
     * @return the supremum of the union
     * @throws ArithmeticException when there are no ranges
     */
    static double supremum(final List<Range> ranges) {
        return ranges.stream()
                .mapToDouble(Range::getUpperBound)
                .max()
                .orElseThrow(() -> new ArithmeticException("An empty set of values has no supremum"));
    }

    /**
     * The greatest lower bound of a union of ranges: the smallest lower bound, whether or not it is
     * included. [0, 1) ∪ [2, 5] gives 0, (-∞, 0) ∪ (0, ∞) gives -∞, and (1, 2] gives 1.
     * @param ranges - the ranges, in any order
     * @return the infimum of the union
     * @throws ArithmeticException when there are no ranges
     */
    static double infimum(final List<Range> ranges) {
        return ranges.stream()
                .mapToDouble(Range::getLowerBound)
                .min()
                .orElseThrow(() -> new ArithmeticException("An empty set of values has no infimum"));
    }

    /**
     * Two ranges are equal when they have the same bounds, compared by value (so [-0.0, 1] equals
     * [0.0, 1]), and include the same bounds.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof Range range && this.compareTo(range) == 0;
    }

    /**
     * Consistent with {@link #equals(Object)}: -0.0 and 0.0 bounds hash the same.
     */
    @Override
    public int hashCode() {
        return Objects.hash(this.lowerBound + 0.0, this.includeLowerBound, this.upperBound + 0.0, this.includeUpperBound);
    }

    /** {@return the lower bound of the range} */
    public double getLowerBound() {
        return this.lowerBound;
    }

    /** {@return whether the lower bound is included in the range} */
    public boolean isIncludeLowerBound() {
        return this.includeLowerBound;
    }

    /** {@return the upper bound of the range} */
    public double getUpperBound() {
        return this.upperBound;
    }

    /** {@return whether the upper bound is included in the range} */
    public boolean isIncludeUpperBound() {
        return this.includeUpperBound;
    }
}
