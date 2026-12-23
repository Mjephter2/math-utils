package io.github.mjephter2.mathutils.differential;

import java.util.Map;
import java.util.TreeMap;

/**
 * Values of the function that solves a {@link DifferentialEquation} from given starting values, worked out step by
 * step as decimals. {@link DifferentialEquation#solveNumerically} makes one.
 *
 * <p>The values are known from the starting point to {@link #end()}. That is before the point that was asked for when
 * the function cannot be followed further: y' = y² with y(0) = 1 has the solution 1/(1 - x), which runs off to infinity
 * at x = 1.
 *
 * @since 2.0.0
 */
public final class NumericSolution {

    private final double start;
    private final double end;
    private final boolean isComplete;
    /** The steps, by the x each starts from. */
    private final TreeMap<Double, RungeKutta.Piece> pieces;

    NumericSolution(final double start, final double end, final boolean isComplete,
                    final TreeMap<Double, RungeKutta.Piece> pieces) {
        this.start = start;
        this.end = end;
        this.isComplete = isComplete;
        this.pieces = pieces;
    }

    /** {@return the starting point} */
    public double start() {
        return this.start;
    }

    /** {@return the last point where the function is known, which is less than the starting point when going back} */
    public double end() {
        return this.end;
    }

    /** {@return whether the values reach the point that was asked for} */
    public boolean isComplete() {
        return this.isComplete;
    }

    /**
     * {@return the value of the function at a point} It has about 8 correct digits, or fewer when small changes of the
     * starting values change the function a lot.
     * @param x a point from the {@linkplain #start() starting point} to the {@linkplain #end() end}
     * @throws IllegalArgumentException when x is not between these two
     */
    public double valueAt(final double x) {
        if (!(x >= Math.min(this.start, this.end) && x <= Math.max(this.start, this.end))) {
            throw new IllegalArgumentException("The solution is known from " + this.start + " to " + this.end + ", not at " + x);
        }
        final Map.Entry<Double, RungeKutta.Piece> piece = this.end > this.start ? this.pieces.floorEntry(x)
                : this.pieces.ceilingEntry(x);
        return piece.getValue().valueAt(x);
    }
}
