package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that a Range is an immutable value that always holds at least one number.
 */
class RangeValidationTests {

    @Nested
    class RejectedBounds {

        @Test
        void nullLowerBoundThrows() {
            assertThrows(IllegalArgumentException.class, () -> new Range(null, 1.0, false, false));
        }

        @Test
        void nullUpperBoundThrows() {
            assertThrows(IllegalArgumentException.class, () -> new Range(0.0, null, false, false));
        }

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

        @Test
        void separateRangesMergeIntoTheSameInstances() {
            final Range first = Range.closed(0, 1);
            final Range second = Range.closed(2, 3);
            final List<Range> merged = first.merge(second);
            assertEquals(2, merged.size());
            assertSame(first, merged.get(0));
            assertSame(second, merged.get(1));
        }
    }

    @Nested
    class RangeExceptAtABound {

        @Test
        void exceptingTheIncludedLowerBoundKeepsOnlyTheUpperPart() {
            assertEquals(List.of(Range.openClosed(0, 1)), Range.rangeExcept(0.0, Range.closed(0, 1)));
        }

        @Test
        void exceptingTheIncludedUpperBoundKeepsOnlyTheLowerPart() {
            assertEquals(List.of(Range.closedOpen(0, 1)), Range.rangeExcept(1.0, Range.closed(0, 1)));
        }

        @Test
        void exceptingTheOnlyValueLeavesNothing() {
            assertEquals(List.of(), Range.rangeExcept(1.0, Range.singleton(1.0)));
        }

        @Test
        void exceptingAnInnerValueKeepsBothParts() {
            assertEquals(List.of(Range.closedOpen(0, 0.5), Range.openClosed(0.5, 1)),
                    Range.rangeExcept(0.5, Range.closed(0, 1)));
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
