package io.github.mjephter2.mathutils.core;

import lombok.experimental.UtilityClass;

import java.math.BigInteger;

/**
 * Counting: factorials, combinations and permutations. Results are exact, as a
 * {@link BigInteger}, since they outgrow a long quickly (21! already does).
 */
@UtilityClass
public class Combinatorics {

    /**
     * Ranges shorter than this are multiplied one factor at a time.
     */
    private static final int PRODUCT_RUN = 32;

    /**
     * n!, the product 1 · 2 · … · n: the number of orders of n distinct things. 0! is 1.
     * @param n -> how many things, at least 0
     * @return n!
     * @throws IllegalArgumentException when n is negative
     */
    public static BigInteger factorial(final long n) {
        requireNonNegative("n", n);
        return fallingFactorial(n, n);
    }

    /**
     * n choose k, C(n, k) = n! / (k! (n − k)!): the number of ways to choose k of n distinct things
     * when order does not matter. It is 0 when k is larger than n.
     * @param n -> how many things to choose from, at least 0
     * @param k -> how many to choose, at least 0
     * @return C(n, k)
     * @throws IllegalArgumentException when n or k is negative
     */
    public static BigInteger binomial(final long n, final long k) {
        requireNonNegative("n", n);
        requireNonNegative("k", k);
        if (k > n) {
            return BigInteger.ZERO;
        }
        // C(n, k) = C(n, n − k) = n · (n − 1) · … · (n − k + 1) / k!, with k the smaller of the two.
        final long smaller = Math.min(k, n - k);
        return product(n - smaller + 1, n).divide(product(1, smaller));
    }

    /**
     * P(n, k) = n! / (n − k)!: the number of ways to arrange k of n distinct things in order. It is
     * 0 when k is larger than n, and P(n, n) is n!.
     * @param n -> how many things to choose from, at least 0
     * @param k -> how many to arrange, at least 0
     * @return P(n, k)
     * @throws IllegalArgumentException when n or k is negative
     */
    public static BigInteger permutations(final long n, final long k) {
        requireNonNegative("n", n);
        requireNonNegative("k", k);
        if (k > n) {
            return BigInteger.ZERO;
        }
        return fallingFactorial(n, k);
    }

    /**
     * n · (n − 1) · … · (n − k + 1), k factors; 1 when k is 0.
     */
    private static BigInteger fallingFactorial(final long n, final long k) {
        return product(n - k + 1, n);
    }

    /**
     * The product of the whole numbers from low to high, 1 when low is above high. Low must be at
     * least 1. The range is split in halves and the halves multiplied, so the numbers multiplied
     * together stay close in size, which BigInteger multiplies much faster than a huge number by a
     * small one.
     */
    private static BigInteger product(final long low, final long high) {
        if (high - low < PRODUCT_RUN) {
            BigInteger result = BigInteger.ONE;
            for (long factor = high; factor >= low; factor--) {
                result = result.multiply(BigInteger.valueOf(factor));
            }
            return result;
        }
        final long middle = low + (high - low) / 2;
        return product(low, middle).multiply(product(middle + 1, high));
    }

    private static void requireNonNegative(final String name, final long value) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be negative, but was " + value);
        }
    }
}
