package io.github.mjephter2.mathutils.geometry.shapes.curves;

import static java.lang.Math.PI;

/**
 * A circle, given by its radius.
 */
public final class Circle implements ClosedCurve {

    /**
     * The radius of the circle.
     */
    private final double radius;

    /**
     * A circle with the given radius.
     * @param radius the radius of the circle
     */
    public Circle(final double radius) {
        this.radius = radius;
    }

    @Override
    public double perimeter() {
        return 2 * PI * this.radius;
    }

    @Override
    public double area() {
        return PI * this.radius * this.radius;
    }
}
