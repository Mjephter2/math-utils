package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.CriticalPoints.CriticalPoint;
import io.github.mjephter2.mathutils.calculus.multivariate.CriticalPoints.Type;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.internal.ExactPolynomials;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Critical points of polynomials in two variables written exactly, such as (1/3, -2/3) or
 * (√2/2, 0), with exact values, Hessians and second derivative tests.
 *
 * <p>A point that {@link CriticalPoints#find} found numerically is matched to the simplest exact
 * number near each coordinate: a fraction with a denominator up to {@value #MAX_DENOMINATOR}, or
 * a root of a quadratic a·t² + b·t + c with whole numbers |a|, |b| up to
 * {@value #MAX_QUADRATIC_COEFFICIENT}, such as (1 + √3)/2. The match is then checked exactly:
 * both partial derivatives must be exactly 0 there. So a point given here is a critical point,
 * not a guess, and its type is exact: {@link Type#DEGENERATE} exactly when the Hessian's
 * determinant is 0.</p>
 */
public final class ExactCriticalPoints {

    /** The largest denominator of a fraction a coordinate is matched to. */
    public static final int MAX_DENOMINATOR = 1000;

    /** The largest size of a and b in a quadratic a·t² + b·t + c whose root a coordinate is matched to. */
    public static final int MAX_QUADRATIC_COEFFICIENT = 200;

    /** How close, relative to 1 + |t|, a coordinate must be to the number it is matched to. */
    private static final double MATCH_TOLERANCE = 1e-9;

    /**
     * A critical point written exactly.
     * @param x the first variable's value
     * @param y the second variable's value
     * @param value the function's value at the point
     * @param hessian the Hessian at the point, as rows: [[f_xx, f_xy], [f_yx, f_yy]]
     * @param type what the second derivative test says, from the exact determinant
     */
    public record ExactCriticalPoint(ExactNumber x, ExactNumber y, ExactNumber value,
                                     List<List<ExactNumber>> hessian, Type type) {

        /** {@return the Hessian's determinant, f_xx · f_yy − f_xy²} */
        public ExactNumber determinant() {
            return hessian.get(0).get(0).multiply(hessian.get(1).get(1))
                    .subtract(hessian.get(0).get(1).multiply(hessian.get(1).get(0)));
        }
    }

    private ExactCriticalPoints() {
    }

    /**
     * {@return the critical point written exactly, or empty when the function is not a polynomial
     * (with exact coefficients) in x and y, or no simple exact number near the point is exactly a
     * critical point} For x³ − 3x + y³ − 3y near (1.0000000001, −1) it is (1, −1), a saddle point
     * with the value 0.
     * @param function a function of x and y
     * @param x the first variable
     * @param y the second variable
     * @param point a critical point of the function, as {@link CriticalPoints#find} gives it
     * @throws NullPointerException when an argument is null
     * @throws IllegalArgumentException when x and y are the same variable
     */
    public static Optional<ExactCriticalPoint> of(final MultivariateFunction function, final Variable x,
                                                  final Variable y, final CriticalPoint point) {
        Objects.requireNonNull(function, "function");
        Objects.requireNonNull(x, "x");
        Objects.requireNonNull(y, "y");
        Objects.requireNonNull(point, "point");
        if (x.equals(y)) {
            throw new IllegalArgumentException("x and y must be different variables");
        }
        final Optional<Map<Map<Variable, Integer>, ExactNumber>> read = ExactPolynomials.of(function);
        if (read.isEmpty() || !onlyUses(read.get(), x, y)) {
            return Optional.empty();
        }
        final Optional<ExactNumber> a = near(point.point().get(0));
        final Optional<ExactNumber> b = near(point.point().get(1));
        if (a.isEmpty() || b.isEmpty()) {
            return Optional.empty();
        }
        final Map<Map<Variable, Integer>, ExactNumber> f = read.get();
        final Map<Map<Variable, Integer>, ExactNumber> fx = derivative(f, x);
        final Map<Map<Variable, Integer>, ExactNumber> fy = derivative(f, y);
        final Map<Variable, ExactNumber> at = Map.of(x, a.get(), y, b.get());
        try {
            if (evaluate(fx, at).signum() != 0 || evaluate(fy, at).signum() != 0) {
                return Optional.empty();
            }
            final ExactNumber fxx = evaluate(derivative(fx, x), at);
            final ExactNumber fxy = evaluate(derivative(fx, y), at);
            final ExactNumber fyy = evaluate(derivative(fy, y), at);
            final List<List<ExactNumber>> hessian = List.of(List.of(fxx, fxy), List.of(fxy, fyy));
            final ExactNumber determinant = fxx.multiply(fyy).subtract(fxy.multiply(fxy));
            final Type type = determinant.signum() == 0 ? Type.DEGENERATE
                    : determinant.signum() < 0 ? Type.SADDLE_POINT
                    : fxx.signum() > 0 ? Type.LOCAL_MINIMUM : Type.LOCAL_MAXIMUM;
            return Optional.of(new ExactCriticalPoint(a.get(), b.get(), evaluate(f, at), hessian, type));
        } catch (final ArithmeticException e) {
            // The coordinates hold different square roots, which one exact number cannot hold.
            return Optional.empty();
        }
    }

    /**
     * {@return the simplest exact number within {@value #MATCH_TOLERANCE} · (1 + |t|) of t: a
     * fraction with a small denominator, else a root of a quadratic with small whole coefficients}
     */
    static Optional<ExactNumber> near(final double t) {
        final double tolerance = MATCH_TOLERANCE * (1 + Math.abs(t));
        for (long q = 1; q <= MAX_DENOMINATOR; q++) {
            final long p = Math.round(t * q);
            if (Math.abs(t - (double) p / q) <= tolerance) {
                return Optional.of(ExactNumber.fraction(p, q));
            }
        }
        // Past |t| = 500 000 a fraction with denominator 1000 is always close enough, so here
        // a·t² + b·t stays far from overflowing a long.
        for (long a = 1; a <= MAX_QUADRATIC_COEFFICIENT; a++) {
            for (long b = -MAX_QUADRATIC_COEFFICIENT; b <= MAX_QUADRATIC_COEFFICIENT; b++) {
                final long c = -Math.round(a * t * t + b * t);
                final long discriminant = b * b - 4 * a * c;
                if (discriminant <= 0) {
                    continue;
                }
                // the root of a·t² + b·t + c nearer to t: (-b ± √(b² - 4ac)) / (2a)
                final double sign = Math.signum(2 * a * t + b);
                final double root = (-b + sign * Math.sqrt(discriminant)) / (2 * a);
                if (Math.abs(root - t) > tolerance) {
                    continue;
                }
                // A rational root has a denominator dividing 2a, so the fractions above found it;
                // this root holds a square root.
                final ExactNumber exactRoot = ExactNumber.of(discriminant).sqrt().orElseThrow();
                return Optional.of(ExactNumber.of(-b).add(exactRoot.multiply(ExactNumber.of((long) sign)))
                        .divide(ExactNumber.of(2 * a)));
            }
        }
        return Optional.empty();
    }

    private static boolean onlyUses(final Map<Map<Variable, Integer>, ExactNumber> p, final Variable x,
                                    final Variable y) {
        return p.keySet().stream().allMatch(monomial -> monomial.keySet().stream()
                .allMatch(variable -> variable.equals(x) || variable.equals(y)));
    }

    private static Map<Map<Variable, Integer>, ExactNumber> derivative(final Map<Map<Variable, Integer>, ExactNumber> p,
                                                                       final Variable variable) {
        final Map<Map<Variable, Integer>, ExactNumber> result = new HashMap<>();
        p.forEach((monomial, coefficient) -> {
            final int power = monomial.getOrDefault(variable, 0);
            if (power > 0) {
                final Map<Variable, Integer> lower = new HashMap<>(monomial);
                if (power == 1) {
                    lower.remove(variable);
                } else {
                    lower.put(variable, power - 1);
                }
                result.merge(lower, coefficient.multiply(ExactNumber.of(power)), ExactNumber::add);
            }
        });
        return result;
    }

    private static ExactNumber evaluate(final Map<Map<Variable, Integer>, ExactNumber> p,
                                        final Map<Variable, ExactNumber> at) {
        ExactNumber sum = ExactNumber.ZERO;
        for (final Map.Entry<Map<Variable, Integer>, ExactNumber> term : p.entrySet()) {
            ExactNumber product = term.getValue();
            for (final Map.Entry<Variable, Integer> power : term.getKey().entrySet()) {
                final ExactNumber base = at.get(power.getKey());
                for (int k = 0; k < power.getValue(); k++) {
                    product = product.multiply(base);
                }
            }
            sum = sum.add(product);
        }
        return sum;
    }
}
