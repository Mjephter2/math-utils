package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for a power of e or of a fraction whose exponent is itself a power, such as e^(2^(1/3)).
 */
class ExactExponentialTests {

    private static final ExactPower CUBE_ROOT_2 = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
    private static final ExactExponential E_CUBE_ROOT_2 = (ExactExponential) ExactExponential.exp(CUBE_ROOT_2).orElseThrow();

    @Test
    void writesTheNumberAsTextAndLatex() {
        assertEquals("e^(2^(1/3))", E_CUBE_ROOT_2.toString());
        assertEquals("e^{2^{\\frac{1}{3}}}", E_CUBE_ROOT_2.toLatex());
        assertEquals(Math.exp(Math.cbrt(2)), E_CUBE_ROOT_2.doubleValue(), 1e-12);
        assertFalse(E_CUBE_ROOT_2.isRational());
        assertEquals(1, E_CUBE_ROOT_2.signum());
    }

    @Test
    void addsAndMultipliesByFractions() {
        final ExactExponential shifted = E_CUBE_ROOT_2.add(ExactNumber.of(-1));
        assertEquals("e^(2^(1/3)) - 1", shifted.toString());
        assertEquals("e^{2^{\\frac{1}{3}}} - 1", shifted.toLatex());
        final ExactValue half = shifted.multiply(ExactNumber.fraction(1, 2));
        assertEquals("(e^(2^(1/3)) - 1)/2", half.toString());
        assertEquals("\\frac{e^{2^{\\frac{1}{3}}} - 1}{2}", half.toLatex());
        assertEquals((Math.exp(Math.cbrt(2)) - 1) / 2, half.doubleValue(), 1e-12);
        final ExactValue flipped = shifted.multiply(ExactNumber.of(-3));
        assertEquals("3 - 3e^(2^(1/3))", flipped.toString());
        assertEquals("3 - 3e^{2^{\\frac{1}{3}}}", flipped.toLatex());
        assertEquals(-1, flipped.signum());
        assertEquals("e^(2^(1/3)) + 2", E_CUBE_ROOT_2.add(ExactNumber.of(2)).toString());
        assertEquals("-e^(2^(1/3))/4", E_CUBE_ROOT_2.multiply(ExactNumber.fraction(-1, 4)).toString());
        assertEquals("-\\frac{e^{2^{\\frac{1}{3}}}}{4}", E_CUBE_ROOT_2.multiply(ExactNumber.fraction(-1, 4)).toLatex());
        assertEquals("-e^{2^{\\frac{1}{3}}}", E_CUBE_ROOT_2.multiply(ExactNumber.of(-1)).toLatex());
        assertEquals(ExactNumber.ZERO, E_CUBE_ROOT_2.multiply(ExactNumber.ZERO));
    }

    @Test
    void powersOfFractions() {
        final ExactValue ten = ExactExponential.power(ExactNumber.of(10), CUBE_ROOT_2).orElseThrow();
        assertEquals("10^(2^(1/3))", ten.toString());
        assertEquals("10^{2^{\\frac{1}{3}}}", ten.toLatex());
        assertEquals("2·10^(2^(1/3))", ((ExactExponential) ten).multiply(ExactNumber.of(2)).toString());
        assertEquals("2 \\cdot 10^{2^{\\frac{1}{3}}}", ((ExactExponential) ten).multiply(ExactNumber.of(2)).toLatex());
        final ExactValue half = ExactExponential.power(ExactNumber.fraction(1, 2), CUBE_ROOT_2).orElseThrow();
        assertEquals("(1/2)^(2^(1/3))", half.toString());
        assertEquals("\\left(\\frac{1}{2}\\right)^{2^{\\frac{1}{3}}}", half.toLatex());
        assertEquals(Math.pow(0.5, Math.cbrt(2)), half.doubleValue(), 1e-12);
        assertEquals(Optional.of(ExactNumber.ONE), ExactExponential.power(ExactNumber.ONE, CUBE_ROOT_2));
    }

    @Test
    void numberExponentsGivePowers() {
        assertEquals(Optional.of(ExactPower.exp(ExactNumber.of(2))), ExactExponential.exp(ExactNumber.of(2)));
        assertEquals(Optional.of(ExactPower.power(ExactNumber.of(10), ExactNumber.fraction(1, 3))),
                ExactExponential.power(ExactNumber.of(10), ExactNumber.fraction(1, 3)));
        final ExactValue ln2 = ExactLogarithm.ln(ExactNumber.of(2)).orElseThrow();
        assertEquals(Optional.empty(), ExactExponential.exp(ln2));
        assertEquals(Optional.empty(), ExactExponential.exp(E_CUBE_ROOT_2));
    }

