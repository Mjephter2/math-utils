package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NumberTheoryTests {

    @Test
    public void gcdOfWholeNumbers() {
        assertEquals(20.0, NumberTheory.gcd(20.0, 40.0, 100.0), 0.0);
        assertEquals(1.0, NumberTheory.gcd(2.0, 3.0, 4.0, 5.0), 0.0);
        assertEquals(6.0, NumberTheory.gcd(48.0, 18.0), 0.0);
    }

    @Test
    public void gcdOfOneNumberIsItsSize() {
        assertEquals(7.0, NumberTheory.gcd(-7.0), 0.0);
    }

    @Test
    public void gcdOfNoNumbersIsZero() {
        assertEquals(0.0, NumberTheory.gcd(), 0.0);
    }

    @Test
    public void gcdIgnoresSigns() {
        assertEquals(4.0, NumberTheory.gcd(-8.0, 12.0), 0.0);
        assertEquals(4.0, NumberTheory.gcd(-8.0, -12.0), 0.0);
    }

    @Test
    public void gcdOfZeroAndANumberIsTheNumber() {
        assertEquals(6.0, NumberTheory.gcd(0.0, 6.0), 0.0);
        assertEquals(0.0, NumberTheory.gcd(0.0, 0.0), 0.0);
    }

    @Test
    public void gcdOfDecimalsThrows() {
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(2.0, 3.7, 4.0));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(0.5, 1.5));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(Double.NaN));
    }

    @Test
    public void gcdOfNumbersTooLargeToBeExactThrows() {
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(1e16, 2e16));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(Double.POSITIVE_INFINITY));
    }

    @Test
    public void gcdOfANullArrayThrows() {
        assertThrows(NullPointerException.class, () -> NumberTheory.gcd((double[]) null));
    }

    @Test
    public void isWhole() {
        assertTrue(NumberTheory.isWhole(-12.0));
        assertTrue(NumberTheory.isWhole(0.0));
        assertTrue(NumberTheory.isWhole(9007199254740991.0));
        assertFalse(NumberTheory.isWhole(3.7));
        assertFalse(NumberTheory.isWhole(Double.NaN));
        assertFalse(NumberTheory.isWhole(Double.NEGATIVE_INFINITY));
        assertFalse(NumberTheory.isWhole(9007199254740992.0));
        assertFalse(NumberTheory.isWhole(-9007199254740992.0));
    }
}
