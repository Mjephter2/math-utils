package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NumberStringsTests {

    private static final String[] NOT_WHOLE_NUMBERS = {
        "", "+", "-", " 1", "1 ", "1.5", "1e3", "1_000", "1,000", "--1", "+-1", "0x10", "abc",
        "١٢", // Arabic-Indic digits
        "１２" // full-width digits
    };

    /**
     * A random string of the given number of digits whose first digit is not zero.
     */
    private static String randomDigits(final int count, final long seed) {
        final Random random = new Random(seed);
        final StringBuilder digits = new StringBuilder(count);
        digits.append((char) ('1' + random.nextInt(9)));
        for (int i = 1; i < count; i++) {
            digits.append((char) ('0' + random.nextInt(10)));
        }
        return digits.toString();
    }

    @Nested
    class Addition {

        @Test
        void addsSmallNumbers() {
            assertEquals("19", NumberStrings.add("12", "7"));
            assertEquals("0", NumberStrings.add("0", "0"));
        }

        @Test
        void carriesAcrossEveryDigit() {
            assertEquals("1000000000000000000000000000000",
                    NumberStrings.add("999999999999999999999999999999", "1"));
        }

        @Test
        void addsPastTheRangeOfALong() {
            assertEquals("18446744073709551614",
                    NumberStrings.add(String.valueOf(Long.MAX_VALUE), String.valueOf(Long.MAX_VALUE)));
        }

        @Test
        void addsNegativeNumbers() {
            assertEquals("-5", NumberStrings.add("-12", "7"));
            assertEquals("5", NumberStrings.add("12", "-7"));
            assertEquals("-19", NumberStrings.add("-12", "-7"));
            assertEquals("0", NumberStrings.add("-12", "12"));
        }
    }

    @Nested
    class Subtraction {

        @Test
        void subtractsSmallNumbers() {
            assertEquals("5", NumberStrings.subtract("12", "7"));
            assertEquals("-5", NumberStrings.subtract("7", "12"));
        }

        @Test
        void borrowsAcrossEveryDigit() {
            assertEquals("999999999999999999999999999999",
                    NumberStrings.subtract("1000000000000000000000000000000", "1"));
        }

        @Test
        void subtractsNegativeNumbers() {
            assertEquals("19", NumberStrings.subtract("12", "-7"));
            assertEquals("-5", NumberStrings.subtract("-12", "-7"));
        }

        @Test
        void aNumberMinusItselfIsZero() {
            assertEquals("0", NumberStrings.subtract("123456789012345678901234567890",
                    "123456789012345678901234567890"));
        }
    }

    @Nested
    class Multiplication {

        @Test
        void multipliesSmallNumbers() {
            assertEquals("84", NumberStrings.multiply("12", "7"));
            assertEquals("0", NumberStrings.multiply("12", "0"));
        }

        @Test
        void multipliesPastTheRangeOfALong() {
            assertEquals("85070591730234615847396907784232501249",
                    NumberStrings.multiply(String.valueOf(Long.MAX_VALUE), String.valueOf(Long.MAX_VALUE)));
        }

        @Test
        void signOfTheProduct() {
            assertEquals("-84", NumberStrings.multiply("-12", "7"));
            assertEquals("-84", NumberStrings.multiply("12", "-7"));
            assertEquals("84", NumberStrings.multiply("-12", "-7"));
        }

        @Test
        void zeroTimesANegativeNumberIsPlainZero() {
            assertEquals("0", NumberStrings.multiply("0", "-7"));
        }
    }

    @Nested
    class Division {

        @Test
        void dividesExactly() {
            assertEquals("12", NumberStrings.divide("84", "7"));
        }

        @Test
        void roundsTowardZero() {
            assertEquals("3", NumberStrings.divide("7", "2"));
            assertEquals("-3", NumberStrings.divide("-7", "2"));
            assertEquals("-3", NumberStrings.divide("7", "-2"));
            assertEquals("3", NumberStrings.divide("-7", "-2"));
            assertEquals("0", NumberStrings.divide("1", "2"));
        }

        @Test
        void remainderHasTheSignOfTheDividend() {
            assertEquals("1", NumberStrings.remainder("7", "2"));
            assertEquals("-1", NumberStrings.remainder("-7", "2"));
            assertEquals("1", NumberStrings.remainder("7", "-2"));
            assertEquals("0", NumberStrings.remainder("84", "7"));
        }

        @Test
        void quotientAndRemainderRebuildTheDividend() {
            final String a = "-123456789012345678901234567890";
            final String b = "987654321";
            final String rebuilt = NumberStrings.add(
                    NumberStrings.multiply(b, NumberStrings.divide(a, b)), NumberStrings.remainder(a, b));
            assertEquals(a, rebuilt);
        }

        @Test
        void modIsNeverNegative() {
            assertEquals("1", NumberStrings.mod("7", "3"));
            assertEquals("2", NumberStrings.mod("-7", "3"));
            assertEquals("0", NumberStrings.mod("-9", "3"));
        }

        @Test
        void divisionByZeroIsRejected() {
            assertThrows(ArithmeticException.class, () -> NumberStrings.divide("7", "0"));
            assertThrows(ArithmeticException.class, () -> NumberStrings.remainder("7", "-0"));
        }

        @Test
        void modulusMustBePositive() {
            final ArithmeticException zero =
                    assertThrows(ArithmeticException.class, () -> NumberStrings.mod("7", "0"));
            assertEquals("The modulus must be positive, but was 0", zero.getMessage());
            assertThrows(ArithmeticException.class, () -> NumberStrings.mod("7", "-3"));
        }
    }

    @Nested
    class Powers {

        @Test
        void raisesToAPower() {
            assertEquals("1024", NumberStrings.pow("2", 10));
            assertEquals("-27", NumberStrings.pow("-3", 3));
            assertEquals("81", NumberStrings.pow("-3", 4));
        }

        @Test
        void powerZeroIsOne() {
            assertEquals("1", NumberStrings.pow("12", 0));
            assertEquals("1", NumberStrings.pow("0", 0));
        }

        @Test
        void powersPastTheRangeOfALong() {
            assertEquals("1267650600228229401496703205376", NumberStrings.pow("2", 100));
        }

        @Test
        void negativeExponentIsRejected() {
            final ArithmeticException thrown =
                    assertThrows(ArithmeticException.class, () -> NumberStrings.pow("2", -1));
            assertEquals("The exponent must not be negative, but was -1", thrown.getMessage());
        }
    }

    @Nested
    class SignsAndComparison {

        @Test
        void absoluteValue() {
            assertEquals("12", NumberStrings.abs("-12"));
            assertEquals("12", NumberStrings.abs("12"));
            assertEquals("0", NumberStrings.abs("-0"));
        }

        @Test
        void negation() {
            assertEquals("-12", NumberStrings.negate("12"));
            assertEquals("12", NumberStrings.negate("-12"));
            assertEquals("0", NumberStrings.negate("0"));
        }

        @Test
        void comparesByValue() {
            assertTrue(NumberStrings.compare("7", "12") < 0);
            assertTrue(NumberStrings.compare("12", "7") > 0);
            assertTrue(NumberStrings.compare("-12", "7") < 0);
            assertTrue(NumberStrings.compare("12", "-7") > 0);
            assertTrue(NumberStrings.compare("-12", "-7") < 0);
            assertEquals(0, NumberStrings.compare("007", "+7"));
            assertEquals(0, NumberStrings.compare("-0", "0"));
        }

        @Test
        void comparesNumbersLongerThanALong() {
            assertTrue(NumberStrings.compare("100000000000000000000", "99999999999999999999") > 0);
        }
    }

    @Nested
    class Format {

        @Test
        void resultsAreCanonical() {
            assertEquals("7", NumberStrings.add("007", "0"));
            assertEquals("7", NumberStrings.add("+7", "0"));
            assertEquals("0", NumberStrings.add("-0", "-000"));
            assertEquals("-7", NumberStrings.add("-007", "0"));
        }

        @Test
        void wholeNumberStrings() {
            for (final String valid : new String[]{"0", "7", "-7", "+7", "007", "-0",
                "123456789012345678901234567890"}) {
                assertTrue(NumberStrings.isWholeNumber(valid), valid);
            }
        }

        @Test
        void stringsThatAreNotWholeNumbers() {
            for (final String invalid : NOT_WHOLE_NUMBERS) {
                assertFalse(NumberStrings.isWholeNumber(invalid), invalid);
            }
        }

        @Test
        void everyOperationRejectsStringsThatAreNotWholeNumbers() {
            for (final String invalid : NOT_WHOLE_NUMBERS) {
                assertThrows(NumberFormatException.class, () -> NumberStrings.add(invalid, "1"), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.add("1", invalid), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.subtract(invalid, "1"), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.multiply(invalid, "1"), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.divide(invalid, "1"), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.remainder(invalid, "1"), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.mod(invalid, "1"), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.mod("1", invalid), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.pow(invalid, 1), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.abs(invalid), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.negate(invalid), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.compare(invalid, "1"), invalid);
            }
        }

        @Test
        void errorMessageQuotesTheString() {
            final NumberFormatException thrown =
                    assertThrows(NumberFormatException.class, () -> NumberStrings.add("1.5", "1"));
            assertEquals("Not a whole number: \"1.5\"", thrown.getMessage());
        }

        @Test
        void nullIsRejected() {
            assertThrows(NullPointerException.class, () -> NumberStrings.add(null, "1"));
            assertThrows(NullPointerException.class, () -> NumberStrings.add("1", null));
            assertThrows(NullPointerException.class, () -> NumberStrings.subtract(null, "1"));
            assertThrows(NullPointerException.class, () -> NumberStrings.subtract("1", null));
            assertThrows(NullPointerException.class, () -> NumberStrings.multiply(null, "1"));
            assertThrows(NullPointerException.class, () -> NumberStrings.multiply("1", null));
            assertThrows(NullPointerException.class, () -> NumberStrings.divide(null, "1"));
            assertThrows(NullPointerException.class, () -> NumberStrings.divide("1", null));
            assertThrows(NullPointerException.class, () -> NumberStrings.remainder(null, "1"));
            assertThrows(NullPointerException.class, () -> NumberStrings.remainder("1", null));
            assertThrows(NullPointerException.class, () -> NumberStrings.mod(null, "1"));
            assertThrows(NullPointerException.class, () -> NumberStrings.mod("1", null));
            assertThrows(NullPointerException.class, () -> NumberStrings.pow(null, 1));
            assertThrows(NullPointerException.class, () -> NumberStrings.abs(null));
            assertThrows(NullPointerException.class, () -> NumberStrings.negate(null));
            assertThrows(NullPointerException.class, () -> NumberStrings.compare(null, "1"));
            assertThrows(NullPointerException.class, () -> NumberStrings.compare("1", null));
            assertThrows(NullPointerException.class, () -> NumberStrings.isWholeNumber(null));
        }
    }

    @Nested
    class PieceBoundaries {

        @Test
        void numbersOfEveryLengthAroundNineDigitPiecesComeBackUnchanged() {
            for (int length = 1; length <= 40; length++) {
                final String digits = randomDigits(length, length);
                assertEquals(digits, NumberStrings.add(digits, "0"), "length " + length);
                assertEquals("-" + digits, NumberStrings.add("-" + digits, "-0"), "length " + length);
                assertEquals(digits, NumberStrings.add("000" + digits, "0"), "length " + length);
            }
        }

        @Test
        void zerosInsideAPieceAreKept() {
            assertEquals("1000000000000000001", NumberStrings.add("1000000000000000000", "1"));
            assertEquals("1000000007000000000", NumberStrings.add("1000000000000000000", "7000000000"));
            assertEquals("0", NumberStrings.add("0".repeat(50), "-" + "0".repeat(30)));
        }

        @Test
        void carriesAndBorrowsCrossPieces() {
            assertEquals("1000000000", NumberStrings.add("999999999", "1"));
            assertEquals("999999999", NumberStrings.subtract("1000000000", "1"));
            assertEquals("-999999999999999999", NumberStrings.subtract("1", "1000000000000000000"));
        }

        @Test
        void addsAShortNumberToALongOne() {
            assertEquals("1" + "0".repeat(30), NumberStrings.add("1", "9".repeat(30)));
            assertEquals("1" + "0".repeat(30), NumberStrings.add("9".repeat(30), "1"));
        }
    }

    @Nested
    class LongNumbers {

        /**
         * 10^n − 1, the number written as n nines.
         */
        private String nines(final int n) {
            return "9".repeat(n);
        }

        @Test
        void squaresOfNines() {
            // (10^n − 1)² = 10^2n − 2 · 10^n + 1, written as n − 1 nines, an 8, n − 1 zeros and a 1.
            for (final int n : new int[]{1, 9, 10, 100, 360, 1000, 5000}) {
                final String expected = "9".repeat(n - 1) + "8" + "0".repeat(n - 1) + "1";
                assertEquals(expected, NumberStrings.multiply(nines(n), nines(n)), "n = " + n);
                assertEquals(expected, NumberStrings.pow(nines(n), 2), "n = " + n);
            }
        }

        @Test
        void productsOfNumbersOfVeryDifferentLengths() {
            // (10^n − 1)(10^m − 1) = 10^(n+m) − 10^n − 10^m + 1
            for (final int[] lengths : new int[][]{{2000, 400}, {400, 2000}, {5000, 360}, {9, 5000}}) {
                final int n = lengths[0];
                final int m = lengths[1];
                final String expected = NumberStrings.subtract(NumberStrings.subtract(
                        "1" + "0".repeat(n + m - 1) + "1", "1" + "0".repeat(n)), "1" + "0".repeat(m));
                assertEquals(expected, NumberStrings.multiply(nines(n), nines(m)), n + " by " + m);
            }
        }

        @Test
        void productWhoseMiddlePartCarriesIntoTheTopPart() {
            // (10^378 − 1) · c = c · 10^378 − c
            final String c = "90".repeat(369);
            final String expected = NumberStrings.subtract(c + "0".repeat(378), c);
            assertEquals(expected, NumberStrings.multiply(nines(378), c));
            assertEquals(expected, NumberStrings.multiply(c, nines(378)));
        }

        @Test
        void dividingAProductGivesBackTheFactor() {
            for (final int[] lengths : new int[][]{{20, 10}, {100, 19}, {1000, 500}, {3000, 400},
                {400, 3000}, {5000, 5000}}) {
                final String a = randomDigits(lengths[0], lengths[0]);
                final String b = randomDigits(lengths[1], lengths[1] + 1L);
                final String product = NumberStrings.multiply(a, b);
                assertEquals(a, NumberStrings.divide(product, b));
                assertEquals(b, NumberStrings.divide(product, a));
                assertEquals("0", NumberStrings.remainder(product, b));
                assertEquals("-" + a, NumberStrings.divide("-" + product, b));
            }
        }

        @Test
        void quotientAndRemainderOfLongNumbers() {
            for (int seed = 0; seed < 200; seed++) {
                final Random random = new Random(seed);
                final String a = randomDigits(1 + random.nextInt(300), seed);
                final String b = randomDigits(1 + random.nextInt(120), seed + 1000L);
                final String quotient = NumberStrings.divide(a, b);
                final String remainder = NumberStrings.remainder(a, b);
                assertEquals(a, NumberStrings.add(NumberStrings.multiply(b, quotient), remainder), "seed " + seed);
                assertTrue(NumberStrings.compare(remainder, "0") >= 0, "seed " + seed);
                assertTrue(NumberStrings.compare(remainder, b) < 0, "seed " + seed);
            }
        }

        @Test
        void divisionByNumbersMadeOfNinesAndZeros() {
            assertEquals("1000000000000000001", NumberStrings.divide("999999999999999999999999999999999999",
                    "999999999999999999"));
            assertEquals("1" + "0".repeat(17), NumberStrings.divide("1" + "0".repeat(35), "1" + "0".repeat(18)));
            assertEquals("199999999900000000", NumberStrings.remainder("1" + "0".repeat(35), "1000000000999999999"));
        }

        @Test
        void divisionByASmallerNumberOfTheSameLength() {
            assertEquals("1", NumberStrings.divide("123456789123456789", "123456789123456788"));
            assertEquals("1", NumberStrings.remainder("123456789123456789", "123456789123456788"));
        }
    }

    @Nested
    class LargeNumbers {

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void addsAndSubtractsNumbersOfAMillionDigits() {
            final String nines = "9".repeat(1_000_000);
            final String sum = NumberStrings.add(nines, "1");
            assertEquals("1" + "0".repeat(1_000_000), sum);
            assertEquals(nines, NumberStrings.subtract(sum, "1"));
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void readsAMillionDigitsAndWritesThemBack() {
            final String digits = randomDigits(1_000_000, 1);
            assertEquals(digits, NumberStrings.add(digits, "0"));
            assertEquals("-" + digits, NumberStrings.negate(digits));
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void multipliesNumbersOfTwoHundredThousandDigits() {
            final String a = randomDigits(200_000, 2);
            final String b = randomDigits(200_000, 3);
            // (a + b)(a − b) = a² − b²
            final String left = NumberStrings.multiply(NumberStrings.add(a, b), NumberStrings.subtract(a, b));
            final String right = NumberStrings.subtract(NumberStrings.multiply(a, a), NumberStrings.multiply(b, b));
            assertEquals(right, left);
            final int productLength = NumberStrings.multiply(a, b).length();
            assertTrue(productLength == 399_999 || productLength == 400_000, "length " + productLength);
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void dividesANumberOfTwoHundredThousandDigits() {
            final String a = randomDigits(200_000, 4);
            final String b = randomDigits(100_000, 5);
            final String quotient = NumberStrings.divide(a, b);
            final String remainder = NumberStrings.remainder(a, b);
            assertEquals(a, NumberStrings.add(NumberStrings.multiply(b, quotient), remainder));
            assertTrue(NumberStrings.compare(remainder, b) < 0);
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void twoToTheMillionHasTheRightDigits() {
            final String power = NumberStrings.pow("2", 1_000_000);
            assertTrue(power.startsWith("99006562292958982506"));
            assertTrue(power.endsWith("04888403162747109376"));
            // 2^1000000 has floor(1000000 · log10 2) + 1 = 301030 digits.
            assertEquals(301_030, power.length());
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void comparesNumbersOfAMillionDigits() {
            final String a = "9".repeat(1_000_000);
            final String b = "9".repeat(999_999) + "8";
            assertTrue(NumberStrings.compare(a, b) > 0);
            // 10^1000000 − 1 mod 7: 10^6 ≡ 1 (mod 7), so 10^1000000 ≡ 10^4 ≡ 4, and 4 − 1 = 3.
            assertEquals("3", NumberStrings.mod(a, "7"));
        }
    }
}
