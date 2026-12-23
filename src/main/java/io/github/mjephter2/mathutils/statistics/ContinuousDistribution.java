package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.steps.Solution;

import java.util.Optional;

/**
 * A probability distribution of a measurement X: a real number that depends on chance, such as a
 * waiting time. Any single value has probability 0, so probabilities are of ranges of values, and it
 * makes no difference whether the ends of a range are counted.
 *
 * <p>Each answer comes as a double, and exactly where it can be held exactly.
 *
 * <p>A later version may add another distribution, so code that tells them apart needs a default case.
 *
 * @see UniformDistribution
 * @see ExponentialDistribution
 * @see NormalDistribution
 * @see StudentTDistribution
 * @see ChiSquaredDistribution
 * @since 2.0.0
 */
public sealed interface ContinuousDistribution permits UniformDistribution, ExponentialDistribution,
        NormalDistribution, StudentTDistribution, ChiSquaredDistribution {

    /**
     * {@return the density at a value: the height of the curve whose area over a range is the
     * probability of that range}
     * @param value the value
     * @throws IllegalArgumentException when the value is NaN (not a number)
     */
    double density(double value);

    /**
     * {@return P(X ≤ value), the probability that the measurement is at most the value}
     * @param value the value, which can be infinite
     * @throws IllegalArgumentException when the value is NaN (not a number)
     */
    double probabilityAtMost(double value);

    /**
     * {@return P(X ≥ value), the probability that the measurement is at least the value}
     * @param value the value, which can be infinite
     * @throws IllegalArgumentException when the value is NaN (not a number)
     */
    double probabilityAtLeast(double value);

    /**
     * {@return P(low ≤ X ≤ high), the probability that the measurement is at least low and at most high;
     * 0 when low is above high}
     * @param low the lower end, which can be infinite
     * @param high the upper end, which can be infinite
     * @throws IllegalArgumentException when an end is NaN (not a number)
     */
    double probabilityBetween(double low, double high);

    /**
     * {@return the value that the measurement is at most with the given probability: the x with
     * P(X ≤ x) = probability} For probability 0.5 it is the median.
     * @param probability the probability, from 0 to 1
     * @throws IllegalArgumentException when the probability is not from 0 to 1
     */
    double quantile(double probability);

    /**
     * {@return P(X ≤ value) exactly, when it can be held exactly}
     * @param value the value, a fraction
     * @throws IllegalArgumentException when the value is null or not a fraction
     */
    Optional<ExactValue> exactProbabilityAtMost(ExactNumber value);

    /**
     * {@return P(X ≥ value) exactly, when it can be held exactly}
     * @param value the value, a fraction
     * @throws IllegalArgumentException when the value is null or not a fraction
     */
    Optional<ExactValue> exactProbabilityAtLeast(ExactNumber value);

    /**
     * {@return P(low ≤ X ≤ high) exactly, when it can be held exactly; 0 when low is above high}
     * @param low the lower end, a fraction
     * @param high the upper end, a fraction
     * @throws IllegalArgumentException when an end is null or not a fraction
     */
    Optional<ExactValue> exactProbabilityBetween(ExactNumber low, ExactNumber high);

    /**
     * {@return the value that the measurement is at most with the given probability, exactly, when it can
     * be held exactly}
     * @param probability the probability, a fraction from 0 to 1
     * @throws IllegalArgumentException when the probability is null, not a fraction, or not from 0 to 1
     */
    Optional<ExactValue> exactQuantile(ExactNumber probability);

    /**
     * {@return P(X ≤ value), as {@link #probabilityAtMost(double)} gives it, with the steps that find it by hand}
     * @param value the value, which can be infinite
     * @throws IllegalArgumentException when the value is NaN (not a number)
     */
    default Solution<Double> probabilityAtMostWithSteps(final double value) {
        return ContinuousSteps.between(this, Double.NEGATIVE_INFINITY, value);
    }

    /**
     * {@return P(X ≥ value), as {@link #probabilityAtLeast(double)} gives it, with the steps that find it by hand}
     * @param value the value, which can be infinite
     * @throws IllegalArgumentException when the value is NaN (not a number)
     */
    default Solution<Double> probabilityAtLeastWithSteps(final double value) {
        return ContinuousSteps.between(this, value, Double.POSITIVE_INFINITY);
    }

    /**
     * {@return P(low ≤ X ≤ high), as {@link #probabilityBetween(double, double)} gives it, with the steps that find it by hand}
     * @param low the lower end, which can be infinite
     * @param high the upper end, which can be infinite
     * @throws IllegalArgumentException when an end is NaN (not a number)
     */
    default Solution<Double> probabilityBetweenWithSteps(final double low, final double high) {
        return ContinuousSteps.between(this, low, high);
    }

    /**
     * {@return the quantile of a probability, as {@link #quantile(double)} gives it, with the steps that find it by hand}
     * @param probability the probability, from 0 to 1
     * @throws IllegalArgumentException when the probability is not from 0 to 1
     */
    default Solution<Double> quantileWithSteps(final double probability) {
        return ContinuousSteps.quantile(this, probability);
    }

    /**
     * {@return the mean of the measurement, also called its expected value}
     * @throws ArithmeticException when it has none, which only happens for a {@link StudentTDistribution}
     */
    ExactNumber mean();

    /**
     * {@return the variance of the measurement: the mean of the square of its distance from the mean}
     * @throws ArithmeticException when it has none, which only happens for a {@link StudentTDistribution}
     */
    ExactNumber variance();

    /**
     * {@return the standard deviation of the measurement: the square root of the variance}
     * @throws ArithmeticException when it has none, which only happens for a {@link StudentTDistribution}
     */
    default ExactNumber standardDeviation() {
        return variance().sqrt().orElseThrow();
    }
}
