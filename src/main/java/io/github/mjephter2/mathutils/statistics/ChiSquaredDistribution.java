package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.Optional;

/**
 * The chi-squared distribution: the sum of the squares of k independent standard normal measurements, where
 * k is its degrees of freedom. It says how far counts tend to be from the counts that are expected, when
 * only chance keeps them apart. It is never below 0, and has a longer tail to the right.
 *
 * <p>For an even number of degrees of freedom its probabilities are exact, with a power of e, such as
 * 1 − 3e^(−2) for a value of at most 4 with 4 degrees of freedom. All others come as doubles, which keep their
 * digits in both tails and for narrow ranges.
 *
 * @param degreesOfFreedom the degrees of freedom k, at least 1
 * @since 2.0.0
 */
public record ChiSquaredDistribution(long degreesOfFreedom) implements ContinuousDistribution {

    private static final ExactNumber HALF = ExactNumber.fraction(1, 2);

    /**
     * Checks the degrees of freedom.
     * @param degreesOfFreedom the degrees of freedom
     * @throws IllegalArgumentException when they are below 1
     */
    public ChiSquaredDistribution {
        if (degreesOfFreedom < 1) {
            throw new IllegalArgumentException("A chi-squared distribution needs at least 1 degree of freedom, not "
                    + degreesOfFreedom);
        }
    }

    private ChiSquared curve() {
        return new ChiSquared(this.degreesOfFreedom);
    }

    /** {@inheritDoc} At 0 it is infinite for 1 degree of freedom, and 1/2 for 2. */
    @Override
    public double density(final double value) {
        Fractions.requireNumber(value);
        if (value < 0 || Double.isInfinite(value)) {
            return 0;
        }
        if (value > 0) {
            return curve().density(value);
        }
        if (this.degreesOfFreedom == 1) {
            return Double.POSITIVE_INFINITY;
        }
        return this.degreesOfFreedom == 2 ? 0.5 : 0;
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtMost(final double value) {
        Fractions.requireNumber(value);
        return value <= 0 ? 0 : curve().atMost(value);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtLeast(final double value) {
        Fractions.requireNumber(value);
        return value <= 0 ? 1 : curve().atLeast(value);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityBetween(final double low, final double high) {
        Fractions.requireNumber(low);
        Fractions.requireNumber(high);
        if (low >= high) {
            return 0;
        }
        if (low <= 0) {
            return probabilityAtMost(high);
        }
        return Double.isInfinite(high) ? probabilityAtLeast(low) : curve().between(low, high,
                ExactNumber.of(high).subtract(ExactNumber.of(low)).doubleValue());
    }

    /** {@inheritDoc} For probability 1 it is infinite. */
    @Override
    public double quantile(final double probability) {
        if (!(probability >= 0 && probability <= 1)) {
            throw new IllegalArgumentException("A probability is a number from 0 to 1, not " + probability);
        }
        if (probability == 0) {
            return 0;
        }
        return probability == 1 ? Double.POSITIVE_INFINITY : curve().quantile(probability);
    }

    /**
     * {@return P(X ≤ value) for an even number of degrees of freedom, and 0 for a value of 0 or below; empty
     * otherwise}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public Optional<ExactValue> exactProbabilityAtMost(final ExactNumber value) {
        Fractions.requireFraction(value);
        if (value.signum() <= 0) {
            return Optional.of(ExactNumber.ZERO);
        }
        return counts(value).map(counts -> counts.probabilityAtLeast(this.degreesOfFreedom / 2));
    }

    /**
     * {@return P(X ≥ value) for an even number of degrees of freedom, and 1 for a value of 0 or below; empty
     * otherwise}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public Optional<ExactValue> exactProbabilityAtLeast(final ExactNumber value) {
        Fractions.requireFraction(value);
        if (value.signum() <= 0) {
            return Optional.of(ExactNumber.ONE);
        }
        return counts(value).map(counts -> counts.probabilityAtMost(this.degreesOfFreedom / 2 - 1));
    }

    /**
     * {@return the Poisson distribution with average value/2, for an even number of degrees of freedom k}
     * Things that happen at a steady rate happen fewer than k/2 times by then exactly when the wait for the
     * one numbered k/2, which has this distribution, is longer.
     */
    private Optional<PoissonDistribution> counts(final ExactNumber value) {
        return this.degreesOfFreedom % 2 == 1 ? Optional.empty()
                : Optional.of(new PoissonDistribution(value.multiply(HALF)));
    }

    /**
     * {@return 0 when low is not below high, P(X ≤ high) when low is 0 or below, and nothing otherwise, as two
     * different powers of e cannot be held as one exact value}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public Optional<ExactValue> exactProbabilityBetween(final ExactNumber low, final ExactNumber high) {
        Fractions.requireFraction(low);
        Fractions.requireFraction(high);
        if (high.subtract(low).signum() <= 0) {
            return Optional.of(ExactNumber.ZERO);
        }
        return low.signum() <= 0 ? exactProbabilityAtMost(high) : Optional.empty();
    }

    /**
     * {@return −2 ln(1 − probability) for 2 degrees of freedom, and 0 for probability 0; empty otherwise}
     */
    @Override
    public Optional<ExactValue> exactQuantile(final ExactNumber probability) {
        Fractions.requireProbability(probability);
        if (probability.signum() == 0) {
            return Optional.of(ExactNumber.ZERO);
        }
        return this.degreesOfFreedom == 2 ? new ExponentialDistribution(HALF).exactQuantile(probability)
                : Optional.empty();
    }

    /** {@return the mean k} */
    @Override
    public ExactNumber mean() {
        return ExactNumber.of(this.degreesOfFreedom);
    }

    /** {@return the variance 2k} */
    @Override
    public ExactNumber variance() {
        return mean().multiply(ExactNumber.of(2));
    }
}
