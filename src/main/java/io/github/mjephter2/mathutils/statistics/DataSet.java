package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;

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

    /** How many interquartile ranges the fences for outliers lie from the quartiles. */
    private static final ExactNumber FENCE_DISTANCE = ExactNumber.fraction(3, 2);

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

    /**
     * {@return the range, as {@link #range()} gives it, with the step that finds it, {@code range.subtract}}
     */
    public Solution<ExactNumber> rangeWithSteps() {
        return DataSetSteps.range(this);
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
     * {@return the mean, as {@link #mean()} gives it, with its steps: {@code mean.add} and
     * {@code mean.divide}}
     */
    public Solution<ExactNumber> meanWithSteps() {
        return DataSetSteps.mean(this);
    }

    /**
     * {@return the median: the number in the middle when they are sorted, or the mean of the two in
     * the middle when there is an even number of them}
     */
    public ExactNumber median() {
        return median(this.sorted);
    }

    private static ExactNumber median(final List<ExactNumber> sorted) {
        final int middle = sorted.size() / 2;
        final ExactNumber upper = sorted.get(middle);
        return sorted.size() % 2 == 1 ? upper
                : sorted.get(middle - 1).add(upper).divide(ExactNumber.of(2));
    }

    /**
     * {@return the median, as {@link #median()} gives it, with its steps: {@code median.sort}, then
     * {@code median.middle} for an odd number of numbers or {@code median.halfway} for an even one}
     */
    public Solution<ExactNumber> medianWithSteps() {
        return DataSetSteps.median(this);
    }

    /**
     * {@return the first quartile Q1: the median of the lower half of the sorted numbers} When there is
     * an odd number of them, the one in the middle belongs to neither half. This is the method most
     * schools teach; other methods can give slightly different quartiles.
     * @throws IllegalStateException when there is only one number, which has no halves
     */
    public ExactNumber firstQuartile() {
        return median(this.sorted.subList(0, half()));
    }

    /**
     * {@return the third quartile Q3: the median of the upper half of the sorted numbers} The halves are
     * those of {@link #firstQuartile()}.
     * @throws IllegalStateException when there is only one number, which has no halves
     */
    public ExactNumber thirdQuartile() {
        return median(this.sorted.subList(size() - half(), size()));
    }

    /** {@return how many numbers each half has, leaving out the middle one of an odd number of them} */
    private int half() {
        if (size() == 1) {
            throw new IllegalStateException("Quartiles need at least two numbers");
        }
        return size() / 2;
    }

    /**
     * {@return the interquartile range: the third quartile minus the first, which is how far the middle
     * half of the numbers spreads}
     * @throws IllegalStateException when there is only one number
     */
    public ExactNumber interquartileRange() {
        return thirdQuartile().subtract(firstQuartile());
    }

    /**
     * {@return the interquartile range, as {@link #interquartileRange()} gives it, with its steps:
     * {@code median.sort}; {@code quartiles.halves}, or {@code quartiles.halvesWithoutMiddle} for an odd
     * number of numbers; {@code quartiles.first}, {@code quartiles.third} and {@code quartiles.range}}
     * @throws IllegalStateException when there is only one number
     */
    public Solution<ExactNumber> interquartileRangeWithSteps() {
        return DataSetSteps.interquartileRange(this);
    }

    /**
     * {@return the lower fence: 1.5 times the interquartile range below the first quartile} A number
     * below it is an outlier.
     * @throws IllegalStateException when there is only one number
     */
    public ExactNumber lowerFence() {
        return firstQuartile().subtract(FENCE_DISTANCE.multiply(interquartileRange()));
    }

    /**
     * {@return the upper fence: 1.5 times the interquartile range above the third quartile} A number
     * above it is an outlier.
     * @throws IllegalStateException when there is only one number
     */
    public ExactNumber upperFence() {
        return thirdQuartile().add(FENCE_DISTANCE.multiply(interquartileRange()));
    }

    /**
     * {@return the outliers, the numbers unusually far from the others: those below the
     * {@link #lowerFence() lower fence} or above the {@link #upperFence() upper fence}, from smallest to
     * largest and as often as they appear}
     * @throws IllegalStateException when there is only one number
     */
    public List<ExactNumber> outliers() {
        final ExactNumber lower = lowerFence();
        final ExactNumber upper = upperFence();
        return this.sorted.stream().filter(value -> compare(value, lower) < 0 || compare(value, upper) > 0).toList();
    }

    /**
     * {@return the outliers, as {@link #outliers()} gives them, with their steps:
     * {@code outliers.quartiles} (with the steps of the interquartile range inside),
     * {@code outliers.fences}, and {@code outliers.found} or {@code outliers.none}}
     * @throws IllegalStateException when there is only one number
     */
    public Solution<List<ExactNumber>> outliersWithSteps() {
        return DataSetSteps.outliers(this);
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
     * {@return the variance of a whole population, as {@link #populationVariance()} gives it, with its
     * steps: {@code variance.mean} (with the steps of the mean inside), {@code variance.squares} and
     * {@code variance.population}}
     */
    public Solution<ExactNumber> populationVarianceWithSteps() {
        return DataSetSteps.variance(this, false);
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
     * {@return the variance of a sample, as {@link #sampleVariance()} gives it, with its steps:
     * {@code variance.mean} (with the steps of the mean inside), {@code variance.squares} and
     * {@code variance.sample}}
     * @throws IllegalStateException when there is only one number
     */
    public Solution<ExactNumber> sampleVarianceWithSteps() {
        return DataSetSteps.variance(this, true);
    }

    /**
     * {@return the standard deviation of a whole population: the square root of
     * {@link #populationVariance()}, kept exactly, such as √5/2 for 1, 2, 3, 4}
     */
    public ExactNumber populationStandardDeviation() {
        return populationVariance().sqrt().orElseThrow();
    }

    /**
     * {@return the standard deviation of a whole population, as {@link #populationStandardDeviation()}
     * gives it, with its steps: {@code deviation.variance} (with the steps of the variance inside) and
     * {@code deviation.root}}
     */
    public Solution<ExactNumber> populationStandardDeviationWithSteps() {
        return DataSetSteps.standardDeviation(this, false);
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
     * {@return the standard deviation of a sample, as {@link #sampleStandardDeviation()} gives it, with
     * its steps: {@code deviation.variance} (with the steps of the variance inside) and
     * {@code deviation.root}}
     * @throws IllegalStateException when there is only one number
     */
    public Solution<ExactNumber> sampleStandardDeviationWithSteps() {
        return DataSetSteps.standardDeviation(this, true);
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
     * {@return the modes, as {@link #modes()} gives them, with their steps: {@code mode.count}, then
     * {@code mode.one}, {@code mode.several}, {@code mode.same} when all the numbers are the same, or
     * {@code mode.none}}
     */
    public Solution<List<ExactNumber>> modesWithSteps() {
        return DataSetSteps.modes(this);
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
