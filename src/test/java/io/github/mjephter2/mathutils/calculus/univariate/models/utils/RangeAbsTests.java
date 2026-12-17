package io.github.mjephter2.mathutils.calculus.univariate.models.utils;

import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link Range#abs(Range)}.
 */
public class RangeAbsTests {

    private static void assertRange(final double lower, final double upper, final boolean includeLower,
                                    final boolean includeUpper, final Range actual) {
        assertEquals(lower, actual.getLowerBound());
        assertEquals(upper, actual.getUpperBound());
        assertEquals(includeLower, actual.isIncludeLowerBound());
        assertEquals(includeUpper, actual.isIncludeUpperBound());
    }

    // --- No negative values: unchanged ---

    @Test
    public void positiveClosedRangeIsUnchanged() {
        // [2, 5] -> [2, 5]
        assertRange(2.0, 5.0, true, true, Range.abs(new Range(2.0, 5.0, true, true)));
    }

    @Test
    public void positiveOpenRangeIsUnchanged() {
        // (2, 5) -> (2, 5)
        assertRange(2.0, 5.0, false, false, Range.abs(new Range(2.0, 5.0, false, false)));
    }

    @Test
    public void rangeStartingAtIncludedZeroIsUnchanged() {
        // [0, 5) -> [0, 5)
        assertRange(0.0, 5.0, true, false, Range.abs(new Range(0.0, 5.0, true, false)));
    }

    @Test
    public void rangeStartingAtExcludedZeroIsUnchanged() {
        // (0, 5] -> (0, 5]
        assertRange(0.0, 5.0, false, true, Range.abs(new Range(0.0, 5.0, false, true)));
    }

    @Test
    public void unboundedPositiveRangeIsUnchanged() {
        // [3, ∞) -> [3, ∞)
        assertRange(3.0, Double.POSITIVE_INFINITY, true, false, Range.abs(Range.atLeast(3.0)));
    }

    @Test
    public void singlePointZeroIsUnchanged() {
        // [0, 0] -> [0, 0]
        assertRange(0.0, 0.0, true, true, Range.abs(new Range(0.0, 0.0, true, true)));
    }

    // --- No positive values: mirrored, bound inclusions swap ---

    @Test
    public void negativeClosedRangeIsMirrored() {
        // [-5, -2] -> [2, 5]
        assertRange(2.0, 5.0, true, true, Range.abs(new Range(-5.0, -2.0, true, true)));
    }

    @Test
    public void negativeHalfOpenRangeSwapsInclusions() {
        // (-5, -2] -> [2, 5)
        assertRange(2.0, 5.0, true, false, Range.abs(new Range(-5.0, -2.0, false, true)));
        // [-5, -2) -> (2, 5]
        assertRange(2.0, 5.0, false, true, Range.abs(new Range(-5.0, -2.0, true, false)));
    }

    @Test
    public void rangeEndingAtExcludedZeroIsMirrored() {
        // [-3, 0) -> (0, 3]
        final Range abs = Range.abs(new Range(-3.0, 0.0, true, false));
        assertRange(0.0, 3.0, false, true, abs);
        assertFalse(abs.includes(0.0));
    }

    @Test
    public void rangeEndingAtIncludedZeroGivesPositiveZero() {
        // [-3, 0] -> [0, 3], with a lower bound of 0.0 and not -0.0
        final Range abs = Range.abs(new Range(-3.0, 0.0, true, true));
        assertRange(0.0, 3.0, true, true, abs);
        assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(abs.getLowerBound()));
    }

    @Test
    public void unboundedNegativeRangeIsMirrored() {
        // (-∞, -1] -> [1, ∞)
        assertRange(1.0, Double.POSITIVE_INFINITY, true, false, Range.abs(Range.atMost(-1.0)));
    }

    // --- Around 0: [0, max], max inclusion from the side it comes from ---

    @Test
    public void widerNegativeSideUsesLowerBoundInclusion() {
        // (-3, 2] -> [0, 3): 3 comes from the excluded -3
        final Range abs = Range.abs(new Range(-3.0, 2.0, false, true));
        assertRange(0.0, 3.0, true, false, abs);
        assertFalse(abs.includes(3.0));
        assertTrue(abs.includes(2.0));
        // [-3, 2) -> [0, 3]
        assertRange(0.0, 3.0, true, true, Range.abs(new Range(-3.0, 2.0, true, false)));
    }

    @Test
    public void widerPositiveSideUsesUpperBoundInclusion() {
        // [-2, 3) -> [0, 3)
        assertRange(0.0, 3.0, true, false, Range.abs(new Range(-2.0, 3.0, true, false)));
        // (-2, 3] -> [0, 3]
        assertRange(0.0, 3.0, true, true, Range.abs(new Range(-2.0, 3.0, false, true)));
    }

    @Test
    public void equalSidesIncludeMaxWhenEitherBoundIsIncluded() {
        // [-3, 3) -> [0, 3]
        assertRange(0.0, 3.0, true, true, Range.abs(new Range(-3.0, 3.0, true, false)));
        // (-3, 3] -> [0, 3]
        assertRange(0.0, 3.0, true, true, Range.abs(new Range(-3.0, 3.0, false, true)));
        // [-3, 3] -> [0, 3]
        assertRange(0.0, 3.0, true, true, Range.abs(new Range(-3.0, 3.0, true, true)));
        // (-3, 3) -> [0, 3)
        assertRange(0.0, 3.0, true, false, Range.abs(new Range(-3.0, 3.0, false, false)));
    }

    @Test
    public void openRangeAroundZeroIncludesZero() {
        // (-1, 4) -> [0, 4): 0 is reached at x = 0
        final Range abs = Range.abs(new Range(-1.0, 4.0, false, false));
        assertRange(0.0, 4.0, true, false, abs);
        assertTrue(abs.includes(0.0));
    }

    @Test
    public void unboundedRangesAroundZero() {
        // (-∞, 2] -> [0, ∞)
        assertRange(0.0, Double.POSITIVE_INFINITY, true, false, Range.abs(Range.atMost(2.0)));
        // [-2, ∞) -> [0, ∞)
        assertRange(0.0, Double.POSITIVE_INFINITY, true, false, Range.abs(Range.atLeast(-2.0)));
        // (-∞, ∞) -> [0, ∞)
        assertRange(0.0, Double.POSITIVE_INFINITY, true, false, Range.abs(Range.all()));
    }
}
