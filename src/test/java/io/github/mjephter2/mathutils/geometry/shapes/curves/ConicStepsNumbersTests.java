package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.geometry.Point2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests how the steps write the numbers and angles of a turned curve. */
public class ConicStepsNumbersTests {

    // Angles are fractions of π when they can be, else rounded radians.
    @Test
    public void anglesAreFractionsOfPi() {
        assertEquals("π", ConicSteps.angle(Math.PI));
        assertEquals("-π/3", ConicSteps.angle(-Math.PI / 3));
        assertEquals("2π", ConicSteps.angle(2 * Math.PI));
        assertEquals("-2π/3", ConicSteps.angle(-2 * Math.PI / 3));
        assertEquals("≈ 0.1257 radians", ConicSteps.angle(Math.PI / 25));
        assertEquals("≈ 0.5 radians", ConicSteps.angle(0.5));
    }

    // Numbers are exact when short, such as -√3 or 1/3, else rounded.
    @Test
    public void briefNumbers() {
        assertEquals("1/3", ConicSteps.brief(1.0 / 3));
        assertEquals("-√3", ConicSteps.brief(-Math.sqrt(3)));
        assertEquals("≈ 3.1416", ConicSteps.brief(Math.PI));
        assertEquals("1/9973", ConicSteps.brief(1.0 / 9973));
        assertEquals("≈ 2.7183", ConicSteps.brief(Math.E));
        assertEquals("1000000", ConicSteps.brief(1e6));
        assertEquals("123456789012", ConicSteps.brief(123456789012.0));
        assertEquals("≈ 1234567890123", ConicSteps.brief(1234567890123.0));
    }

    // "=" before an exact number, "≈" before a rounded one.
    @Test
    public void equalTo() {
        assertEquals("= √5/3", ConicSteps.equalTo(Math.sqrt(5) / 3));
        assertEquals("≈ 0.6283", ConicSteps.equalTo(Math.PI / 5));
    }

    // A point is exact only when both coordinates are.
    @Test
    public void points() {
        assertEquals("(1/2, -√2)", ConicSteps.point(new Point2D(0.5, -Math.sqrt(2))));
        assertEquals("≈ (0.5, 3.1416)", ConicSteps.point(new Point2D(0.5, Math.PI)));
        assertEquals("≈ (3.1416, 0.5)", ConicSteps.point(new Point2D(Math.PI, 0.5)));
    }
}
