package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.sets.FiniteSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NumberStringsTests {

    private static final String[] NOT_DECIMALS = {
        "", "+", "-", " 1", "1 ", "1e3", "1_000", "1,000", "--1", "+-1", "0x10", "abc",
        "١٢", // Arabic-Indic digits
        "１２", // full-width digits
        ".", ".5", "5.", "-.5", "+.5", "1.2.3", "1..2", "1.5e3", "1,5", "1. 5", "1.-5", "1.+5", "1.٢"
    };

    private static final String[] DECIMALS_THAT_ARE_NOT_WHOLE = {"1.5", "-0.0", "+7.25", "007.000"};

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
            for (final String invalid : NOT_DECIMALS) {
                assertFalse(NumberStrings.isWholeNumber(invalid), invalid);
            }
            for (final String decimal : DECIMALS_THAT_ARE_NOT_WHOLE) {
                assertFalse(NumberStrings.isWholeNumber(decimal), decimal);
            }
        }

        @Test
        void decimalStrings() {
            for (final String valid : new String[]{"0", "-7", "1.5", "-0.0", "+7.25", "007.000",
                "123456789012345678901234567890.098765432109876543210"}) {
                assertTrue(NumberStrings.isDecimal(valid), valid);
            }
        }

        @Test
        void stringsThatAreNotDecimals() {
            for (final String invalid : NOT_DECIMALS) {
                assertFalse(NumberStrings.isDecimal(invalid), invalid);
            }
        }

        @Test
        void wholeNumberOperationsRejectDecimals() {
            for (final String decimal : DECIMALS_THAT_ARE_NOT_WHOLE) {
                assertThrows(NumberFormatException.class, () -> NumberStrings.divide(decimal, "1"), decimal);
                assertThrows(NumberFormatException.class, () -> NumberStrings.divide("1", decimal), decimal);
                assertThrows(NumberFormatException.class, () -> NumberStrings.remainder(decimal, "1"), decimal);
                assertThrows(NumberFormatException.class, () -> NumberStrings.remainder("1", decimal), decimal);
                assertThrows(NumberFormatException.class, () -> NumberStrings.mod(decimal, "1"), decimal);
                assertThrows(NumberFormatException.class, () -> NumberStrings.mod("1", decimal), decimal);
            }
        }

        @Test
        void everyOperationRejectsStringsThatAreNotNumbers() {
            for (final String invalid : NOT_DECIMALS) {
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
                assertThrows(NumberFormatException.class, () -> NumberStrings.divide(invalid, "1", 2), invalid);
                assertThrows(NumberFormatException.class, () -> NumberStrings.divide("1", invalid, 2), invalid);
            }
        }

        @Test
        void errorMessagesQuoteTheString() {
            final NumberFormatException whole =
                    assertThrows(NumberFormatException.class, () -> NumberStrings.divide("1.5", "1"));
            assertEquals("Not a whole number: \"1.5\"", whole.getMessage());
            final NumberFormatException decimal =
                    assertThrows(NumberFormatException.class, () -> NumberStrings.add("1.5.", "1"));
            assertEquals("Not a decimal number: \"1.5.\"", decimal.getMessage());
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
            assertThrows(NullPointerException.class, () -> NumberStrings.divide(null, "1", 2));
            assertThrows(NullPointerException.class, () -> NumberStrings.divide("1", null, 2));
            assertThrows(NullPointerException.class, () -> NumberStrings.isDecimal(null));
        }
    }

    @Nested
    class Decimals {

        @Test
        void addsDecimalsExactly() {
            assertEquals("0.3", NumberStrings.add("0.1", "0.2"));
            assertEquals("3.75", NumberStrings.add("1.5", "2.25"));
            assertEquals("13.5", NumberStrings.add("12", "1.5"));
            assertEquals("-0.75", NumberStrings.add("-1", "0.25"));
        }

        @Test
        void subtractsDecimalsExactly() {
            assertEquals("0.1", NumberStrings.subtract("0.3", "0.2"));
            assertEquals("-1.25", NumberStrings.subtract("1", "2.25"));
        }

        @Test
        void multipliesDecimalsExactly() {
            assertEquals("0.02", NumberStrings.multiply("0.1", "0.2"));
            assertEquals("-3.375", NumberStrings.multiply("-1.5", "2.25"));
            assertEquals("1", NumberStrings.multiply("0.5", "2"));
        }

        @Test
        void decimalResultsAreCanonical() {
            assertEquals("1.5", NumberStrings.add("1.50", "0.00"));
            assertEquals("2", NumberStrings.add("1.5", "0.5"));
            assertEquals("0", NumberStrings.subtract("1.5", "1.50"));
            assertEquals("0", NumberStrings.negate("-0.0"));
            assertEquals("0.5", NumberStrings.add("+000.5000", "0"));
            assertEquals("100", NumberStrings.add("99.5", "0.5"));
            assertEquals("0.001", NumberStrings.abs("-0.00100"));
        }

        @Test
        void dividesToTheGivenNumberOfDecimalPlaces() {
            assertEquals("0.3333", NumberStrings.divide("1", "3", 4));
            assertEquals("0.67", NumberStrings.divide("2", "3", 2));
            assertEquals("3", NumberStrings.divide("10", "3", 0));
            assertEquals("4.2", NumberStrings.divide("10.5", "2.5", 3));
        }

        @Test
        void halvesRoundAwayFromZero() {
            assertEquals("0.13", NumberStrings.divide("1", "8", 2));
            assertEquals("-0.13", NumberStrings.divide("-1", "8", 2));
            assertEquals("4", NumberStrings.divide("7", "2", 0));
        }

        @Test
        void trailingZerosOfAQuotientAreDropped() {
            assertEquals("0.5", NumberStrings.divide("1", "2", 5));
            assertEquals("0", NumberStrings.divide("1", "3000", 2));
        }

        @Test
        void decimalDivisionByZeroIsRejected() {
            assertThrows(ArithmeticException.class, () -> NumberStrings.divide("1", "0.0", 2));
            assertThrows(ArithmeticException.class, () -> NumberStrings.divide("0", "0", 2));
        }

        @Test
        void negativeDecimalPlacesAreRejected() {
            final ArithmeticException thrown =
                    assertThrows(ArithmeticException.class, () -> NumberStrings.divide("1", "3", -1));
            assertEquals("The number of decimal places must not be negative, but was -1", thrown.getMessage());
        }

        @Test
        void raisesDecimalsToAPower() {
            assertEquals("2.25", NumberStrings.pow("1.5", 2));
            assertEquals("-0.001", NumberStrings.pow("-0.1", 3));
            assertEquals("1", NumberStrings.pow("2.5", 0));
            assertEquals("4", NumberStrings.pow("2.0", 2));
        }

        @Test
        void comparesDecimalsByValue() {
            assertEquals(0, NumberStrings.compare("7.50", "7.5"));
            assertEquals(0, NumberStrings.compare("7.0", "7"));
            assertTrue(NumberStrings.compare("0.1", "0.09") > 0);
            assertTrue(NumberStrings.compare("-0.1", "0") < 0);
        }

        @Test
        void decimalsWithManyZerosAroundThePoint() {
            assertEquals("0.000000000000000000001", NumberStrings.multiply("0.00000000001", "0.0000000001"));
            assertEquals("1000000000000000000.5", NumberStrings.add("1000000000000000000", "0.5"));
            assertEquals("-0.0000000005", NumberStrings.subtract("0.0000000005", "0.000000001"));
        }

        @Test
        void powerWhoseDigitsAfterThePointWouldNotFitInAnInt() {
            assertThrows(ArithmeticException.class, () -> NumberStrings.pow("1.25", Integer.MAX_VALUE));
        }
    }

    @Nested
    class GcdAndLcm {

        @Test
        void gcdOfWholeNumbers() {
            assertEquals("6", NumberStrings.gcd("48", "18"));
            assertEquals("20", NumberStrings.gcd("20", "40", "100"));
            assertEquals("1", NumberStrings.gcd("2", "3", "4", "5"));
        }

        @Test
        void gcdIgnoresSigns() {
            assertEquals("6", NumberStrings.gcd("-48", "18"));
            assertEquals("6", NumberStrings.gcd("-48", "-18"));
            assertEquals("7", NumberStrings.gcd("-7"));
        }

        @Test
        void gcdWithZero() {
            assertEquals("6", NumberStrings.gcd("0", "6"));
            assertEquals("6", NumberStrings.gcd("6", "-0"));
            assertEquals("0", NumberStrings.gcd("0", "0"));
            assertEquals("0", NumberStrings.gcd());
        }

        @Test
        void gcdOfNumbersPastALong() {
            // 10^30 = 2^30 · 5^30 and 6^20 = 2^20 · 3^20 share 2^20.
            assertEquals("1048576", NumberStrings.gcd("1" + "0".repeat(30), NumberStrings.pow("6", 20)));
            final String g = "123456789012345678901234567890";
            assertEquals(g, NumberStrings.gcd(NumberStrings.multiply(g, "1000000007"),
                    NumberStrings.multiply(g, "998244353")));
        }

        @Test
        void lcmOfWholeNumbers() {
            assertEquals("12", NumberStrings.lcm("4", "6"));
            assertEquals("2520", NumberStrings.lcm("1", "2", "3", "4", "5", "6", "7", "8", "9", "10"));
            assertEquals("24", NumberStrings.lcm("-8", "12"));
            assertEquals("7", NumberStrings.lcm("-7"));
            assertEquals("1", NumberStrings.lcm());
        }

        @Test
        void lcmWithZeroIsZero() {
            assertEquals("0", NumberStrings.lcm("0", "6"));
            assertEquals("0", NumberStrings.lcm("6", "0", "4"));
            assertEquals("0", NumberStrings.lcm("0"));
        }

        @Test
        void lcmPastWhatADoubleHoldsExactly() {
            // 2^53 + 1 and 2 have no common factor, so their lcm is their product.
            assertEquals("18014398509481986", NumberStrings.lcm("9007199254740993", "2"));
        }

        @Test
        void lcmTimesGcdIsTheProductOfTwoNumbers() {
            final String a = "-123456789012345678901234567890";
            final String b = "98765432109876543210";
            assertEquals(NumberStrings.abs(NumberStrings.multiply(a, b)),
                    NumberStrings.multiply(NumberStrings.lcm(a, b), NumberStrings.gcd(a, b)));
        }

        @Test
        void gcdAndLcmRejectStringsThatAreNotWholeNumbers() {
            assertThrows(NumberFormatException.class, () -> NumberStrings.gcd("6", "1.5"));
            assertThrows(NumberFormatException.class, () -> NumberStrings.lcm("6", "abc"));
            assertThrows(NullPointerException.class, () -> NumberStrings.gcd((String[]) null));
            assertThrows(NullPointerException.class, () -> NumberStrings.lcm((String[]) null));
        }
    }

    @Nested
    class Primes {

        /**
         * 2^p − 1.
         */
        private String mersenne(final int p) {
            return NumberStrings.subtract(NumberStrings.pow("2", p), "1");
        }

        @Test
        void numbersBelowTwoAreNotPrime() {
            assertFalse(NumberStrings.isPrime("0"));
            assertFalse(NumberStrings.isPrime("1"));
            assertFalse(NumberStrings.isPrime("-7"));
            assertFalse(NumberStrings.isPrime("-0"));
        }

        @Test
        void smallNumbers() {
            for (final String prime : new String[]{"2", "3", "5", "997", "+0011", "999983", "1000003"}) {
                assertTrue(NumberStrings.isPrime(prime), prime);
            }
            for (final String composite : new String[]{"4", "9", "1000", "994009", "1022117", "999999999"}) {
                assertFalse(NumberStrings.isPrime(composite), composite);
            }
        }

        @Test
        void agreesWithTheLongVersionUpToAHundredThousand() {
            for (long n = 0; n <= 100_000; n++) {
                assertEquals(NumberTheory.isPrime(n), NumberStrings.isPrime(String.valueOf(n)), "n = " + n);
            }
        }

        @Test
        void agreesWithTheLongVersionOnLargeLongs() {
            final Random random = new Random(11);
            for (int i = 0; i < 2000; i++) {
                final long n = Long.MAX_VALUE - random.nextInt(1_000_000);
                assertEquals(NumberTheory.isPrime(n), NumberStrings.isPrime(String.valueOf(n)), "n = " + n);
            }
            assertTrue(NumberStrings.isPrime("9223372036854775783"));
        }

        @Test
        void strongPseudoprimesToSmallBasesAreNotPrime() {
            // Strong pseudoprimes to the bases 2, 3, 5 and 7, and to every prime base up to 23.
            assertFalse(NumberStrings.isPrime("3215031751"));
            assertFalse(NumberStrings.isPrime("3825123056546413051"));
            // Carmichael numbers; 9624742921 = 1171 · 2341 · 3511 has no prime factor below 1000.
            assertFalse(NumberStrings.isPrime("561"));
            assertFalse(NumberStrings.isPrime("9624742921"));
        }

        @Test
        void mersenneNumbersPastTheExactLimit() {
            for (final int p : new int[]{89, 107, 127, 521, 607}) {
                assertTrue(NumberStrings.isPrime(mersenne(p)), "2^" + p + " - 1");
            }
            // 2^67 − 1 = 193707721 · 761838257287, and 2^83 − 1 and 2^101 − 1 are composite too.
            for (final int p : new int[]{67, 83, 101}) {
                assertFalse(NumberStrings.isPrime(mersenne(p)), "2^" + p + " - 1");
            }
        }

        @Test
        void largePrimesAndTheirProducts() {
            // 10^30 + 57 and 10^40 + 121 are the smallest primes above those powers of ten.
            final String p = "1" + "0".repeat(28) + "57";
            final String q = "1" + "0".repeat(37) + "121";
            assertTrue(NumberStrings.isPrime(p));
            assertTrue(NumberStrings.isPrime(q));
            assertFalse(NumberStrings.isPrime(NumberStrings.multiply(p, q)));
            assertFalse(NumberStrings.isPrime(NumberStrings.add(p, "2")));
            // 10^30 + 211 is a prime that the last step of the Lucas test settles in a different way.
            assertTrue(NumberStrings.isPrime("1" + "0".repeat(27) + "211"));
        }

        @Test
        void squaresAreNotPrime() {
            final String p = "1" + "0".repeat(28) + "57";
            assertFalse(NumberStrings.isPrime(NumberStrings.multiply(p, p)));
            assertFalse(NumberStrings.isPrime(NumberStrings.pow("1000000000000037", 2)));
        }

        @Test
        void strongPseudoprimesToBaseTwoPastTheExactLimitAreNotPrime() {
            // Products (6k + 1)(12k + 1)(18k + 1) of three primes that pass the Miller–Rabin test
            // to base 2; the Lucas test rejects them.
            for (final String n : new String[]{"3557725523452902604315321", "3559006278089817733841401",
                "3560180573160531764146441"}) {
                assertFalse(NumberStrings.isPrime(n), n);
            }
        }

        @Test
        void rejectsStringsThatAreNotWholeNumbers() {
            assertThrows(NumberFormatException.class, () -> NumberStrings.isPrime("7.0"));
            assertThrows(NullPointerException.class, () -> NumberStrings.isPrime(null));
        }
    }

    @Nested
    class Normalize {

        @Test
        void givesTheCanonicalForm() {
            assertEquals("7", NumberStrings.normalize("+007"));
            assertEquals("7.5", NumberStrings.normalize("+007.50"));
            assertEquals("-0.25", NumberStrings.normalize("-000.250"));
            assertEquals("0", NumberStrings.normalize("-0.000"));
            assertEquals("12", NumberStrings.normalize("12"));
        }

        @Test
        void stringsWithTheSameValueBecomeOneSetMember() {
            final FiniteSet<String> values = FiniteSet.of(
                    Stream.of("7", "007", "+7", "7.0", "-0", "0.00", "1.50", "1.5")
                            .map(NumberStrings::normalize)
                            .collect(Collectors.toList()));
            assertEquals(FiniteSet.of("7", "0", "1.5"), values);
        }

        @Test
        void rejectsStringsThatAreNotNumbers() {
            assertThrows(NumberFormatException.class, () -> NumberStrings.normalize("1.2.3"));
            assertThrows(NullPointerException.class, () -> NumberStrings.normalize(null));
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
        void addsDecimalsWithHalfAMillionDigitsOnEachSideOfThePoint() {
            final String nines = "9".repeat(500_000);
            final String a = nines + "." + nines;
            final String sum = NumberStrings.add(a, "0." + "0".repeat(499_999) + "1");
            assertEquals("1" + "0".repeat(500_000), sum);
            assertEquals(a, NumberStrings.subtract(sum, "0." + "0".repeat(499_999) + "1"));
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void dividesToAHundredThousandDecimalPlaces() {
            final String third = NumberStrings.divide("1", "3", 100_000);
            assertEquals("0." + "3".repeat(100_000), third);
            final String twoThirds = NumberStrings.divide("2", "3", 100_000);
            assertEquals("0." + "6".repeat(99_999) + "7", twoThirds);
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void multipliesDecimalsOfTwoHundredThousandDigits() {
            final String a = randomDigits(100_000, 6) + "." + randomDigits(100_000, 7);
            final String b = randomDigits(100_000, 8) + "." + randomDigits(100_000, 9);
            // (a + b)(a − b) = a² − b²
            final String left = NumberStrings.multiply(NumberStrings.add(a, b), NumberStrings.subtract(a, b));
            final String right = NumberStrings.subtract(NumberStrings.multiply(a, a), NumberStrings.multiply(b, b));
            assertEquals(right, left);
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void gcdOfFibonacciNumbersWithThousandsOfDigits() {
            // gcd(F(m), F(n)) = F(gcd(m, n)), and consecutive Fibonacci numbers are the slowest
            // case of Euclid's algorithm.
            final String[] fibonacci = new String[18_002];
            fibonacci[0] = "0";
            fibonacci[1] = "1";
            for (int i = 2; i < fibonacci.length; i++) {
                fibonacci[i] = NumberStrings.add(fibonacci[i - 1], fibonacci[i - 2]);
            }
            assertEquals(3762, fibonacci[18_000].length());
            assertEquals(fibonacci[6000], NumberStrings.gcd(fibonacci[12_000], fibonacci[18_000]));
            assertEquals("1", NumberStrings.gcd(fibonacci[18_001], fibonacci[18_000]));
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void lcmOfTheNumbersUpToThreeThousand() {
            final String[] numbers = new String[3000];
            for (int k = 1; k <= 3000; k++) {
                numbers[k - 1] = String.valueOf(k);
            }
            final String lcm = NumberStrings.lcm(numbers);
            assertEquals(1304, lcm.length());
            assertTrue(lcm.startsWith("22847894461813938324"));
            assertTrue(lcm.endsWith("99704459945857280000"));
            for (final String k : numbers) {
                assertEquals("0", NumberStrings.remainder(lcm, k), k);
            }
        }

        @Test
        @Timeout(value = 10, unit = TimeUnit.SECONDS)
        void testsMersennePrimesWithHundredsOfDigits() {
            // 2^2203 − 1 (664 digits) and 2^2281 − 1 (687 digits) are prime.
            final String m2203 = NumberStrings.subtract(NumberStrings.pow("2", 2203), "1");
            final String m2281 = NumberStrings.subtract(NumberStrings.pow("2", 2281), "1");
            assertTrue(NumberStrings.isPrime(m2203));
            assertTrue(NumberStrings.isPrime(m2281));
            assertFalse(NumberStrings.isPrime(NumberStrings.multiply(m2203, m2281)));
            assertFalse(NumberStrings.isPrime(NumberStrings.add(m2281, "2")));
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
