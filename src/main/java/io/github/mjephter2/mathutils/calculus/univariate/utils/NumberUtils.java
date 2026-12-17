package io.github.mjephter2.mathutils.calculus.univariate.utils;

import lombok.NonNull;
import lombok.experimental.UtilityClass;

import java.util.Arrays;

/**
 * Utility class for number operations
 */
@UtilityClass
public class NumberUtils {

    /** 2⁵³: every whole number below it is exact as a double. */
    private static final double MAX_EXACT_WHOLE = 9007199254740992.0;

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
     * Returns the greatest common divisor of the given whole numbers. Signs are ignored, and the
     * gcd of 0 and n is |n|.
     * @param sortedNums -> whole numbers to find gcd of
     * @return the gcd
     * @throws IllegalArgumentException when a number is not a whole number, or is too large
     *     (2⁵³ or more) to be one exactly as a double
     */
    public static Double gcd(@NonNull final Double[] sortedNums) {
        long result = 0;
        for (final Double num : sortedNums) {
            if (!isWhole(num)) {
                throw new IllegalArgumentException("gcd is only defined for whole numbers below 2^53, not " + num);
            }
            result = gcd(result, Math.abs(num.longValue()));
        }
        return (double) result;
    }

    /** Whether a value is a whole number small enough (below 2⁵³ in size) to be exact. */
    public static boolean isWhole(final double value) {
        return Math.abs(value) < MAX_EXACT_WHOLE && value == Math.rint(value);
    }

    private static long gcd(final long a, final long b) {
        if (a == 0) {
            return b;
        }
        return gcd(b % a, a);
    }

    /**
     * Calculates the least common divisor greater than 1 of the given array of numbers, or 1
     * when there is none
     * @param sortedNums -> numbers to find lcd of
     *                   -> must be sorted in ascending order
     *                   -> must not contain 0
     * @return the lcd
     */
    public static Double lcd(@NonNull final Double[] sortedNums) {
        for (double i = 2.0; i <= sortedNums[0]; i++) {
            double finalI = i;
            if (Arrays.stream(sortedNums).allMatch(num -> num % finalI == 0)) {
                return i;
            }
        }

        return 1.0;
    }
}
