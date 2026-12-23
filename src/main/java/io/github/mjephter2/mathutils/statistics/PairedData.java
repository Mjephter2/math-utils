package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Pairs of numbers (x, y) that belong together, such as the hours each student studied and the score
 * they got. The first x value goes with the first y value, the second with the second, and so on.
 *
 * <p>The numbers are kept exactly, as fractions, and so are the answers: the correlation of
 * (1, 1), (2, 3) and (3, 2) is 1/2.
 *
 * @param x the x values
 * @param y the y values, as many as there are x values
 * @since 2.0.0
 */
public record PairedData(DataSet x, DataSet y) {

    /**
     * Checks that every x value has a y value.
     * @param x the x values
     * @param y the y values
     * @throws IllegalArgumentException when a data set is null, or one is longer than the other
     */
    public PairedData {
        if (x == null || y == null) {
            throw new IllegalArgumentException("Pairs need x values and y values");
        }
        if (x.size() != y.size()) {
            throw new IllegalArgumentException("Every x value needs a y value, but there are " + x.size()
                    + " x values and " + y.size() + " y values");
        }
    }

    /**
     * {@return the pairs of the given numbers} Each number is read the way a person would write it, as
     * {@link ExactNumber#of(double)} does, so 0.1 is 1/10.
     * @param x the x values, at least one, all finite
     * @param y the y values, as many as there are x values, all finite
     * @throws IllegalArgumentException when there are no numbers, one is NaN (not a number) or infinite, or
     *     one list is longer than the other
     */
    public static PairedData of(final double[] x, final double[] y) {
        return new PairedData(DataSet.of(x), DataSet.of(y));
    }

    /** {@return how many pairs there are} */
    public int size() {
        return this.x.size();
    }

    /**
     * {@return the covariance of a whole population: the mean of (x − x̄)(y − ȳ), where x̄ and ȳ are the
     * means} It is above 0 when x and y tend to grow together, and below 0 when one tends to fall as the
     * other grows. Use it when the pairs hold every member of the group they describe, and
     * {@link #sampleCovariance()} when they hold only some of them.
     */
    public ExactNumber populationCovariance() {
        return productsOfDeviations().divide(ExactNumber.of(size()));
    }

    /**
     * {@return the covariance of a sample: the sum of (x − x̄)(y − ȳ), where x̄ and ȳ are the means,
     * divided by one less than how many pairs there are}
     * @throws IllegalStateException when there is only one pair
     */
    public ExactNumber sampleCovariance() {
        if (size() == 1) {
            throw new IllegalStateException("The covariance of a sample needs at least two pairs");
        }
        return productsOfDeviations().divide(ExactNumber.of(size() - 1L));
    }

    /**
     * {@return the correlation r of x and y, also called Pearson's correlation coefficient: how close the
     * points (x, y) are to a straight line} It lies from −1 to 1. At 1 and −1 all points are on one line,
     * which goes up for 1 and down for −1, and near 0 there is no such line. It is kept exactly, such as
     * 3√21/14.
     *
     * <p>A strong correlation does not say that x causes y.
     * @throws IllegalStateException when all the x values are the same, or all the y values are, as for a
     *     single pair
     */
    public ExactNumber correlation() {
        final ExactNumber products = productsOfDeviations();
        final ExactNumber squares = this.x.squaredDeviations().multiply(this.y.squaredDeviations());
        if (squares.signum() == 0) {
            throw new IllegalStateException("A correlation needs x values that are not all the same, and y values"
                    + " that are not all the same");
        }
        final ExactNumber size = products.multiply(products).divide(squares).sqrt().orElseThrow();
        return products.signum() < 0 ? size.negate() : size;
    }

    /**
     * {@return the correlation, as {@link #correlation()} gives it, with its steps:
     * {@code correlation.meanX} and {@code correlation.meanY} (with the steps of each mean inside),
     * {@code correlation.squaresX}, {@code correlation.squaresY}, {@code correlation.products} and
     * {@code correlation.divide}}
     * @throws IllegalStateException when all the x values are the same, or all the y values are
     */
    public Solution<ExactNumber> correlationWithSteps() {
        return PairedDataSteps.correlation(this);
    }

    /**
     * {@return the sum of (x − x̄)(y − ȳ)} It equals the sum of xy minus the product of the two sums over
     * n, which needs no fraction for whole numbers until the end.
     */
    ExactNumber productsOfDeviations() {
        final List<ExactNumber> products = IntStream.range(0, size())
                .mapToObj(i -> this.x.values().get(i).multiply(this.y.values().get(i))).toList();
        return DataSet.sum(products).subtract(this.x.sum().multiply(this.y.sum()).divide(ExactNumber.of(size())));
    }

    /** {@return the pairs in the order they were given, such as {@code [(1, 3), (2, 1/2)]}} */
    @Override
    public String toString() {
        return IntStream.range(0, size())
                .mapToObj(i -> "(" + this.x.values().get(i) + ", " + this.y.values().get(i) + ")").toList().toString();
    }
}
