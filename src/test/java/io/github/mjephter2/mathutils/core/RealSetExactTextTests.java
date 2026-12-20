package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link RealSet#toString(Map)}, which writes a set with exact bounds.
 */
class RealSetExactTextTests {

    private static final ExactNumber ROOT2 = ExactNumber.of(2L).sqrt().orElseThrow();

    private static final Map<Double, ExactNumber> EXACT = Map.of(-Math.sqrt(2), ROOT2.negate(), Math.sqrt(2), ROOT2,
            1.0 / 3, ExactNumber.fraction(1, 3));

    @Test
    void boundsWithExactValuesAreWrittenExactly() {
        assertEquals("(-√2, √2)", RealSet.of(Range.open(-Math.sqrt(2), Math.sqrt(2))).toString(EXACT));
        assertEquals("(-∞, -√2] ∪ {1/3} ∪ [√2, ∞)", RealSet.of(Range.atMost(-Math.sqrt(2)),
                Range.closed(1.0 / 3, 1.0 / 3), Range.atLeast(Math.sqrt(2))).toString(EXACT));
    }

    @Test
    void boundsWithoutExactValuesAreWrittenAsDoubles() {
        assertEquals("[1/3, 2.0)", RealSet.of(Range.closedOpen(1.0 / 3, 2)).toString(EXACT));
        assertEquals("[0.3333333333333333, 2.0)", RealSet.of(Range.closedOpen(1.0 / 3, 2)).toString(Map.of()));
    }

    @Test
    void withNoExactValuesItMatchesToString() {
        final RealSet set = RealSet.of(Range.open(-1, 0), Range.closed(2, 2), Range.atLeast(5));
        assertEquals(set.toString(), set.toString(Map.of()));
    }

    @Test
    void theEmptySetAndTheWholeLine() {
        assertEquals("∅", RealSet.empty().toString(EXACT));
        assertEquals("(-∞, ∞)", RealSet.all().toString(EXACT));
    }

    @Test
    void negativeZeroFindsTheExactValueOfZero() {
        assertEquals("(0, 1.0)", RealSet.of(Range.open(-0.0, 1)).toString(Map.of(0.0, ExactNumber.ZERO)));
    }

    @Test
    void aMissingMapThrows() {
        assertThrows(NullPointerException.class, () -> RealSet.all().toString(null));
    }
}
