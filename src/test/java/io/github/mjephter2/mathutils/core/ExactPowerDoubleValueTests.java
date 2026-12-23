package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExactPowerDoubleValueTests {

    private static ExactPower exp(final long exponent) {
        return (ExactPower) ExactPower.exp(ExactNumber.of(exponent));
    }

    private static ExactNumber fraction(final BigInteger top, final BigInteger bottom) {
        return ExactNumber.of(new BigDecimal(top)).divide(ExactNumber.of(new BigDecimal(bottom)));
    }

    /** 1 minus e^(-x) times the terms x^i/i! for i from 0 to k, which is the sum of the terms after them. */
    private static ExactPower rest(final int x, final int k) {
        BigInteger sum = BigInteger.ZERO;
        BigInteger term = Combinatorics.factorial(k);
        for (int i = 0; i <= k; i++) {
            sum = sum.add(term);
            term = term.multiply(BigInteger.valueOf(x)).divide(BigInteger.valueOf(i + 1L));
        }
        return ((ExactPower) exp(-x).multiply(fraction(sum, Combinatorics.factorial(k)).negate()))
                .add(ExactNumber.ONE);
    }

    @Test
    void wholeNumbersTooLongForADouble() {
        // 300^250/250!·e^(-300), with its logarithm worked out by adding
        double logarithm = -300;
        for (int i = 1; i <= 250; i++) {
            logarithm += Math.log(300.0 / i);
        }
        final double value = exp(-300).multiply(fraction(BigInteger.valueOf(300).pow(250),
                Combinatorics.factorial(250))).doubleValue();
        assertEquals(1, value / Math.exp(logarithm), 1e-11);
    }

    @Test
    void aLongNumberAddedToAPower() {
        final ExactNumber huge = ExactNumber.of(new BigDecimal(BigInteger.TEN.pow(400)));
        assertEquals(3, exp(1).add(huge.multiply(ExactNumber.of(3))).divide(huge).doubleValue(), 1e-15);
    }

    @Test
    void aNumberThatNearlyCancelsThePower() {
        // 1 - e^(-1)(1 + 1 + 1/2! + ... + 1/k!) = e^(-1)(1/(k + 1)! + 1/(k + 2)! + ...)
        assertEquals(1, rest(1, 10).doubleValue() / 1.0047766375690937e-8, 1e-13);
        assertEquals(1, rest(1, 18).doubleValue() / (Math.exp(-1) * 8.652169989641793e-18), 1e-13);
        assertEquals(1, rest(1, 18).signum());
    }

    @Test
    @Timeout(10)
    void aRestFarTooSmallForTheDigitsOfADouble() {
        // The rest after k terms lies between its first term and 1/(1 - 1/(k + 2)) times it
        final double first = Math.exp(-1) * new BigDecimal(1).divide(new BigDecimal(Combinatorics.factorial(151)),
                MathContext.DECIMAL128).doubleValue();
        assertEquals(1 + 1 / 152.0, rest(1, 150).doubleValue() / first, 1e-4);
    }

    @Test
    @Timeout(10)
    void aRestTooSmallForADoubleKeepsItsSign() {
        // the rest after 500 terms is about 10^(-1137)
        assertEquals(0, rest(1, 500).doubleValue());
        assertEquals(1, rest(1, 500).signum());
        final ExactPower negative = (ExactPower) rest(1, 500).multiply(ExactNumber.of(-1));
        assertEquals(0, negative.doubleValue());
        assertEquals(-1, negative.signum());
    }

    @Test
    @Timeout(10)
    void aRestWithThousandsOfDigitsIsWorkedOutQuickly() {
        assertEquals(0, rest(1, 3000).doubleValue());
    }

    @Test
    void otherPowersWithLongNumbers() {
        final ExactNumber huge = ExactNumber.of(new BigDecimal(BigInteger.TEN.pow(400)));
        final ExactNumber ratio = huge.add(ExactNumber.ONE).divide(huge);
        assertEquals(Math.PI, ((ExactPower) ExactPower.pi().multiply(ratio)).doubleValue(), 1e-14);
        final ExactPower root = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
        assertEquals(Math.cbrt(2), root.multiply(ratio).doubleValue(), 1e-14);
        final ExactPower surd = (ExactPower) ExactPower.exp(ExactNumber.of(2).sqrt().orElseThrow());
        assertEquals(Math.exp(Math.sqrt(2)), surd.multiply(ratio).doubleValue(), 1e-13);
        final ExactPower withRoot = (ExactPower) exp(1).multiplyRoot(ExactNumber.of(2).sqrt().orElseThrow()).orElseThrow();
        assertEquals(Math.E * Math.sqrt(2), withRoot.multiply(ratio).doubleValue(), 1e-14);
        assertEquals(0, exp(-2_000_000).multiply(ratio).doubleValue());
        assertEquals(Double.NEGATIVE_INFINITY, exp(2_000_000).multiply(ratio.negate()).doubleValue());
    }

    @Test
    void aNumberThatNearlyCancelsPi() {
        assertEquals(Math.PI - 3, ExactPower.pi().add(ExactNumber.of(-3)).doubleValue(), 1e-15);
    }
}
