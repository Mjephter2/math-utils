package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.PolarPoint;
import io.github.mjephter2.mathutils.internal.NumericIntegration;

import java.util.Objects;

/**
 * A curve in polar coordinates, r = f(θ): the points (f(θ), θ) as θ runs, such as the cardioid
 * r = 1 + cos θ or the rose r = 2 sin 3θ. The function's variable stands for θ, whatever its name.
 *
 * @param radius the function f that gives r for each angle θ, in radians
 */
public record PolarCurve(UnivariateFunction radius) {

    /**
     * Checks that the function is given.
     * @param radius the function f
     * @throws NullPointerException when the function is null
     */
    public PolarCurve {
        Objects.requireNonNull(radius, "radius");
    }

    /**
     * {@return the point of the curve at the angle, in polar coordinates: (f(θ), θ)}
     * @param theta the angle θ in radians
     * @throws IllegalArgumentException when θ or f(θ) is not finite, as when θ is outside the
     * function's domain
     */
    public PolarPoint polarPointAt(final double theta) {
        return new PolarPoint(this.radius.evaluate(theta), theta);
    }

    /**
     * {@return the point of the curve at the angle, in x and y: (f(θ) cos θ, f(θ) sin θ)}
     * @param theta the angle θ in radians
     * @throws IllegalArgumentException when θ or f(θ) is not finite
     */
    public Point2D pointAt(final double theta) {
        return this.polarPointAt(theta).toPoint2D();
    }

    /**
     * {@return the area swept by the line from the origin to the curve as θ goes from one angle to
     * another: ½ ∫ f(θ)² dθ} Over [0, 2π] this is the area inside a closed curve such as a circle or
     * a cardioid. Where the sweep goes around a region more than once, as for a rose over [0, 2π]
     * when its petals are traced twice, that region is counted each time. Reversed angles give
     * the negated area.
     * @param from the angle the sweep starts at
     * @param to the angle the sweep ends at
     * @throws IllegalArgumentException when an angle is not finite
     * @throws ArithmeticException when f is not finite somewhere between the angles
     */
    public double area(final double from, final double to) {
        return NumericIntegration.integrate(theta -> {
            final double r = this.radius.evaluate(theta);
            return r * r / 2;
        }, from, to);
    }

    /**
     * {@return the length of the curve as θ goes from one angle to another:
     * ∫ √(f(θ)² + f′(θ)²) dθ} Reversed angles give the negated length.
     * @param from the angle the curve starts at
     * @param to the angle the curve ends at
     * @throws IllegalArgumentException when an angle is not finite
     * @throws ArithmeticException when f or its derivative is not finite somewhere between the angles
     */
    public double arcLength(final double from, final double to) {
        final UnivariateFunction slope = this.radius.derivative();
        return NumericIntegration.integrate(theta -> Math.hypot(this.radius.evaluate(theta), slope.evaluate(theta)),
                from, to);
    }
}
