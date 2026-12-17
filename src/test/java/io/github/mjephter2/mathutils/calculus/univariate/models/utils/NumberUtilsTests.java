package io.github.mjephter2.mathutils.calculus.univariate.models.utils;

import io.github.mjephter2.mathutils.calculus.univariate.utils.NumberUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class NumberUtilsTests {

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
    public void gcd_tests() {
        final Double[] sortedNums = { 20.0, 40.0, 100.0 };

        assert NumberUtils.gcd(sortedNums) == 20.0;

        final Double[] sortedNums2 = { 2.0, 3.0, 4.0, 5.0 };
        assertEquals(1.0, NumberUtils.gcd(sortedNums2), 0.0);
    }

    @Test
    public void gcdIgnoresSigns() {
        assertEquals(4.0, NumberUtils.gcd(new Double[] {-8.0, 12.0}), 0.0);
    }

    @Test
    public void gcdOfDecimalsThrows() {
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.gcd(new Double[] {2.0, 3.7, 4.0}));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.gcd(new Double[] {0.5, 1.5}));
    }

    @Test
    public void gcdOfNumbersTooLargeToBeExactThrows() {
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.gcd(new Double[] {1e16, 2e16}));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.gcd(new Double[] {Double.POSITIVE_INFINITY}));
    }

    @Test
    public void isWhole() {
        assertTrue(NumberUtils.isWhole(-12.0));
        assertTrue(NumberUtils.isWhole(0.0));
        assertFalse(NumberUtils.isWhole(3.7));
        assertFalse(NumberUtils.isWhole(Double.NaN));
        assertFalse(NumberUtils.isWhole(9007199254740992.0));
    }

    @Test
    public void gcdOfZeroAndANumberIsTheNumber() {
        assertEquals(6.0, NumberUtils.gcd(new Double[] {0.0, 6.0}), 0.0);
    }

    @Test
    public void nullArraysThrow() {
        assertThrows(NullPointerException.class, () -> NumberUtils.gcd(null));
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
