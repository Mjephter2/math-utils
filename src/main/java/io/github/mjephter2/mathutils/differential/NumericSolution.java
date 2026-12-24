package io.github.mjephter2.mathutils.differential;

import java.util.Map;

/**
 * Values of the function that solves a {@link DifferentialEquation} from given starting values, or of one of the functions
 * that solve a {@link DifferentialSystem}, worked out step by step as decimals.
 * {@link DifferentialEquation#solveNumerically} and {@link DifferentialSystem#solveNumerically} make them.
 *
 * <p>The values are known from the starting point to {@link #end()}. That is before the point that was asked for when
 * the function cannot be followed further: y' = y² with y(0) = 1 has the solution 1/(1 - x), which runs off to infinity
 * at x = 1.
 *
 * @since 2.0.0
 */
public final class NumericSolution {

    private final RungeKutta.Path path;
    /** The place of the function among those that were followed together. */
    private final int index;

    NumericSolution(final RungeKutta.Path path, final int index) {
        this.path = path;
        this.index = index;
    }

    /** {@return the starting point} */
    public double start() {
        return this.path.start();
    }

    /** {@return the last point where the function is known, which is less than the starting point when going back} */
    public double end() {
        return this.path.end();
    }

    /** {@return whether the values reach the point that was asked for} */
    public boolean isComplete() {
        return this.path.isComplete();
    }

    /**
     * {@return the value of the function at a point} It has about 8 correct digits, or fewer when small changes of the
     * starting values change the function a lot.
     * @param x a point from the {@linkplain #start() starting point} to the {@linkplain #end() end}
     * @throws IllegalArgumentException when x is not between these two
     */
    public double valueAt(final double x) {
        final double start = start();
        final double end = end();
        if (!(x >= Math.min(start, end) && x <= Math.max(start, end))) {
            throw new IllegalArgumentException("The solution is known from " + start + " to " + end + ", not at " + x);
        }
        final Map.Entry<Double, RungeKutta.Piece> piece = end > start ? this.path.pieces().floorEntry(x)
                : this.path.pieces().ceilingEntry(x);
        return piece.getValue().valueAt(x, this.index);
    }
}
