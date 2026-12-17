package io.github.mjephter2.mathutils.calculus.univariate.models.utils;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link Range#intersection(Range)} and {@link Range#includes(Range)},
 * in particular for open bounds that two ranges share.
 */
public class RangeIntersectionTests {

    // ---------- intersection: shared bounds ----------

    @Nested
    class SharedBounds {

        @Test
        void identicalOpenRangesIntersectInThemselves() {
            assertEquals(Range.open(0, 1), Range.open(0, 1).intersection(Range.open(0, 1)));
        }

        @Test
        void openRangesWithTheSameLowerBound() {
            assertEquals(Range.open(0, 5), Range.open(0, 5).intersection(Range.open(0, 8)));
            assertEquals(Range.open(0, 5), Range.open(0, 8).intersection(Range.open(0, 5)));
        }

        @Test
        void openRangesWithTheSameUpperBound() {
            assertEquals(Range.open(3, 8), Range.open(0, 8).intersection(Range.open(3, 8)));
        }

        @Test
        void sharedBoundIsIncludedOnlyWhenBothRangesIncludeIt() {
            assertEquals(Range.open(0, 5), Range.closed(0, 5).intersection(Range.open(0, 5)));
            assertEquals(Range.closedOpen(0, 5), Range.closed(0, 5).intersection(Range.closedOpen(0, 5)));
            assertEquals(Range.closed(0, 5), Range.closed(0, 5).intersection(Range.closedOpen(0, 8)));
            assertEquals(Range.openClosed(0, 5), Range.openClosed(0, 5).intersection(Range.closed(0, 9)));
            assertEquals(Range.closed(0, 5), Range.closed(0, 5).intersection(Range.closed(0, 5)));
        }

        @Test
        void sameOpenHalfLines() {
            assertEquals(Range.greaterThan(2), Range.greaterThan(2).intersection(Range.greaterThan(2)));
            assertEquals(Range.lessThan(2), Range.lessThan(2).intersection(Range.atMost(2)));
        }

        @Test
        void zeroAndNegativeZeroAreTheSameBound() {
            final Range fromNegativeZero = new Range(-0.0, 1.0, true, true);
            assertEquals(Range.closed(0, 1), Range.closed(0, 1).intersection(fromNegativeZero));
            // [-0.0, 1] meets (-∞, 0] in the single point 0
            final Range point = Range.atMost(0).intersection(fromNegativeZero);
            assertTrue(point.includes(0.0));
            assertTrue(Range.singleton(0.0).includes(point));
            assertTrue(point.includes(Range.singleton(0.0)));
        }
    }

    // ---------- intersection: touching and disjoint ----------

    @Nested
    class TouchingAndDisjoint {

        @Test
        void closedRangesTouchingAtAPointMeetInThatPoint() {
            assertEquals(Range.singleton(1.0), Range.closed(0, 1).intersection(Range.closed(1, 2)));
        }

        @Test
        void touchingWithThePointExcludedFromEitherSideIsEmpty() {
            assertNull(Range.closedOpen(0, 1).intersection(Range.closed(1, 2)));
            assertNull(Range.closed(0, 1).intersection(Range.openClosed(1, 2)));
            assertNull(Range.open(0, 1).intersection(Range.open(1, 2)));
        }

        @Test
        void separatedRangesAreEmpty() {
            assertNull(Range.closed(0, 1).intersection(Range.closed(2, 3)));
            assertNull(Range.closed(2, 3).intersection(Range.closed(0, 1)));
        }

        @Test
        void allIntersectedWithAnythingIsThatRange() {
            assertEquals(Range.open(-3, 4), Range.all().intersection(Range.open(-3, 4)));
            assertEquals(Range.atLeast(7), Range.atLeast(7).intersection(Range.all()));
            assertEquals(Range.all(), Range.all().intersection(Range.all()));
        }

        @Test
        void oppositeHalfLines() {
            assertEquals(Range.closed(-1, 1), Range.atLeast(-1).intersection(Range.atMost(1)));
            assertNull(Range.greaterThan(1).intersection(Range.lessThan(1)));
            assertNull(Range.greaterThan(1).intersection(Range.atMost(1)));
        }

        @Test
        void singletonInsideOrOnTheEdgeOfARange() {
            assertEquals(Range.singleton(2.0), Range.open(0, 5).intersection(Range.singleton(2.0)));
            assertEquals(Range.singleton(0.0), Range.closed(0, 5).intersection(Range.singleton(0.0)));
            assertNull(Range.open(0, 5).intersection(Range.singleton(0.0)));
        }
    }

    // ---------- includes(Range) ----------

    @Nested
    class IncludesRange {

