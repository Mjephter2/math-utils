package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NumberTheoryTests {

    @Test
    public void gcdOfWholeNumbers() {
        assertEquals(20.0, NumberTheory.gcd(20.0, 40.0, 100.0), 0.0);
        assertEquals(1.0, NumberTheory.gcd(2.0, 3.0, 4.0, 5.0), 0.0);
        assertEquals(6.0, NumberTheory.gcd(48.0, 18.0), 0.0);
    }

    @Test
    public void gcdOfOneNumberIsItsSize() {
        assertEquals(7.0, NumberTheory.gcd(-7.0), 0.0);
    }

    @Test
    public void gcdOfNoNumbersIsZero() {
        assertEquals(0.0, NumberTheory.gcd(), 0.0);
    }

    @Test
    public void gcdIgnoresSigns() {
        assertEquals(4.0, NumberTheory.gcd(-8.0, 12.0), 0.0);
        assertEquals(4.0, NumberTheory.gcd(-8.0, -12.0), 0.0);
    }

    @Test
    public void gcdOfZeroAndANumberIsTheNumber() {
        assertEquals(6.0, NumberTheory.gcd(0.0, 6.0), 0.0);
        assertEquals(0.0, NumberTheory.gcd(0.0, 0.0), 0.0);
    }

    @Test
    public void gcdOfDecimalsThrows() {
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(2.0, 3.7, 4.0));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(0.5, 1.5));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(Double.NaN));
    }

    @Test
    public void gcdOfNumbersTooLargeToBeExactThrows() {
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(1e16, 2e16));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.gcd(Double.POSITIVE_INFINITY));
    }

    @Test
    public void gcdOfANullArrayThrows() {
        assertThrows(NullPointerException.class, () -> NumberTheory.gcd((double[]) null));
    }

    @Test
    public void isWhole() {
        assertTrue(NumberTheory.isWhole(-12.0));
        assertTrue(NumberTheory.isWhole(0.0));
        assertTrue(NumberTheory.isWhole(9007199254740991.0));
        assertFalse(NumberTheory.isWhole(3.7));
        assertFalse(NumberTheory.isWhole(Double.NaN));
        assertFalse(NumberTheory.isWhole(Double.NEGATIVE_INFINITY));
        assertFalse(NumberTheory.isWhole(9007199254740992.0));
        assertFalse(NumberTheory.isWhole(-9007199254740992.0));
    }

    @Test
    public void lcmOfWholeNumbers() {
        assertEquals(12.0, NumberTheory.lcm(4.0, 6.0), 0.0);
        assertEquals(60.0, NumberTheory.lcm(2.0, 3.0, 4.0, 5.0), 0.0);
        assertEquals(2520.0, NumberTheory.lcm(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), 0.0);
    }

    @Test
    public void lcmOfOneNumberIsItsSize() {
        assertEquals(7.0, NumberTheory.lcm(-7.0), 0.0);
    }

    @Test
    public void lcmOfNoNumbersIsOne() {
        assertEquals(1.0, NumberTheory.lcm(), 0.0);
    }

    @Test
    public void lcmIgnoresSigns() {
        assertEquals(24.0, NumberTheory.lcm(-8.0, 12.0), 0.0);
        assertEquals(24.0, NumberTheory.lcm(-8.0, -12.0), 0.0);
    }

    @Test
    public void lcmWithZeroIsZero() {
        assertEquals(0.0, NumberTheory.lcm(0.0, 6.0), 0.0);
        assertEquals(0.0, NumberTheory.lcm(6.0, 0.0, 4.0), 0.0);
        assertEquals(0.0, NumberTheory.lcm(0.0), 0.0);
    }

    @Test
    public void lcmTimesGcdIsTheProduct() {
        for (int a = 1; a <= 30; a++) {
            for (int b = 1; b <= 30; b++) {
                assertEquals((double) a * b, NumberTheory.lcm(a, b) * NumberTheory.gcd(a, b), 0.0);
            }
        }
    }

    @Test
    public void lcmJustBelowTheLimitIsExact() {
        assertEquals(9007199254740990.0, NumberTheory.lcm(4503599627370495.0, 2.0), 0.0);
    }

    @Test
    public void lcmTooLargeToBeExactThrows() {
        final ArithmeticException error = assertThrows(ArithmeticException.class,
                () -> NumberTheory.lcm(4503599627370497.0, 2.0));
        assertEquals("The lcm is too large to be exact as a double: 9007199254740994", error.getMessage());
    }

    @Test
    public void lcmPastALongThrows() {
        assertThrows(ArithmeticException.class, () -> NumberTheory.lcm(4503599627370497.0, 4503599627370495.0));
    }

    @Test
    public void lcmOfDecimalsThrows() {
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.lcm(2.0, 3.7));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.lcm(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.lcm(1e16));
    }

    @Test
    public void lcmOfANullArrayThrows() {
        assertThrows(NullPointerException.class, () -> NumberTheory.lcm((double[]) null));
    }

    @Test
    public void smallPrimes() {
        final List<Long> primes = new ArrayList<>();
        for (long n = -5; n <= 50; n++) {
            if (NumberTheory.isPrime(n)) {
                primes.add(n);
            }
        }
        assertEquals(List.of(2L, 3L, 5L, 7L, 11L, 13L, 17L, 19L, 23L, 29L, 31L, 37L, 41L, 43L, 47L), primes);
    }

    @Test
    public void isPrimeAgreesWithTheSieve() {
        final List<Long> sieve = NumberTheory.primesUpTo(100_000);
        int count = 0;
        for (long n = 0; n <= 100_000; n++) {
            if (NumberTheory.isPrime(n)) {
                assertEquals(sieve.get(count), n);
                count++;
            }
        }
        assertEquals(sieve.size(), count);
        assertEquals(9592, count);
    }

    @Test
    public void largePrimes() {
        assertTrue(NumberTheory.isPrime(1_000_000_007L));
        assertTrue(NumberTheory.isPrime(2305843009213693951L));
        assertTrue(NumberTheory.isPrime(9223372036854775783L));
    }

    @Test
    public void numbersThatFoolWeakerPrimeTestsAreNotPrime() {
        assertFalse(NumberTheory.isPrime(561));
        assertFalse(NumberTheory.isPrime(3215031751L));
        assertFalse(NumberTheory.isPrime(1000003L * 1000033L));
        assertFalse(NumberTheory.isPrime(Long.MAX_VALUE));
        assertFalse(NumberTheory.isPrime(Long.MIN_VALUE));
    }

    @Test
    public void primeFactors() {
        assertEquals(Map.of(2L, 3, 3L, 2, 5L, 1), NumberTheory.primeFactors(360));
        assertEquals(List.of(2L, 3L, 5L), List.copyOf(NumberTheory.primeFactors(360).keySet()));
        assertEquals(Map.of(2L, 1, 7L, 1, 13L, 1), NumberTheory.primeFactors(182));
    }

    @Test
    public void primeFactorsOfOneIsEmpty() {
        assertEquals(Map.of(), NumberTheory.primeFactors(1));
    }

    @Test
    public void primeFactorsOfAPrimeIsItself() {
        assertEquals(Map.of(13L, 1), NumberTheory.primeFactors(13));
        assertEquals(Map.of(9223372036854775783L, 1), NumberTheory.primeFactors(9223372036854775783L));
    }

    @Test
    public void primeFactorsOfAPrimePower() {
        assertEquals(Map.of(2L, 62), NumberTheory.primeFactors(1L << 62));
        assertEquals(Map.of(3L, 4), NumberTheory.primeFactors(81));
    }

    @Test
    public void primeFactorsOfLargeNumbers() {
        assertEquals(Map.of(1000003L, 1, 1000033L, 1), NumberTheory.primeFactors(1000003L * 1000033L));
        assertEquals(Map.of(7L, 2, 73L, 1, 127L, 1, 337L, 1, 92737L, 1, 649657L, 1), NumberTheory.primeFactors(Long.MAX_VALUE));
        assertEquals(Map.of(151L, 1, 751L, 1, 28351L, 1), NumberTheory.primeFactors(3215031751L));
    }

    @Test
    public void primeFactorsMultiplyBackToTheNumber() {
        for (long n = 1; n <= 2000; n++) {
            long product = 1;
            for (final Map.Entry<Long, Integer> factor : NumberTheory.primeFactors(n).entrySet()) {
                assertTrue(NumberTheory.isPrime(factor.getKey()));
                for (int i = 0; i < factor.getValue(); i++) {
                    product *= factor.getKey();
                }
            }
            assertEquals(n, product);
        }
    }

    @Test
    public void primeFactorsCannotBeChanged() {
        assertThrows(UnsupportedOperationException.class, () -> NumberTheory.primeFactors(12).put(5L, 1));
    }

    @Test
    public void primeFactorsOfLessThanOneThrows() {
        assertThrows(IllegalArgumentException.class, () -> NumberTheory.primeFactors(0));
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> NumberTheory.primeFactors(-12));
        assertEquals("Only numbers of at least 1 have a prime factorization, not -12", error.getMessage());
    }

    @Test
    public void primesUpTo() {
        assertEquals(List.of(2L, 3L, 5L, 7L, 11L, 13L, 17L, 19L), NumberTheory.primesUpTo(20));
        assertEquals(List.of(2L, 3L, 5L, 7L, 11L, 13L, 17L, 19L, 23L), NumberTheory.primesUpTo(23));
        assertEquals(List.of(2L), NumberTheory.primesUpTo(2));
    }

    @Test
    public void primesUpToBelowTwoIsEmpty() {
        assertEquals(List.of(), NumberTheory.primesUpTo(1));
        assertEquals(List.of(), NumberTheory.primesUpTo(0));
        assertEquals(List.of(), NumberTheory.primesUpTo(-10));
    }

    @Test
    public void primesUpToCannotBeChanged() {
        assertThrows(UnsupportedOperationException.class, () -> NumberTheory.primesUpTo(10).add(11L));
    }

    @Test
    public void primesUpToAMillion() {
        final List<Long> primes = NumberTheory.primesUpTo(1_000_000);
        assertEquals(78498, primes.size());
        assertEquals(999983L, primes.get(primes.size() - 1));
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    public void primesUpToTenMillion() {
        assertEquals(664_579, NumberTheory.primesUpTo(10_000_000).size());
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    public void isPrimeOnTheHundredThousandLargestLongs() {
        int count = 0;
        for (long n = Long.MAX_VALUE - 100_000; n < Long.MAX_VALUE; n++) {
            if (NumberTheory.isPrime(n)) {
                count++;
            }
        }
        assertEquals(2_303, count);
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    public void isPrimeOnTheFirstMillionNumbersAgreesWithTheSieve() {
        final List<Long> primes = NumberTheory.primesUpTo(1_000_000);
        int index = 0;
        for (long n = 0; n <= 1_000_000; n++) {
            final boolean prime = index < primes.size() && primes.get(index) == n;
            assertEquals(prime, NumberTheory.isPrime(n));
            if (prime) {
                index++;
            }
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    public void primeFactorsOfTheFirstMillionNumbers() {
        long exponentSum = 0;
        for (long n = 1; n <= 1_000_000; n++) {
            for (final int exponent : NumberTheory.primeFactors(n).values()) {
                exponentSum += exponent;
            }
        }
        assertEquals(3_626_619, exponentSum);
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    public void primeFactorsOfAProductOfTwoPrimesNearABillion() {
        assertEquals(Map.of(999_999_929L, 1, 999_999_937L, 1), NumberTheory.primeFactors(999_999_929L * 999_999_937L));
    }
}
