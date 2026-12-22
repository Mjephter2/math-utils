package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for a number with a whole part and a square root times a power, such as
 * (7 - 3√5)/2·e^(-3 + √5).
 */
class ExactScaledPowerTests {

    private static final ExactNumber ROOT_5 = ExactNumber.of(5).sqrt().orElseThrow();
    private static final ExactNumber ROOT_2 = ExactNumber.of(2).sqrt().orElseThrow();
    /** (7 - 3√5)/2 */
    private static final ExactNumber SCALE = ExactNumber.of(7).subtract(ROOT_5.multiply(ExactNumber.of(3))).divide(ExactNumber.of(2));
    /** e^(-3 + √5) */
    private static final ExactPower POWER = (ExactPower) ExactPower.exp(ExactNumber.of(-3).add(ROOT_5));
    private static final ExactPower E = (ExactPower) ExactPower.exp(ExactNumber.ONE);

    private static ExactScaledPower scaled() {
        return (ExactScaledPower) ExactScaledPower.of(SCALE, POWER).orElseThrow();
    }

    @Test
    void writesTheNumberAsTextAndLatex() {
        final ExactScaledPower value = scaled();
        assertEquals("(7 - 3√5)/2·e^(-3 + √5)", value.toString());
        assertEquals("\\frac{7 - 3\\sqrt{5}}{2} \\cdot e^{-3 + \\sqrt{5}}", value.toLatex());
        assertEquals(SCALE.doubleValue() * Math.exp(-3 + Math.sqrt(5)), value.doubleValue(), 1e-12);
        assertEquals(SCALE, value.scale());
        assertEquals(POWER, value.power());
        assertFalse(value.isRational());
        assertEquals(1, value.signum());
        final ExactValue whole = ExactScaledPower.of(ExactNumber.ONE.add(ROOT_2), E).orElseThrow();
        assertEquals("(1 + √2)·e", whole.toString());
        assertEquals("\\left(1 + \\sqrt{2}\\right) \\cdot e", whole.toLatex());
        assertEquals(-1, ExactScaledPower.of(ExactNumber.ONE.subtract(ROOT_2), E).orElseThrow().signum());
    }

    @Test
    void simplerProductsArePowers() {
        assertEquals(Optional.of(E.multiply(ExactNumber.of(3))), ExactScaledPower.of(ExactNumber.of(3), E));
        assertEquals("√2·e", ExactScaledPower.of(ROOT_2, E).orElseThrow().toString());
        // 3√2·e times (1 + √2)/... with the power's own root folded in
        final ExactPower rootE = (ExactPower) E.multiplyRoot(ROOT_2).orElseThrow();
        assertEquals("(2 + √2)·e", ExactScaledPower.of(ExactNumber.ONE.add(ROOT_2), rootE).orElseThrow().toString());
        // √2·e times √2 - 1 is (2 - √2)·e; √2·e times √2/2 + ... gives back a power when the whole part goes
        assertEquals("e", ExactScaledPower.of(ROOT_2.divide(ExactNumber.of(2)), rootE).orElseThrow().toString());
        final ExactPower rootThreeE = (ExactPower) E.multiplyRoot(ExactNumber.of(3).sqrt().orElseThrow()).orElseThrow();
        assertEquals(Optional.empty(), ExactScaledPower.of(ExactNumber.ONE.add(ROOT_2), rootThreeE));
        assertEquals(Optional.empty(), ExactScaledPower.of(ExactNumber.ONE.add(ROOT_2), E.add(ExactNumber.ONE)));
        assertThrows(IllegalArgumentException.class, () -> ExactScaledPower.of(null, E));
        assertThrows(IllegalArgumentException.class, () -> ExactScaledPower.of(ROOT_2, null));
    }

