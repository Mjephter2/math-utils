package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for the list helpers {@link Range#union(List)} and {@link Range#intersection(List, List)}.
 */
public class RangeUnionTests {

    // ---------- union ----------

    @Nested
    class Union {

        @Test
        void emptyListGivesEmptyList() {
            assertEquals(List.of(), Range.union(List.of()));
        }

        @Test
        void singleRangeIsUnchanged() {
            assertEquals(List.of(Range.closedOpen(0, 1)), Range.union(List.of(Range.closedOpen(0, 1))));
        }

        @Test
        void disjointRangesAreSorted() {
            assertEquals(List.of(Range.closed(-3, -2), Range.open(0, 1), Range.atLeast(5)),
                    Range.union(List.of(Range.atLeast(5), Range.closed(-3, -2), Range.open(0, 1))));
        }

        @Test
        void overlappingRangesMerge() {
            assertEquals(List.of(Range.closed(0, 3)), Range.union(List.of(Range.closed(1, 3), Range.closed(0, 2))));
        }

        @Test
        void nestedRangeIsAbsorbed() {
            assertEquals(List.of(Range.closed(0, 5)), Range.union(List.of(Range.closed(0, 5), Range.open(1, 2))));
        }

        @Test
        void touchingRangesMergeWhenOneIncludesTheBound() {
            assertEquals(List.of(Range.all()), Range.union(List.of(Range.lessThan(0), Range.atLeast(0))));
            assertEquals(List.of(Range.all()), Range.union(List.of(Range.greaterThan(0), Range.atMost(0))));
            assertEquals(List.of(Range.closed(0, 2)), Range.union(List.of(Range.closedOpen(0, 1), Range.closed(1, 2))));
        }

        @Test
        void touchingRangesStayApartWhenNeitherIncludesTheBound() {
            assertEquals(List.of(Range.lessThan(0), Range.greaterThan(0)),
                    Range.union(List.of(Range.greaterThan(0), Range.lessThan(0))));
        }

        @Test
        void negativeZeroTouchesZero() {
            assertEquals(List.of(Range.all()), Range.union(List.of(Range.atMost(-0.0), Range.greaterThan(0))));
        }

        @Test
        void sameLowerBoundKeepsTheIncludedOne() {
            // (0, 1] ∪ [0, 2) = [0, 2)
            assertEquals(List.of(Range.closedOpen(0, 2)), Range.union(List.of(Range.openClosed(0, 1), Range.closedOpen(0, 2))));
        }

        @Test
        void sameUpperBoundIsIncludedWhenEitherIncludesIt() {
            // [0, 1) ∪ (0.5, 1] = [0, 1]
            assertEquals(List.of(Range.closed(0, 1)), Range.union(List.of(Range.closedOpen(0, 1), Range.openClosed(0.5, 1))));
        }

        @Test
        void chainOfRangesMergesIntoOne() {
            assertEquals(List.of(Range.closed(0, 4)),
                    Range.union(List.of(Range.closed(3, 4), Range.closedOpen(0, 1), Range.closedOpen(2, 3), Range.closedOpen(1, 2))));
        }

        @Test
        void inputListIsUnchanged() {
            final List<Range> input = new java.util.ArrayList<>(List.of(Range.atLeast(5), Range.closed(0, 1)));
            Range.union(input);
            assertEquals(List.of(Range.atLeast(5), Range.closed(0, 1)), input);
        }
    }

    // ---------- intersection of lists ----------

    @Nested
    class Intersection {

        @Test
        void allRealNumbersIsTheIdentity() {
            final List<Range> ranges = List.of(Range.lessThan(-1), Range.closed(2, 3));
            assertEquals(ranges, Range.intersection(List.of(Range.all()), ranges));
            assertEquals(ranges, Range.intersection(ranges, List.of(Range.all())));
        }

        @Test
        void excludingAPointThenCuttingToAnInterval() {
            // ((-∞, 0) ∪ (0, ∞)) ∩ [-1, 1] = [-1, 0) ∪ (0, 1]
            assertEquals(List.of(Range.closedOpen(-1, 0), Range.openClosed(0, 1)),
                    Range.intersection(List.of(Range.lessThan(0), Range.greaterThan(0)), List.of(Range.closed(-1, 1))));
        }

        @Test
        void emptyListGivesEmptyList() {
            assertEquals(List.of(), Range.intersection(List.of(), List.of(Range.all())));
            assertEquals(List.of(), Range.intersection(List.of(Range.all()), List.of()));
        }

        @Test
        void disjointListsGiveEmptyList() {
            assertEquals(List.of(), Range.intersection(List.of(Range.lessThan(0)), List.of(Range.atLeast(0))));
        }

        @Test
        void twoRangesEachSide() {
            // ([0, 2] ∪ [4, 6]) ∩ ([1, 5]) = [1, 2] ∪ [4, 5]
            assertEquals(List.of(Range.closed(1, 2), Range.closed(4, 5)),
                    Range.intersection(List.of(Range.closed(0, 2), Range.closed(4, 6)), List.of(Range.closed(1, 5))));
            // ([0, 2] ∪ [4, 6]) ∩ ([1, 4.5] ∪ [5.5, 7]) = [1, 2] ∪ [4, 4.5] ∪ [5.5, 6]
            assertEquals(List.of(Range.closed(1, 2), Range.closed(4, 4.5), Range.closed(5.5, 6)),
                    Range.intersection(List.of(Range.closed(0, 2), Range.closed(4, 6)),
                            List.of(Range.closed(1, 4.5), Range.closed(5.5, 7))));
        }

        @Test
        void sharedBoundIsIncludedOnlyWhenBothIncludeIt() {
            assertEquals(List.of(Range.singleton(1.0)), Range.intersection(List.of(Range.closed(0, 1)), List.of(Range.closed(1, 2))));
            assertEquals(List.of(), Range.intersection(List.of(Range.closedOpen(0, 1)), List.of(Range.closed(1, 2))));
        }

        @Test
        void rangesEndingAtTheSameValue() {
            // ([0, 1) ∪ (1, 2]) ∩ ([0, 1] ∪ (1.5, 3)) = [0, 1) ∪ (1.5, 2]
            assertEquals(List.of(Range.closedOpen(0, 1), Range.openClosed(1.5, 2)),
                    Range.intersection(List.of(Range.closedOpen(0, 1), Range.openClosed(1, 2)),
                            List.of(Range.closed(0, 1), Range.open(1.5, 3))));
            assertEquals(List.of(Range.closedOpen(0, 1), Range.openClosed(1.5, 2)),
                    Range.intersection(List.of(Range.closed(0, 1), Range.open(1.5, 3)),
                            List.of(Range.closedOpen(0, 1), Range.openClosed(1, 2))));
            assertEquals(List.of(Range.closed(0, 1), Range.closed(2, 3)),
                    Range.intersection(List.of(Range.closed(0, 1), Range.closed(2, 3)), List.of(Range.closed(0, 1), Range.closed(2, 3))));
        }

        @Test
        void unsortedAndOverlappingListsAreMergedFirst() {
            // ([4, 6] ∪ [0, 2] ∪ [1, 3]) ∩ ([5, 9] ∪ [2.5, 5.5]) = [2.5, 3] ∪ [4, 6]
            assertEquals(List.of(Range.closed(2.5, 3), Range.closed(4, 6)),
                    Range.intersection(List.of(Range.closed(4, 6), Range.closed(0, 2), Range.closed(1, 3)),
                            List.of(Range.closed(5, 9), Range.closed(2.5, 5.5))));
        }

        @Test
        void matchesEveryPairwiseIntersectionOnRandomLists() {
            final Random random = new Random(7);
            for (int round = 0; round < 500; round++) {
                final List<Range> first = randomRanges(random);
                final List<Range> second = randomRanges(random);
                final List<Range> pairwise = new ArrayList<>();
                for (final Range a : first) {
                    for (final Range b : second) {
                        final Range overlap = a.intersection(b);
                        if (overlap != null) {
                            pairwise.add(overlap);
                        }
                    }
                }
                assertEquals(Range.union(pairwise), Range.intersection(first, second));
            }
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void hundredThousandRangesOnEachSide() {
            final List<Range> first = new ArrayList<>();
            final List<Range> second = new ArrayList<>();
            for (int i = 0; i < 100_000; i++) {
                first.add(Range.closed(2 * i, 2 * i + 1));
                second.add(Range.open(2 * i + 0.5, 2 * i + 1.5));
            }
            final List<Range> result = Range.intersection(first, second);
            assertEquals(100_000, result.size());
            assertEquals(Range.openClosed(0.5, 1), result.get(0));
            assertEquals(Range.openClosed(199_998.5, 199_999), result.get(99_999));
        }

        /**
         * Up to 6 ranges with bounds on a grid of halves in [0, 10], so that bounds often meet.
         */
        private List<Range> randomRanges(final Random random) {
            final List<Range> ranges = new ArrayList<>();
            final int count = random.nextInt(7);
            for (int i = 0; i < count; i++) {
                final double lower = random.nextInt(21) / 2.0;
                final double upper = lower + random.nextInt(5) / 2.0;
                if (lower == upper) {
                    ranges.add(Range.singleton(lower));
                } else {
                    ranges.add(new Range(lower, upper, random.nextBoolean(), random.nextBoolean()));
                }
            }
            return ranges;
        }
    }
}
