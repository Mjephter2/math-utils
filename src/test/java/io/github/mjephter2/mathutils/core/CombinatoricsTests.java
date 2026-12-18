package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.sets.FiniteSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigInteger;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CombinatoricsTests {

    private static BigInteger big(final String digits) {
        return new BigInteger(digits);
    }

    @Nested
    class Factorial {

        @Test
        void smallFactorials() {
            final long[] expected = {1, 1, 2, 6, 24, 120, 720, 5040};
            for (int n = 0; n < expected.length; n++) {
                assertEquals(BigInteger.valueOf(expected[n]), Combinatorics.factorial(n));
            }
        }

        @Test
        void largestFactorialThatFitsInALong() {
            assertEquals(BigInteger.valueOf(2_432_902_008_176_640_000L), Combinatorics.factorial(20));
        }

        @Test
        void factorialsPastALongAreExact() {
            assertEquals(big("51090942171709440000"), Combinatorics.factorial(21));
            assertEquals(big("93326215443944152681699238856266700490715968264381621468592963895217599993229915608941463976156518286253697920827223758251185210916864000000000000000000000000"),
                    Combinatorics.factorial(100));
        }

        @Test
        void eachFactorialIsNTimesThePrevious() {
            for (long n = 1; n <= 30; n++) {
                assertEquals(Combinatorics.factorial(n - 1).multiply(BigInteger.valueOf(n)), Combinatorics.factorial(n));
            }
        }

        @Test
        void negativeThrows() {
            final IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> Combinatorics.factorial(-1));
            assertEquals("n must not be negative, but was -1", error.getMessage());
        }
    }

    @Nested
    class Binomial {

        @Test
        void pascalsTriangle() {
            assertEquals(BigInteger.ONE, Combinatorics.binomial(0, 0));
            assertEquals(BigInteger.valueOf(10), Combinatorics.binomial(5, 2));
            assertEquals(BigInteger.valueOf(10), Combinatorics.binomial(5, 3));
            assertEquals(BigInteger.valueOf(252), Combinatorics.binomial(10, 5));
            assertEquals(BigInteger.valueOf(2_598_960), Combinatorics.binomial(52, 5));
        }

        @Test
        void choosingNoneOrAll() {
            assertEquals(BigInteger.ONE, Combinatorics.binomial(7, 0));
            assertEquals(BigInteger.ONE, Combinatorics.binomial(7, 7));
            assertEquals(BigInteger.valueOf(7), Combinatorics.binomial(7, 1));
            assertEquals(BigInteger.valueOf(7), Combinatorics.binomial(7, 6));
        }

        @Test
        void choosingMoreThanThereAreIsZero() {
            assertEquals(BigInteger.ZERO, Combinatorics.binomial(3, 4));
            assertEquals(BigInteger.ZERO, Combinatorics.binomial(0, 1));
        }

        @Test
        void pascalsRule() {
            for (long n = 1; n <= 30; n++) {
                for (long k = 1; k < n; k++) {
                    assertEquals(Combinatorics.binomial(n - 1, k - 1).add(Combinatorics.binomial(n - 1, k)),
                            Combinatorics.binomial(n, k));
                }
            }
        }

        @Test
        void matchesTheFactorialFormula() {
            for (long n = 0; n <= 20; n++) {
                for (long k = 0; k <= n; k++) {
                    final BigInteger formula = Combinatorics.factorial(n)
                            .divide(Combinatorics.factorial(k).multiply(Combinatorics.factorial(n - k)));
                    assertEquals(formula, Combinatorics.binomial(n, k));
                }
            }
        }

        @Test
        void largeValuesAreExact() {
            assertEquals(big("100891344545564193334812497256"), Combinatorics.binomial(100, 50));
        }

        @Test
        void largeNWithSmallKIsQuick() {
            assertEquals(big("4999999950000000"), Combinatorics.binomial(100_000_000L, 2));
            assertEquals(BigInteger.valueOf(Long.MAX_VALUE), Combinatorics.binomial(Long.MAX_VALUE, Long.MAX_VALUE - 1));
        }

        @Test
        void countsTheSubsetsOfEachSize() {
            final FiniteSet<Integer> set = FiniteSet.of(1, 2, 3, 4, 5, 6, 7);
            for (int k = 0; k <= 7; k++) {
                assertEquals(BigInteger.valueOf(set.subsetsOfSize(k).cardinality()), Combinatorics.binomial(7, k));
            }
        }

        @Test
        void negativeThrows() {
            assertEquals("n must not be negative, but was -1",
                    assertThrows(IllegalArgumentException.class, () -> Combinatorics.binomial(-1, 0)).getMessage());
            assertEquals("k must not be negative, but was -2",
                    assertThrows(IllegalArgumentException.class, () -> Combinatorics.binomial(5, -2)).getMessage());
        }
    }

    @Nested
    class Permutations {

        @Test
        void smallPermutations() {
            assertEquals(BigInteger.valueOf(20), Combinatorics.permutations(5, 2));
            assertEquals(BigInteger.valueOf(60), Combinatorics.permutations(5, 3));
            assertEquals(BigInteger.valueOf(5040), Combinatorics.permutations(10, 4));
        }

        @Test
        void arrangingNoneIsOne() {
            assertEquals(BigInteger.ONE, Combinatorics.permutations(5, 0));
            assertEquals(BigInteger.ONE, Combinatorics.permutations(0, 0));
        }

        @Test
        void arrangingAllIsTheFactorial() {
            for (long n = 0; n <= 15; n++) {
                assertEquals(Combinatorics.factorial(n), Combinatorics.permutations(n, n));
            }
        }

        @Test
        void arrangingMoreThanThereAreIsZero() {
            assertEquals(BigInteger.ZERO, Combinatorics.permutations(3, 4));
        }

        @Test
        void isTheBinomialTimesKFactorial() {
            for (long n = 0; n <= 15; n++) {
                for (long k = 0; k <= n; k++) {
                    assertEquals(Combinatorics.binomial(n, k).multiply(Combinatorics.factorial(k)), Combinatorics.permutations(n, k));
                }
            }
        }

        @Test
        void largeNWithSmallKIsQuick() {
            assertEquals(BigInteger.valueOf(Long.MAX_VALUE), Combinatorics.permutations(Long.MAX_VALUE, 1));
        }

        @Test
        void negativeThrows() {
            assertThrows(IllegalArgumentException.class, () -> Combinatorics.permutations(-1, 0));
            assertThrows(IllegalArgumentException.class, () -> Combinatorics.permutations(5, -1));
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeInputs {

        @Test
        void factorialOfAHundredThousand() {
            final BigInteger result = Combinatorics.factorial(100_000);
            assertEquals(456_574, result.toString().length());
            // 100000! ends in 24999 zeros, one for each factor 5 in 1 to 100000.
            assertEquals(24_999, trailingZeros(result));
        }

        @Test
        void binomialOfAHundredThousandChooseFiftyThousand() {
            final BigInteger result = Combinatorics.binomial(100_000, 50_000);
            assertEquals(30_101, result.toString().length());
            assertEquals(result, Combinatorics.binomial(100_000, 50_000 - 1).multiply(BigInteger.valueOf(50_001))
                    .divide(BigInteger.valueOf(50_000)));
        }

        @Test
        void permutationsOfAHundredThousandTakeFiftyThousand() {
            assertEquals(Combinatorics.binomial(100_000, 50_000).multiply(Combinatorics.factorial(50_000)),
                    Combinatorics.permutations(100_000, 50_000));
        }

        private int trailingZeros(final BigInteger value) {
            final String digits = value.toString();
            int zeros = 0;
            while (digits.charAt(digits.length() - 1 - zeros) == '0') {
                zeros++;
            }
            return zeros;
        }
    }
}