    @Test
    void multipliesByNumbersAndPowers() {
        final ExactScaledPower value = scaled();
        assertEquals("(7 - 3√5)·e^(-3 + √5)", value.multiply(ExactNumber.of(2)).orElseThrow().toString());
        assertEquals(Optional.of(ExactNumber.ZERO), value.multiply(ExactNumber.ZERO));
        // (7 - 3√5)/2 · (7 + 3√5)/2 = 1
        final ExactNumber conjugate = ExactNumber.of(7).add(ROOT_5.multiply(ExactNumber.of(3))).divide(ExactNumber.of(2));
        assertEquals(Optional.of(POWER), value.multiply(conjugate));
        assertEquals(Optional.empty(), value.multiply(ROOT_2));
        final ExactPower inverse = (ExactPower) ExactPower.exp(ExactNumber.of(3).subtract(ROOT_5));
        assertEquals(Optional.of(SCALE), value.multiply(inverse));
        assertEquals("(7 - 3√5)/2·e^(-2 + √5)", value.multiply(E).orElseThrow().toString());
        assertEquals(Optional.empty(), value.multiply(ExactPower.pi()));
        assertEquals(Optional.empty(), value.multiply(E.add(ExactNumber.ONE)));
        assertThrows(IllegalArgumentException.class, () -> value.multiply((ExactNumber) null));
        assertThrows(IllegalArgumentException.class, () -> value.multiply((ExactPower) null));
    }

    @Test
    void arithmeticWithOtherExactValues() {
        final ExactScaledPower value = scaled();
        assertEquals(Optional.of(value), ExactArithmetic.multiply(SCALE, POWER));
        assertEquals(Optional.of(value), ExactArithmetic.multiply(POWER, SCALE));
        assertEquals("(7 - 3√5)·e^(-3 + √5)", ExactArithmetic.multiply(ExactNumber.of(2), value).orElseThrow().toString());
        assertEquals("(7 - 3√5)/2·e^(-2 + √5)", ExactArithmetic.multiply(value, E).orElseThrow().toString());
        assertEquals(Optional.empty(), ExactArithmetic.multiply(value, value));
        assertEquals(Optional.empty(), ExactArithmetic.multiply(value, ExactLogarithm.ln(ExactNumber.of(2)).orElseThrow()));
        assertEquals(Optional.empty(), ExactArithmetic.add(value, ExactNumber.ONE));
        assertEquals(Optional.empty(), ExactArithmetic.add(ExactNumber.ONE, value));
        assertEquals("(7 - 3√5)/4·e^(-3 + √5)", ExactArithmetic.divide(value, ExactNumber.of(2)).orElseThrow().toString());
        assertEquals(Optional.empty(), ExactArithmetic.divide(value, ExactNumber.ZERO));
        assertEquals(Optional.empty(), ExactArithmetic.divide(value, E));
        assertEquals(Optional.empty(), ExactArithmetic.divide(ExactNumber.ONE, value));
        assertEquals("(-7 + 3√5)/2·e^(-3 + √5)", ExactArithmetic.negate(value).toString());
        assertEquals(Optional.empty(), ExactArithmetic.root(value, 2));
    }

    @Test
    void equalNumbersAreEqual() {
        assertEquals(scaled(), scaled());
        assertEquals(scaled().hashCode(), scaled().hashCode());
        assertNotEquals(scaled(), scaled().multiply(E).orElseThrow());
        assertNotEquals(scaled(), scaled().multiply(ExactNumber.of(2)).orElseThrow());
        assertNotEquals(scaled(), "(7 - 3√5)/2·e^(-3 + √5)");
    }

    @Test
    void heightsWhereXSquaredTimesLnXSquaredChangesBend() {
        final UnivariateFunction function = Functions.parseUnivariate("x^2 ln(x)^2");
        for (final int sign : new int[] {-1, 1}) {
            final ExactNumber logarithm = ExactNumber.of(-3).add(ROOT_5.multiply(ExactNumber.of(sign))).divide(ExactNumber.of(2));
            final ExactValue x = ExactPower.exp(logarithm);
            final ExactValue height = function.exactValueAt(x).orElseThrow();
            assertTrue(height instanceof ExactScaledPower, height.toString());
            assertEquals(function.evaluate(x.doubleValue()), height.doubleValue(), 1e-12);
        }
        assertEquals("(7 - 3√5)/2·e^(-3 + √5)",
                function.exactValueAt(ExactPower.exp(ExactNumber.of(-3).add(ROOT_5).divide(ExactNumber.of(2)))).orElseThrow().toString());
    }
}
