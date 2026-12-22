package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for complex numbers a + bi: their parts, arithmetic, modulus, text and LaTeX.
 */
class ComplexNumberTests {

    private static final ExactNumber ZERO = ExactNumber.ZERO;
    private static final ExactNumber ONE = ExactNumber.ONE;
    private static final ExactNumber ROOT_2 = ExactNumber.of(2).sqrt().orElseThrow();
    private static final ExactNumber ROOT_3 = ExactNumber.of(3).sqrt().orElseThrow();
    private static final ExactPower E = (ExactPower) ExactPower.exp(ONE);
    private static final ExactValue LN_2 = ExactLogarithm.ln(ExactNumber.of(2)).orElseThrow();
    /** (1 + √2)·e, a kind of exact value that cannot add 0 or its own negative */
    private static final ExactValue SCALED = ExactScaledPower.of(ONE.add(ROOT_2), E).orElseThrow();
    /** 10^(-400), above 0 but too small for a double */
    private static final ExactNumber TINY = ExactNumber.of(new BigDecimal("1e-400"));

    private static void assertExact(final String expected, final ComplexNumber actual) {
        assertEquals(expected, actual.toString());
        assertTrue(actual.isExact());
    }

    private static void assertClose(final double real, final double imaginary, final ComplexNumber actual) {
        assertEquals(real, actual.real(), 1e-12 * Math.max(1, Math.abs(real)));
        assertEquals(imaginary, actual.imaginary(), 1e-12 * Math.max(1, Math.abs(imaginary)));
    }

    // ---- making a number ----

    @Test
    void exactPartsAreKept() {
        final ComplexNumber z = ComplexNumber.of(ExactNumber.fraction(1, 3), ROOT_2);
        assertEquals(Optional.of(ExactNumber.fraction(1, 3)), z.exactReal());
        assertEquals(Optional.of(ROOT_2), z.exactImaginary());
        assertEquals(1.0 / 3, z.real());
        assertEquals(Math.sqrt(2), z.imaginary());
        assertTrue(z.isExact());
    }

    @Test
    void doublesAreReadAsAPersonWritesThem() {
        assertExact("1/2 + 3i", ComplexNumber.of(0.5, 3));
        assertExact("1/3 - i", ComplexNumber.of(1.0 / 3, -1));
        final ComplexNumber pi = ComplexNumber.of(Math.PI, 2);
        assertEquals(Optional.empty(), pi.exactReal());
        assertEquals(Optional.of(ExactNumber.of(2)), pi.exactImaginary());
        assertFalse(pi.isExact());
        assertFalse(ComplexNumber.of(2, Math.PI).isExact());
        assertEquals(Math.PI, pi.real());
    }

    @Test
    void approximatePartsStayDoubles() {
        final ComplexNumber z = ComplexNumber.approximate(0.5, 2);
        assertEquals(Optional.empty(), z.exactReal());
        assertEquals(Optional.empty(), z.exactImaginary());
        assertFalse(z.isExact());
        assertEquals("0.5 + 2i", z.toString());
    }

