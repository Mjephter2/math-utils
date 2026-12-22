package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.geometry.ExactPoint;
import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ConicEquation;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Intersection;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Intersections;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Line;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class IntersectionsTests {

    private static ConicEquation conic(final String equation) {
        return Functions.parseConic(equation);
    }

    private static List<String> text(final Intersection intersection) {
        return intersection.points().stream().map(ExactPoint::toString).toList();
    }

    // Two lines that cross meet at one exact point.
    @Test
    public void crossingLines() {
        final Intersection meeting = Intersections.of(new Line(1, 1, 1), new Line(1, -1, 0));
        assertEquals(List.of("(1/2, 1/2)"), text(meeting));
        assertFalse(meeting.everywhere());
        assertFalse(meeting.isEmpty());
        assertEquals(List.of("(3, 0)"), text(Intersections.of(new Line(1, 0, 3), new Line(0, 1, 0))));
    }

    // Parallel lines do not meet, and two equations of the same line meet everywhere.
    @Test
    public void parallelLines() {
        assertTrue(Intersections.of(new Line(1, 2, 3), new Line(2, 4, 5)).isEmpty());
        assertTrue(Intersections.of(new Line(1, 0, 3), new Line(2, 0, 5)).isEmpty());
        assertTrue(Intersections.of(new Line(0, 1, 3), new Line(0, 2, 5)).isEmpty());
        final Intersection same = Intersections.of(new Line(1, 2, 3), new Line(2, 4, 6));
        assertTrue(same.everywhere());
        assertFalse(same.isEmpty());
        assertTrue(same.points().isEmpty());
    }

    // A line through a circle meets it at two points with square roots in them.
    @Test
    public void lineThroughCircle() {
        final ConicEquation circle = conic("(x - 1)^2 + (y - 3)^2 = 2");
        assertEquals(List.of("(1 - \u221a2, 3)", "(1 + \u221a2, 3)"), text(Intersections.of(new Line(0, 1, 3), circle)));
        assertEquals(List.of("(1, 3 - \u221a2)", "(1, 3 + \u221a2)"), text(Intersections.of(new Line(1, 0, 1), circle)));
        assertEquals(List.of("(-\u221a2/2, -\u221a2/2)", "(\u221a2/2, \u221a2/2)"),
                text(Intersections.of(Line.ofSlope(1, 0), conic("x^2 + y^2 = 1"))));
    }

    // A tangent line touches at one point, and a line that misses meets nowhere.
    @Test
    public void tangentAndMiss() {
        final ConicEquation circle = conic("x^2 + y^2 = 4");
        assertEquals(List.of("(0, 2)"), text(Intersections.of(new Line(0, 1, 2), circle)));
        assertTrue(Intersections.of(new Line(0, 1, 3), circle).isEmpty());
    }

    // A line meets an ellipse, a parabola and a hyperbola the same way.
    @Test
    public void lineThroughOtherConics() {
        assertEquals(List.of("(-3, 0)", "(1173/409, 240/409)"),
                text(Intersections.of(Line.ofSlope(0.1, 0.3), conic("x^2/9 + y^2/4 = 1"))));
        assertEquals(List.of("(-2, 4)", "(2, 4)"), text(Intersections.of(new Line(0, 1, 4), conic("y = x^2"))));
        assertEquals(List.of("(-\u221a2, 1)", "(\u221a2, 1)"), text(Intersections.of(new Line(0, 1, 1), conic("x^2 - y^2 = 1"))));
    }

    // A line parallel to a parabola's axis, or to a hyperbola's asymptote, crosses it once.
    @Test
    public void onePointWithoutSquare() {
        assertEquals(List.of("(2, 4)"), text(Intersections.of(new Line(1, 0, 2), conic("y = x^2"))));
        assertEquals(List.of("(5/4, 3/4)"), text(Intersections.of(Line.ofSlope(1, -0.5), conic("x^2 - y^2 = 1"))));
    }

    // An asymptote never meets its hyperbola.
    @Test
    public void asymptote() {
        assertTrue(Intersections.of(Line.ofSlope(1, 0), conic("x^2 - y^2 = 1")).isEmpty());
    }

    // A line held by a degenerate conic meets it everywhere.
    @Test
    public void lineInsideDegenerateConic() {
        assertTrue(Intersections.of(new Line(1, -1, 0), conic("x^2 = y^2")).everywhere());
        assertTrue(Intersections.of(new Line(1, 0, 1), conic("(x - 1)^2 = 0")).everywhere());
        assertTrue(Intersections.of(new Line(1, 1, 0), conic("x^2 = y^2")).everywhere());
        assertEquals(List.of("(1, -1)", "(1, 1)"), text(Intersections.of(new Line(1, 0, 1), conic("x^2 = y^2"))));
    }

    // An xy term is handled like any other term.
    @Test
    public void turnedConic() {
        assertEquals(List.of("(-1, -1)", "(1, 1)"), text(Intersections.of(Line.ofSlope(1, 0), conic("xy = 1"))));
    }

    // Two circles meet where their radical line meets either of them.
    @Test
    public void twoCircles() {
        assertEquals(List.of("(1, -\u221a3)", "(1, \u221a3)"),
                text(Intersections.of(conic("x^2 + y^2 = 4"), conic("(x - 2)^2 + y^2 = 4"))));
        assertEquals(List.of("(0, 2)", "(6/5, 8/5)"),
                text(Intersections.of(conic("x^2 + y^2 - 2x - 6y = -8"), conic("x^2 + y^2 = 4"))));
        assertEquals(List.of("(2, 0)"), text(Intersections.of(conic("x^2 + y^2 = 4"), conic("(x - 3)^2 + y^2 = 1"))));
        assertTrue(Intersections.of(conic("x^2 + y^2 = 1"), conic("(x - 3)^2 + y^2 = 1")).isEmpty());
    }

    // Equations that are multiples of each other share the whole curve; circles with one center
    // and different radii never meet.
    @Test
    public void sameAndConcentric() {
        assertTrue(Intersections.of(conic("x^2 + y^2 = 1"), conic("2x^2 + 2y^2 = 2")).everywhere());
        assertTrue(Intersections.of(conic("x^2 + y^2 = 1"), conic("x^2 + y^2 = 4")).isEmpty());
        assertTrue(Intersections.of(conic("x^2/9 + y^2/4 = 1"), conic("4x^2 + 9y^2 = 36")).everywhere());
    }

    // A point meets itself at that point, and a conic with no points meets nothing.
    @Test
    public void sameDegenerateConic() {
        assertEquals(List.of("(1, -2)"),
                text(Intersections.of(conic("(x - 1)^2 + (y + 2)^2 = 0"), conic("2(x - 1)^2 + 2(y + 2)^2 = 0"))));
        assertEquals(List.of("(0, 0)"), text(Intersections.of(conic("x^2 + xy + y^2 = 0"), conic("x^2 + xy + y^2 = 0"))));
        assertTrue(Intersections.of(conic("x^2 + y^2 = -1"), conic("x^2 + y^2 = -1")).isEmpty());
    }

    // Conics whose square terms are multiples of each other can still lead with xy or y^2.
    @Test
    public void otherLeadingTerms() {
        assertEquals(List.of("(-1, -1)", "(1, 1)"), text(Intersections.of(conic("xy = 1"), conic("2xy + x - y = 2"))));
        assertEquals(List.of("(2, -1)", "(2, 1)"), text(Intersections.of(conic("y^2 + x = 3"), conic("y^2 = 1"))));
    }

    // Conics whose square terms are not multiples of each other are refused.
    @Test
    public void notMultiples() {
        assertThrows(IllegalArgumentException.class,
                () -> Intersections.of(conic("x^2 + y^2 = 4"), conic("x^2/9 + y^2/4 = 1")));
        assertThrows(IllegalArgumentException.class, () -> Intersections.of(conic("x^2 = y"), conic("y^2 = x")));
    }

    // Every point found is on both curves, and the count matches the sign of the discriminant.
    @Test
    public void randomLinesAndCircles() {
        final Random random = new Random(11);
        for (int i = 0; i < 2000; i++) {
            final Line line = new Line(random.nextInt(7) - 3, random.nextInt(7) - 3 == 0 ? 1 : random.nextInt(5) + 1,
                    random.nextInt(21) - 10);
            final int h = random.nextInt(11) - 5;
            final int k = random.nextInt(11) - 5;
            final int r2 = random.nextInt(30) + 1;
            final ConicEquation circle = new ConicEquation(1, 0, 1, -2 * h, -2 * k, h * h + k * k - r2);
            final Intersection meeting = Intersections.of(line, circle);
            final double distance = Math.abs(line.a() * h + line.b() * k - line.c()) / Math.hypot(line.a(), line.b());
            final double radius = Math.sqrt(r2);
            final int expected = Math.abs(distance - radius) < 1e-9 ? 1 : distance < radius ? 2 : 0;
            assertEquals(expected, meeting.points().size(), line + " and " + circle);
            for (final ExactPoint point : meeting.points()) {
                final Point2D rounded = point.toPoint2D();
                assertTrue(line.contains(rounded), point + " on " + line);
                assertEquals(0, circle.valueAt(rounded), 1e-9, point + " on " + circle);
            }
        }
    }

    // Two random circles meet at points on both of them.
    @Test
    public void randomCircles() {
        final Random random = new Random(13);
        final List<Intersection> meetings = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            final ConicEquation first = new ConicEquation(1, 0, 1, random.nextInt(11) - 5, random.nextInt(11) - 5,
                    random.nextInt(11) - 20);
            final ConicEquation second = new ConicEquation(2, 0, 2, random.nextInt(11) - 5, random.nextInt(11) - 5,
                    random.nextInt(11) - 30);
            final Intersection meeting = Intersections.of(first, second);
            meetings.add(meeting);
            for (final ExactPoint point : meeting.points()) {
                assertEquals(0, first.valueAt(point.toPoint2D()), 1e-9);
                assertEquals(0, second.valueAt(point.toPoint2D()), 1e-9);
            }
        }
        assertTrue(meetings.stream().anyMatch(meeting -> meeting.points().size() == 2));
    }

    // Large coefficients stay exact.
    @Test
    public void largeNumbers() {
        final ConicEquation circle = new ConicEquation(1, 0, 1, 0, 0, -2e24);
        final Intersection meeting = Intersections.of(new Line(0, 1, 1e12), circle);
        assertEquals(List.of(new ExactPoint(ExactNumber.of(-1e12), ExactNumber.of(1e12)),
                new ExactPoint(ExactNumber.of(1e12), ExactNumber.of(1e12))), meeting.points());
    }
}
