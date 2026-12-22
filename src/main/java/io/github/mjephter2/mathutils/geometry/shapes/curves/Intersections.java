package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.geometry.ExactPoint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Where lines and conics meet, with every point exact.
 *
 * <p>Each coefficient is first read as the fraction it is written as, as
 * {@link ExactNumber#of(double)} reads it, so 0.1 is 1/10. A line and a conic then meet where a
 * quadratic equation is 0, so each point is a fraction or a fraction with one square root in
 * it: the line y = 3 meets the circle (x - 1)^2 + (y - 3)^2 = 2 at (1 - √2, 3) and (1 + √2, 3).
 *
 * <p>Two conics meet where a fourth-degree equation is 0 in general, which has no exact answer
 * of this kind. They can be met here when the x^2, xy and y^2 terms of one are a multiple of
 * those of the other, as for any two circles: taking that multiple of one equation from the other
 * leaves a line, the radical line, and the conics meet where it meets either of them.
 */
public final class Intersections {

    private static final ExactNumber TWO = ExactNumber.of(2);
    private static final ExactNumber FOUR = ExactNumber.of(4);

    private Intersections() {
    }

    /**
     * {@return where two lines meet: one point, no points when they are parallel, or everywhere
     * when they are the same line}
     * @param first a line
     * @param second another line
     * @throws NullPointerException when a line is null
     */
    public static Intersection of(final Line first, final Line second) {
        final ExactNumber[] p = exact(first);
        final ExactNumber[] q = exact(second);
        // Cramer's rule for a1 x + b1 y = c1 and a2 x + b2 y = c2.
        final ExactNumber determinant = p[0].multiply(q[1]).subtract(p[1].multiply(q[0]));
        if (determinant.signum() == 0) {
            // Parallel: the same line when (a1, b1, c1) is a multiple of (a2, b2, c2).
            final boolean same = p[0].multiply(q[2]).subtract(p[2].multiply(q[0])).signum() == 0
                    && p[1].multiply(q[2]).subtract(p[2].multiply(q[1])).signum() == 0;
            return same ? Intersection.ofSharedCurve() : Intersection.at(List.of());
        }
        final ExactNumber x = p[2].multiply(q[1]).subtract(p[1].multiply(q[2])).divide(determinant);
        final ExactNumber y = p[0].multiply(q[2]).subtract(p[2].multiply(q[0])).divide(determinant);
        return Intersection.at(List.of(new ExactPoint(x, y)));
    }

    /**
     * {@return where a line meets a conic: up to two points, or everywhere when the conic is a
     * pair of lines, or one line, that holds this line}
     * @param line the line
     * @param conic the conic's equation
     * @throws NullPointerException when the line or the conic is null
     */
    public static Intersection of(final Line line, final ConicEquation conic) {
        return meet(exact(line), exact(conic));
    }

    /** {@return where the line l[0] x + l[1] y = l[2] meets the conic with coefficients q} */
    private static Intersection meet(final ExactNumber[] l, final ExactNumber[] q) {
        // The line is (x0 + p t, y0 + q t): x = t, y = (c - a t)/b, or x = c/a, y = t when b = 0.
        final ExactNumber x0;
        final ExactNumber y0;
        final ExactNumber dx;
        final ExactNumber dy;
        if (l[1].signum() == 0) {
            x0 = l[2].divide(l[0]);
            y0 = ExactNumber.ZERO;
            dx = ExactNumber.ZERO;
            dy = ExactNumber.ONE;
        } else {
            x0 = ExactNumber.ZERO;
            y0 = l[2].divide(l[1]);
            dx = ExactNumber.ONE;
            dy = l[0].negate().divide(l[1]);
        }
        // Putting the line into the conic gives alpha t^2 + beta t + gamma = 0.
        final ExactNumber alpha = q[0].multiply(dx).multiply(dx).add(q[1].multiply(dx).multiply(dy))
                .add(q[2].multiply(dy).multiply(dy));
        final ExactNumber beta = TWO.multiply(q[0]).multiply(x0).multiply(dx)
                .add(q[1].multiply(x0.multiply(dy).add(y0.multiply(dx))))
                .add(TWO.multiply(q[2]).multiply(y0).multiply(dy))
                .add(q[3].multiply(dx)).add(q[4].multiply(dy));
        final ExactNumber gamma = q[0].multiply(x0).multiply(x0).add(q[1].multiply(x0).multiply(y0))
                .add(q[2].multiply(y0).multiply(y0)).add(q[3].multiply(x0)).add(q[4].multiply(y0)).add(q[5]);
        final List<ExactNumber> roots = new ArrayList<>();
        if (alpha.signum() == 0) {
            if (beta.signum() == 0) {
                return gamma.signum() == 0 ? Intersection.ofSharedCurve() : Intersection.at(List.of());
            }
            roots.add(gamma.negate().divide(beta));
        } else {
            final ExactNumber discriminant = beta.multiply(beta).subtract(FOUR.multiply(alpha).multiply(gamma));
            if (discriminant.signum() >= 0) {
                final ExactNumber root = discriminant.sqrt().orElseThrow();
                final ExactNumber twiceAlpha = TWO.multiply(alpha);
                roots.add(beta.negate().subtract(root).divide(twiceAlpha));
                if (discriminant.signum() > 0) {
                    roots.add(beta.negate().add(root).divide(twiceAlpha));
                }
            }
        }
        final List<ExactPoint> points = new ArrayList<>();
        for (final ExactNumber t : roots) {
            points.add(new ExactPoint(x0.add(dx.multiply(t)), y0.add(dy.multiply(t))));
        }
        return Intersection.at(sorted(points));
    }

    /**
     * {@return where two conics meet, when the x^2, xy and y^2 terms of one are a multiple of
     * those of the other, as for two circles: up to two points, or everywhere when the equations
     * describe the same curve}
     * @param first a conic's equation
     * @param second another conic's equation
     * @throws IllegalArgumentException when the x^2, xy and y^2 terms are not multiples of each
     * other, as the points are then not exact in general
     * @throws NullPointerException when a conic is null
     */
    public static Intersection of(final ConicEquation first, final ConicEquation second) {
        final ExactNumber[] p = exact(first);
        final ExactNumber[] q = exact(second);
        final int lead = p[0].signum() != 0 ? 0 : p[1].signum() != 0 ? 1 : 2;
        final ExactNumber multiple = q[lead].divide(p[lead]);
        for (int i = 0; i < 3; i++) {
            if (q[i].subtract(multiple.multiply(p[i])).signum() != 0) {
                throw new IllegalArgumentException("The x^2, xy and y^2 terms of " + second
                        + " are not a multiple of those of " + first + ", so the meeting points are not exact");
            }
        }
        // second - multiple * first leaves the radical line dx + ey + f = 0.
        final ExactNumber d = q[3].subtract(multiple.multiply(p[3]));
        final ExactNumber e = q[4].subtract(multiple.multiply(p[4]));
        final ExactNumber f = q[5].subtract(multiple.multiply(p[5]));
        if (d.signum() == 0 && e.signum() == 0) {
            if (f.signum() != 0) {
                return Intersection.at(List.of());
            }
            return same(first, p);
        }
        return meet(new ExactNumber[] {d, e, f.negate()}, p);
    }

    /** {@return where a conic meets itself: all of it, or its one point, or nothing} */
    private static Intersection same(final ConicEquation conic, final ExactNumber[] q) {
        return switch (conic.kind()) {
            case EMPTY -> Intersection.at(List.of());
            case POINT -> {
                // The point is where both partial derivatives are 0: 2Ax + By = -D and Bx + 2Cy = -E.
                final ExactNumber twoA = TWO.multiply(q[0]);
                final ExactNumber twoC = TWO.multiply(q[2]);
                final ExactNumber determinant = twoA.multiply(twoC).subtract(q[1].multiply(q[1]));
                final ExactNumber x = q[1].multiply(q[4]).subtract(twoC.multiply(q[3])).divide(determinant);
                final ExactNumber y = q[1].multiply(q[3]).subtract(twoA.multiply(q[4])).divide(determinant);
                yield Intersection.at(List.of(new ExactPoint(x, y)));
            }
            default -> Intersection.ofSharedCurve();
        };
    }

    private static List<ExactPoint> sorted(final List<ExactPoint> points) {
        final Comparator<ExactNumber> exactly = (u, v) -> u.subtract(v).signum();
        points.sort(Comparator.comparing(ExactPoint::x, exactly).thenComparing(ExactPoint::y, exactly));
        return points;
    }

    private static ExactNumber[] exact(final Line line) {
        return new ExactNumber[] {ExactNumber.of(line.a()), ExactNumber.of(line.b()), ExactNumber.of(line.c())};
    }

    private static ExactNumber[] exact(final ConicEquation conic) {
        return new ExactNumber[] {ExactNumber.of(conic.a()), ExactNumber.of(conic.b()), ExactNumber.of(conic.c()),
            ExactNumber.of(conic.d()), ExactNumber.of(conic.e()), ExactNumber.of(conic.f())};
    }
}
