package io.github.mjephter2.mathutils.differential;

import java.util.TreeMap;

/**
 * Follows the solution of y⁽ⁿ⁾ = f(x, y, y', …) from its starting values with the method of Dormand and Prince: each step
 * of Runge-Kutta type is worked out to order 5 and to order 4, and the difference decides how long the next step can be.
 */
final class RungeKutta {

    /** The highest derivative as a function of x and of y, y', … in that order. */
    @FunctionalInterface
    interface HighestDerivative {
        double at(double x, double[] values);
    }

    private static final double RELATIVE_ERROR = 1e-10;
    private static final double ABSOLUTE_ERROR = 1e-12;
    private static final int MAX_STEPS = 100_000;
    /** As a part of the whole way. A step that has to be shorter is close to where the solution ends. */
    private static final double SHORTEST_STEP = 1e-15;
    private static final int STAGES = 7;

    /** Where in the step each slope is taken. */
    private static final double[] PLACES = {0, 1.0 / 5, 3.0 / 10, 4.0 / 5, 8.0 / 9, 1, 1};
    /** How the earlier slopes add up to the values where the next is taken. The last row gives the new values. */
    private static final double[][] WEIGHTS = {
        {},
        {1.0 / 5},
        {3.0 / 40, 9.0 / 40},
        {44.0 / 45, -56.0 / 15, 32.0 / 9},
        {19372.0 / 6561, -25360.0 / 2187, 64448.0 / 6561, -212.0 / 729},
        {9017.0 / 3168, -355.0 / 33, 46732.0 / 5247, 49.0 / 176, -5103.0 / 18656},
        {35.0 / 384, 0, 500.0 / 1113, 125.0 / 192, -2187.0 / 6784, 11.0 / 84}};
    /** The new values of order 5 minus those of order 4. */
    private static final double[] ERRORS = {71.0 / 57600, 0, -71.0 / 16695, 71.0 / 1920, -17253.0 / 339200, 22.0 / 525,
        -1.0 / 40};
    /** For the values within a step. */
    private static final double[] MIDDLE = {-12715105075.0 / 11282082432.0, 0, 87487479700.0 / 32700410799.0,
        -10690763975.0 / 1880347072.0, 701980252875.0 / 199316789632.0, -1453857185.0 / 822651844.0,
        69997945.0 / 29380423.0};

    private RungeKutta() {
    }

    /**
     * {@return the solution from a point to another, or to where it cannot be followed further}
     * @throws ArithmeticException when f has no value at the starting point
     */
    static NumericSolution solve(final HighestDerivative f, final double start, final double[] values, final double end) {
        if (!Double.isFinite(f.at(start, values))) {
            throw new ArithmeticException("The equation has no value for the highest derivative at the starting values");
        }
        final TreeMap<Double, Piece> pieces = new TreeMap<>();
        double x = start;
        double[] y = values;
        double length = (end - start) / 100;
        final double shortest = SHORTEST_STEP * Math.abs(end - start);
        for (int step = 0; x != end && step < MAX_STEPS && Math.abs(length) > shortest + 4 * Math.ulp(x); step++) {
            final boolean isLast = Math.abs(length) >= Math.abs(end - x);
            final double h = isLast ? end - x : length;
            final double[][] slopes = slopes(f, x, y, h);
            final double[] next = moved(y, slopes, WEIGHTS[STAGES - 1], h);
            final double error = error(y, next, slopes, h);
            if (error <= 1) {
                pieces.put(x, piece(x, h, y[0], next[0], slopes));
                x = isLast ? end : x + h;
                y = next;
            }
            // the error of a step grows with the fifth power of its length
            length = h * (Double.isNaN(error) ? 0.1 : Math.min(5, Math.max(0.1, 0.9 * Math.pow(error, -0.2))));
        }
        pieces.putIfAbsent(start, new Piece(start, 1, new double[] {values[0], 0, 0, 0, 0}));
        return new NumericSolution(start, x, x == end, pieces);
    }

    /** {@return y' = (y', y'', …, f) at the seven places of a step} */
    private static double[][] slopes(final HighestDerivative f, final double x, final double[] y, final double h) {
        final double[][] slopes = new double[STAGES][];
        for (int stage = 0; stage < STAGES; stage++) {
            final double[] at = moved(y, slopes, WEIGHTS[stage], h);
            slopes[stage] = new double[y.length];
            System.arraycopy(at, 1, slopes[stage], 0, y.length - 1);
            slopes[stage][y.length - 1] = f.at(x + PLACES[stage] * h, at);
        }
        return slopes;
    }

    private static double[] moved(final double[] y, final double[][] slopes, final double[] weights, final double h) {
        final double[] moved = new double[y.length];
        for (int i = 0; i < y.length; i++) {
            moved[i] = y[i] + h * sum(slopes, weights, i);
        }
        return moved;
    }

    private static double sum(final double[][] slopes, final double[] weights, final int index) {
        double sum = 0;
        for (int stage = 0; stage < weights.length; stage++) {
            sum += weights[stage] * slopes[stage][index];
        }
        return sum;
    }

    /** {@return the largest error of the new values, as a multiple of the one that is allowed; it can be NaN} */
    private static double error(final double[] y, final double[] next, final double[][] slopes, final double h) {
        double largest = 0;
        for (int i = 0; i < y.length; i++) {
            final double allowed = ABSOLUTE_ERROR + RELATIVE_ERROR * Math.max(Math.abs(y[i]), Math.abs(next[i]));
            largest = Math.max(largest, Math.abs(h * sum(slopes, ERRORS, i)) / allowed);
        }
        return largest;
    }

    private static Piece piece(final double x, final double h, final double y, final double next, final double[][] slopes) {
        final double difference = next - y;
        final double bend = h * slopes[0][0] - difference;
        return new Piece(x, h, new double[] {y, difference, bend, difference - h * slopes[STAGES - 1][0] - bend,
            h * sum(slopes, MIDDLE, 0)});
    }

    /** One step from x to x + h, with a polynomial of degree 4 for the values between. */
    record Piece(double x, double h, double[] numbers) {

        double valueAt(final double at) {
            final double part = (at - this.x) / this.h;
            final double rest = 1 - part;
            return this.numbers[0] + part * (this.numbers[1] + rest * (this.numbers[2] + part * (this.numbers[3]
                    + rest * this.numbers[4])));
        }
    }
}
