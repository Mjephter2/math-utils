package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.geometry.ExactPoint;

import java.util.List;
import java.util.Objects;

/**
 * Where two curves meet: no points, a few points, or every point of a curve they share.
 *
 * @param points the points where the curves meet, ordered by x and then by y; empty when they
 * do not meet or when they meet everywhere
 * @param everywhere whether the curves share a whole curve (the same line or the same circle),
 * so that they meet at infinitely many points
 */
public record Intersection(List<ExactPoint> points, boolean everywhere) {

    /**
     * Checks the points and keeps a copy of them.
     * @param points the points where the curves meet
     * @param everywhere whether the curves meet at infinitely many points
     * @throws NullPointerException when the list or a point in it is null
     * @throws IllegalArgumentException when there are points and the curves also meet everywhere
     */
    public Intersection {
        points = List.copyOf(Objects.requireNonNull(points, "points"));
        if (everywhere && !points.isEmpty()) {
            throw new IllegalArgumentException("Curves that meet everywhere have no list of points");
        }
    }

    /**
     * {@return two curves that meet at these points, or nowhere when there are none}
     * @param points the points, ordered by x and then by y
     * @throws NullPointerException when the list or a point in it is null
     */
    public static Intersection at(final List<ExactPoint> points) {
        return new Intersection(points, false);
    }

    /**
     * {@return two curves that share a whole curve}
     */
    public static Intersection ofSharedCurve() {
        return new Intersection(List.of(), true);
    }

    /**
     * {@return whether the curves do not meet at all}
     */
    public boolean isEmpty() {
        return !this.everywhere && this.points.isEmpty();
    }

    /**
     * {@return the points as text, such as "(1 + √2, 3), (1 - √2, 3)", "no points" or "infinitely many points"}
     */
    @Override
    public String toString() {
        if (this.everywhere) {
            return "infinitely many points";
        }
        if (this.points.isEmpty()) {
            return "no points";
        }
        final StringBuilder text = new StringBuilder();
        for (final ExactPoint point : this.points) {
            text.append(text.length() == 0 ? "" : ", ").append(point);
        }
        return text.toString();
    }
}
