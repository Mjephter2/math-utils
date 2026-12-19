package io.github.mjephter2.mathutils.core;

import java.util.List;

/**
 * Ranges that tests compare results with.
 */
public final class TestRanges {

    private TestRanges() {
    }

    /** Every real number except the value: (-∞, value) and (value, ∞). */
    public static List<Range> allExcept(final double value) {
        return List.of(Range.lessThan(value), Range.greaterThan(value));
    }
}
