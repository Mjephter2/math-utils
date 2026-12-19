package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RangeRemainingCasesTests {

    private static final double INF = Double.POSITIVE_INFINITY;

    @Nested
    class Construction {

        @Test
        void includedInfiniteLowerBoundIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> new Range(-INF, 0.0, true, false));
        }

        @Test
        void includedInfiniteUpperBoundIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> new Range(0.0, INF, false, true));
        }
    }

    @Nested
    class ExceptAndSingleton {

        @Test
        void singletonRejectsInfinityAndNaN() {
            assertThrows(IllegalArgumentException.class, () -> Range.singleton(INF));
            assertThrows(IllegalArgumentException.class, () -> Range.singleton(Double.NaN));
        }

        @Test
        void singletonHoldsOnlyItsValue() {
            assertEquals(Range.closed(3, 3), Range.singleton(3.0));
        }
    }

    @Nested
    class Comparison {

        @Test
        void rangeComparesEqualToItself() {
            final Range range = Range.closed(0, 1);
            assertEquals(0, range.compareTo(range));
        }
    }

    @Nested
    class InfiniteValues {

        @Test
        void infinityIsIncludedOnlyInARangeUnboundedOnThatSide() {
            assertTrue(Range.atLeast(0).includes(Double.POSITIVE_INFINITY));
            assertFalse(Range.closed(0, 1).includes(Double.POSITIVE_INFINITY));
            assertFalse(Range.atLeast(0).includes(Double.NEGATIVE_INFINITY));
            assertTrue(Range.atMost(0).includes(Double.NEGATIVE_INFINITY));
            assertFalse(Range.closed(0, 1).includes(Double.NEGATIVE_INFINITY));
        }
    }
}
