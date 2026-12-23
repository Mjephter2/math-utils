package io.github.mjephter2.mathutils.statistics;

/**
 * The chi-squared distribution with k degrees of freedom, as doubles that keep their digits in both tails
 * and for narrow ranges. Half of such a measurement, y, has the density y^(a − 1) · e^(−y)/Γ(a) with
 * a = k/2, and everything here is worked out for y.
 */
final class ChiSquared {

    /** From here on Γ(a) has all its digits from the first terms of Stirling's series. */
    private static final double SERIES_START = 32;
    /** Below this, v − ln(1 + v) and e^(−u) − 1 + u are added up as series, to keep their digits. */
    private static final double SERIES_END = 0.1;
    /** Enough terms of a series in a number up to {@link #SERIES_END} for all digits of a double. */
    private static final int TERMS = 18;

    /** Half the degrees of freedom. */
    private final double a;
    /** ln(√(a/(2π)) / s), where Γ(a) = √(2π/a) · (a/e)^a · s. */
    private final double logOfPeak;

    /** @param degrees the degrees of freedom k, at least 1 */
    ChiSquared(final double degrees) {
        this.a = degrees / 2;
        double x = this.a;
        double logOfRest = 0;
        // from Γ(x) = Γ(x + 1)/x
        while (x < SERIES_START) {
            logOfRest += (x + 0.5) * Math.log1p(1 / x) - 1;
            x++;
        }
        final double square = x * x;
        logOfRest += (1 / 12.0 - (1 / 360.0 - (1 / 1260.0 - 1 / (1680 * square)) / square) / square) / x;
        this.logOfPeak = Math.log(this.a / (2 * Math.PI)) / 2 - logOfRest;
    }

    /** {@return the density at a value above 0} */
    double density(final double value) {
        return Math.exp(logOfHeight(value / 2)) / value;
    }

    /** {@return the probability of at most a value of 0 or more} */
    double atMost(final double value) {
        final double y = value / 2;
        return y < this.a ? below(y) : 1 - above(y);
    }

    /** {@return the probability of at least a value of 0 or more} */
    double atLeast(final double value) {
        final double y = value / 2;
        return y < this.a ? 1 - below(y) : above(y);
    }

    /**
     * {@return the probability of a value from low to high}
     * @param low the lower end, at least 0
     * @param high the upper end, above low
     * @param width high − low, which can have digits that the two ends have lost
     */
    double between(final double low, final double high, final double width) {
        final double most;
        final double rest;
        if (high / 2 < this.a) {
            most = atMost(high);
            rest = atMost(low);
        } else if (low / 2 >= this.a) {
            most = atLeast(low);
            rest = atLeast(high);
        } else {
            most = 1;
            rest = atMost(low) + atLeast(high);
        }
        // more than half is left over only when the density changes little over the range
        return rest > most / 2 ? Areas.narrow(this::density, low, width) : most - rest;
    }

    /** {@return the value with the given probability of a value of at most it, for a probability above 0 and below 1} */
    double quantile(final double probability) {
        // The logarithms of both tails bend down as functions of x = ln(y), so Newton's method comes from
        // one side: from below for the lower tail, and from above for the upper one.
        if (probability <= below(this.a)) {
            final double target = Math.log(probability);
            // the probability of at most y is at most y^a/Γ(a + 1)
            final double start = (target - logOfHeight(this.a) - this.a + Math.log(this.a)) / this.a + Math.log(this.a);
            return 2 * Math.exp(Areas.newton(start, x -> {
                final double y = Math.exp(x);
                final double area = areaBelow(y);
                return (target - logOfHeight(y) - Math.log(area)) * area;
            }));
        }
        final double target = Math.log(1 - probability);
        // the probability of at least a + √(2at) + t is at most e^(−t)
        final double start = Math.log(this.a + Math.sqrt(-2 * this.a * target) - target);
        return 2 * Math.exp(Areas.newton(start, x -> {
            final double y = Math.exp(x);
            final double area = areaAbove(y);
            return (logOfHeight(y) + Math.log(area) - target) * area;
        }));
    }

    private double below(final double y) {
        return Math.exp(logOfHeight(y)) * areaBelow(y);
    }

    private double above(final double y) {
        return y == Double.POSITIVE_INFINITY ? 0 : Math.exp(logOfHeight(y)) * areaAbove(y);
    }

    /** {@return the logarithm of y^a · e^(−y)/Γ(a)} */
    private double logOfHeight(final double y) {
        final double v = (y - this.a) / this.a;
        // far below a, 1 + v would lose the digits of y
        return this.logOfPeak - this.a * (v < -SERIES_END ? v - Math.log(y / this.a) : logarithmGap(v));
    }

    /**
     * {@return the probability of at most y divided by y^a · e^(−y)/Γ(a), for a y of at most a} At y · e^(−u)
     * the density has fallen by the factor e^(−(au − y(1 − e^(−u)))).
     */
    private double areaBelow(final double y) {
        final double slope = this.a - y;
        return Areas.tail(u -> slope * u + y * exponentialGap(u), 1 / (slope + Math.sqrt(this.a)));
    }

    /**
     * {@return the probability of at least y divided by y^a · e^(−y)/Γ(a), for a y of at least a} At y · (1 + v)
     * the density has fallen by the factor e^(−(yv − (a − 1) · ln(1 + v))).
     */
    private double areaAbove(final double y) {
        final double slope = y - this.a + 1;
        return Areas.tail(v -> slope * v + (this.a - 1) * logarithmGap(v), 1 / (slope + Math.sqrt(this.a)));
    }

    /** {@return v − ln(1 + v), for a v of −0.1 or more} */
    private static double logarithmGap(final double v) {
        if (v > SERIES_END) {
            return v - Math.log1p(v);
        }
        // v²/2 − v³/3 + v⁴/4 − ..., from the last term on
        double sum = 0;
        for (int n = TERMS; n >= 2; n--) {
            sum = 1.0 / n - v * sum;
        }
        return v * v * sum;
    }

    /** {@return e^(−u) − 1 + u, for a u of 0 or more} */
    private static double exponentialGap(final double u) {
        if (u > SERIES_END) {
            return u + Math.expm1(-u);
        }
        // u²/2 · (1 − u/3 · (1 − u/4 · (1 − ...)))
        double sum = 1;
        for (int n = TERMS; n >= 3; n--) {
            sum = 1 - u / n * sum;
        }
        return u * u / 2 * sum;
    }
}
