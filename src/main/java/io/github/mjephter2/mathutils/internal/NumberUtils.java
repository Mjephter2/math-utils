package io.github.mjephter2.mathutils.internal;


import java.util.Arrays;
import java.util.Objects;

/**
 * Utility class for number operations
 */
public final class NumberUtils {

    /**
     * {@return value · 2^scaleFactor, as {@link Math#scalb(double, int)} gives it, with 0 (and -0)
     * staying as it is for every scale factor} TeaVM's Math.scalb, which the MathTrails site runs
     * on, turns 0 into a nonzero number when the scale factor is above 52, so code that scales a
     * matrix or vector by a power of two goes through this method.
     * @param value the number to scale
     * @param scaleFactor the power of two to scale it by
     */
    public static double scalb(final double value, final int scaleFactor) {
        return value == 0.0 ? value : Math.scalb(value, scaleFactor);
    }

    /**
     * Rounds the given value to the given number of decimal places
     * @param value -> value to round
     * @param places -> number of decimal places
     * @return the rounded value
     */
    public static double round(final double value, final int places) {
        final double scale = Math.pow(10, places);
        return Math.round(value * scale) / scale;
    }

    /**
     * Calculates the least common divisor greater than 1 of the given array of numbers, or 1
     * when there is none
     * @param sortedNums -> numbers to find lcd of
     *                   -> must be sorted in ascending order
     *                   -> must not contain 0
     * @return the lcd
     */
    public static Double lcd(final Double[] sortedNums) {
        Objects.requireNonNull(sortedNums, "sortedNums");
        for (double i = 2.0; i <= sortedNums[0]; i++) {
            double finalI = i;
            if (Arrays.stream(sortedNums).allMatch(num -> num % finalI == 0)) {
                return i;
            }
        }

        return 1.0;
    }

    private NumberUtils() {
    }
}
