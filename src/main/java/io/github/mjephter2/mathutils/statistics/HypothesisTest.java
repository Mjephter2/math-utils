package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;

import java.util.List;

/**
 * A hypothesis test: how well data agrees with a claim, such as that an average is 5. The claim is also
 * called the null hypothesis H₀, and what the data may show instead the alternative hypothesis H₁.
 *
 * <p>The test works out one number from the data, its statistic, which has a known distribution when the claim
 * is right. The {@linkplain #pValue() p-value} is the probability that chance alone then gives a statistic at
 * least as far out. A small p-value speaks against the claim. A large one does not show that the claim is
 * right, only that this data does not speak against it.
 *
 * <p>The statistic is kept exactly, such as 3√5/2.
 *
 * @param statistic the statistic, such as the t of a test about an average
 * @param distribution the distribution of the statistic when the claim is right
 * @param alternative what the test looks for
 * @since 2.0.0
 */
public record HypothesisTest(ExactNumber statistic, ContinuousDistribution distribution, Alternative alternative) {

    /** What a test looks for, in place of the claim. */
    public enum Alternative {

        /** The true value is not the claimed one: it can lie on either side. */
        DIFFERENT,

        /** The true value is less than the claimed one. */
        LESS,

        /** The true value is greater than the claimed one. */
        GREATER
    }

    /**
     * Checks the parts of the test.
     * @param statistic the statistic
     * @param distribution the distribution of the statistic when the claim is right
     * @param alternative what the test looks for
     * @throws IllegalArgumentException when one of them is null, or the test looks at both sides of a
     *     distribution that is not symmetric around 0
     */
    public HypothesisTest {
        if (statistic == null || distribution == null || alternative == null) {
            throw new IllegalArgumentException("A test needs a statistic, its distribution and an alternative");
        }
        if (alternative == Alternative.DIFFERENT && !isSymmetric(distribution)) {
            throw new IllegalArgumentException("Looking at both sides needs a distribution that is symmetric around 0,"
                    + " not " + distribution);
        }
    }

    private static boolean isSymmetric(final ContinuousDistribution distribution) {
        return distribution instanceof StudentTDistribution
                || distribution instanceof NormalDistribution normal && normal.mean().signum() == 0;
    }

    /**
     * {@return the p-value: the probability of a statistic at least as far out as this one, when the claim is
     * right} It counts both sides for {@link Alternative#DIFFERENT}, lower values for {@link Alternative#LESS}
     * and higher ones for {@link Alternative#GREATER}.
     */
    public double pValue() {
        final double value = this.statistic.doubleValue();
        return switch (this.alternative) {
            case DIFFERENT -> 2 * this.distribution.probabilityAtLeast(Math.abs(value));
            case LESS -> this.distribution.probabilityAtMost(value);
            case GREATER -> this.distribution.probabilityAtLeast(value);
        };
    }

    /**
     * {@return whether the p-value is at most the significance level, so that the data speaks against the
     * claim}
     * @param level the significance level: how often a test may speak against a claim that is right, chosen
     *     before looking at the data. Many people use 0.05
     * @throws IllegalArgumentException when the level is not above 0 and below 1
     */
    public boolean isSignificant(final double level) {
        if (!(level > 0 && level < 1)) {
            throw new IllegalArgumentException("A significance level lies between 0 and 1, not " + level);
        }
        return pValue() <= level;
    }

    /**
     * {@return a test of the claim that the numbers come from a group with the given mean, also called a
     * one-sample t-test} Its statistic is t = (x̄ − μ₀)/(s/√n), with Student's t distribution for n − 1 degrees
     * of freedom, where s is the standard deviation of the sample.
     *
     * <p>The numbers should be a random sample. For a small one, they should also come from a group that is
     * roughly normally distributed.
     * @param sample the numbers
     * @param claimed the claimed mean μ₀
     * @param alternative what to look for: a true mean that is different, less or greater
     * @throws IllegalArgumentException when an argument is null, the claimed mean is not a fraction, or the
     *     numbers are all the same, as for a single number
     */
    public static HypothesisTest ofMean(final DataSet sample, final ExactNumber claimed,
                                        final Alternative alternative) {
        return ofMeanWithSteps(sample, claimed, alternative).result();
    }

