package io.github.mjephter2.mathutils.core;

import lombok.NonNull;
import lombok.experimental.UtilityClass;

/**
 * Number theory on whole numbers held as doubles.
 */
@UtilityClass
public class NumberTheory {

    /**
     * 2⁵³, the limit for exact whole numbers. A double stores 53 significant bits, so every whole
     * number up to 2⁵³ in size has an exact double. Above it the gap between neighbouring doubles
     * grows past 1: 2⁵³ + 1 has no double and rounds to 2⁵³, so a double that large may not be the
     * whole number that was meant, and its gcd could be wrong. Values below the limit also fit in
     * a long, which the gcd uses.
     */
    private static final double MAX_EXACT_WHOLE = 0x1p53;

    /**
     * Returns the greatest common divisor of the given whole numbers. Signs are ignored, the gcd
     * of 0 and n is |n|, and the gcd of no numbers is 0.
     * @param numbers -> whole numbers to find the gcd of
     * @return the gcd
     * @throws IllegalArgumentException when a number is not a whole number, or is too large
     *     (2⁵³ or more) to be one exactly as a double
     */
    public static double gcd(@NonNull final double... numbers) {
        long result = 0;
        for (final double number : numbers) {
            if (!isWhole(number)) {
                throw new IllegalArgumentException("gcd is only defined for whole numbers below 2^53, not " + number);
            }
            result = gcd(result, Math.abs((long) number));
        }
        return result;
    }

    /**
     * Whether a value is a whole number small enough (below 2⁵³ in size) to be exact as a double.
     * @param value -> the value to check
     * @return true when the value is such a whole number
     */
    public static boolean isWhole(final double value) {
        return Math.abs(value) < MAX_EXACT_WHOLE && value == Math.rint(value);
    }

    private static long gcd(final long a, final long b) {
        if (a == 0) {
            return b;
        }
        return gcd(b % a, a);
    }
}
