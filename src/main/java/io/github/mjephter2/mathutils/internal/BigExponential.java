package io.github.mjephter2.mathutils.internal;

import java.math.BigDecimal;
import java.math.MathContext;

/** Powers of e with as many digits as needed. */
public final class BigExponential {

    /** Extra digits kept on the way, so that rounding errors stay out of the answer. */
    private static final int EXTRA_DIGITS = 15;

    private BigExponential() {
    }

    /**
     * {@return e to a power, right to about the digits of the context}
     * @param exponent the exponent, at most a million up to sign
     * @param context the digits to keep
     */
    public static BigDecimal exp(final BigDecimal exponent, final MathContext context) {
        final MathContext work = new MathContext(context.getPrecision() + EXTRA_DIGITS);
        // e^x = (e^(x/2^n))^(2^n), with n so large that x/2^n is below 1/2 and the series falls fast
        BigDecimal small = exponent;
        int halvings = 0;
        while (small.abs().compareTo(BigDecimal.valueOf(0.5)) > 0) {
            small = small.divide(BigDecimal.valueOf(2), work);
            halvings++;
        }
        // 1 + x + x²/2! + x³/3! + ...
        BigDecimal sum = BigDecimal.ONE;
        BigDecimal term = BigDecimal.ONE;
        for (int k = 1; term.abs().compareTo(BigDecimal.ONE.scaleByPowerOfTen(-work.getPrecision())) > 0; k++) {
            term = term.multiply(small, work).divide(BigDecimal.valueOf(k), work);
            sum = sum.add(term, work);
        }
        for (int i = 0; i < halvings; i++) {
            sum = sum.multiply(sum, work);
        }
        return sum.round(context);
    }
}
