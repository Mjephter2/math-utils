package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that a Range is an immutable value that always holds at least one number.
 */
class RangeValidationTests {

    @Nested
    class RejectedBounds {

        @Test
        void nanLowerBoundThrows() {
            assertThrows(IllegalArgumentException.class, () -> new Range(Double.NaN, 1.0, false, true));
        }

        @Test
        void nanUpperBoundThrows() {
            assertThrows(IllegalArgumentException.class, () -> new Range(0.0, Double.NaN, true, false));
        }

        @Test
        void lowerBoundAboveUpperBoundThrows() {
            assertThrows(IllegalArgumentException.class, () -> new Range(2.0, 1.0, true, true));
            assertThrows(IllegalArgumentException.class, () -> Range.closed(2, 1));
            assertThrows(IllegalArgumentException.class, () -> Range.open(2, 1));
        }

        @Test
        void equalBoundsNotBothIncludedThrow() {
            assertThrows(IllegalArgumentException.class, () -> Range.open(1, 1));
            assertThrows(IllegalArgumentException.class, () -> Range.closedOpen(1, 1));
            assertThrows(IllegalArgumentException.class, () -> Range.openClosed(1, 1));
        }

        @Test
        void equalInfiniteBoundsThrow() {
            final double inf = Double.POSITIVE_INFINITY;
            assertThrows(IllegalArgumentException.class, () -> new Range(inf, inf, false, false));
            assertThrows(IllegalArgumentException.class, () -> new Range(-inf, -inf, false, false));
        }
    }

    @Nested
    class AcceptedBounds {

        @Test
        void equalIncludedBoundsMakeASingleValue() {
            final Range single = Range.closed(1, 1);
            assertTrue(single.includes(1.0));
            assertEquals(Range.singleton(1.0), single);
        }

        @Test
        void negativeAndPositiveZeroBoundsMakeASingleValue() {
            final Range zero = new Range(-0.0, 0.0, true, true);
            assertTrue(zero.includes(0.0));
        }

        @Test
        void wholeLineIsAccepted() {
            final Range all = new Range(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, false, false);
            assertEquals(Range.all(), all);
        }
    }

    @Nested
    class Immutability {

        @Test
        void classIsFinal() {
            assertTrue(Modifier.isFinal(Range.class.getModifiers()));
        }

        @Test
        void everyInstanceFieldIsFinal() {
            final List<Field> instanceFields = Arrays.stream(Range.class.getDeclaredFields())
                    .filter(field -> !Modifier.isStatic(field.getModifiers()))
                    .toList();
            assertEquals(4, instanceFields.size());
            instanceFields.forEach(field ->
                    assertTrue(Modifier.isFinal(field.getModifiers()), field.getName() + " is not final"));
        }
    }

    @Nested
    class Ordering {

        @Test
        void comparesOnlyWithRanges() {
            final Comparable<Range> range = Range.closed(0, 1);
            assertEquals(-1, range.compareTo(Range.closed(1, 2)));
        }
    }
}
