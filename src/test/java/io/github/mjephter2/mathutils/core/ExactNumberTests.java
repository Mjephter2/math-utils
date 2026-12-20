package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExactNumberTests {

    private static ExactNumber sqrt(final long value) {
        return ExactNumber.of(value).sqrt().orElseThrow();
    }

    /** {@return (a + b√n) / d, built from whole numbers through the public operations} */
    private static ExactNumber surd(final long a, final long b, final long n, final long d) {
        return ExactNumber.of(a).add(ExactNumber.of(b).multiply(sqrt(n))).divide(ExactNumber.of(d));
    }

    @Test
    void wholeNumbersAndFractions() {
        assertEquals("7", ExactNumber.of(7L).toString());
        assertEquals("-7", ExactNumber.of(-7L).toString());
        assertEquals("2/3", ExactNumber.fraction(4, 6).toString());
        assertEquals("-2/3", ExactNumber.fraction(4, -6).toString());
        assertEquals("2/3", ExactNumber.fraction(-4, -6).toString());
        assertEquals("3", ExactNumber.fraction(6, 2).toString());
        assertEquals(ExactNumber.ZERO, ExactNumber.fraction(0, -5));
        assertEquals(ExactNumber.ONE, ExactNumber.fraction(5, 5));
    }

    @Test
    void aZeroDenominatorThrows() {
        assertThrows(ArithmeticException.class, () -> ExactNumber.fraction(1, 0));
    }

    @ParameterizedTest
    @CsvSource({"0.1, 1/10", "2.5, 5/2", "-0.75, -3/4", "3.0, 3", "0.333, 333/1000", "1e15, 1000000000000000",
            "123456789012345, 123456789012345", "0.000001, 1/1000000"})
    void aShortDecimalIsReadAsWritten(final double value, final String expected) {
        assertEquals(expected, ExactNumber.of(value).toString());
    }

    @Test
    void numbersThatCanBeToldAreRecognized() {
        assertEquals(Optional.of(ExactNumber.fraction(1, 10)), ExactNumber.recognize(0.1));
        assertEquals(Optional.of(ExactNumber.fraction(1, 3)), ExactNumber.recognize(1.0 / 3));
        assertEquals(Optional.of(ExactNumber.fraction(3, 10)), ExactNumber.recognize(0.1 + 0.2));
        assertEquals(Optional.of(ExactNumber.ZERO), ExactNumber.recognize(-0.0));
        assertEquals(Optional.of(ExactNumber.of(1_000_000_000_000_000_000L)), ExactNumber.recognize(1e18));
    }

    @Test
    void aDecimalOfThirteenToFifteenDigitsThatIsAFractionsDoubleIsThatFraction() {
        // 1/51 and 1/73 have doubles whose shortest decimals have 15 digits
        assertEquals("1/51", ExactNumber.of(1.0 / 51).toString());
        assertEquals("-1/73", ExactNumber.of(-1.0 / 73).toString());
        assertEquals("1234567890123/10000000000000", ExactNumber.of(0.1234567890123).toString());
        assertEquals("24691357802469/200000000000000", ExactNumber.of(0.123456789012345).toString());
    }

    @Test
    void everyUnitFractionUpToTenThousandIsRecognized() {
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(5), () -> {
            for (int k = 2; k <= 10_000; k++) {
                assertEquals(Optional.of(ExactNumber.fraction(1, k)), ExactNumber.recognize(1.0 / k), "1/" + k);
                assertEquals(Optional.of(ExactNumber.fraction(-1, k)), ExactNumber.recognize(-1.0 / k), "-1/" + k);
            }
        });
    }

    @Test
    void numbersThatOnlyApproximateSomethingAreNotRecognized() {
        assertEquals(Optional.empty(), ExactNumber.recognize(Math.PI));
        assertEquals(Optional.empty(), ExactNumber.recognize(Math.E));
        assertEquals(Optional.empty(), ExactNumber.recognize(Math.sqrt(2)));
        assertEquals(Optional.empty(), ExactNumber.recognize(12345678901234567.0));
        assertEquals(Optional.empty(), ExactNumber.recognize(Double.NaN));
        assertEquals(Optional.empty(), ExactNumber.recognize(Double.POSITIVE_INFINITY));
        // of() still reads them, as their decimals
        assertEquals(ExactNumber.of(BigDecimal.valueOf(Math.PI)), ExactNumber.of(Math.PI));
    }

    @Test
    void negativeZeroIsZero() {
        assertEquals(ExactNumber.ZERO, ExactNumber.of(-0.0));
        assertEquals(ExactNumber.ZERO, ExactNumber.of(0.0));
    }

    @Test
    void aLongDecimalIsReadAsTheFractionItStandsFor() {
        assertEquals(ExactNumber.fraction(1, 3), ExactNumber.of(1.0 / 3));
        assertEquals(ExactNumber.fraction(-2, 3), ExactNumber.of(-2.0 / 3));
        assertEquals(ExactNumber.fraction(22, 7), ExactNumber.of(22.0 / 7));
        assertEquals(ExactNumber.fraction(3, 10), ExactNumber.of(0.1 + 0.2));
        assertEquals(ExactNumber.fraction(1, 5), ExactNumber.of(0.1 - 0.3).negate());
        assertEquals(ExactNumber.fraction(1, 999_983), ExactNumber.of(1.0 / 999_983));
        assertEquals(ExactNumber.fraction(1_000_000, 3), ExactNumber.of(1_000_000.0 / 3));
    }

    @Test
    void aLongDecimalWithNoSmallFractionStaysADecimal() {
        assertEquals(ExactNumber.of(new BigDecimal("3.141592653589793")), ExactNumber.of(Math.PI));
        assertEquals("3141592653589793/1000000000000000", ExactNumber.of(Math.PI).toString());
        // Close to 1/3, but too far from it, and from any other fraction with a small denominator.
        final double nearAThird = 1.0 / 3 + 1e-10;
        assertEquals(ExactNumber.of(BigDecimal.valueOf(nearAThird)), ExactNumber.of(nearAThird));
        // The fraction 1/1000003 has a denominator above a million.
        assertEquals(ExactNumber.of(BigDecimal.valueOf(1.0 / 1_000_003)), ExactNumber.of(1.0 / 1_000_003));
    }

    @Test
    void aLongWholeNumberAboveATrillionStaysAsWritten() {
        assertEquals("12345678901234568", ExactNumber.of(12345678901234567.0).toString());
        assertFalse(ExactNumber.of(1e13 / 3).isInteger());
        assertEquals(ExactNumber.of(new BigDecimal(String.valueOf(1e13 / 3))), ExactNumber.of(1e13 / 3));
    }

    @Test
    void veryLargeAndVerySmallDoublesAreExact() {
        assertEquals(1e300, ExactNumber.of(1e300).doubleValue());
        assertEquals(1e-300, ExactNumber.of(1e-300).doubleValue());
        assertTrue(ExactNumber.of(1e300).isInteger());
        assertEquals(Double.MAX_VALUE, ExactNumber.of(Double.MAX_VALUE).doubleValue());
        assertEquals(Double.MIN_VALUE, ExactNumber.of(Double.MIN_VALUE).doubleValue());
    }

    @Test
    void aMissingDecimalThrows() {
        assertThrows(IllegalArgumentException.class, () -> ExactNumber.of((BigDecimal) null));
    }

    @Test
    void aDecimalIsExact() {
        assertEquals(ExactNumber.fraction(1, 4), ExactNumber.of(new BigDecimal("0.25")));
        assertEquals(ExactNumber.of(1200L), ExactNumber.of(new BigDecimal("1.2E3")));
        assertEquals(ExactNumber.fraction(-1, 8), ExactNumber.of(new BigDecimal("-0.125")));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void aDoubleThatIsNotFiniteThrows(final double value) {
        assertThrows(IllegalArgumentException.class, () -> ExactNumber.of(value));
    }

    @Test
    void fractionsAndWholeNumbersAreRational() {
        assertTrue(ExactNumber.fraction(1, 3).isRational());
        assertFalse(ExactNumber.fraction(1, 3).isInteger());
        assertTrue(ExactNumber.of(4L).isInteger());
        assertFalse(sqrt(2).isRational());
        assertFalse(sqrt(2).isInteger());
        assertTrue(sqrt(9).isInteger());
    }

    @Test
    void signs() {
        assertEquals(0, ExactNumber.ZERO.signum());
        assertEquals(1, ExactNumber.fraction(1, 3).signum());
        assertEquals(-1, ExactNumber.fraction(-1, 3).signum());
        assertEquals(1, sqrt(2).signum());
        assertEquals(-1, sqrt(2).negate().signum());
        assertEquals(1, surd(1, 1, 2, 1).signum());
        assertEquals(-1, surd(-1, -1, 2, 1).signum());
        // a and b√n with opposite signs: the larger in size decides.
        assertEquals(-1, surd(1, -1, 2, 1).signum());
        assertEquals(1, surd(2, -1, 2, 1).signum());
        assertEquals(1, surd(-1, 1, 2, 1).signum());
        assertEquals(-1, surd(-2, 1, 2, 1).signum());
        assertEquals(1, surd(99, -70, 2, 1).signum());
        assertEquals(-1, surd(-99, 70, 2, 1).signum());
    }

    @Test
    void arithmeticWithFractions() {
        final ExactNumber third = ExactNumber.fraction(1, 3);
        final ExactNumber half = ExactNumber.fraction(1, 2);
        assertEquals(ExactNumber.fraction(5, 6), third.add(half));
        assertEquals(ExactNumber.fraction(-1, 6), third.subtract(half));
        assertEquals(ExactNumber.fraction(1, 6), third.multiply(half));
        assertEquals(ExactNumber.fraction(2, 3), third.divide(half));
        assertEquals(ExactNumber.fraction(-1, 3), third.negate());
        assertEquals(ExactNumber.ZERO, third.subtract(third));
    }

    @Test
    void arithmeticWithOneSquareRoot() {
        final ExactNumber root2 = sqrt(2);
        assertEquals(ExactNumber.of(2L), root2.multiply(root2));
        assertEquals(ExactNumber.ONE, root2.divide(root2));
        assertEquals(surd(0, 2, 2, 1), root2.add(root2));
        assertEquals(ExactNumber.ZERO, root2.subtract(root2));
        assertEquals(surd(1, 1, 2, 3), ExactNumber.fraction(1, 3).add(root2.divide(ExactNumber.of(3L))));
        assertEquals(surd(0, 1, 2, 2), ExactNumber.ONE.divide(root2));
        // (1 + √2) / (1 - √2) = -(1 + √2)² = -3 - 2√2
        assertEquals(surd(-3, -2, 2, 1), surd(1, 1, 2, 1).divide(surd(1, -1, 2, 1)));
        // (1 + √5)(1 - √5) = -4
        assertEquals(ExactNumber.of(-4L), surd(1, 1, 5, 1).multiply(surd(1, -1, 5, 1)));
        assertEquals(surd(3, 1, 5, 2), surd(1, 1, 5, 2).multiply(surd(1, 1, 5, 2)));
        assertEquals(root2, ExactNumber.of(2L).divide(root2));
    }

    @Test
    void twoDifferentSquareRootsCannotBeCombined() {
        assertThrows(ArithmeticException.class, () -> sqrt(2).add(sqrt(3)));
        assertThrows(ArithmeticException.class, () -> sqrt(2).subtract(sqrt(3)));
        assertThrows(ArithmeticException.class, () -> sqrt(2).multiply(sqrt(3)));
        assertThrows(ArithmeticException.class, () -> sqrt(2).divide(sqrt(3)));
    }

    @Test
    void divisionByZeroThrows() {
        assertThrows(ArithmeticException.class, () -> ExactNumber.ONE.divide(ExactNumber.ZERO));
        assertThrows(ArithmeticException.class, () -> sqrt(2).divide(sqrt(2).subtract(sqrt(2))));
    }

    @Test
    void squareRootsAreSimplified() {
        assertEquals("2√2", sqrt(8).toString());
        assertEquals("6√2", sqrt(72).toString());
        assertEquals("4", sqrt(16).toString());
        assertEquals("0", sqrt(0).toString());
        assertEquals("1", sqrt(1).toString());
        assertEquals("√30", sqrt(30).toString());
        assertEquals("2/3", ExactNumber.fraction(4, 9).sqrt().orElseThrow().toString());
        assertEquals("√2/2", ExactNumber.fraction(1, 2).sqrt().orElseThrow().toString());
        assertEquals("√6/3", ExactNumber.fraction(2, 3).sqrt().orElseThrow().toString());
        assertEquals("√10/10", ExactNumber.of(0.1).sqrt().orElseThrow().toString());
    }

    @Test
    void theSquareRootOfANegativeNumberOrOfASquareRootIsNotExact() {
        assertEquals(Optional.empty(), ExactNumber.of(-4L).sqrt());
        assertEquals(Optional.empty(), sqrt(2).sqrt());
    }

    @Test
    void squareRootsOfLargeNumbers() {
        final ExactNumber big = ExactNumber.of(new BigDecimal("2").pow(100).multiply(BigDecimal.valueOf(3)));
        assertEquals(ExactNumber.of(new BigDecimal("2").pow(50)).multiply(sqrt(3)), big.sqrt().orElseThrow());
        // A square of a prime above the trial limit is taken out when it is all that is left.
        final BigDecimal prime = BigDecimal.valueOf(1_000_003);
        assertEquals(ExactNumber.of(prime.multiply(BigDecimal.valueOf(5))),
                ExactNumber.of(prime.pow(2).multiply(BigDecimal.valueOf(25))).sqrt().orElseThrow());
        // When it is not, it stays under the root, and the value is still exact.
        final ExactNumber unsimplified = ExactNumber.of(prime.pow(2).multiply(BigDecimal.valueOf(2))).sqrt().orElseThrow();
        assertEquals("√2000012000018", unsimplified.toString());
        assertEquals(1_000_003 * Math.sqrt(2), unsimplified.doubleValue(), 1e-9);
        // A 60-digit number with a square factor of 2^40 is split quickly.
        final BigDecimal sixtyDigits = BigDecimal.TEN.pow(59).add(BigDecimal.ONE);
        final ExactNumber root = ExactNumber.of(sixtyDigits.multiply(BigDecimal.valueOf(2).pow(40))).sqrt().orElseThrow();
        assertEquals(new BigDecimal(Math.sqrt(1e59)).round(new MathContext(15)).doubleValue() * Math.pow(2, 20),
                root.doubleValue(), 1e21);
    }

    @Test
    void doubleValuesAreTheNearestDoubles() {
        assertEquals(1.0 / 3, ExactNumber.fraction(1, 3).doubleValue());
        assertEquals(-2.0 / 3, ExactNumber.fraction(-2, 3).doubleValue());
        assertEquals(Math.sqrt(2), sqrt(2).doubleValue());
        assertEquals(-Math.sqrt(2), sqrt(2).negate().doubleValue());
        assertEquals((1 + Math.sqrt(5)) / 2, surd(1, 1, 5, 2).doubleValue());
        assertEquals(Math.sqrt(2) / 2, ExactNumber.fraction(1, 2).sqrt().orElseThrow().doubleValue());
        assertEquals(0.0, ExactNumber.ZERO.doubleValue());
    }

    @Test
    void aDoubleValueIsAccurateWhenTheTwoPartsNearlyCancel() {
        // 99 - 70√2 = 1 / (99 + 70√2) ≈ 0.00505063
        final double expected = BigDecimal.ONE.divide(BigDecimal.valueOf(99).add(BigDecimal.valueOf(70)
                .multiply(new BigDecimal("1.41421356237309504880168872420969807856967187537694"))),
                MathContext.DECIMAL128).doubleValue();
        assertEquals(expected, surd(99, -70, 2, 1).doubleValue());
        // 665857 - 470832√2 ≈ 7.5e-7, where a double sum would keep few correct digits.
        final double tiny = BigDecimal.ONE.divide(BigDecimal.valueOf(665_857).add(BigDecimal.valueOf(470_832)
                .multiply(new BigDecimal("1.41421356237309504880168872420969807856967187537694"))),
                MathContext.DECIMAL128).doubleValue();
        assertEquals(tiny, surd(665_857, -470_832, 2, 1).doubleValue());
    }

    @Test
    void latex() {
        assertEquals("2", ExactNumber.of(2L).toLatex());
        assertEquals("-2", ExactNumber.of(-2L).toLatex());
        assertEquals("0", ExactNumber.ZERO.toLatex());
        assertEquals("\\frac{1}{3}", ExactNumber.fraction(1, 3).toLatex());
        assertEquals("-\\frac{1}{3}", ExactNumber.fraction(-1, 3).toLatex());
        assertEquals("\\sqrt{2}", sqrt(2).toLatex());
        assertEquals("-\\sqrt{2}", sqrt(2).negate().toLatex());
        assertEquals("2\\sqrt{3}", sqrt(12).toLatex());
        assertEquals("\\frac{\\sqrt{2}}{2}", surd(0, 1, 2, 2).toLatex());
        assertEquals("-\\frac{3\\sqrt{2}}{4}", surd(0, -3, 2, 4).toLatex());
        assertEquals("1 + \\sqrt{2}", surd(1, 1, 2, 1).toLatex());
        assertEquals("1 - 2\\sqrt{2}", surd(1, -2, 2, 1).toLatex());
        assertEquals("\\frac{1 + \\sqrt{5}}{2}", surd(1, 1, 5, 2).toLatex());
        assertEquals("\\frac{-3 - \\sqrt{5}}{2}", surd(-3, -1, 5, 2).toLatex());
    }

    @Test
    void plainText() {
        assertEquals("0", ExactNumber.ZERO.toString());
        assertEquals("-1/3", ExactNumber.fraction(-1, 3).toString());
        assertEquals("√2", sqrt(2).toString());
        assertEquals("-√2", sqrt(2).negate().toString());
        assertEquals("2√3", sqrt(12).toString());
        assertEquals("-3√2/4", surd(0, -3, 2, 4).toString());
        assertEquals("1 + √2", surd(1, 1, 2, 1).toString());
        assertEquals("-1 - 2√2", surd(-1, -2, 2, 1).toString());
        assertEquals("(1 + √5)/2", surd(1, 1, 5, 2).toString());
        assertEquals("(-3 - √5)/2", surd(-3, -1, 5, 2).toString());
    }

    @Test
    void equalNumbersAreEqualHowEverTheyAreReached() {
        final ExactNumber golden = surd(1, 1, 5, 2);
        final ExactNumber same = surd(2, 2, 5, 4);
        assertEquals(golden, same);
        assertEquals(golden.hashCode(), same.hashCode());
        assertEquals(ExactNumber.fraction(1, 3), ExactNumber.of(1.0 / 3));
        assertEquals(ExactNumber.fraction(1, 3).hashCode(), ExactNumber.of(1.0 / 3).hashCode());
        assertNotEquals(golden, surd(1, -1, 5, 2));
        assertNotEquals(golden, surd(1, 1, 5, 3));
        assertNotEquals(golden, surd(2, 1, 5, 2));
        assertNotEquals(sqrt(2), sqrt(3));
        assertNotEquals(golden, "(1 + √5)/2");
        assertEquals(golden, golden);
    }

    @Test
    void thePartsOfANumberAreGivenInLowestTerms() {
        // (1 + √5)/2
        final ExactNumber golden = ExactNumber.ONE.add(ExactNumber.of(5).sqrt().orElseThrow()).divide(ExactNumber.of(2));
        assertEquals(BigInteger.ONE, golden.wholePart());
        assertEquals(BigInteger.ONE, golden.rootCoefficient());
        assertEquals(BigInteger.valueOf(5), golden.radicand());
        assertEquals(BigInteger.TWO, golden.denominator());
        // -6/4 is -3/2, with no root
        final ExactNumber fraction = ExactNumber.fraction(-6, 4);
        assertEquals(BigInteger.valueOf(-3), fraction.wholePart());
        assertEquals(BigInteger.ZERO, fraction.rootCoefficient());
        assertEquals(BigInteger.ONE, fraction.radicand());
        assertEquals(BigInteger.TWO, fraction.denominator());
        // √8 is 2√2
        final ExactNumber root = ExactNumber.of(8).sqrt().orElseThrow();
        assertEquals(BigInteger.ZERO, root.wholePart());
        assertEquals(BigInteger.TWO, root.rootCoefficient());
        assertEquals(BigInteger.TWO, root.radicand());
        assertEquals(BigInteger.ONE, root.denominator());
    }
}
