package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.Optional;

/**
 * The uniform distribution: a measurement between two ends where ranges of the same length are equally
 * likely. An example is how long you wait for a bus that comes every ten minutes, when you arrive at a
 * random moment: anything from 0 to 10 minutes.
 *
 * <p>Every probability is a fraction, and {@code double} arguments are read the way a person would
 * write them, as {@link ExactNumber#of(double)} does.
 *
 * @param low the lower end, a fraction
 * @param high the upper end, a fraction above the lower end
 * @since 2.0.0
 */
public record UniformDistribution(ExactNumber low, ExactNumber high) implements ContinuousDistribution {

    /**
     * Checks both ends.
     * @param low the lower end
     * @param high the upper end
     * @throws IllegalArgumentException when an end is null or not a fraction, or the upper end is not
     *     above the lower one
     */
    public UniformDistribution {
        Fractions.requireFraction(low);
        Fractions.requireFraction(high);
        if (high.subtract(low).signum() <= 0) {
            throw new IllegalArgumentException("The upper end " + high + " must be above the lower end " + low);
        }
    }

    /**
     * Makes the distribution from ends given as doubles, read the way a person would write them, so 0.1
     * is 1/10.
     * @param low the lower end
     * @param high the upper end, above the lower end
     * @throws IllegalArgumentException when an end is not finite, or the upper end is not above the
     *     lower one
     */
    public UniformDistribution(final double low, final double high) {
        this(ExactNumber.of(low), ExactNumber.of(high));
    }

    /** {@return the density at a value: 1 / (high − low) from the lower end to the upper end, and 0 elsewhere} */
    @Override
    public double density(final double value) {
        Fractions.requireNumber(value);
        return value < this.low.doubleValue() || value > this.high.doubleValue() ? 0
                : ExactNumber.ONE.divide(length()).doubleValue();
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtMost(final double value) {
        return probabilityBetween(Double.NEGATIVE_INFINITY, value);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtLeast(final double value) {
        return probabilityBetween(value, Double.POSITIVE_INFINITY);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityBetween(final double low, final double high) {
        return share(inside(low), inside(high)).doubleValue();
    }

    /** {@inheritDoc} */
    @Override
    public double quantile(final double probability) {
        return at(ExactNumber.of(probability)).doubleValue();
    }

    /** {@return P(X ≤ value) = (value − low) / (high − low), or 0 or 1 beyond the ends; never empty} */
    @Override
    public Optional<ExactValue> exactProbabilityAtMost(final ExactNumber value) {
        return Optional.of(share(this.low, inside(value)));
    }

    /** {@return P(X ≥ value) = (high − value) / (high − low), or 1 or 0 beyond the ends; never empty} */
    @Override
    public Optional<ExactValue> exactProbabilityAtLeast(final ExactNumber value) {
        return Optional.of(share(inside(value), this.high));
    }

    /** {@return the length of the range that lies between the ends, divided by high − low; never empty} */
    @Override
    public Optional<ExactValue> exactProbabilityBetween(final ExactNumber low, final ExactNumber high) {
        return Optional.of(share(inside(low), inside(high)));
    }

    /** {@return low + probability · (high − low); never empty} */
    @Override
    public Optional<ExactValue> exactQuantile(final ExactNumber probability) {
        return Optional.of(at(probability));
    }

    /** {@return the mean (low + high) / 2} */
    @Override
    public ExactNumber mean() {
        return this.low.add(this.high).divide(ExactNumber.of(2));
    }

    /** {@return the variance (high − low)² / 12} */
    @Override
    public ExactNumber variance() {
        return length().multiply(length()).divide(ExactNumber.of(12));
    }

    private ExactNumber length() {
        return this.high.subtract(this.low);
    }

    private ExactNumber at(final ExactNumber probability) {
        Fractions.requireProbability(probability);
        return this.low.add(probability.multiply(length()));
    }

    /** {@return how much of the distribution lies from one value inside it to another; 0 when they are swapped} */
    private ExactNumber share(final ExactNumber from, final ExactNumber to) {
        final ExactNumber part = to.subtract(from);
        return part.signum() <= 0 ? ExactNumber.ZERO : part.divide(length());
    }

    /** {@return the value, or the end nearest to it when it lies outside the distribution} */
    private ExactNumber inside(final ExactNumber value) {
        Fractions.requireFraction(value);
        if (value.subtract(this.low).signum() < 0) {
            return this.low;
        }
        return value.subtract(this.high).signum() > 0 ? this.high : value;
    }

    private ExactNumber inside(final double value) {
        Fractions.requireNumber(value);
        if (Double.isInfinite(value)) {
            return value < 0 ? this.low : this.high;
        }
        return inside(ExactNumber.of(value));
    }
}
