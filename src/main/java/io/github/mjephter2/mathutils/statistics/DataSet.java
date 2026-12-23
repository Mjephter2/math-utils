package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A list of numbers to describe, such as measurements or test scores: at least one number, where
 * the same number can appear more than once.
 *
 * <p>The numbers are kept exactly, as fractions, and so are the answers: the mean of 1, 2 and 2 is
 * 5/3.
 *
 * @since 2.0.0
 */
public final class DataSet {

    /** The numbers, in the order they were given. */
    private final List<ExactNumber> values;
    /** The numbers from smallest to largest. */
    private final List<ExactNumber> sorted;

    private DataSet(final List<ExactNumber> values) {
        this.values = values;
        this.sorted = values.stream().sorted(DataSet::compare).toList();
    }

    /**
     * {@return the data set of the given numbers} Each is read the way a person would write it, as
     * {@link ExactNumber#of(double)} does, so 0.1 is 1/10.
     * @param values the numbers, at least one, all finite
     * @throws IllegalArgumentException when there are no numbers, or one is NaN (not a number) or infinite
     */
    public static DataSet of(final double... values) {
        if (values == null) {
            throw new IllegalArgumentException("A data set needs numbers");
        }
        return of(Arrays.stream(values).mapToObj(ExactNumber::of).toList());
    }

    /**
     * {@return the data set of the given numbers}
     * @param values the numbers, at least one, each a fraction or a whole number
     * @throws IllegalArgumentException when there are no numbers, or one is null or holds a square root
     */
    public static DataSet of(final Collection<ExactNumber> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("A data set needs at least one number");
        }
        for (final ExactNumber value : values) {
            if (value == null || !value.isRational()) {
                throw new IllegalArgumentException("A data set holds whole numbers and fractions, not " + value);
            }
        }
        return new DataSet(List.copyOf(values));
    }

    /** Compares two fractions a/b and c/d, with b and d positive, by comparing ad with cb. */
    private static int compare(final ExactNumber left, final ExactNumber right) {
        return left.wholePart().multiply(right.denominator()).compareTo(right.wholePart().multiply(left.denominator()));
    }

    /** {@return the numbers, in the order they were given} */
    public List<ExactNumber> values() {
        return this.values;
    }

    /** {@return the numbers from smallest to largest} */
    public List<ExactNumber> sorted() {
        return this.sorted;
    }

    /** {@return how many numbers there are, counting repeated ones each time} */
    public int size() {
        return this.values.size();
    }

    /** {@return the smallest number} */
    public ExactNumber min() {
        return this.sorted.get(0);
    }

    /** {@return the largest number} */
    public ExactNumber max() {
        return this.sorted.get(size() - 1);
    }

    /** {@return the range: the largest number minus the smallest} */
    public ExactNumber range() {
        return max().subtract(min());
    }

    /** {@return the sum of the numbers} */
    public ExactNumber sum() {
        return sum(this.values);
    }

    /**
     * {@return the sum of the numbers, at least one of them} The list is split in halves and the halves
     * added, so that long fractions only meet in the last few sums.
     */
    private static ExactNumber sum(final List<ExactNumber> numbers) {
        if (numbers.size() == 1) {
            return numbers.get(0);
        }
        final int middle = numbers.size() / 2;
        return sum(numbers.subList(0, middle)).add(sum(numbers.subList(middle, numbers.size())));
    }

    /** {@return the mean (the average): the sum of the numbers divided by how many there are} */
    public ExactNumber mean() {
        return sum().divide(ExactNumber.of(size()));
    }

    /**
     * {@return the median: the number in the middle when they are sorted, or the mean of the two in
     * the middle when there is an even number of them}
     */
    public ExactNumber median() {
        final int middle = size() / 2;
        final ExactNumber upper = this.sorted.get(middle);
        return size() % 2 == 1 ? upper
                : this.sorted.get(middle - 1).add(upper).divide(ExactNumber.of(2));
    }

    /**
     * {@return the variance of a whole population: the mean of the squares of the distances from the
     * mean} Use it when the data set holds every member of the group it describes, and
     * {@link #sampleVariance()} when it holds only some of them.
     */
    public ExactNumber populationVariance() {
        return squaredDeviations().divide(ExactNumber.of(size()));
    }

    /**
     * {@return the variance of a sample: the sum of the squares of the distances from the mean, divided
     * by one less than how many numbers there are} Dividing by one less makes up for measuring the
     * distances from the mean of the sample, which lies closer to the sample than the mean of the whole
     * group does.
     * @throws IllegalStateException when there is only one number, which says nothing about the spread
     */
    public ExactNumber sampleVariance() {
        if (size() == 1) {
            throw new IllegalStateException("The variance of a sample needs at least two numbers");
        }
        return squaredDeviations().divide(ExactNumber.of(size() - 1L));
    }

    /**
     * {@return the standard deviation of a whole population: the square root of
     * {@link #populationVariance()}, kept exactly, such as √5/2 for 1, 2, 3, 4}
     */
    public ExactNumber populationStandardDeviation() {
        return populationVariance().sqrt().orElseThrow();
    }

    /**
     * {@return the standard deviation of a sample: the square root of {@link #sampleVariance()}, kept
     * exactly, such as √15/3 for 1, 2, 3, 4}
     * @throws IllegalStateException when there is only one number
     */
    public ExactNumber sampleStandardDeviation() {
        return sampleVariance().sqrt().orElseThrow();
    }

    /**
     * {@return the sum of the squares of the distances from the mean} It equals the sum of the squares
     * minus the square of the sum over n, which needs no fraction for whole numbers until the end.
     */
    private ExactNumber squaredDeviations() {
        final ExactNumber sum = sum();
        return sum(this.values.stream().map(value -> value.multiply(value)).toList())
                .subtract(sum.multiply(sum).divide(ExactNumber.of(size())));
    }

    /** {@return how many times each different number appears, from the smallest number to the largest} */
    public Map<ExactNumber, Integer> frequencies() {
        final Map<ExactNumber, Integer> counts = new LinkedHashMap<>();
        this.sorted.forEach(value -> counts.merge(value, 1, Integer::sum));
        return Collections.unmodifiableMap(counts);
    }

    /**
     * {@return the modes: the numbers that appear most often, from smallest to largest} There is no
     * mode, and the list is empty, when there are several different numbers and all of them appear
     * equally often, as in 1, 2, 3 or 1, 1, 2, 2.
     */
    public List<ExactNumber> modes() {
        final Map<ExactNumber, Integer> counts = frequencies();
        final int most = Collections.max(counts.values());
        final List<ExactNumber> modes = counts.entrySet().stream().filter(entry -> entry.getValue() == most)
                .map(Map.Entry::getKey).toList();
        return modes.size() == counts.size() && counts.size() > 1 ? List.of() : modes;
    }

    /**
     * {@return true when the other object is a data set with the same numbers in the same order}
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof DataSet that && this.values.equals(that.values);
    }

    /** {@return a hash code that matches {@link #equals(Object)}} */
    @Override
    public int hashCode() {
        return this.values.hashCode();
    }

    /** {@return the numbers in the order they were given, such as {@code [3, 1/2, 3]}} */
    @Override
    public String toString() {
        return this.values.toString();
    }
}
