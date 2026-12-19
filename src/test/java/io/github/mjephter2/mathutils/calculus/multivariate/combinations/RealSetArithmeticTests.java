package io.github.mjephter2.mathutils.calculus.multivariate.combinations;

import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RealSetArithmeticTests {

    private static final double MAX = Double.MAX_VALUE;

    @Test
    void shiftMovesEveryInterval() {
        final RealSet set = RealSet.of(Range.closedOpen(0, 1), Range.greaterThan(5));
        assertEquals(RealSet.of(Range.closedOpen(2, 3), Range.greaterThan(7)), RealSetArithmetic.shift(set, 2));
    }

    @Test
    void scaleByAPositiveNumberKeepsTheOrder() {
        assertEquals(RealSet.of(Range.closedOpen(0, 3)), RealSetArithmetic.scale(RealSet.of(Range.closedOpen(0, 1)), 3));
    }

    @Test
    void scaleByANegativeNumberSwapsTheBounds() {
        assertEquals(RealSet.of(Range.openClosed(-3, 0), Range.lessThan(-15)),
                RealSetArithmetic.scale(RealSet.of(Range.closedOpen(0, 1), Range.greaterThan(5)), -3));
    }

    @Test
    void scaleByZeroGivesZeroOrNothing() {
        assertEquals(RealSet.ofValues(0), RealSetArithmetic.scale(RealSet.all(), 0));
        assertEquals(RealSet.empty(), RealSetArithmetic.scale(RealSet.empty(), 0));
    }

    @Test
    void divideByANumber() {
        assertEquals(RealSet.of(Range.closed(-2, 1)), RealSetArithmetic.divide(RealSet.of(Range.closed(-1, 2)), -1));
        assertEquals(RealSet.of(Range.open(0, 0.5)), RealSetArithmetic.divide(RealSet.of(Range.open(0, 1)), 2));
    }

    @Test
    void sumOfTwoSetsAddsEveryPairOfIntervals() {
        final RealSet first = RealSet.of(Range.closed(0, 1), Range.closed(10, 11));
        final RealSet second = RealSet.of(Range.closed(0, 2));
        assertEquals(RealSet.of(Range.closed(0, 3), Range.closed(10, 13)), RealSetArithmetic.sum(first, second));
    }

    @Test
    void boundOfASumIsIncludedOnlyWhenBothAre() {
        assertEquals(RealSet.of(Range.openClosed(0, 2)),
                RealSetArithmetic.sum(RealSet.of(Range.openClosed(0, 1)), RealSet.of(Range.closed(0, 1))));
        assertEquals(RealSet.of(Range.closedOpen(0, 2)),
                RealSetArithmetic.sum(RealSet.of(Range.closed(0, 1)), RealSet.of(Range.closedOpen(0, 1))));
        assertEquals(RealSet.of(Range.openClosed(0, 2)),
                RealSetArithmetic.sum(RealSet.of(Range.closed(0, 1)), RealSet.of(Range.openClosed(0, 1))));
    }

    @Test
    void infiniteBoundsStayInfinite() {
        assertEquals(RealSet.of(Range.atLeast(-1)), RealSetArithmetic.sum(RealSet.of(Range.atLeast(0)), RealSet.of(Range.closed(-1, 1))));
        assertEquals(RealSet.all(), RealSetArithmetic.shift(RealSet.all(), MAX));
        assertEquals(RealSet.of(Range.atMost(1)), RealSetArithmetic.sum(RealSet.of(Range.closed(0, 1)), RealSet.of(Range.atMost(0))));
        assertEquals(RealSet.all(), RealSetArithmetic.scale(RealSet.all(), -2));
    }

    @Test
    void sumWithAnEmptySetIsEmpty() {
        assertEquals(RealSet.empty(), RealSetArithmetic.sum(RealSet.empty(), RealSet.all()));
    }

    @Test
    void overflowThrows() {
        assertThrows(ArithmeticException.class, () -> RealSetArithmetic.shift(RealSet.ofValues(MAX), MAX));
        assertThrows(ArithmeticException.class, () -> RealSetArithmetic.scale(RealSet.ofValues(MAX), 2));
        assertThrows(ArithmeticException.class, () -> RealSetArithmetic.divide(RealSet.ofValues(MAX), 0.5));
        assertThrows(ArithmeticException.class,
                () -> RealSetArithmetic.sum(RealSet.of(Range.closed(-MAX, MAX)), RealSet.of(Range.closed(-MAX, MAX))));
    }
}
