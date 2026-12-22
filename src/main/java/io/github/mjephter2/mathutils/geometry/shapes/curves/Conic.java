package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;

/**
 * A conic section: a {@link Circle}, {@link Ellipse}, {@link Parabola} or {@link Hyperbola}. These
 * are the curves whose equations are Ax^2 + Bxy + Cy^2 + Dx + Ey + F = 0, as
 * {@link ConicEquation} reads them.
 */
public sealed interface Conic permits Circle, Ellipse, Parabola, Hyperbola {

    /**
     * {@return whether the point is inside the conic or on it} For a parabola or hyperbola, inside
     * is the side of the curve that holds a focus.
     * @param point the point
     * @throws NullPointerException when the point is null
     */
    boolean contains(Point2D point);
}