    /**
     * {@return the test {@link #ofMean(DataSet, ExactNumber, Alternative)} with its steps: {@code test.claimMean},
     * {@code test.mean} and {@code test.deviation} (with the steps of each inside), {@code test.t},
     * {@code test.degrees} and one of {@code test.pValueDifferent}, {@code test.pValueLess} and
     * {@code test.pValueGreater}}
     * @param sample the numbers
     * @param claimed the claimed mean
     * @param alternative what to look for
     * @throws IllegalArgumentException when an argument is null, the claimed mean is not a fraction, or the
     *     numbers are all the same
     */
    public static Solution<HypothesisTest> ofMeanWithSteps(final DataSet sample, final ExactNumber claimed,
                                                           final Alternative alternative) {
        return MeanHypotheses.oneMean(sample, claimed, alternative);
    }

    /**
     * {@return a test of the claim that the numbers come from a group with the given mean, when the standard
     * deviation of the whole group is known, also called a z-test} Its statistic is z = (x̄ − μ₀)/(σ/√n), with
     * the standard normal distribution.
     *
     * <p>The standard deviation is rarely known. When it comes from the same numbers, use
     * {@link #ofMean(DataSet, ExactNumber, Alternative)}.
     * @param sample the numbers
     * @param claimed the claimed mean μ₀
     * @param standardDeviation the known standard deviation σ
     * @param alternative what to look for: a true mean that is different, less or greater
     * @throws IllegalArgumentException when an argument is null, the claimed mean or the standard deviation is
     *     not a fraction, or the standard deviation is not above 0
     */
    public static HypothesisTest ofMean(final DataSet sample, final ExactNumber claimed,
                                        final ExactNumber standardDeviation, final Alternative alternative) {
        return ofMeanWithSteps(sample, claimed, standardDeviation, alternative).result();
    }

    /**
     * {@return the test {@link #ofMean(DataSet, ExactNumber, ExactNumber, Alternative)} with its steps:
     * {@code test.claimMean}, {@code test.mean} (with the steps of the mean inside), {@code test.z} and one of
     * {@code test.pValueDifferent}, {@code test.pValueLess} and {@code test.pValueGreater}}
     * @param sample the numbers
     * @param claimed the claimed mean
     * @param standardDeviation the known standard deviation
     * @param alternative what to look for
     * @throws IllegalArgumentException when an argument is null, the claimed mean or the standard deviation is
     *     not a fraction, or the standard deviation is not above 0
     */
    public static Solution<HypothesisTest> ofMeanWithSteps(final DataSet sample, final ExactNumber claimed,
                                                           final ExactNumber standardDeviation,
                                                           final Alternative alternative) {
        return MeanHypotheses.oneMean(sample, claimed, standardDeviation, alternative);
    }

    /**
     * {@return a test of the claim that nothing changes on average between two measurements of the same
     * things, such as before and after a treatment, also called a paired t-test} It is the test
     * {@link #ofMean(DataSet, ExactNumber, Alternative)} of the {@linkplain PairedData#changes() changes}
     * y − x with the claimed mean 0.
     * @param data the pairs, with the first measurement as x and the second as y
     * @param alternative what to look for: an average change that is different from 0, less or greater
     * @throws IllegalArgumentException when an argument is null, or the changes are all the same, as for a
     *     single pair
     */
    public static HypothesisTest ofChange(final PairedData data, final Alternative alternative) {
        return ofChangeWithSteps(data, alternative).result();
    }

    /**
     * {@return the test {@link #ofChange(PairedData, Alternative)} with its steps: {@code test.claimChange},
     * {@code test.changes}, and then those of {@link #ofMeanWithSteps(DataSet, ExactNumber, Alternative)} from
     * {@code test.mean} on}
     * @param data the pairs, with the first measurement as x and the second as y
     * @param alternative what to look for
     * @throws IllegalArgumentException when an argument is null, or the changes are all the same
     */
    public static Solution<HypothesisTest> ofChangeWithSteps(final PairedData data, final Alternative alternative) {
        return MeanHypotheses.change(data, alternative);
    }

    /**
     * {@return a test of the claim that two groups have the same mean, also called Welch's t-test} Its statistic
     * is t = (x̄ − ȳ)/√(sₓ²/n + s_y²/m) for samples of n and m numbers. Its distribution is close to Student's t
     * distribution with (sₓ²/n + s_y²/m)²/((sₓ²/n)²/(n − 1) + (s_y²/m)²/(m − 1)) degrees of freedom, which can be
     * a fraction. The two groups do not need to vary equally much.
     *
     * <p>The two samples should be random and have nothing to do with each other. For measurements that come in
     * pairs, such as before and after, use {@link #ofChange(PairedData, Alternative)}.
     * @param first the numbers of the first group
     * @param second the numbers of the second group
     * @param alternative what to look for: a first group whose mean is different from that of the second one, less
     *     or greater
     * @throws IllegalArgumentException when an argument is null, a group has only one number, or both groups hold
     *     only numbers that are the same
     */
    public static HypothesisTest ofMeans(final DataSet first, final DataSet second, final Alternative alternative) {
        return ofMeansWithSteps(first, second, alternative).result();
    }

