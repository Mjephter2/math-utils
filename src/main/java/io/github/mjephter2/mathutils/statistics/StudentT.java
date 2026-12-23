package io.github.mjephter2.mathutils.statistics;

/**
 * Student's t distribution with ν degrees of freedom, as doubles that keep their digits far from 0 and
 * for narrow ranges, for any ν of 1 or more. Its density is
 * f(t) = Γ((ν + 1)/2)/(Γ(ν/2)√(νπ)) · (1 + t²/ν)^(−(ν + 1)/2).
 */
final class StudentT {

    /** From here on Γ(x + 1/2)/(Γ(x)√x) has all its digits from the first terms of its series. */
    private static final double SERIES_START = 32;
    /** The factors of 1/x, 1/x², ... in the series of Γ(x + 1/2)/(Γ(x)√x). */
    private static final double[] SERIES = {-1 / 8.0, 1 / 128.0, 5 / 1024.0, -21 / 32768.0, -399 / 262144.0,
        869 / 4194304.0, 39325 / 33554432.0};
    /** Beyond this t/√ν the 1 in 1 + t²/ν changes nothing. */
    private static final double LARGE_RATIO = 1e9;

    private final double degrees;
    private final double rootOfDegrees;
    /** The density at 0. */
    private final double peak;

    /** @param degrees the degrees of freedom ν, at least 1 */
    StudentT(final double degrees) {
        this.degrees = degrees;
        this.rootOfDegrees = Math.sqrt(degrees);
        double factor = 1;
        double x = degrees / 2;
        // Γ(x + 1/2)/Γ(x) = Γ(x + 3/2)/Γ(x + 1) · x/(x + 1/2)
        while (x < SERIES_START) {
            factor *= x / (x + 0.5);
            x++;
        }
        double series = 0;
        for (int i = SERIES.length - 1; i >= 0; i--) {
            series = (series + SERIES[i]) / x;
        }
        this.peak = factor * (1 + series) * Math.sqrt(x / (degrees * Math.PI));
    }

    /** {@return f(t)} */
    double density(final double t) {
        return this.peak * power(t, (this.degrees + 1) / 2);
    }

    /** {@return (1 + t²/ν)^(−exponent)} */
    private double power(final double t, final double exponent) {
        final double ratio = Math.abs(t) / this.rootOfDegrees;
        return Math.exp(-exponent * (ratio > LARGE_RATIO ? 2 * Math.log(ratio) : Math.log1p(ratio * ratio)));
    }

    /** {@return f(t) · √(ν + t²), which can be large enough for a double where f(t) is not} */
    private double height(final double t) {
        return this.peak * this.rootOfDegrees * power(t, this.degrees / 2);
    }

    /** {@return the probability of a value of at least t} */
    double atLeast(final double t) {
        return t < 0 ? 1 - tail(-t) : tail(t);
    }

    /**
     * {@return the probability of a value of at least t, for a t of 0 or more}
     *
     * <p>With r = √(ν + t²), a value t + rv has the density f(t) · (1 + v² + 2vt/r)^(−(ν + 1)/2).
     */
    private double tail(final double t) {
        if (t == 0) {
            return 0.5;
        }
        if (t == Double.POSITIVE_INFINITY) {
            return 0;
        }
        final double slant = t / Math.hypot(this.rootOfDegrees, t);
        final double power = (this.degrees + 1) / 2;
        final double scale = 1 / (slant * (this.degrees + 1) + Math.sqrt(this.degrees + 1));
        return height(t) * Areas.tail(v -> power * Math.log1p((v + 2 * slant) * v), scale);
    }

    /**
     * {@return the probability of a value from low to high}
     * @param low the lower end
     * @param high the upper end, above low
     * @param width high − low, which can have digits that the two ends have lost
     */
    double between(final double low, final double high, final double width) {
        if (low + high < 0) {
            return between(-high, -low, width); // now the end farther from 0 is above 0
        }
        if (low < 0) {
            return fromZero(-low) + fromZero(high);
        }
        final double all = tail(low);
        final double beyond = tail(high);
        // more than half is beyond only when the density changes little over the range
        return beyond > all / 2 ? Areas.narrow(this::density, low, width) : all - beyond;
    }

    /** {@return the probability of a value from 0 to t, for a t of 0 or more} */
    private double fromZero(final double t) {
        return between(0, t, t);
    }

    /** {@return the t with the given probability of a value of at most t, for a probability above 0 and below 1} */
    double quantile(final double probability) {
        final double distance = probability - 0.5;
        if (distance == 0) {
            return 0;
        }
        return distance < 0 ? -upperQuantile(probability, -distance) : upperQuantile(1 - probability, distance);
    }

    /** {@return the t above 0 with probability tail above it, and so with probability distance from 0 to it} */
    private double upperQuantile(final double tail, final double distance) {
        if (tail > 0.1) {
            // the probability from 0 to t rises ever more slowly, so Newton's method comes from below
            return Areas.newton(distance / this.peak, t -> (distance - fromZero(t)) / density(t));
        }
        // the logarithm of the tail falls ever faster with the logarithm of t, so it comes from above
        final double target = Math.log(tail);
        return Math.exp(Areas.newton(Math.log(-StandardNormal.quantile(tail)), x -> {
            final double t = Math.exp(x);
            if (t == Double.POSITIVE_INFINITY) {
                return 0; // the t for a tail this small is above every double
            }
            final double beyond = tail(t);
            // the last factor is 1/(f(t) · t)
            return (Math.log(beyond) - target) * beyond * Math.hypot(this.rootOfDegrees, t) / (height(t) * t);
        }));
    }
}