    @Test
    void refusesBadBasesAndExponents() {
        assertThrows(IllegalArgumentException.class, () -> ExactExponential.exp(null));
        assertThrows(IllegalArgumentException.class, () -> ExactExponential.power(ExactNumber.of(2), null));
        assertThrows(IllegalArgumentException.class, () -> ExactExponential.power(null, CUBE_ROOT_2));
        assertThrows(IllegalArgumentException.class, () -> ExactExponential.power(ExactNumber.of(-2), CUBE_ROOT_2));
        assertThrows(IllegalArgumentException.class, () -> ExactExponential.power(ExactNumber.ZERO, CUBE_ROOT_2));
        final ExactNumber root2 = ExactNumber.of(2).sqrt().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> ExactExponential.power(root2, CUBE_ROOT_2));
        assertThrows(IllegalArgumentException.class, () -> E_CUBE_ROOT_2.add(root2));
        assertThrows(IllegalArgumentException.class, () -> E_CUBE_ROOT_2.add(null));
        assertThrows(IllegalArgumentException.class, () -> E_CUBE_ROOT_2.multiply(root2));
    }

    @Test
    void equalNumbersAreEqual() {
        final ExactValue again = ExactExponential.exp(CUBE_ROOT_2).orElseThrow();
        assertEquals(E_CUBE_ROOT_2, again);
        assertEquals(E_CUBE_ROOT_2.hashCode(), again.hashCode());
        assertEquals(E_CUBE_ROOT_2.add(ExactNumber.ONE).multiply(ExactNumber.of(2)),
                E_CUBE_ROOT_2.multiply(ExactNumber.of(2)) instanceof ExactExponential twice ? twice.add(ExactNumber.of(2)) : null);
        assertNotEquals(E_CUBE_ROOT_2, ExactExponential.power(ExactNumber.of(10), CUBE_ROOT_2).orElseThrow());
        assertNotEquals(E_CUBE_ROOT_2, E_CUBE_ROOT_2.add(ExactNumber.ONE));
        assertNotEquals(E_CUBE_ROOT_2, E_CUBE_ROOT_2.multiply(ExactNumber.of(2)));
        assertNotEquals(E_CUBE_ROOT_2, E_CUBE_ROOT_2.multiply(ExactNumber.fraction(1, 2)));
        assertNotEquals(E_CUBE_ROOT_2, ExactExponential.exp(CUBE_ROOT_2.multiply(ExactNumber.of(2))).orElseThrow());
        assertNotEquals(E_CUBE_ROOT_2, "e^(2^(1/3))");
    }

    @Test
    void arithmeticWithOtherExactValues() {
        assertEquals("e^(2^(1/3)) + 1", ExactArithmetic.add(E_CUBE_ROOT_2, ExactNumber.ONE).orElseThrow().toString());
        assertEquals("e^(2^(1/3)) + 1", ExactArithmetic.add(ExactNumber.ONE, E_CUBE_ROOT_2).orElseThrow().toString());
        assertEquals(Optional.empty(), ExactArithmetic.add(E_CUBE_ROOT_2, CUBE_ROOT_2));
        assertEquals(Optional.empty(), ExactArithmetic.add(E_CUBE_ROOT_2, E_CUBE_ROOT_2));
        assertEquals("3e^(2^(1/3))", ExactArithmetic.multiply(ExactNumber.of(3), E_CUBE_ROOT_2).orElseThrow().toString());
        assertEquals("3e^(2^(1/3))", ExactArithmetic.multiply(E_CUBE_ROOT_2, ExactNumber.of(3)).orElseThrow().toString());
        assertEquals(Optional.empty(), ExactArithmetic.multiply(E_CUBE_ROOT_2, CUBE_ROOT_2));
        assertEquals("e^(2^(1/3))/3", ExactArithmetic.divide(E_CUBE_ROOT_2, ExactNumber.of(3)).orElseThrow().toString());
        assertEquals(Optional.empty(), ExactArithmetic.divide(E_CUBE_ROOT_2, ExactNumber.of(2).sqrt().orElseThrow()));
        assertEquals(Optional.empty(), ExactArithmetic.divide(E_CUBE_ROOT_2, ExactNumber.ZERO));
        assertEquals(Optional.empty(), ExactArithmetic.divide(ExactNumber.ONE, E_CUBE_ROOT_2));
        assertEquals("-e^(2^(1/3))", ExactArithmetic.negate(E_CUBE_ROOT_2).toString());
        assertEquals(Optional.empty(), ExactArithmetic.root(E_CUBE_ROOT_2, 2));
        assertEquals("e^(2^(1/3)) + 1", E_CUBE_ROOT_2.plus(ExactNumber.ONE).orElseThrow().toString());
    }

    @Test
    void signOfNumbersTooSmallForADouble() {
        // e^(-1000·2^(1/3)) is about 10^(-547)
        final ExactExponential tiny = (ExactExponential) ExactExponential.exp(CUBE_ROOT_2.multiply(ExactNumber.of(-1000)))
                .orElseThrow();
        assertEquals(0, tiny.doubleValue());
        assertEquals(1, tiny.signum());
        assertEquals(-1, tiny.multiply(ExactNumber.fraction(-2, 3)).signum());
        assertEquals(1, tiny.add(ExactNumber.ONE).signum());
        assertEquals(-1, tiny.add(ExactNumber.of(-1)).signum());
    }
}
