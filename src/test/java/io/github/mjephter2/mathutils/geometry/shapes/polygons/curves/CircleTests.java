package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.shapes.curves.Circle;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ClosedCurve;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class CircleTests {

    @Test
    public void circle_succeeds() {
        final ClosedCurve circle = new Circle(3);

        assertEquals(9 * Math.PI, circle.area(), 1e-12);
        assertEquals(6 * Math.PI, circle.perimeter(), 1e-12);
    }

    // Area and perimeter of the unit circle are π and 2π to full double precision.
    @Test
    public void unitCircle_fullPrecision() {
        final ClosedCurve circle = new Circle(1);

        assertEquals(Math.PI, circle.area());
        assertEquals(2 * Math.PI, circle.perimeter());
    }

    // A radius small enough that two-decimal values would be 0 still gives non-zero results.
    @Test
    public void smallRadius_notRoundedToZero() {
        final ClosedCurve circle = new Circle(0.01);

        assertEquals(Math.PI * 0.0001, circle.area(), 1e-18);
        assertEquals(Math.PI * 0.02, circle.perimeter(), 1e-15);
    }
}
