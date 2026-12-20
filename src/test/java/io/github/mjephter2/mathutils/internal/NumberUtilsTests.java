package io.github.mjephter2.mathutils.internal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class NumberUtilsTests {

    @Test
    void scalbKeepsZeroAndItsSignForEveryScaleFactor() {
        for (final int factor : new int[] {-1100, -53, -1, 0, 1, 52, 53, 1023, 1100}) {
            assertEquals(0, Double.compare(0.0, NumberUtils.scalb(0.0, factor)), "factor " + factor);
            assertEquals(0, Double.compare(-0.0, NumberUtils.scalb(-0.0, factor)), "factor " + factor);
        }
    }

    @Test
    void scalbScalesOtherNumbersByAPowerOfTwo() {
        assertEquals(12.0, NumberUtils.scalb(3.0, 2));
        assertEquals(-0.375, NumberUtils.scalb(-3.0, -3));
        assertEquals(Math.scalb(1e-300, 1023), NumberUtils.scalb(1e-300, 1023));
        assertEquals(Double.MIN_VALUE, NumberUtils.scalb(1.0, -1074));
        assertEquals(Double.POSITIVE_INFINITY, NumberUtils.scalb(1.0, 1024));
    }

    @Test
    public void round_tests() {
        final double originalValue = 1.23456789;

        assert NumberUtils.round(originalValue, 0) == 1.0;
        assert NumberUtils.round(originalValue, 1) == 1.2;
        assert NumberUtils.round(originalValue, 2) == 1.23;
        assert NumberUtils.round(originalValue, 3) == 1.235;
        assert NumberUtils.round(originalValue, 4) == 1.2346;
        assert NumberUtils.round(originalValue, 5) == 1.23457;
        assert NumberUtils.round(originalValue, 6) == 1.234568;
    }

    @Test
    public void nullArrayThrows() {
        assertThrows(NullPointerException.class, () -> NumberUtils.lcd(null));
    }

    @Test
    public void lcd_tests() {
        final Double[] sortedNums1 = { 20.0, 40.0, 100.0 };
        final Double[] sortedNums2 = { 2.0, 3.0, 4.0, 5.0 };

        assertEquals(2.0, NumberUtils.lcd(sortedNums1), 0.0);
        assertEquals(1.0, NumberUtils.lcd(sortedNums2), 0.0);
    }

    @Test
    public void lcdCanBeTheSmallestNumber() {
        assertEquals(7.0, NumberUtils.lcd(new Double[] {7.0, 14.0, 21.0}), 0.0);
    }

    @Test
    public void lcdSkipsNumbersThatDoNotDivideAll() {
        // 2 does not divide 9 or 27; 3 does
        assertEquals(3.0, NumberUtils.lcd(new Double[] {9.0, 27.0}), 0.0);
    }
}
