package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests which of the known exact values a bound of a set is given.
 */
class ExactBoundsLookupTests {

    private static ExactNumber sqrt(final long value) {
        return ExactNumber.of(value).sqrt().orElseThrow();
    }

    @Test
    void aBoundTakesTheKnownValueItIsTheDoubleOf() {
        final RealSet set = RealSet.of(Range.closed(-Math.sqrt(2), Math.sqrt(3)));
        assertEquals(Map.of(-Math.sqrt(2), sqrt(2).negate(), Math.sqrt(3), sqrt(3)),
                ExactBounds.of(set, List.of(sqrt(3), sqrt(5), sqrt(2).negate(), sqrt(2))));
    }

    @Test
    void aBoundAFewUnitsInTheLastPlaceAwayStillTakesTheKnownValue() {
        final double above = Math.sqrt(2) + 3 * Math.ulp(Math.sqrt(2));
        final double tooFar = Math.sqrt(3) + 6 * Math.ulp(Math.sqrt(3));
        assertEquals(Map.of(above, sqrt(2)),
                ExactBounds.of(RealSet.of(Range.closed(above, tooFar)), List.of(sqrt(2), sqrt(3))));
    }

    @Test
    void aBoundTakesTheNearestOfSeveralKnownValues() {
        // the double of the first value is one unit in the last place from the bound, that of the second is the bound
        final double bound = Math.nextUp(0.5);
        final ExactNumber half = ExactNumber.fraction(1, 2);
        final ExactNumber justAbove = ExactNumber.fraction((1L << 52) + 1, 1L << 53);
        assertEquals(bound, justAbove.doubleValue());
        assertEquals(Map.of(bound, justAbove),
                ExactBounds.of(RealSet.of(Range.atLeast(bound)), List.of(half, justAbove)));
    }

    @Test
    void aBoundOfZeroTakesZero() {
        assertEquals(Map.of(0.0, ExactNumber.ZERO),
                ExactBounds.of(RealSet.of(Range.atLeast(0)), List.of(sqrt(2), ExactNumber.ZERO)));
    }

    @Test
    void manyBoundsAreFoundAmongManyValuesQuickly() {
        // {√1} ∪ {√2} ∪ ... ∪ {√20000}
        final List<ExactNumber> known = new ArrayList<>();
        final List<Range> points = new ArrayList<>();
        for (int n = 1; n <= 20_000; n++) {
            known.add(sqrt(n));
            points.add(Range.singleton(Math.sqrt(n)));
        }
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            final Map<Double, ExactNumber> exact = ExactBounds.of(RealSet.of(points), known);
            assertEquals(20_000, exact.size());
            assertEquals(sqrt(19_997), exact.get(Math.sqrt(19_997)));
        });
    }
}
