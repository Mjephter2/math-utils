package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TupleTests {

    @Test
    void holdsItsValuesInOrder() {
        final Tuple<Integer> tuple = Tuple.of(3, 1, 3);
        assertEquals(3, tuple.size());
        assertEquals(3, tuple.get(0));
        assertEquals(1, tuple.get(1));
        assertEquals(3, tuple.get(2));
        assertEquals(List.of(3, 1, 3), tuple.toList());
    }

    @Test
    void buildsFromAList() {
        assertEquals(Tuple.of(1, 2), Tuple.of(List.of(1, 2)));
    }

    @Test
    void emptyTuple() {
        final Tuple<Integer> empty = Tuple.of();
        assertEquals(0, empty.size());
        assertEquals("()", empty.toString());
        assertEquals(empty, Tuple.of(List.of()));
    }

    @Test
    void positionOutsideTheTupleThrows() {
        assertThrows(IndexOutOfBoundsException.class, () -> Tuple.of(1).get(1));
        assertThrows(IndexOutOfBoundsException.class, () -> Tuple.of(1).get(-1));
    }

    @Test
    void nullValuesThrow() {
        assertThrows(IllegalArgumentException.class, () -> Tuple.of(1, null));
        assertThrows(IllegalArgumentException.class, () -> Tuple.of(Arrays.asList(null, 1)));
    }

    @Test
    void cannotBeChanged() {
        final List<Integer> source = new ArrayList<>(List.of(1, 2));
        final Tuple<Integer> tuple = Tuple.of(source);
        source.set(0, 9);
        assertEquals(Tuple.of(1, 2), tuple);
        assertThrows(UnsupportedOperationException.class, () -> tuple.toList().set(0, 5));
    }

    @Test
    void orderAndRepeatsMatter() {
        assertNotEquals(Tuple.of(1, 2), Tuple.of(2, 1));
        assertNotEquals(Tuple.of(1), Tuple.of(1, 1));
        assertEquals(Tuple.of(1, 2), Tuple.of(1, 2));
        assertEquals(Tuple.of(1, 2).hashCode(), Tuple.of(1, 2).hashCode());
    }

    @Test
    void aTupleIsNotEqualToOtherTypes() {
        assertNotEquals(Tuple.of(1, 2), List.of(1, 2));
        assertNotEquals(Tuple.of(1, 2), new OrderedPair<>(1, 2));
    }

    @Test
    void text() {
        assertEquals("(1, 2, 3)", Tuple.of(1, 2, 3).toString());
        assertEquals("(a)", Tuple.of("a").toString());
    }
}
