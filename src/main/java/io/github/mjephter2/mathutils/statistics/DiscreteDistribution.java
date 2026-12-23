package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;

/**
 * A probability distribution of a count X: a whole number, 0 or more, that depends on chance, such as
 * how many of ten coin tosses give heads. Probabilities are exact.
 *
 * <p>A later version may add another distribution, so code that tells them apart needs a default case.
 *
 * @see BinomialDistribution
 * @see GeometricDistribution
 * @see PoissonDistribution
 * @since 2.0.0
 */
public sealed interface DiscreteDistribution
        permits BinomialDistribution, GeometricDistribution, PoissonDistribution {

    /**
     * {@return P(X = value), the probability that the count is exactly the value; 0 for a value the
     * count cannot have, such as a negative one}
     * @param value the value
     */
    ExactValue probability(long value);

    /**
     * {@return P(low ≤ X ≤ high), the probability that the count is at least low and at most high; 0 when
     * low is above high}
     * @param low the smallest value counted
     * @param high the largest value counted
     */
    ExactValue probabilityBetween(long low, long high);

    /**
     * {@return P(X ≤ value), the probability that the count is at most the value}
     * @param value the largest value counted
     */
    ExactValue probabilityAtMost(long value);

    /**
     * {@return P(X ≥ value), the probability that the count is at least the value}
     * @param value the smallest value counted
     */
    ExactValue probabilityAtLeast(long value);

    /** {@return the mean of the count, also called its expected value} */
    ExactNumber mean();

    /** {@return the variance of the count: the mean of the square of its distance from the mean} */
    ExactNumber variance();

    /** {@return the standard deviation of the count: the square root of the variance} */
    default ExactNumber standardDeviation() {
        return variance().sqrt().orElseThrow();
    }
}
