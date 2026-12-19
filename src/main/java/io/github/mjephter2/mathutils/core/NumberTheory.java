package io.github.mjephter2.mathutils.core;


import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Number theory: greatest common divisor and least common multiple of whole numbers held as
 * doubles, and primes of longs.
 */
public final class NumberTheory {

    /**
     * 2⁵³, the limit for exact whole numbers. A double stores 53 significant bits, so every whole
     * number up to 2⁵³ in size has an exact double. Above it the gap between neighbouring doubles
     * grows past 1: 2⁵³ + 1 has no double and rounds to 2⁵³, so a double that large may not be the
     * whole number that was meant, and its gcd could be wrong. Values below the limit also fit in
     * a long, which the gcd uses.
     */
    private static final double MAX_EXACT_WHOLE = 0x1p53;

    /**
     * Bases for which the Miller–Rabin test gives the right answer for every n below 2⁶⁴
     * (the first 12 primes suffice for n below 3.3 · 10²⁴).
     */
    private static final long[] MILLER_RABIN_BASES = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37};

    /**
     * Below this, the square of any smaller number fits in a long (3037000499² is just under
     * Long.MAX_VALUE), so the prime test can use long arithmetic instead of BigInteger.
     */
    private static final long LONG_SQUARE_LIMIT = 3_037_000_500L;

    /**
     * Returns the greatest common divisor of the given whole numbers. Signs are ignored, the gcd
     * of 0 and n is |n|, and the gcd of no numbers is 0.
     * @param numbers -> whole numbers to find the gcd of
     * @return the gcd
     * @throws IllegalArgumentException when a number is not a whole number, or is too large
     *     (2⁵³ or more) to be one exactly as a double
     */
    public static double gcd(final double... numbers) {
        Objects.requireNonNull(numbers, "numbers");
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
     * Returns the least common multiple of the given whole numbers: the smallest number that each
     * of them divides. Signs are ignored, the lcm of any numbers including 0 is 0, and the lcm of
     * no numbers is 1.
     * @param numbers -> whole numbers to find the lcm of
     * @return the lcm
     * @throws IllegalArgumentException when a number is not a whole number, or is too large
     *     (2⁵³ or more) to be one exactly as a double
     * @throws ArithmeticException when the lcm is too large (2⁵³ or more) to be exact as a double
     */
    public static double lcm(final double... numbers) {
        Objects.requireNonNull(numbers, "numbers");
        long result = 1;
        for (final double number : numbers) {
            if (!isWhole(number)) {
                throw new IllegalArgumentException("lcm is only defined for whole numbers below 2^53, not " + number);
            }
            final long value = Math.abs((long) number);
            if (value == 0) {
                result = 0;
            } else if (result != 0) {
                // Both are below 2⁵³, so result / gcd · value is below 2¹⁰⁶ and multiplyExact catches the overflow of a long.
                result = Math.multiplyExact(result / gcd(result, value), value);
                if (result >= MAX_EXACT_WHOLE) {
                    throw new ArithmeticException("The lcm is too large to be exact as a double: " + result);
                }
            }
        }
        return result;
    }

    /**
     * Whether a number is prime: larger than 1 and divisible only by 1 and itself. The answer is
     * exact for every long (a deterministic Miller–Rabin test).
     * @param n -> the number to test
     * @return true when n is prime
     */
    public static boolean isPrime(final long n) {
        if (n < 2) {
            return false;
        }
        for (final long base : MILLER_RABIN_BASES) {
            if (n == base) {
                return true;
            }
            if (n % base == 0) {
                return false;
            }
        }
        // n − 1 = d · 2^s with d odd.
        long d = n - 1;
        int s = 0;
        while (d % 2 == 0) {
            d /= 2;
            s++;
        }
        if (n < LONG_SQUARE_LIMIT) {
            for (final long base : MILLER_RABIN_BASES) {
                if (isWitness(base, d, s, n)) {
                    return false;
                }
            }
            return true;
        }
        final BigInteger modulus = BigInteger.valueOf(n);
        final BigInteger minusOne = modulus.subtract(BigInteger.ONE);
        for (final long base : MILLER_RABIN_BASES) {
            if (isWitness(BigInteger.valueOf(base), BigInteger.valueOf(d), s, modulus, minusOne)) {
                return false;
            }
        }
        return true;
    }

    /**
     * {@return whether a base proves n composite in the Miller–Rabin test, in long arithmetic: n is below
     * {@link #LONG_SQUARE_LIMIT}, so the product of two values below n fits in a long}
     */
    private static boolean isWitness(final long base, final long d, final int s, final long n) {
        long x = modPow(base, d, n);
        if (x == 1 || x == n - 1) {
            return false;
        }
        for (int i = 1; i < s; i++) {
            x = x * x % n;
            if (x == n - 1) {
                return false;
            }
        }
        return true;
    }

    /**
     * base^exponent mod modulus, by repeated squaring; modulus is below {@link #LONG_SQUARE_LIMIT}.
     */
    private static long modPow(final long base, final long exponent, final long modulus) {
        long result = 1;
        long square = base % modulus;
        for (long e = exponent; e > 0; e >>= 1) {
            if ((e & 1) == 1) {
                result = result * square % modulus;
            }
            square = square * square % modulus;
        }
        return result;
    }

    /**
     * {@return whether a base proves n composite in the Miller–Rabin test}
     */
    private static boolean isWitness(final BigInteger base, final BigInteger d, final int s,
                                     final BigInteger modulus, final BigInteger minusOne) {
        BigInteger x = base.modPow(d, modulus);
        if (x.equals(BigInteger.ONE) || x.equals(minusOne)) {
            return false;
        }
        for (int i = 1; i < s; i++) {
            x = x.multiply(x).mod(modulus);
            if (x.equals(minusOne)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The prime factorization of a number: each prime that divides it, in increasing order, with
     * its exponent. 360 = 2³ · 3² · 5 gives {2=3, 3=2, 5=1}, and 1 gives an empty map. The map
     * cannot be changed.
     *
     * <p>Factors are found by trial division up to the square root of what is left, so a number
     * with two large prime factors (both above about 10⁸) can take seconds.
     * @param n -> the number to factor, at least 1
     * @return the primes and their exponents
     * @throws IllegalArgumentException when n is less than 1
     */
    public static Map<Long, Integer> primeFactors(final long n) {
        if (n < 1) {
            throw new IllegalArgumentException("Only numbers of at least 1 have a prime factorization, not " + n);
        }
        final Map<Long, Integer> factors = new LinkedHashMap<>();
        long remaining = n;
        // Try 2, then odd numbers. Each p that divides what is left is prime, as its own factors
        // were divided out before. Stop once what is left is 1 or prime; a composite has a prime
        // factor no larger than its square root, so the loop always reaches one.
        boolean done = remaining == 1 || isPrime(remaining);
        for (long p = 2; !done; p += p == 2 ? 1 : 2) {
            if (remaining % p == 0) {
                do {
                    factors.merge(p, 1, Integer::sum);
                    remaining /= p;
                } while (remaining % p == 0);
                done = remaining == 1 || isPrime(remaining);
            }
        }
        if (remaining > 1) {
            factors.put(remaining, 1);
        }
        return Collections.unmodifiableMap(factors);
    }

    /**
     * Every prime up to a limit, in increasing order, from a sieve of Eratosthenes.
     * @param limit -> the largest number to consider
     * @return the primes p with 2 ≤ p ≤ limit; empty when the limit is below 2. The list cannot
     *     be changed.
     */
    public static List<Long> primesUpTo(final int limit) {
        if (limit < 2) {
            return List.of();
        }
        final boolean[] composite = new boolean[limit + 1];
        final List<Long> primes = new ArrayList<>();
        for (int i = 2; i <= limit; i++) {
            if (!composite[i]) {
                primes.add((long) i);
                for (long multiple = (long) i * i; multiple <= limit; multiple += i) {
                    composite[(int) multiple] = true;
                }
            }
        }
        return Collections.unmodifiableList(primes);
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

    private NumberTheory() {
    }
}
