package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderedPairTests {

    @Test
    void holdsItsValues() {
        final OrderedPair<Integer, String> pair = new OrderedPair<>(1, "x");
        assertEquals(1, pair.first());
        assertEquals("x", pair.second());
    }

    @Test
    void orderMatters() {
        assertNotEquals(new OrderedPair<>(1, 2), new OrderedPair<>(2, 1));
        assertEquals(new OrderedPair<>(1, 2), new OrderedPair<>(1, 2));
        assertEquals(new OrderedPair<>(1, 2).hashCode(), new OrderedPair<>(1, 2).hashCode());
    }

    @Test
    void bothValuesMayBeEqual() {
        assertEquals("(1, 1)", new OrderedPair<>(1, 1).toString());
    }

    @Test
    void nullValuesThrow() {
        assertThrows(IllegalArgumentException.class, () -> new OrderedPair<>(null, 1));
        assertThrows(IllegalArgumentException.class, () -> new OrderedPair<>(1, null));
    }

    @Test
    void text() {
        assertEquals("(1, x)", new OrderedPair<>(1, "x").toString());
        assertEquals("({1}, ∅)", new OrderedPair<>(FiniteSet.of(1), FiniteSet.empty()).toString());
    }
}
