package io.github.mjephter2.mathutils.differential;

import java.util.Arrays;
import java.util.TreeMap;

/**
 * Follows functions y_1, y_2, … with y_k' = f_k(x, y_1, y_2, …) from their starting values with the method of Dormand and Prince: each step
 * of Runge-Kutta type is worked out to order 5 and to order 4, and the difference decides how long the next step can be.
 */
final class RungeKutta {

    /** The derivatives of all the functions at x, where they have the given values. */
    @FunctionalInterface
    interface Derivatives {
        double[] at(double x, double[] values);
    }

    /**
     * The functions, as far as they could be followed.
     * @param start the starting point
     * @param end the last point
     * @param isComplete whether that is the point that was asked for
     * @param pieces the steps, by the x each starts from
     */
    record Path(double start, double end, boolean isComplete, TreeMap<Double, Piece> pieces) {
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
     * {@return the functions from a point to another, or to where they cannot be followed further}
     * @param f gives a value for each derivative at the starting point
     */
    static Path follow(final Derivatives f, final double start, final double[] values, final double end) {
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
                pieces.put(x, piece(x, h, y, next, slopes));
                x = isLast ? end : x + h;
                y = next;
            }
            // the error of a step grows with the fifth power of its length
            length = h * (Double.isNaN(error) ? 0.1 : Math.min(5, Math.max(0.1, 0.9 * Math.pow(error, -0.2))));
        }
        pieces.putIfAbsent(start, new Piece(start, 1, Arrays.stream(values)
                .mapToObj(value -> new double[] {value, 0, 0, 0, 0}).toArray(double[][]::new)));
        return new Path(start, x, x == end, pieces);
    }

    /** {@return the derivatives at the seven places of a step} */
    private static double[][] slopes(final Derivatives f, final double x, final double[] y, final double h) {
        final double[][] slopes = new double[STAGES][];
        for (int stage = 0; stage < STAGES; stage++) {
            slopes[stage] = f.at(x + PLACES[stage] * h, moved(y, slopes, WEIGHTS[stage], h));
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

    private static Piece piece(final double x, final double h, final double[] y, final double[] next,
                               final double[][] slopes) {
        final double[][] numbers = new double[y.length][];
        for (int i = 0; i < y.length; i++) {
            final double difference = next[i] - y[i];
            final double bend = h * slopes[0][i] - difference;
            numbers[i] = new double[] {y[i], difference, bend, difference - h * slopes[STAGES - 1][i] - bend,
                h * sum(slopes, MIDDLE, i)};
        }
        return new Piece(x, h, numbers);
    }

    /** One step from x to x + h, with a polynomial of degree 4 for the values of each function between. */
    record Piece(double x, double h, double[][] numbers) {

        double valueAt(final double at, final int function) {
            final double[] n = this.numbers[function];
            final double part = (at - this.x) / this.h;
            final double rest = 1 - part;
            return n[0] + part * (n[1] + rest * (n[2] + part * (n[3] + rest * n[4])));
        }
    }
}
