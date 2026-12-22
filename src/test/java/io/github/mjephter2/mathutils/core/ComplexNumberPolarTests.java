package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the polar form, the powers and the roots of complex numbers.
 */
class ComplexNumberPolarTests {

    private static final ExactNumber ROOT_3 = ExactNumber.of(3).sqrt().orElseThrow();

    private static ComplexNumber z(final double real, final double imaginary) {
        return ComplexNumber.of(real, imaginary);
    }

    private static void assertClose(final ComplexNumber expected, final ComplexNumber actual) {
        assertEquals(0, expected.subtract(actual).modulus(), 1e-11 * Math.max(1, expected.modulus()),
                () -> expected + " and " + actual);
    }

    // ---- argument ----

    @ParameterizedTest
    @CsvSource({"5, 0, 0", "-5, 0, π", "0, 2, π/2", "0, -2, -π/2", "3, 3, π/4", "-3, 3, 3π/4", "-3, -3, -3π/4", "3, -3, -π/4"})
    void anglesOfTheAxesAndDiagonalsAreExact(final double real, final double imaginary, final String angle) {
        final ComplexNumber number = z(real, imaginary);
        assertEquals(angle, number.exactArgument().orElseThrow().toString());
        assertEquals(Math.atan2(imaginary, real), number.argument(), 1e-15);
    }

    @Test
    void multiplesOfASixthOfPiAreExact() {
        final ExactNumber one = ExactNumber.ONE;
        assertEquals("π/3", ComplexNumber.of(one, ROOT_3).exactArgument().orElseThrow().toString());
        assertEquals("π/6", ComplexNumber.of(ROOT_3, one).exactArgument().orElseThrow().toString());
        assertEquals("-2π/3", ComplexNumber.of(one.negate(), ROOT_3.negate()).exactArgument().orElseThrow().toString());
        assertEquals("5π/6", ComplexNumber.of(ROOT_3.negate(), one).exactArgument().orElseThrow().toString());
    }

    @Test
    void otherAnglesAreDoubles() {
        assertEquals(Optional.empty(), z(1, 2).exactArgument());
        assertEquals(Math.atan2(2, 1), z(1, 2).argument());
        assertEquals(Optional.empty(), ComplexNumber.approximate(1, 1).exactArgument());
        assertEquals(-Math.PI / 4, ComplexNumber.approximate(1, -1).argument());
    }

    @Test
    void aPartOfZeroGivesAnExactAngleEvenForDoubles() {
        assertEquals("π", ComplexNumber.approximate(-Math.PI, 0).exactArgument().orElseThrow().toString());
        assertEquals("-π/2", ComplexNumber.approximate(0, -Math.PI).exactArgument().orElseThrow().toString());
    }

    @Test
    void zeroHasNoArgument() {
        assertThrows(ArithmeticException.class, ComplexNumber.ZERO::argument);
        assertThrows(ArithmeticException.class, ComplexNumber.ZERO::exactArgument);
    }

    // ---- from polar form ----

    @Test
    void knownAnglesGiveExactParts() {
        assertEquals("1 + i√3", ComplexNumber.ofPolar(2, Math.PI / 3).toString());
        assertEquals("-√2/2 - i√2/2", ComplexNumber.ofPolar(1, -3 * Math.PI / 4).toString());
        assertEquals("-3", ComplexNumber.ofPolar(3, Math.PI).toString());
        assertEquals("3i", ComplexNumber.ofPolar(3, 2.5 * Math.PI).toString());
        assertEquals("3", ComplexNumber.ofPolar(3, 0).toString());
        assertEquals("0", ComplexNumber.ofPolar(0, 1).toString());
    }

    @Test
    void otherAnglesGiveDoubles() {
        for (final double angle : new double[] {1, Math.PI / 12, Math.PI / 3 + 1e-12, 1e9, -1e300}) {
            final ComplexNumber number = ComplexNumber.ofPolar(2, angle);
            assertFalse(number.isExact());
            assertClose(ComplexNumber.approximate(2 * Math.cos(angle), 2 * Math.sin(angle)), number);
        }
    }

    @Test
    void modulusAndArgumentGiveTheNumberBack() {
        final Random random = new Random(7);
        for (int i = 0; i < 500; i++) {
            final ComplexNumber number = z(random.nextInt(41) - 20, random.nextInt(41) - 20.5);
            assertClose(number, ComplexNumber.ofPolar(number.modulus(), number.argument()));
        }
    }

