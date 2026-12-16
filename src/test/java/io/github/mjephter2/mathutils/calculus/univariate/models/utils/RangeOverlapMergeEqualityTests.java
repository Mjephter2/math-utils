package io.github.mjephter2.mathutils.calculus.univariate.models.utils;

import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link Range#overlaps(Range)}, {@link Range#merge(Range)}, {@link Range#equals(Object)},
 * {@link Range#hashCode()} and {@link Range#compareTo(Object)}.
 */
public class RangeOverlapMergeEqualityTests {

    /** Asserts that a overlaps b and b overlaps a. */
    private static void assertOverlap(final Range a, final Range b) {
        assertTrue(a.overlaps(b), a + " overlaps " + b);
        assertTrue(b.overlaps(a), b + " overlaps " + a);
    }

    /** Asserts that neither of a and b overlaps the other. */
    private static void assertNoOverlap(final Range a, final Range b) {
        assertFalse(a.overlaps(b), a + " does not overlap " + b);
        assertFalse(b.overlaps(a), b + " does not overlap " + a);
    }

    @Nested
    class Overlaps {

        @Test
        void rangeInsideAnother() {
            // Neither endpoint of [0, 10] is in [2, 3]: the old endpoint check missed this one way round
            assertOverlap(Range.closed(0, 10), Range.closed(2, 3));
            assertOverlap(Range.open(0, 10), Range.open(2, 3));
        }

        @Test
        void unboundedRangeContainsBoundedOne() {
            assertOverlap(Range.all(), Range.closed(-1, 1));
            assertOverlap(Range.greaterThan(0), Range.open(5, 6));
        }

        @Test
        void partialOverlap() {
            assertOverlap(Range.closed(0, 2), Range.closed(1, 3));
            assertOverlap(Range.open(0, 2), Range.open(1, 3));
        }

        @Test
        void sameRange() {
            assertOverlap(Range.open(0, 1), Range.open(0, 1));
        }

        @Test
        void sameOpenBoundsDifferentInclusion() {
            // (0, 1) and [0, 1) share (0, 1)
            assertOverlap(Range.open(0, 1), Range.closedOpen(0, 1));
        }

        @Test
        void touchAtABoundOneIncludes() {
            assertOverlap(Range.closedOpen(0, 1), Range.closed(1, 2));
            assertOverlap(Range.open(0, 1), Range.closed(1, 2));
            assertOverlap(Range.closed(0, 1), Range.open(1, 2));
        }

        @Test
        void touchAtABoundNeitherIncludes() {
            assertNoOverlap(Range.open(0, 1), Range.open(1, 2));
            assertNoOverlap(Range.lessThan(0), Range.greaterThan(0));
        }

        @Test
        void apart() {
            assertNoOverlap(Range.closed(0, 1), Range.closed(2, 3));
            assertNoOverlap(Range.atMost(-1), Range.atLeast(1));
        }

        @Test
        void singletonInsideAndAtABound() {
            assertOverlap(Range.closed(0, 2), Range.singleton(1.0));
            assertOverlap(Range.closedOpen(0, 2), Range.singleton(0.0));
            assertNoOverlap(Range.open(0, 2), Range.singleton(5.0));
        }

        @Test
        void singletonAtAnOpenBoundStillJoins() {
            // (0, 2) ∪ {2} = (0, 2]
            assertOverlap(Range.open(0, 2), Range.singleton(2.0));
        }

        @Test
        void negativeZeroBound() {
            assertOverlap(Range.closed(-1, -0.0), Range.closed(0, 1));
            assertNoOverlap(new Range(-1.0, -0.0, false, false), Range.open(0, 1));
        }
    }

    @Nested
    class Merge {

        @Test
        void rangeInsideAnotherGivesTheOuterRange() {
            assertEquals(List.of(Range.closed(0, 10)), Range.closed(2, 3).merge(Range.closed(0, 10)));
            assertEquals(List.of(Range.closed(0, 10)), Range.closed(0, 10).merge(Range.closed(2, 3)));
        }

        @Test
        void partialOverlapJoins() {
            assertEquals(List.of(Range.closedOpen(0, 3)), Range.closed(0, 2).merge(Range.open(1, 3)));
        }

        @Test
        void sameLowerBoundKeepsTheIncludedOne() {
            // [0, 1) ∪ (0, 2) = [0, 2)
            assertEquals(List.of(Range.closedOpen(0, 2)), Range.open(0, 2).merge(Range.closedOpen(0, 1)));
        }

        @Test
        void sameUpperBoundKeepsTheIncludedOne() {
            // (0, 2] ∪ (1, 2) = (0, 2]
            assertEquals(List.of(Range.openClosed(0, 2)), Range.open(1, 2).merge(Range.openClosed(0, 2)));
        }

        @Test
        void touchAtAnIncludedBoundJoins() {
            assertEquals(List.of(Range.open(0, 2)), Range.openClosed(0, 1).merge(Range.open(1, 2)));
        }

        @Test
        void touchAtAnExcludedBoundStaysApartInOrder() {
            assertEquals(List.of(Range.open(1, 2), Range.open(0, 1)), Range.open(1, 2).merge(Range.open(0, 1)));
        }

        @Test
        void apartStaysApartInOrder() {
            assertEquals(List.of(Range.closed(5, 6), Range.closed(0, 1)), Range.closed(5, 6).merge(Range.closed(0, 1)));
        }

        @Test
        void negativeZeroBoundJoins() {
            assertEquals(List.of(Range.closed(-1, 1)), Range.closed(-1, -0.0).merge(Range.openClosed(0, 1)));
        }
    }

    @Nested
    class Equality {

        @Test
        void negativeZeroLowerBoundEqualsZero() {
            assertEquals(Range.closed(0, 1), Range.closed(-0.0, 1));
            assertEquals(Range.closed(-0.0, 1), Range.closed(0, 1));
        }

        @Test
        void negativeZeroUpperBoundEqualsZero() {
            assertEquals(Range.atMost(0), Range.atMost(-0.0));
            assertEquals(Range.singleton(0.0), Range.singleton(-0.0));
        }

        @Test
        void equalRangesHashTheSame() {
            assertEquals(Range.closed(0, 1).hashCode(), Range.closed(-0.0, 1).hashCode());
            assertEquals(Range.atMost(0).hashCode(), Range.atMost(-0.0).hashCode());
            assertEquals(Range.open(2, 3).hashCode(), Range.open(2, 3).hashCode());
        }

        @Test
        void differentInclusionIsNotEqual() {
            assertNotEquals(Range.closed(0, 1), Range.closedOpen(0, 1));
            assertNotEquals(Range.closed(0, 1), Range.openClosed(0, 1));
        }

        @Test
        void differentBoundsAreNotEqual() {
            assertNotEquals(Range.closed(0, 1), Range.closed(0, 2));
            assertNotEquals(Range.closed(0, 1), Range.closed(-1, 1));
        }

        @Test
        void otherTypesAreNotEqual() {
            assertNotEquals(Range.closed(0, 1), "Range::[0.0 --> 1.0]");
            assertNotEquals(Range.closed(0, 1), null);
        }

        @Test
        void compareToTreatsNegativeZeroAsZero() {
            assertEquals(0, Range.closed(-0.0, -0.0).compareTo(Range.closed(0, 0)));
            assertTrue(Range.closed(-0.0, 1).compareTo(Range.closed(0.5, 1)) < 0);
            assertTrue(Range.closed(0, 1).compareTo(Range.closed(-0.0, 0.5)) > 0);
        }

        @Test
        void compareToOrder() {
            // lower bound, then included lower first, then upper bound, then included upper first
            assertTrue(Range.closed(0, 1).compareTo(Range.closed(1, 2)) < 0);
            assertTrue(Range.closed(0, 1).compareTo(Range.openClosed(0, 1)) < 0);
            assertTrue(Range.closed(0, 1).compareTo(Range.closed(0, 2)) < 0);
            assertTrue(Range.closed(0, 1).compareTo(Range.closedOpen(0, 1)) < 0);
            assertTrue(Range.closedOpen(0, 1).compareTo(Range.closed(0, 1)) > 0);
        }
    }
}