    /**
     * {@return the test {@link #ofMeans(DataSet, DataSet, Alternative)} with its steps: {@code test.claimMeans},
     * {@code test.meanFirst}, {@code test.meanSecond}, {@code test.varianceFirst} and {@code test.varianceSecond}
     * (with the steps of each inside), {@code test.error}, {@code test.tMeans}, {@code test.degreesMeans} and one
     * of {@code test.pValueDifferent}, {@code test.pValueLess} and {@code test.pValueGreater}}
     * @param first the numbers of the first group
     * @param second the numbers of the second group
     * @param alternative what to look for
     * @throws IllegalArgumentException when an argument is null, a group has only one number, or both groups hold
     *     only numbers that are the same
     */
    public static Solution<HypothesisTest> ofMeansWithSteps(final DataSet first, final DataSet second,
                                                            final Alternative alternative) {
        return MeanHypotheses.twoMeans(first, second, alternative);
    }

    /**
     * {@return a test of the claim that two measurements have no correlation in the whole group that the pairs
     * come from} Its statistic is t = r·√((n − 2)/(1 − r²)), with Student's t distribution for n − 2 degrees of
     * freedom, where r is the {@linkplain PairedData#correlation() correlation} of the pairs.
     *
     * <p>The pairs should be a random sample. For a small one, both measurements should also be roughly
     * normally distributed. A real correlation still does not say that x causes y.
     * @param data the pairs
     * @param alternative what to look for: a true correlation that is different from 0, less or greater
     * @throws IllegalArgumentException when an argument is null, there are fewer than three pairs, or all points
     *     lie on one line
     * @throws IllegalStateException when all the x values are the same, or all the y values are
     */
    public static HypothesisTest ofCorrelation(final PairedData data, final Alternative alternative) {
        return ofCorrelationWithSteps(data, alternative).result();
    }

    /**
     * {@return the test {@link #ofCorrelation(PairedData, Alternative)} with its steps:
     * {@code test.claimCorrelation}, {@code test.correlation} (with the steps of the correlation inside),
     * {@code test.tCorrelation}, {@code test.degreesCorrelation} and one of {@code test.pValueDifferent},
     * {@code test.pValueLess} and {@code test.pValueGreater}}
     * @param data the pairs
     * @param alternative what to look for
     * @throws IllegalArgumentException when an argument is null, there are fewer than three pairs, or all points
     *     lie on one line
     * @throws IllegalStateException when all the x values are the same, or all the y values are
     */
    public static Solution<HypothesisTest> ofCorrelationWithSteps(final PairedData data,
                                                                  final Alternative alternative) {
        return CorrelationHypotheses.correlation(data, alternative);
    }

    /**
     * {@return a test of the claim that a success rate has the given value, such as that a coin lands on heads
     * half of the time} Its statistic is z = (p̂ − p₀)/√(p₀(1 − p₀)/n), where p̂ is the share of successes, with the
     * standard normal distribution.
     *
     * <p>The normal distribution fits well when at least 10 successes and 10 failures are expected, np₀ and
     * n(1 − p₀). For fewer, the {@link BinomialDistribution} gives exact probabilities.
     * @param successes how many trials were a success
     * @param trials how many trials there were
     * @param claimed the claimed success rate p₀, a fraction between 0 and 1
     * @param alternative what to look for: a true success rate that is different, less or greater
     * @throws IllegalArgumentException when there are no trials, there are fewer than 0 successes or more than
     *     trials, the claimed rate is not a fraction between 0 and 1, or the alternative is null
     */
    public static HypothesisTest ofProportion(final long successes, final long trials, final ExactNumber claimed,
                                              final Alternative alternative) {
        return ofProportionWithSteps(successes, trials, claimed, alternative).result();
    }

    /**
     * {@return the test {@link #ofProportion(long, long, ExactNumber, Alternative)} with its steps:
     * {@code test.claimProportion}, {@code test.proportion}, {@code test.zProportion}, one of
     * {@code test.pValueDifferent}, {@code test.pValueLess} and {@code test.pValueGreater}, and
     * {@code test.fewTrials} when fewer than 10 successes or failures are expected}
     * @param successes how many trials were a success
     * @param trials how many trials there were
     * @param claimed the claimed success rate
     * @param alternative what to look for
     * @throws IllegalArgumentException when there are no trials, there are fewer than 0 successes or more than
     *     trials, the claimed rate is not a fraction between 0 and 1, or the alternative is null
     */
    public static Solution<HypothesisTest> ofProportionWithSteps(final long successes, final long trials,
                                                                 final ExactNumber claimed,
                                                                 final Alternative alternative) {
        return ProportionHypotheses.proportion(successes, trials, claimed, alternative);
    }

