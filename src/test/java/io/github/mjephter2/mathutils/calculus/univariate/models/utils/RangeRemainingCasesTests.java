package io.github.mjephter2.mathutils.calculus.univariate.models.utils;

import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        void rangeExceptRejectsNaN() {
            assertThrows(IllegalArgumentException.class, () -> Range.rangeExcept(Double.NaN, Range.closed(0, 1)));
        }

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
    class AllExceptRange {

        @Test
        void closedRangeLeavesOpenSidesAroundIt() {
            // everything but [1, 2] is (-∞, 1) ∪ (2, ∞)
            assertEquals(List.of(Range.open(-INF, 1), Range.open(2, INF)), Range.allExcept(Range.closed(1, 2)));
        }

        @Test
        void openRangeLeavesClosedSidesAroundIt() {
            // everything but (1, 2) is (-∞, 1] ∪ [2, ∞)
            assertEquals(List.of(Range.openClosed(-INF, 1), Range.closedOpen(2, INF)),
                    Range.allExcept(Range.open(1, 2)));
        }

        @Test
        void halfOpenRangeTakesEachSideFromItsOwnBound() {
            // everything but [1, 2) is (-∞, 1) ∪ [2, ∞)
            assertEquals(List.of(Range.open(-INF, 1), Range.closedOpen(2, INF)),
                    Range.allExcept(Range.closedOpen(1, 2)));
            // everything but (1, 2] is (-∞, 1] ∪ (2, ∞)
            assertEquals(List.of(Range.openClosed(-INF, 1), Range.open(2, INF)),
                    Range.allExcept(Range.openClosed(1, 2)));
        }

        @Test
        void rangeUnboundedAboveLeavesOnlyTheLowerSide() {
            assertEquals(List.of(Range.open(-INF, 0)), Range.allExcept(Range.atLeast(0.0)));
        }

        @Test
        void rangeUnboundedBelowLeavesOnlyTheUpperSide() {
            assertEquals(List.of(Range.open(0, INF)), Range.allExcept(Range.atMost(0.0)));
        }

        @Test
        void allNumbersLeaveNothing() {
            assertTrue(Range.allExcept(Range.all()).isEmpty());
        }
    }

    @Nested
    class FromBounds {

        @Test
        void lastFiniteBoundIsIncluded() {
            assertEquals(List.of(Range.closedOpen(0, 1), Range.closed(1, 2)), Range.fromBounds(List.of(0.0, 1.0, 2.0)));
        }

        @Test
        void infiniteLastBoundIsExcluded() {
            // [0, 1), [1, ∞)
            assertEquals(List.of(Range.closedOpen(0, 1), Range.closedOpen(1, INF)),
                    Range.fromBounds(List.of(0.0, 1.0, INF)));
        }

        @Test
        void bothBoundsInfiniteGiveAllNumbers() {
            assertEquals(List.of(Range.all()), Range.fromBounds(List.of(-INF, INF)));
        }

        @Test
        void singleBoundGivesNoRange() {
            assertTrue(Range.fromBounds(List.of(1.0)).isEmpty());
        }
    }

    @Nested
    class ToList {

        @Test
        void closedRangeListsBothBoundsAndTheStepsBetween() {
            assertEquals(List.of(0.0, 0.5, 1.0, 1.5, 2.0), Range.closed(0, 2).toList(0.5));
        }

        @Test
        void openRangeLeavesOutItsBounds() {
            assertEquals(List.of(0.5, 1.0, 1.5), Range.open(0, 2).toList(0.5));
        }

        @Test
        void stepWiderThanTheRangeListsOnlyTheBounds() {
            assertEquals(List.of(0.0, 1.0), Range.closed(0, 1).toList(5));
        }

        @ParameterizedTest
        @ValueSource(doubles = {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY})
        void invalidPrecisionIsRejected(final double precision) {
            assertThrows(IllegalArgumentException.class, () -> Range.closed(0, 1).toList(precision));
        }

        @Test
        void unboundedRangeIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> Range.atLeast(0.0).toList(1));
            assertThrows(IllegalArgumentException.class, () -> Range.atMost(0.0).toList(1));
        }
    }

    @Nested
    class Comparison {

        @Test
        void rangeComparesEqualToItself() {
            final Range range = Range.closed(0, 1);
            assertEquals(0, range.compareTo(range));
        }

        @Test
        void comparingWithAnotherClassThrows() {
            assertThrows(IllegalArgumentException.class, () -> Range.closed(0, 1).compareTo("[0, 1]"));
        }
    }
}
