package io.github.mjephter2.mathutils.internal;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.MathContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BigExponentialTests {

    private static BigDecimal exp(final double exponent, final int digits) {
        return BigExponential.exp(BigDecimal.valueOf(exponent), new MathContext(digits));
    }

    @Test
    void fiftyDigitsOfE() {
        assertEquals("2.7182818284590452353602874713526624977572470937000", exp(1, 50).toString());
    }

    @Test
    void eToTheZeroIsOne() {
        assertEquals(0, BigDecimal.ONE.compareTo(exp(0, 50)));
    }

    @Test
    void agreesWithDoubles() {
        for (final double x : new double[] {-700, -20.5, -1, -0.25, 0.1, 0.5, 3, 42.42, 700}) {
            assertEquals(1, exp(x, 30).doubleValue() / Math.exp(x), 1e-13);
        }
    }

    @Test
    void oppositeExponentsMultiplyToOne() {
        final MathContext digits = new MathContext(60);
        for (final double x : new double[] {0.3, 12, 5_000, 1_000_000}) {
            assertEquals(1, exp(x, 60).multiply(exp(-x, 60), digits).doubleValue(), 1e-15);
            assertEquals(0, exp(x, 60).multiply(exp(-x, 60), digits).subtract(BigDecimal.ONE).doubleValue(), 1e-55);
        }
    }
}