    @Test
    void aPolarFormIsChecked() {
        for (final double modulus : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ofPolar(modulus, 1));
            assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ofPolar(modulus, 0));
        }
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ofPolar(1, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ofPolar(1, Double.NEGATIVE_INFINITY));
    }

    // ---- powers ----

    @Test
    void powersOfExactNumbersAreExact() {
        assertEquals("-4", z(1, 1).pow(4).toString());
        assertEquals("237 - 3116i", z(1, 2).pow(10).toString());
        assertEquals("-i/2", z(1, 1).pow(-2).toString());
        assertEquals("1 + i", z(1, 1).pow(1).toString());
        assertEquals("1", ComplexNumber.ZERO.pow(0).toString());
        assertEquals("0", ComplexNumber.ZERO.pow(3).toString());
        assertEquals(List.of("1", "i", "-1", "-i"),
                List.of(0, 1, 2, 3).stream().map(n -> ComplexNumber.I.pow(4_000_000 + n).toString()).toList());
        assertTrue(z(1, 1).pow(1001).isExact());
    }

    @Test
    void powersMatchRepeatedMultiplication() {
        final ComplexNumber number = ComplexNumber.approximate(0.9, -0.5);
        ComplexNumber product = ComplexNumber.ONE;
        for (int n = 0; n <= 40; n++) {
            assertClose(product, number.pow(n));
            assertClose(ComplexNumber.ONE.divide(product), number.pow(-n));
            product = product.multiply(number);
        }
    }

    @Test
    void aPowerThatCannotBeHeldIsRejected() {
        assertThrows(ArithmeticException.class, () -> z(1, 1).pow(3000));
        assertThrows(ArithmeticException.class, () -> ComplexNumber.ZERO.pow(-1));
    }

    @Test
    void hugePowersOfANumberOnTheUnitCircleAreQuick() {
        final ComplexNumber real = ComplexNumber.of(ExactNumber.fraction(3, 5), ExactNumber.fraction(4, 5));
        assertTimeout(Duration.ofSeconds(5), () -> {
            assertTrue(real.pow(1000).isExact());
            final ComplexNumber power = real.pow(1_000_000);
            assertFalse(power.isExact());
            final double angle = Math.atan2(4, 3) * 1_000_000;
            assertEquals(Math.cos(angle), power.real(), 1e-8);
            assertEquals(Math.sin(angle), power.imaginary(), 1e-8);
            assertEquals(1, real.pow(Integer.MIN_VALUE).modulus(), 1e-6);
        });
    }

    @Test
    void aLongDenominatorInOnePartIsEnough() {
        final ExactNumber tiny = ExactNumber.of(new BigDecimal("1e-1500"));
        assertFalse(ComplexNumber.of(ExactNumber.ONE, tiny).pow(1).isExact());
        assertFalse(ComplexNumber.of(tiny, ExactNumber.ONE).pow(1).isExact());
    }

    // ---- roots ----

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "8  | 0   | 3 | [2, -1 + i√3, -1 - i√3]",
        "-1 | 0   | 2 | [i, -i]",
        "-1 | 0   | 4 | [√2/2 + i√2/2, -√2/2 + i√2/2, -√2/2 - i√2/2, √2/2 - i√2/2]",
        "0  | 1   | 3 | [√3/2 + i/2, -√3/2 + i/2, -i]",
        "0  | -1  | 2 | [√2/2 - i√2/2, -√2/2 + i√2/2]",
        "3  | 4   | 2 | [2 + i, -2 - i]",
        "3  | -4  | 2 | [2 - i, -2 + i]",
        "-7 | 24  | 4 | [2 + i, -1 + 2i, -2 - i, 1 - 2i]",
        "2  | 11  | 3 | [2 + i, (-2 - √3)/2 + i·(-1 + 2√3)/2, (-2 + √3)/2 - i·(1 + 2√3)/2]",
        "5  | 6   | 1 | [5 + 6i]",
        "0  | 0   | 5 | [0]",
    })
    void rootsStartFromThePrincipalOne(final double real, final double imaginary, final int n, final String roots) {
        assertEquals(roots, z(real, imaginary).roots(n).toString());
    }

    @Test
    void aRootWithFractionsAsPartsIsExact() {
        final ComplexNumber root = ComplexNumber.of(ExactNumber.fraction(5, 2), ExactNumber.fraction(-1, 3));
        for (final int n : new int[] {2, 3, 5, 7}) {
            assertTrue(root.pow(n).roots(n).stream().anyMatch(other -> other.isExact() && other.equals(root)));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 12, 25})
    void everyRootSolvesItsEquationInOrder(final int n) {
        final ComplexNumber irrational = ComplexNumber.of(ExactNumber.ONE, ExactNumber.of(2).sqrt().orElseThrow());
        for (final ComplexNumber number : List.of(z(2, 0), z(-2, 0), z(0, 5), z(1, 1), z(2, 3), z(3, 4), z(-0.25, 2),
                z(Math.PI, 1), z(-Math.E, 0), irrational, ComplexNumber.approximate(-1, -1e-3), z(1e17, 1))) {
            final List<ComplexNumber> roots = number.roots(n);
            assertEquals(n, roots.size());
            final double size = Math.pow(number.modulus(), 1.0 / n);
            for (int k = 0; k < n; k++) {
                final double angle = (number.argument() + 2 * Math.PI * k) / n;
                assertClose(ComplexNumber.approximate(size * Math.cos(angle), size * Math.sin(angle)), roots.get(k));
                assertClose(number, roots.get(k).pow(n));
            }
        }
    }

    @Test
    void theSizeOfARootStaysExact() {
        final ComplexNumber root = z(-2, 0).roots(3).get(1);
        assertEquals("-2^(1/3)", root.toString());
        assertEquals("-2", root.pow(3).toString());
        // the cube roots of 1 + i have size 2^(1/6), and one of them the angle 3π/4
        assertTrue(z(1, 1).roots(3).get(1).isExact());
    }

    @Test
    void rootsOfNumbersNearTheLimitsOfADoubleAreFound() {
        final double large = 1.7e308;
        final ComplexNumber root = z(large, large).roots(2).get(0);
        final double size = Math.sqrt(large) * Math.pow(2, 0.25);
        assertEquals(1, root.modulus() / size, 1e-12);
        assertEquals(Math.PI / 8, root.argument(), 1e-12);
        final ComplexNumber small = z(1e-200, 1e-200).roots(2).get(0);
        assertEquals(1, small.modulus() / (1e-100 * Math.pow(2, 0.25)), 1e-12);
    }

    @Test
    void theIndexOfARootIsChecked() {
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ONE.roots(0));
        assertThrows(IllegalArgumentException.class, () -> ComplexNumber.ONE.roots(-2));
    }

    @Test
    void manyRootsAreFoundQuickly() {
        assertTimeout(Duration.ofSeconds(5), () -> {
            assertEquals(10_000, ComplexNumber.ONE.roots(10_000).stream().distinct().count());
            assertEquals(10_000, z(1, 2).roots(10_000).stream().distinct().count());
        });
    }
}
