package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.geometry.ExactPoint;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Intersection;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class IntersectionTests {

    private static final ExactPoint ORIGIN = new ExactPoint(ExactNumber.ZERO, ExactNumber.ZERO);
    private static final ExactPoint ONE = new ExactPoint(ExactNumber.ONE, ExactNumber.fraction(1, 2));

    // The points are copied, so later changes to the list do not reach the intersection.
    @Test
    public void pointsAreCopied() {
        final List<ExactPoint> points = new ArrayList<>(List.of(ORIGIN));
        final Intersection meeting = Intersection.at(points);
        points.add(ONE);
        assertEquals(List.of(ORIGIN), meeting.points());
        assertThrows(UnsupportedOperationException.class, () -> meeting.points().add(ONE));
    }

    // A null list or point is refused, and so are points for curves that meet everywhere.
    @Test
    public void invalid() {
        assertThrows(NullPointerException.class, () -> Intersection.at(null));
        final List<ExactPoint> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> Intersection.at(withNull));
        assertThrows(IllegalArgumentException.class, () -> new Intersection(List.of(ORIGIN), true));
    }

    // Each kind of meeting is told apart and written as text.
    @Test
    public void kinds() {
        final Intersection none = Intersection.at(List.of());
        assertTrue(none.isEmpty());
        assertFalse(none.everywhere());
        assertEquals("no points", none.toString());

        final Intersection two = Intersection.at(List.of(ORIGIN, ONE));
        assertFalse(two.isEmpty());
        assertEquals("(0, 0), (1, 1/2)", two.toString());

        final Intersection shared = Intersection.ofSharedCurve();
        assertFalse(shared.isEmpty());
        assertTrue(shared.everywhere());
        assertEquals("infinitely many points", shared.toString());
        assertEquals(shared, new Intersection(List.of(), true));
    }
}
