package io.github.mjephter2.mathutils.statistics;

/**
 * The normal distribution with mean 0 and standard deviation 1, as doubles that keep their digits far
 * from 0 and for narrow ranges. Its density is φ(z) = e^(−z²/2)/√(2π).
 */
final class StandardNormal {

    /** Beyond this distance from 0 every density and probability is below the smallest double. */
    private static final double FARTHEST = 39;
    /** From here on the continued fraction for the upper tail is used, below it the series from 0. */
    private static final double TAIL_START = 1;
    /** Enough levels of the continued fraction for full precision from {@link #TAIL_START} on. */
    private static final int TAIL_LEVELS = 400;
    /** A Newton step this small, compared to the value, means the next one would change nothing. */
    private static final double SMALL_STEP = 1e-9;
    private static final double ROOT_TWO_PI = Math.sqrt(2 * Math.PI);

    private StandardNormal() {
    }

    /** {@return φ(z)} */
    static double density(final double z) {
        final double size = Math.abs(z);
        if (size > FARTHEST) {
            return 0;
        }
        // near² is exact, so the exponent keeps its digits: z² = near² + (z − near)(z + near)
        final double near = Math.rint(size * 16) / 16;
        return Math.exp(-near * near / 2) * Math.exp(-(size - near) * (size + near) / 2) / ROOT_TWO_PI;
    }

    /** {@return the probability of a value of at least z} */
    static double atLeast(final double z) {
        if (z > FARTHEST) {
            return 0;
        }
        if (z >= TAIL_START) {
            return density(z) * tailRatio(z);
        }
        return z >= 0 ? 0.5 - fromZero(z) : 1 - atLeast(-z);
    }

    /**
     * {@return the probability of a value from low to high}
     * @param low the lower end
     * @param high the upper end, above low
     * @param width high − low, which can have digits that the two ends have lost
     */
    static double between(final double low, final double high, final double width) {
        if (low + high < 0) {
            return between(-high, -low, width); // now the end farther from 0 is above 0
        }
        if (low > FARTHEST) {
            return 0;
        }
        final double middle = low + width / 2;
        if (width * (middle + 1) <= 1) {
            return narrow(middle, width / 2);
        }
        return low < 0 ? fromZero(-low) + fromZero(high) : atLeast(low) - atLeast(high);
    }

    /** {@return the z with the given probability of a value of at most z, for a probability above 0 and below 1} */
    static double quantile(final double probability) {
        final double distance = probability - 0.5;
        if (distance < 0) {
            return -upperQuantile(probability, -distance);
        }
        return upperQuantile(1 - probability, distance);
    }

    /** {@return the z of 0 or more with probability tail above it, and so with probability distance from 0 to it} */
    private static double upperQuantile(final double tail, final double distance) {
        double z;
        double step;
        if (tail > 0.1) {
            z = distance * ROOT_TWO_PI;
            do {
                step = (distance - fromZero(z)) / density(z);
                z += step;
            } while (Math.abs(step) > SMALL_STEP * z);
            return z;
        }
        // Newton's method on the logarithm of the tail, which never leaves the range of doubles
        final double target = Math.log(tail);
        z = Math.sqrt(-2 * (target + Math.log(2))); // the tail above z is at most e^(−z²/2)/2
        do {
            final double ratio = tailRatio(z); // z stays above 1.28, the z for a tail of 0.1
            step = ratio * (Math.log(ratio / ROOT_TWO_PI) - z * z / 2 - target);
            z += step;
        } while (Math.abs(step) > SMALL_STEP * z);
        return z;
    }

    /** {@return the probability of a value from 0 to z, for a z of 0 or more} */
    private static double fromZero(final double z) {
        if (z >= TAIL_START) {
            return 0.5 - atLeast(z);
        }
        // φ(z) · (z + z³/3 + z⁵/(3·5) + z⁷/(3·5·7) + ...)
        double term = z;
        double sum = z;
        for (int k = 3; term > sum * 1e-17; k += 2) {
            term *= z * z / k;
            sum += term;
        }
        return density(z) * sum;
    }

    /** {@return the probability above z divided by φ(z): 1/(z + 1/(z + 2/(z + 3/(z + ...))))} */
    private static double tailRatio(final double z) {
        double bottom = z;
        for (int k = TAIL_LEVELS; k > 0; k--) {
            bottom = z + k / bottom;
        }
        return 1 / bottom;
    }

    /**
     * {@return the probability of a value from middle − half to middle + half, for a narrow range} The
     * density around the middle is added up as its Taylor series: the odd powers cancel, and the others
     * give 2φ(m) · (h + He₂(m)h³/3! + He₄(m)h⁵/5! + ...), with the Hermite polynomials
     * He₀ = 1, He₁ = m and Heₙ₊₁ = m·Heₙ − n·Heₙ₋₁.
     */
    private static double narrow(final double middle, final double half) {
        double even = half; // Heₙ(m) · hⁿ⁺¹/(n + 1)!, for an even n
        double odd = middle * half * half / 2; // the same for n + 1
        double sum = half;
        for (int n = 2; n <= 20; n += 2) {
            even = (middle * half * odd - (n - 1) * half * half / n * even) / (n + 1);
            odd = (middle * half * even - n * half * half / (n + 1) * odd) / (n + 2);
            sum += even;
        }
        return 2 * density(middle) * sum;
    }
}