        @Test
        void anOpenRangeIncludesItself() {
            assertTrue(Range.open(0, 1).includes(Range.open(0, 1)));
            assertTrue(Range.greaterThan(0).includes(Range.greaterThan(0)));
        }

        @Test
        void anOpenRangeDoesNotIncludeItsClosure() {
            assertFalse(Range.open(0, 1).includes(Range.closed(0, 1)));
            assertFalse(Range.open(0, 1).includes(Range.closedOpen(0, 1)));
            assertFalse(Range.open(0, 1).includes(Range.openClosed(0, 1)));
        }

        @Test
        void aClosedRangeIncludesItsOpenInterior() {
            assertTrue(Range.closed(0, 1).includes(Range.open(0, 1)));
            assertTrue(Range.closed(0, 1).includes(Range.closedOpen(0, 1)));
        }

        @Test
        void halfLinesAndAll() {
            assertTrue(Range.all().includes(Range.atLeast(3)));
            assertTrue(Range.atLeast(0).includes(Range.greaterThan(0)));
            assertFalse(Range.greaterThan(0).includes(Range.atLeast(0)));
            assertFalse(Range.atLeast(0).includes(Range.all()));
        }

        @Test
        void partialOverlapIsNotIncluded() {
            assertFalse(Range.closed(0, 5).includes(Range.closed(3, 8)));
        }
    }

    // ---------- exhaustive check against the definition ----------

    private static final double[] BOUNDS = {
            Double.NEGATIVE_INFINITY, -1, 0, 1, Double.POSITIVE_INFINITY};

    /** Every bound, every midpoint between neighbouring bounds, and points beyond the finite ones. */
    private static final double[] SAMPLES = {-1e300, -1.5, -1, -0.5, 0, 0.5, 1, 1.5, 1e300};

    /** Every non-empty range whose bounds come from BOUNDS. */
    private static List<Range> allRanges() {
        final List<Range> ranges = new ArrayList<>();
        for (int i = 0; i < BOUNDS.length; i++) {
            for (int j = i; j < BOUNDS.length; j++) {
                for (final boolean includeLower : new boolean[] {false, true}) {
                    for (final boolean includeUpper : new boolean[] {false, true}) {
                        final double lower = BOUNDS[i];
                        final double upper = BOUNDS[j];
                        if ((includeLower && Double.isInfinite(lower)) || (includeUpper && Double.isInfinite(upper))) {
                            continue;
                        }
                        if (i == j && !(includeLower && includeUpper)) {
                            continue; // empty
                        }
                        ranges.add(new Range(lower, upper, includeLower, includeUpper));
                    }
                }
            }
        }
        return ranges;
    }

    @Test
    void intersectionHoldsExactlyTheValuesInBothRanges() {
        final List<Range> ranges = allRanges();
        for (final Range a : ranges) {
            for (final Range b : ranges) {
                final Range both = a.intersection(b);
                for (final double x : SAMPLES) {
                    final boolean expected = a.includes(x) && b.includes(x);
                    final boolean actual = both != null && both.includes(x);
                    assertEquals(expected, actual, a + " ∩ " + b + " at " + x);
                }
            }
        }
    }

    @Test
    void intersectionIsSymmetric() {
        final List<Range> ranges = allRanges();
        for (final Range a : ranges) {
            for (final Range b : ranges) {
                assertEquals(a.intersection(b), b.intersection(a), a + " ∩ " + b);
            }
        }
    }

    @Test
    void includesMatchesTheValuesOfBothRanges() {
        final List<Range> ranges = allRanges();
        for (final Range a : ranges) {
            for (final Range b : ranges) {
                boolean expected = true;
                for (final double x : SAMPLES) {
                    if (b.includes(x) && !a.includes(x)) {
                        expected = false;
                    }
                }
                assertEquals(expected, a.includes(b), a + " includes " + b);
            }
        }
    }

    // ---------- effect on piecewise functions ----------

    @Test
    void piecewiseFunctionRejectsIdenticalOpenPieces() {
        final Map<Function, Range> pieces = new LinkedHashMap<>();
        pieces.put(ConstantFunction.builder().funcName("a").value(1).build(), Range.open(0, 1));
        pieces.put(ConstantFunction.builder().funcName("b").value(2).build(), Range.open(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new PieceWiseFunction("f", "x", pieces));
    }

    @Test
    void piecewiseFunctionRejectsOpenPiecesWithTheSameLowerBound() {
        final Map<Function, Range> pieces = new LinkedHashMap<>();
        pieces.put(ConstantFunction.builder().funcName("a").value(1).build(), Range.open(0, 5));
        pieces.put(ConstantFunction.builder().funcName("b").value(2).build(), Range.open(0, 8));
        assertThrows(IllegalArgumentException.class, () -> new PieceWiseFunction("f", "x", pieces));
    }
}
