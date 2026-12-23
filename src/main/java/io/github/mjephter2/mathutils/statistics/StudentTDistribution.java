package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.Optional;

/**
 * Student's t distribution: a bell curve around 0 with wider tails than the standard normal distribution.
 * It says how far the mean of a sample tends to lie from the true mean, counted in standard errors, when
 * the standard deviation is only known from the sample itself. The fewer numbers are in the sample, the
 * wider the tails; with many degrees of freedom it is nearly the standard normal distribution.
 *
 * <p>Its probabilities come as doubles, which keep their digits far from 0 and for narrow ranges. The
 * exact methods give an answer only at 0, where the probability on each side is 1/2, and for an empty
 * range.
 *
 * @param degreesOfFreedom the degrees of freedom ν, at least 1: one less than how many numbers are in a
 *     sample; comparing two samples can give a fraction
 * @since 2.0.0
 */
public record StudentTDistribution(ExactNumber degreesOfFreedom) implements ContinuousDistribution {

    private static final ExactNumber HALF = ExactNumber.fraction(1, 2);
    private static final ExactNumber TWO = ExactNumber.of(2);

    /**
     * Checks the degrees of freedom.
     * @param degreesOfFreedom the degrees of freedom
     * @throws IllegalArgumentException when they are null, not a fraction, or below 1
     */
    public StudentTDistribution {
        Fractions.requireFraction(degreesOfFreedom);
        if (degreesOfFreedom.subtract(ExactNumber.ONE).signum() < 0) {
            throw new IllegalArgumentException("Student's t distribution needs at least 1 degree of freedom, not "
                    + degreesOfFreedom);
        }
    }

    /**
     * Makes the distribution from a double, read the way a person would write it, so 7.2 is 36/5.
     * @param degreesOfFreedom the degrees of freedom, at least 1
     * @throws IllegalArgumentException when the number is not finite, or below 1
     */
    public StudentTDistribution(final double degreesOfFreedom) {
        this(ExactNumber.of(degreesOfFreedom));
    }

    private StudentT curve() {
        return new StudentT(this.degreesOfFreedom.doubleValue());
    }

    /** {@inheritDoc} */
    @Override
    public double density(final double value) {
        Fractions.requireNumber(value);
        return curve().density(value);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtMost(final double value) {
        return probabilityAtLeast(-value);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtLeast(final double value) {
        Fractions.requireNumber(value);
        return curve().atLeast(value);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityBetween(final double low, final double high) {
        Fractions.requireNumber(low);
        Fractions.requireNumber(high);
        if (low >= high) {
            return 0;
        }
        if (Double.isInfinite(low)) {
            return probabilityAtMost(high);
        }
        if (Double.isInfinite(high)) {
            return probabilityAtLeast(low);
        }
        return curve().between(low, high, ExactNumber.of(high).subtract(ExactNumber.of(low)).doubleValue());
    }

    /** {@inheritDoc} For probabilities 0 and 1 it is infinite. */
    @Override
    public double quantile(final double probability) {
        if (!(probability >= 0 && probability <= 1)) {
            throw new IllegalArgumentException("A probability is a number from 0 to 1, not " + probability);
        }
        if (probability == 0) {
            return Double.NEGATIVE_INFINITY;
        }
        return probability == 1 ? Double.POSITIVE_INFINITY : curve().quantile(probability);
    }

    /** {@return 1/2 at 0, and nothing elsewhere} */
    @Override
    public Optional<ExactValue> exactProbabilityAtMost(final ExactNumber value) {
        Fractions.requireFraction(value);
        return value.signum() == 0 ? Optional.of(HALF) : Optional.empty();
    }

    /** {@return 1/2 at 0, and nothing elsewhere} */
    @Override
    public Optional<ExactValue> exactProbabilityAtLeast(final ExactNumber value) {
        return exactProbabilityAtMost(value);
    }

    /** {@return 0 when low is not below high, and nothing otherwise} */
    @Override
    public Optional<ExactValue> exactProbabilityBetween(final ExactNumber low, final ExactNumber high) {
        Fractions.requireFraction(low);
        Fractions.requireFraction(high);
        return high.subtract(low).signum() <= 0 ? Optional.of(ExactNumber.ZERO) : Optional.empty();
    }

    /** {@return 0 for probability 1/2, and nothing for any other} */
    @Override
    public Optional<ExactValue> exactQuantile(final ExactNumber probability) {
        Fractions.requireProbability(probability);
        return probability.equals(HALF) ? Optional.of(ExactNumber.ZERO) : Optional.empty();
    }

    /**
     * {@return the mean, 0}
     * @throws ArithmeticException when there is just 1 degree of freedom: the tails are so wide that the
     *     average of many values never settles
     */
    @Override
    public ExactNumber mean() {
        if (this.degreesOfFreedom.equals(ExactNumber.ONE)) {
            throw new ArithmeticException("Student's t distribution has no mean for 1 degree of freedom");
        }
        return ExactNumber.ZERO;
    }

    /**
     * {@return the variance ν/(ν − 2)}
     * @throws ArithmeticException when there are 2 degrees of freedom or fewer, for which it is infinite or
     *     not defined
     */
    @Override
    public ExactNumber variance() {
        final ExactNumber bottom = this.degreesOfFreedom.subtract(TWO);
        if (bottom.signum() <= 0) {
            throw new ArithmeticException("Student's t distribution has no variance for 2 degrees of freedom or fewer");
        }
        return this.degreesOfFreedom.divide(bottom);
    }
}
