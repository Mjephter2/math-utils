package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.Matrix;
import io.github.mjephter2.mathutils.linalg.RealVector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Critical points of a function of two variables: the points where the gradient is zero, each
 * classified with the second derivative test (the sign of the Hessian's determinant).
 * <p>
 * The search is numeric. Newton's method on the gradient starts from every point of a
 * {@value #GRID_SIZE} × {@value #GRID_SIZE} grid over the box, and the points it reaches are
 * merged when they are within about 1e-7 of each other. It is meant for smooth functions such as
 * polynomials. A critical point can be missed when Newton's method reaches it from none of the
 * starts, which can happen when the Hessian is singular in a whole region around it, or when
 * critical points are much closer together than the grid spacing. Where the function is flat
 * over a whole region (its gradient is zero there), every point of the region is critical and
 * the grid points in it are what is returned.
 */
public final class CriticalPoints {

    /** The number of starting points along each side of the box. */
    public static final int GRID_SIZE = 21;

    /** The most Newton steps taken from one starting point. */
    public static final int MAX_ITERATIONS = 100;

    private static final double STEP_TOLERANCE = 1e-12;
    private static final double MERGE_TOLERANCE = 1e-7;
    private static final double BOX_SLACK = 1e-9;
    private static final double DEGENERATE_TOLERANCE = 1e-9;
    /** How far, relative to 1 + |point|, the Hessian is checked around a critical point. */
    private static final double STEADY_STEP = 1e-4;

    /** What the second derivative test says about a critical point. */
    public enum Type {
        /** The Hessian is positive definite: the function is lowest here among nearby points. */
        LOCAL_MINIMUM,
        /** The Hessian is negative definite: the function is highest here among nearby points. */
        LOCAL_MAXIMUM,
        /** The Hessian's determinant is negative: the function rises in one direction and falls in another. */
        SADDLE_POINT,
        /** The Hessian's determinant is (close to) zero, so the test cannot tell. */
        DEGENERATE
    }

    /**
     * A critical point.
     * @param point the values of the two variables, in the order they were given
     * @param value the function's value at the point
     * @param type what the second derivative test says
     * @param hessian the Hessian at the point
     */
    public record CriticalPoint(RealVector point, double value, Type type, Matrix hessian) {
    }

    private CriticalPoints() {
    }

    /**
     * {@return the critical points of a function of x and y inside the box [xMin, xMax] × [yMin, yMax],
     * sorted by x, then by y} For x³ − 3x + y³ − 3y in [−2, 2] × [−2, 2] they are (−1, −1), a
     * local maximum, (−1, 1) and (1, −1), saddle points, and (1, 1), a local minimum.
     * @param function a function of x and y
     * @param x the first variable
     * @param y the second variable
     * @param xMin the smallest x of the box
     * @param xMax the largest x of the box
     * @param yMin the smallest y of the box
     * @param yMax the largest y of the box
     * @throws NullPointerException when the function or a variable is null
     * @throws IllegalArgumentException when x and y are the same variable, or a bound is not
     * finite, a lower bound is not below its upper bound, or the width of the box overflows
     */
    public static List<CriticalPoint> find(final MultivariateFunction function, final Variable x, final Variable y,
                                           final double xMin, final double xMax,
                                           final double yMin, final double yMax) {
        Objects.requireNonNull(function, "function");
        Objects.requireNonNull(x, "x");
        Objects.requireNonNull(y, "y");
        if (x.equals(y)) {
            throw new IllegalArgumentException("x and y must be different variables");
        }
        checkBounds(xMin, xMax, "x");
        checkBounds(yMin, yMax, "y");
        final List<Variable> variables = List.of(x, y);
        final List<MultivariateFunction> gradient = MultivariateDerivatives.gradient(function, variables);
        final List<List<MultivariateFunction>> hessian = MultivariateDerivatives.hessian(function, variables);
        final double xSlack = BOX_SLACK * (xMax - xMin);
        final double ySlack = BOX_SLACK * (yMax - yMin);

        final List<RealVector> found = new ArrayList<>();
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                final RealVector start = RealVector.of(gridPoint(xMin, xMax, i), gridPoint(yMin, yMax, j));
                final RealVector point = newton(gradient, hessian, x, y, start);
                if (point != null
                        && point.get(0) >= xMin - xSlack && point.get(0) <= xMax + xSlack
                        && point.get(1) >= yMin - ySlack && point.get(1) <= yMax + ySlack
                        && found.stream().noneMatch(known -> close(known, point))) {
                    found.add(point);
                }
            }
        }

        final List<CriticalPoint> result = new ArrayList<>();
        for (final RealVector point : found) {
            final Matrix h = matrix(hessian, x, y, point);
            final double value = function.evaluate(Map.of(x, point.get(0), y, point.get(1)));
            final Type type = determinantIsSteady(hessian, x, y, point, h) ? classify(h) : Type.DEGENERATE;
            result.add(new CriticalPoint(point, value, type, h));
        }
        result.sort(Comparator.<CriticalPoint>comparingDouble(c -> c.point().get(0))
                .thenComparingDouble(c -> c.point().get(1)));
        return List.copyOf(result);
    }

    /**
     * {@return the second derivative test for a symmetric 2 × 2 Hessian: a negative determinant gives a
     * saddle point, a positive one a minimum or a maximum by the sign of the first entry, and a
     * determinant within 1e-9 · (largest entry)² of zero gives {@link Type#DEGENERATE}}
     */
    static Type classify(final Matrix hessian) {
        final double a = hessian.get(0, 0);
        final double b = hessian.get(0, 1);
        final double c = hessian.get(1, 0);
        final double d = hessian.get(1, 1);
        final double largest = Math.max(Math.max(Math.abs(a), Math.abs(b)), Math.max(Math.abs(c), Math.abs(d)));
        final double determinant = a * d - b * c;
        if (Math.abs(determinant) <= DEGENERATE_TOLERANCE * largest * largest) {
            return Type.DEGENERATE;
        }
        if (determinant < 0) {
            return Type.SADDLE_POINT;
        }
        return a > 0 ? Type.LOCAL_MINIMUM : Type.LOCAL_MAXIMUM;
    }

    /**
     * {@return whether the Hessian's determinant stays within half of its value at the point when
     * moving {@value #STEADY_STEP} · (1 + |point|) along each axis} At a critical point where the
     * true Hessian is singular, Newton's method stops only near the point, where the determinant
     * is tiny but has the sign of a minimum or a maximum (x⁴ + y⁴ has the determinant 144x²y²); a
     * short move away changes it many times over. At a point where the Hessian is not singular,
     * the determinant barely changes. A neighbour where the Hessian is not a finite number does not
     * count.
     */
    private static boolean determinantIsSteady(final List<List<MultivariateFunction>> hessian, final Variable x,
                                               final Variable y, final RealVector point, final Matrix h) {
        final double determinant = determinant(h);
        final double step = STEADY_STEP * (1 + point.norm());
        final double[][] moves = {{step, 0}, {-step, 0}, {0, step}, {0, -step}};
        for (final double[] move : moves) {
            final double nearby;
            try {
                nearby = determinant(matrix(hessian, x, y, point.add(RealVector.of(move[0], move[1]))));
            } catch (final IllegalArgumentException e) {
                // The Hessian is not a finite number there.
                continue;
            }
            if (Math.abs(nearby - determinant) > Math.abs(determinant) / 2) {
                return false;
            }
        }
        return true;
    }

    private static double determinant(final Matrix h) {
        return h.get(0, 0) * h.get(1, 1) - h.get(0, 1) * h.get(1, 0);
    }

    /** Newton's method on the gradient from the start; null when it does not converge. */
    private static RealVector newton(final List<MultivariateFunction> gradient, final List<List<MultivariateFunction>> hessian,
                                 final Variable x, final Variable y, final RealVector start) {
        RealVector point = start;
        try {
            for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
                final Map<Variable, Double> values = Map.of(x, point.get(0), y, point.get(1));
                final RealVector g = RealVector.of(gradient.get(0).evaluate(values), gradient.get(1).evaluate(values));
                if (g.isZero()) {
                    return point;
                }
                final RealVector step = matrix(hessian, x, y, point).solve(g);
                point = point.subtract(step);
                if (step.norm() <= STEP_TOLERANCE * (1 + point.norm())) {
                    return point;
                }
            }
        } catch (final ArithmeticException | IllegalArgumentException e) {
            // A singular Hessian or a value that is not finite: this start leads nowhere.
            return null;
        }
        return null;
    }

    private static Matrix matrix(final List<List<MultivariateFunction>> functions, final Variable x, final Variable y,
                                 final RealVector point) {
        final Map<Variable, Double> values = Map.of(x, point.get(0), y, point.get(1));
        final double[][] entries = new double[2][2];
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                entries[i][j] = functions.get(i).get(j).evaluate(values);
            }
        }
        return Matrix.of(entries);
    }

    private static boolean close(final RealVector a, final RealVector b) {
        return a.distanceTo(b) <= MERGE_TOLERANCE * (1 + Math.max(a.norm(), b.norm()));
    }

    private static double gridPoint(final double min, final double max, final int index) {
        return index == GRID_SIZE - 1 ? max : min + (max - min) * index / (GRID_SIZE - 1);
    }

    private static void checkBounds(final double min, final double max, final String name) {
        if (!(min < max) || !Double.isFinite(max - min)) {
            throw new IllegalArgumentException("The bounds of " + name + " must be finite, with the lower one below the "
                    + "upper one and a finite width between them, but were " + min + " and " + max);
        }
    }
}