    @Test
    void partsMustBeFiniteNumbers() {
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.of(null, ONE));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.of(ONE, null));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.of(Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.of(1, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.approximate(Double.NEGATIVE_INFINITY, 1));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.approximate(1, Double.NaN));
        final ExactValue huge = ExactPower.exp(ExactNumber.of(1000));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.of(huge, ONE));
    }

    @Test
    void constants() {
        assertExact("0", ComplexNumber.ZERO);
        assertExact("1", ComplexNumber.ONE);
        assertExact("i", ComplexNumber.I);
    }

    // ---- arithmetic ----

    @Test
    void addsAndSubtracts() {
        final ComplexNumber z = ComplexNumber.of(1, 2);
        final ComplexNumber w = ComplexNumber.of(3, -5);
        assertExact("4 - 3i", z.add(w));
        assertExact("-2 + 7i", z.subtract(w));
        assertExact("0", z.subtract(z));
        assertExact("3/10", ComplexNumber.of(0.1, 1).add(ComplexNumber.of(0.2, -1)));
    }

    @Test
    void sumsThatCannotBeExactAreDoubles() {
        final ComplexNumber sum = ComplexNumber.of(ROOT_2, ONE).add(ComplexNumber.of(ROOT_3, ONE));
        assertEquals(Optional.empty(), sum.exactReal());
        assertEquals(Optional.of(ExactNumber.of(2)), sum.exactImaginary());
        assertClose(Math.sqrt(2) + Math.sqrt(3), 2, sum);
    }

    @Test
    void addingZeroOrTheNegativeStaysExactForEveryKindOfValue() {
        final ComplexNumber z = ComplexNumber.of(SCALED, SCALED);
        assertExact(z.toString(), z.add(ComplexNumber.ZERO));
        assertExact(z.toString(), ComplexNumber.ZERO.add(z));
        assertExact("0", z.subtract(z));
    }

    @Test
    void iSquaredIsMinusOne() {
        assertExact("-1", ComplexNumber.I.multiply(ComplexNumber.I));
    }

    @Test
    void multiplies() {
        assertExact("-5 + 10i", ComplexNumber.of(1, 2).multiply(ComplexNumber.of(3, 4)));
        assertExact("3", ComplexNumber.of(ONE, ROOT_2).multiply(ComplexNumber.of(ONE, ROOT_2.negate())));
        assertExact("e + i·e", ComplexNumber.of(1, 1).multiply(ComplexNumber.of(E, ZERO)));
        assertExact("0", ComplexNumber.of(SCALED, LN_2).multiply(ComplexNumber.ZERO));
    }

    @Test
    void anExactFactorTimesADoubleIsADouble() {
        final ComplexNumber exactTimesDouble = ComplexNumber.of(2, 0).multiply(ComplexNumber.approximate(0.25, 1.5));
        assertFalse(exactTimesDouble.isExact());
        assertEquals("0.5 + 3i", exactTimesDouble.toString());
        final ComplexNumber doubleTimesExact = ComplexNumber.approximate(0.25, 1.5).multiply(ComplexNumber.of(2, 0));
        assertEquals(exactTimesDouble, doubleTimesExact);
        assertClose(2.25, 1.5, ComplexNumber.approximate(0.25, 1.5).add(ComplexNumber.of(2, 0)));
        assertClose(2.25, 2.5, ComplexNumber.of(2, 1).add(ComplexNumber.approximate(0.25, 1.5)));
    }

    @Test
    void divides() {
        assertExact("-1/5 + 2i/5", ComplexNumber.of(1, 2).divide(ComplexNumber.of(3, -4)));
        assertExact("1/2 - i/2", ComplexNumber.ONE.divide(ComplexNumber.of(1, 1)));
        assertExact("e", ComplexNumber.of(E, E).divide(ComplexNumber.of(1, 1)));
        assertExact("1", ComplexNumber.of(ONE, ROOT_2).divide(ComplexNumber.of(ONE, ROOT_2)));
    }

    @Test
    void dividesByARealNumber() {
        assertExact("1/2 + i", ComplexNumber.of(1, 2).divide(ComplexNumber.of(2, 0)));
        assertExact("i", ComplexNumber.of(ZERO, E).divide(ComplexNumber.of(E, ZERO)));
        assertExact("0", ComplexNumber.ZERO.divide(ComplexNumber.of(LN_2, ZERO)));
        assertClose(0.5, 1, ComplexNumber.of(1, 2).divide(ComplexNumber.approximate(2, 0)));
    }

    @Test
    void dividesByAMultipleOfI() {
        assertExact("2 - i", ComplexNumber.of(1, 2).divide(ComplexNumber.I));
        assertExact("-i", ComplexNumber.ONE.divide(ComplexNumber.I));
        assertExact("1/2", ComplexNumber.of(ZERO, ROOT_2).divide(ComplexNumber.of(ZERO, ROOT_2.multiply(ExactNumber.of(2)))));
    }

    @Test
    void quotientsThatCannotBeExactAreDoubles() {
        // the norm ln(2)² + 1 has no exact form
        final ComplexNumber noNorm = ComplexNumber.ONE.divide(ComplexNumber.of(LN_2, ONE));
        assertFalse(noNorm.isExact());
        final double ln2 = Math.log(2);
        assertClose(ln2 / (ln2 * ln2 + 1), -1 / (ln2 * ln2 + 1), noNorm);
        // the norm is 2, but ln(2) + e and e - ln(2) have no exact form
        final ComplexNumber noTop = ComplexNumber.of(LN_2, E).divide(ComplexNumber.of(1, 1));
        assertFalse(noTop.isExact());
        assertClose((ln2 + Math.E) / 2, (Math.E - ln2) / 2, noTop);
        assertClose(0.44, 0.08, ComplexNumber.approximate(1, 2).divide(ComplexNumber.of(3, 4)));
        assertClose(0.44, 0.08, ComplexNumber.of(1, 2).divide(ComplexNumber.approximate(3, 4)));
    }

    @Test
    void divisionByZeroIsRefused() {
        assertThrows(ArithmeticException.class, () -> ComplexNumber.ONE.divide(ComplexNumber.ZERO));
        assertThrows(ArithmeticException.class, () -> ComplexNumber.ZERO.divide(ComplexNumber.approximate(-0.0, 0)));
    }

    @Test
    void partsNearTheLimitsOfADoubleDivideWithoutOverflow() {
        assertClose(1, 0, ComplexNumber.approximate(1e300, 1e300).divide(ComplexNumber.approximate(1e300, 1e300)));
        assertExact("1", ComplexNumber.of(1e300, 1e300).divide(ComplexNumber.of(1e300, 1e300)));
        assertClose(1, 0, ComplexNumber.approximate(1e-300, 1e-300).divide(ComplexNumber.approximate(1e-300, 1e-300)));
    }

    @Test
    void resultsTooLargeForADoubleAreRefused() {
        final ComplexNumber large = ComplexNumber.approximate(1e300, 0);
        assertThrows(ArithmeticException.class, () -> large.multiply(large));
        assertThrows(ArithmeticException.class, () -> large.divide(ComplexNumber.approximate(1e-300, 0)));
        final ComplexNumber exact = ComplexNumber.of(1e300, 0);
        assertThrows(ArithmeticException.class, () -> exact.multiply(exact));
    }

    @Test
    void theOtherNumberIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ONE.add(null));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ONE.subtract(null));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ONE.multiply(null));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ONE.divide(null));
    }

    @Test
    void negatesAndConjugates() {
        assertExact("-1 - 2i", ComplexNumber.of(1, 2).negate());
        assertExact("1 - 2i", ComplexNumber.of(1, 2).conjugate());
        assertEquals("-0.5 - 1.5i", ComplexNumber.approximate(0.5, 1.5).negate().toString());
        assertEquals(ComplexNumber.approximate(0, 0), ComplexNumber.approximate(0, 0).negate());
    }

    /** Random numbers with small fractions as parts, checked against the formulas worked out with doubles. */
    @Test
    void exactArithmeticMatchesDoubles() {
        final Random random = new Random(42);
        for (int trial = 0; trial < 2000; trial++) {
            final double a = (random.nextInt(41) - 20) / 4.0;
            final double b = (random.nextInt(41) - 20) / 4.0;
            final double c = (random.nextInt(41) - 20) / 4.0;
            final double d = (random.nextInt(41) - 20) / 4.0;
            final ComplexNumber z = ComplexNumber.of(a, b);
            final ComplexNumber w = ComplexNumber.of(c, d);
            assertClose(a + c, b + d, z.add(w));
            assertClose(a - c, b - d, z.subtract(w));
            assertClose(a * c - b * d, a * d + b * c, z.multiply(w));
            if (c != 0 || d != 0) {
                final double norm = c * c + d * d;
                final ComplexNumber quotient = z.divide(w);
                assertTrue(quotient.isExact());
                assertClose((a * c + b * d) / norm, (b * c - a * d) / norm, quotient);
                assertEquals(z, quotient.multiply(w));
            }
        }
    }

    /** Multiplying by (3 + 4i)/5 turns a number without changing its modulus, so 1000 turns still give exactly 1. */
    @Test
    void longExactCalculationsStayExactAndFast() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            final ComplexNumber turn = ComplexNumber.of(0.6, 0.8);
            ComplexNumber z = ComplexNumber.ONE;
            for (int k = 0; k < 1000; k++) {
                z = z.multiply(turn);
            }
            assertTrue(z.isExact());
            assertExact("1", z.multiply(z.conjugate()));
        });
    }

    // ---- modulus ----

    @Test
    void modulus() {
        assertEquals(5, ComplexNumber.of(3, 4).modulus());
        assertEquals(Optional.of(ExactNumber.of(5)), ComplexNumber.of(3, 4).exactModulus());
        assertEquals(Optional.of(ROOT_2), ComplexNumber.of(1, 1).exactModulus());
        assertEquals(Optional.of(ExactNumber.of(3)), ComplexNumber.of(-3, 0).exactModulus());
        assertEquals(Optional.of(E), ComplexNumber.of(ZERO, E).exactModulus());
        assertEquals(Optional.of(ZERO), ComplexNumber.ZERO.exactModulus());
        assertEquals(1.5e300, ComplexNumber.approximate(0.9e300, 1.2e300).modulus(), 1e286);
        assertEquals("1500", ComplexNumber.of(900, 1200).exactModulus().orElseThrow().toString());
        assertTrue(ComplexNumber.of(3e200, 4e200).exactModulus().isPresent());
    }

    @Test
    void modulusWithNoExactForm() {
        assertEquals(Optional.empty(), ComplexNumber.approximate(3, 4).exactModulus());
        assertEquals(Optional.empty(), ComplexNumber.of(LN_2, ONE).exactModulus());
        assertEquals(Optional.empty(), ComplexNumber.of(ONE, ONE.add(ROOT_2)).exactModulus());
        assertEquals(Math.hypot(Math.log(2), 1), ComplexNumber.of(LN_2, ONE).modulus(), 1e-15);
    }

    // ---- text and LaTeX ----

    @Test
    void writesFractionsAndRoots() {
        final ComplexNumber cubeRootOfOne = ComplexNumber.of(ExactNumber.fraction(-1, 2), ROOT_3.divide(ExactNumber.of(2)));
        assertEquals("-1/2 + i√3/2", cubeRootOfOne.toString());
        assertEquals("-\\frac{1}{2} + \\frac{i\\sqrt{3}}{2}", cubeRootOfOne.toLatex());
        final ComplexNumber z = ComplexNumber.of(ROOT_2, ROOT_2.multiply(ExactNumber.of(-3)));
        assertEquals("√2 - 3i√2", z.toString());
        assertEquals("\\sqrt{2} - 3i\\sqrt{2}", z.toLatex());
        assertEquals("3i/4", ComplexNumber.of(0, 0.75).toString());
        assertEquals("\\frac{3i}{4}", ComplexNumber.of(0, 0.75).toLatex());
        assertEquals("-i", ComplexNumber.I.negate().toString());
        assertEquals("-i", ComplexNumber.I.negate().toLatex());
        assertEquals("-2", ComplexNumber.of(-2, 0).toLatex());
    }

    @Test
    void writesOtherExactPartsAfterADot() {
        assertEquals("1 + i·(1 + √2)", ComplexNumber.of(ONE, ONE.add(ROOT_2)).toString());
        assertEquals("1 + i \\cdot \\left(1 + \\sqrt{2}\\right)", ComplexNumber.of(ONE, ONE.add(ROOT_2)).toLatex());
        final ExactNumber third = ONE.add(ROOT_2).divide(ExactNumber.of(3));
        assertEquals("-i·(1 + √2)/3", ComplexNumber.of(ZERO, third.negate()).toString());
        assertEquals("i·e", ComplexNumber.of(ZERO, E).toString());
        assertEquals("i \\cdot e", ComplexNumber.of(ZERO, E).toLatex());
        assertEquals("i·(e + 1)", ComplexNumber.of(ZERO, E.add(ONE)).toString());
        assertEquals("i·ln(2)", ComplexNumber.of(ZERO, LN_2).toString());
    }

    @Test
    void writesDoublesAsDecimals() {
        final ComplexNumber z = ComplexNumber.approximate(1.0 / 3, -0.25);
        assertEquals("0.3333333333333333 - 0.25i", z.toString());
        assertEquals("0.3333333333333333 - 0.25i", z.toLatex());
        assertEquals("0", ComplexNumber.approximate(-0.0, -0.0).toString());
        assertEquals("2 - i", ComplexNumber.approximate(2, -1).toString());
        assertEquals("2 - i", ComplexNumber.approximate(2, -1).toLatex());
    }

    // ---- comparing ----

    @Test
    void realNumbers() {
        assertTrue(ComplexNumber.of(2, 0).isReal());
        assertTrue(ComplexNumber.approximate(2, -0.0).isReal());
        assertFalse(ComplexNumber.I.isReal());
    }

    @Test
    void aPartTooSmallForADoubleIsNotZero() {
        final ComplexNumber z = ComplexNumber.of(ONE, TINY);
        assertEquals(0, z.imaginary());
        assertFalse(z.isReal());
        assertTrue(z.toString().startsWith("1 + i/1000"));
    }

    @Test
    void equalNumbersHaveTheSameNearestDoubles() {
        assertEquals(ComplexNumber.of(0.5, 2), ComplexNumber.approximate(0.5, 2));
        assertEquals(ComplexNumber.of(0.5, 2).hashCode(), ComplexNumber.approximate(0.5, 2).hashCode());
        assertEquals(ComplexNumber.approximate(0.0, 1), ComplexNumber.approximate(-0.0, 1));
        assertEquals(ComplexNumber.approximate(0.0, 1).hashCode(), ComplexNumber.approximate(-0.0, 1).hashCode());
        assertNotEquals(ComplexNumber.of(1, 2), ComplexNumber.of(1, 3));
        assertNotEquals(ComplexNumber.of(1, 2), ComplexNumber.of(3, 2));
        assertNotEquals(ComplexNumber.ONE, (Object) "1");
    }
}
