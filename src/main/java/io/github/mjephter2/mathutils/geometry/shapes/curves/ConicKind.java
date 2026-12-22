package io.github.mjephter2.mathutils.geometry.shapes.curves;

/**
 * What the equation Ax^2 + Bxy + Cy^2 + Dx + Ey + F = 0 describes. Besides the four conic sections
 * it can describe a degenerate conic: a single point, one or two lines, or no points at all.
 */
public enum ConicKind {

    /** A circle, such as x^2 + y^2 = 4. */
    CIRCLE,

    /** An ellipse that is not a circle, such as x^2 + 4y^2 = 4. */
    ELLIPSE,

    /** A parabola, such as y = x^2. */
    PARABOLA,

    /** A hyperbola, such as x^2 - y^2 = 1. */
    HYPERBOLA,

    /** A single point, such as x^2 + y^2 = 0. */
    POINT,

    /** One line, such as (x - y)^2 = 0. */
    LINE,

    /** Two parallel lines, such as x^2 = 1. */
    PARALLEL_LINES,

    /** Two lines that cross, such as x^2 - y^2 = 0. */
    INTERSECTING_LINES,

    /** No points at all, such as x^2 + y^2 = -1. */
    EMPTY;

    /**
     * {@return whether this kind is degenerate: a point, one or two lines, or no points, rather
     * than a circle, ellipse, parabola or hyperbola}
     */
    public boolean isDegenerate() {
        return this != CIRCLE && this != ELLIPSE && this != PARABOLA && this != HYPERBOLA;
    }
}
