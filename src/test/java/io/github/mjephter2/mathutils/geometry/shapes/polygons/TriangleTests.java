package io.github.mjephter2.mathutils.geometry.shapes.polygons;

import org.junit.jupiter.api.Test;
import io.github.mjephter2.mathutils.geometry.shapes.polygons.Polygon;
import io.github.mjephter2.mathutils.geometry.shapes.polygons.Triangle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class TriangleTests {

    @Test
    public void triangle_succeeds() {
        final Polygon triangle = new Triangle(new double[]{3, 4, 5});

        assertEquals(6.0, triangle.area(), 1e-12);
        assertEquals(12.0, triangle.perimeter());
        assertEquals(3, triangle.sides().length);
        assertEquals(3, triangle.angles().length);

        assertEquals(3.0, triangle.sides()[0]);
        assertEquals(4.0, triangle.sides()[1]);
        assertEquals(5.0, triangle.sides()[2]);

        assertEquals(Math.toDegrees(Math.atan2(3, 4)), triangle.angles()[0], 1e-12);
        assertEquals(Math.toDegrees(Math.atan2(4, 3)), triangle.angles()[1], 1e-12);
        assertEquals(90.0, triangle.angles()[2], 1e-12);

        assertEquals(180.0, triangle.anglesSum());
    }

    // An equilateral triangle of side 1 has area √3/4 and three 60° angles, to full precision.
    @Test
    public void equilateralTriangle_fullPrecision() {
        final Polygon triangle = new Triangle(new double[]{1, 1, 1});

        assertEquals(Math.sqrt(3) / 4, triangle.area(), 1e-15);
        for (final double angle : triangle.angles()) {
            assertEquals(60.0, angle, 1e-12);
        }
    }

    // A triangle small enough that a two-decimal area would be 0 still has a non-zero area.
    @Test
    public void smallTriangle_areaNotRoundedToZero() {
        final Polygon triangle = new Triangle(new double[]{0.03, 0.04, 0.05});

        assertEquals(0.0006, triangle.area(), 1e-15);
    }

    // The angles of a scalene triangle sum to 180° without rounding error from two-decimal values.
    @Test
    public void scaleneTriangle_anglesSumTo180() {
        final Polygon triangle = new Triangle(new double[]{2, 3, 4});

        final double[] angles = triangle.angles();
        assertEquals(180.0, angles[0] + angles[1] + angles[2], 1e-12);
        assertEquals(Math.toDegrees(Math.acos(7.0 / 8.0)), angles[0], 1e-12);
    }

    @Test
    public void triangle_exceptions() {
        try {
            new Triangle(new double[]{-1, 0, 0});
        } catch (IllegalArgumentException e) {
            assertEquals("Triangle sides must be positive.", e.getMessage());
        }

        try {
            new Triangle(new double[]{1, 2});
        } catch (IllegalArgumentException e) {
            assertEquals("Triangle must have 3 sides.", e.getMessage());
        }
    }

    @Test
    public void changingTheGivenSidesDoesNotChangeTheTriangle() {
        final double[] sides = {3, 4, 5};
        final Triangle triangle = new Triangle(sides);
        sides[0] = 100;

        assertArrayEquals(new double[]{3, 4, 5}, triangle.sides());
        assertEquals(12, triangle.perimeter(), 1e-12);
    }

    @Test
    public void changingTheReturnedArraysDoesNotChangeTheTriangle() {
        final Triangle triangle = new Triangle(new double[]{3, 4, 5});
        triangle.sides()[0] = 100;
        triangle.angles()[0] = 100;

        assertArrayEquals(new double[]{3, 4, 5}, triangle.sides());
        assertEquals(90, triangle.angles()[2], 1e-12);
    }
}