    /**
     * {@return a test of the claim that every kind of result is equally likely, such as the six sides of a
     * die} It is the test {@link #ofCounts(long[], List)} with equal shares.
     * @param observed how often each kind of result came up
     * @throws IllegalArgumentException when there are fewer than two counts, one is below 0, or all are 0
     */
    public static HypothesisTest ofCounts(final long[] observed) {
        return ofCountsWithSteps(observed).result();
    }

    /**
     * {@return a test of the claim that the kinds of results have the given shares, also called a chi-squared
     * goodness of fit test} Its statistic is χ², the sum of (observed − expected)²/expected over all kinds, with
     * the {@linkplain ChiSquaredDistribution chi-squared distribution} for one less degree of freedom than there
     * are kinds. It is 0 when every count is exactly as expected, and only grows from there, so the test looks at
     * large values only: its alternative is {@link Alternative#GREATER}.
     *
     * <p>The distribution fits well when every count is expected to be at least 5.
     * @param observed how often each kind of result came up
     * @param shares the claimed share of each kind, above 0. They do not have to add up to 1: 9, 3, 3 and 1 say
     *     that the first kind is 9 times as common as the last one
     * @throws IllegalArgumentException when an argument is null, there are fewer than two counts, one is below
     *     0, all are 0, or the shares are not as many fractions above 0
     */
    public static HypothesisTest ofCounts(final long[] observed, final List<ExactNumber> shares) {
        return ofCountsWithSteps(observed, shares).result();
    }

    /**
     * {@return the test {@link #ofCounts(long[])} with the steps of {@link #ofCountsWithSteps(long[], List)}}
     * @param observed how often each kind of result came up
     * @throws IllegalArgumentException when there are fewer than two counts, one is below 0, or all are 0
     */
    public static Solution<HypothesisTest> ofCountsWithSteps(final long[] observed) {
        return CountHypotheses.counts(observed);
    }

    /**
     * {@return the test {@link #ofCounts(long[], List)} with its steps: {@code test.claimCounts},
     * {@code test.expectedCounts}, {@code test.chiSquared}, {@code test.degreesCounts},
     * {@code test.pValueGreater}, and {@code test.smallCounts} when a count is expected to be below 5}
     * @param observed how often each kind of result came up
     * @param shares the claimed share of each kind, above 0
     * @throws IllegalArgumentException when an argument is null, there are fewer than two counts, one is below
     *     0, all are 0, or the shares are not as many fractions above 0
     */
    public static Solution<HypothesisTest> ofCountsWithSteps(final long[] observed, final List<ExactNumber> shares) {
        return CountHypotheses.counts(observed, shares);
    }

    /**
     * {@return a test of the claim that the rows and the columns of a table of counts have nothing to do with
     * each other, also called a chi-squared test of independence} For example, the rows can be two treatments, and
     * the columns how many people got better and how many did not.
     *
     * <p>The count expected in each cell is the total of its row times the total of its column, over the total
     * of the table. The statistic is χ², the sum of (observed − expected)²/expected over all cells, with the
     * {@linkplain ChiSquaredDistribution chi-squared distribution} for (rows − 1) · (columns − 1) degrees of
     * freedom. As in {@link #ofCounts(long[], List)}, the alternative is {@link Alternative#GREATER}, and the
     * distribution fits well when every count is expected to be at least 5.
     * @param observed the rows of the table, all of the same length
     * @throws IllegalArgumentException when the table has fewer than two rows or columns, a row is null or not as
     *     long as the first one, a count is below 0, or a row or column holds only 0
     */
    public static HypothesisTest ofTable(final long[][] observed) {
        return ofTableWithSteps(observed).result();
    }

    /**
     * {@return the test {@link #ofTable(long[][])} with its steps: {@code test.claimTable}, {@code test.totals},
     * {@code test.expectedTable}, {@code test.chiSquared}, {@code test.degreesTable},
     * {@code test.pValueGreater}, and {@code test.smallCounts} when a count is expected to be below 5}
     * @param observed the rows of the table, all of the same length
     * @throws IllegalArgumentException when the table has fewer than two rows or columns, a row is null or not as
     *     long as the first one, a count is below 0, or a row or column holds only 0
     */
    public static Solution<HypothesisTest> ofTableWithSteps(final long[][] observed) {
        return CountHypotheses.table(observed);
    }
}
