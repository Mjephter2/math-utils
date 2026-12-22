package io.github.mjephter2.mathutils.core;

import java.math.BigInteger;
import java.util.Objects;
import java.util.Optional;

/**
 * A number (a + b·B^u) / d with whole numbers a, b and d, whose exponent u is itself a power, such
 * as e^(2^(1/3)), the answer of ln(x)³ = 2, or (10^(2^(1/3)) - 1)/2. B is e or a positive fraction
 * other than 1. An exponent that is a fraction or has a square root gives an {@link ExactPower}
 * instead; {@link #exp(ExactValue)} and {@link #power(ExactNumber, ExactValue)} pick the right one.
 * The number is kept in lowest terms (d positive, no common factor of a, b and d), so two equal
 * numbers built the same way are {@linkplain #equals(Object) equal}.
 */
public final class ExactExponential implements ExactValue {

    /** The base B; null for e. */
    private final ExactNumber base;
    /** The exponent u, a power such as 2^(1/3). */
    private final ExactPower exponent;
    /** The whole number a in (a + b·B^u) / d. */
    private final BigInteger constant;
    /** The coefficient b of the power in (a + b·B^u) / d; never 0. */
    private final BigInteger coefficient;
    /** The denominator d of (a + b·B^u) / d; always positive. */
    private final BigInteger denominator;

    private ExactExponential(final ExactNumber base, final ExactPower exponent, final BigInteger constant,
                             final BigInteger coefficient, final BigInteger denominator) {
        final BigInteger sign = BigInteger.valueOf(denominator.signum());
        final BigInteger common = constant.gcd(coefficient).gcd(denominator).multiply(sign);
        this.base = base;
        this.exponent = exponent;
        this.constant = constant.divide(common);
        this.coefficient = coefficient.divide(common);
        this.denominator = denominator.divide(common);
    }

    /**
     * {@return e to an exact power u: an {@link ExactPower} (or 1) when u is a number such as 2 or
     * √2, the power e^u when u is a power such as 2^(1/3); nothing for any other exponent}
     * @param exponent the exponent u
     * @throws IllegalArgumentException when the exponent is null
     */
    public static Optional<ExactValue> exp(final ExactValue exponent) {
        if (exponent instanceof ExactNumber number) {
            return Optional.of(ExactPower.exp(number));
        }
        return of(null, exponent);
    }

    /**
     * {@return a positive fraction B to an exact power u, as {@link ExactPower#power(ExactNumber,
     * ExactNumber)} gives it when u is a number, the power B^u when u is a power such as 2^(1/3);
     * nothing for any other exponent}
     * @param base the base B; must be a positive fraction
     * @param exponent the exponent u
     * @throws IllegalArgumentException when the base is null, not a fraction or not positive, or
     * the exponent is null
     */
    public static Optional<ExactValue> power(final ExactNumber base, final ExactValue exponent) {
        if (base == null || !base.isRational() || base.signum() <= 0) {
            throw new IllegalArgumentException("A power needs a positive fraction as its base, not " + base);
        }
        if (exponent instanceof ExactNumber number) {
            return Optional.of(ExactPower.power(base, number));
        }
        return base.equals(ExactNumber.ONE) ? Optional.of(ExactNumber.ONE) : of(base, exponent);
    }

    private static Optional<ExactValue> of(final ExactNumber base, final ExactValue exponent) {
        if (exponent == null) {
            throw new IllegalArgumentException("The exponent must be an exact value, not null");
        }
        if (!(exponent instanceof ExactPower power)) {
            return Optional.empty();
        }
        return Optional.of(new ExactExponential(base, power, BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE));
    }

    /**
     * {@return this number plus a fraction}
     * @param fraction the fraction to add
     * @throws IllegalArgumentException when the fraction is null or not a fraction
     */
    public ExactExponential add(final ExactNumber fraction) {
        requireFraction(fraction);
        // (a + b·B^u)/d + p/q = (aq + pd + bq·B^u)/(dq)
        final BigInteger q = fraction.denominator();
        return new ExactExponential(this.base, this.exponent,
                this.constant.multiply(q).add(fraction.numerator().multiply(this.denominator)),
                this.coefficient.multiply(q), this.denominator.multiply(q));
    }

    /**
     * {@return this number times a fraction: 0 for the fraction 0}
     * @param fraction the fraction to multiply by
     * @throws IllegalArgumentException when the fraction is null or not a fraction
     */
    public ExactValue multiply(final ExactNumber fraction) {
        requireFraction(fraction);
        if (fraction.signum() == 0) {
            return ExactNumber.ZERO;
        }
        return new ExactExponential(this.base, this.exponent, this.constant.multiply(fraction.numerator()),
                this.coefficient.multiply(fraction.numerator()), this.denominator.multiply(fraction.denominator()));
    }

    private static void requireFraction(final ExactNumber fraction) {
        if (fraction == null || !fraction.isRational()) {
            throw new IllegalArgumentException("A fraction is needed, not " + fraction);
        }
    }

    @Override
    public double doubleValue() {
        final double power = Math.pow(this.base == null ? Math.E : this.base.doubleValue(), this.exponent.doubleValue());
        return (this.constant.doubleValue() + this.coefficient.doubleValue() * power) / this.denominator.doubleValue();
    }

    /** {@return false: a power of e or of a fraction to an exponent such as 2^(1/3) is no fraction} */
    @Override
    public boolean isRational() {
        return false;
    }

    @Override
    public int signum() {
        // a multiple of the power alone has the sign of its coefficient, even when it is too small for a
        // double, as e^(-1000) is
        return this.constant.signum() == 0 ? this.coefficient.signum() : (int) Math.signum(doubleValue());
    }

    /**
     * {@return the number as LaTeX, such as {@code e^{2^{\frac{1}{3}}}} or
     * {@code \frac{10^{2^{\frac{1}{3}}} - 1}{2}}}
     */
    @Override
    public String toLatex() {
        final String baseLatex = this.base == null ? "e"
                : this.base.isInteger() ? this.base.toLatex() : "\\left(" + this.base.toLatex() + "\\right)";
        final String term = term(baseLatex + "^{" + this.exponent.toLatex() + "}", " \\cdot ");
        if (this.constant.signum() == 0 && this.coefficient.signum() < 0) {
            return "-" + (this.denominator.equals(BigInteger.ONE) ? term : "\\frac{" + term + "}{" + this.denominator + "}");
        }
        final String top = top(term);
        return this.denominator.equals(BigInteger.ONE) ? top : "\\frac{" + top + "}{" + this.denominator + "}";
    }

    /**
     * {@return the number as plain text, such as {@code "e^(2^(1/3))"}, {@code "-e^(2^(1/3))"} or
     * {@code "(10^(2^(1/3)) - 1)/2"}}
     */
    @Override
    public String toString() {
        final String baseText = this.base == null ? "e" : this.base.isInteger() ? this.base.toString() : "(" + this.base + ")";
        final String term = term(baseText + "^(" + this.exponent + ")", "\u00B7");
        if (this.constant.signum() == 0) {
            final String sign = this.coefficient.signum() < 0 ? "-" : "";
            return sign + term + (this.denominator.equals(BigInteger.ONE) ? "" : "/" + this.denominator);
        }
        final String top = top(term);
        return this.denominator.equals(BigInteger.ONE) ? top : "(" + top + ")/" + this.denominator;
    }

    /** {@return a + b·B^u with the power first when b is positive, the whole number first otherwise} */
    private String top(final String term) {
        if (this.constant.signum() == 0) {
            return term;
        }
        if (this.coefficient.signum() > 0) {
            return term + (this.constant.signum() < 0 ? " - " : " + ") + this.constant.abs();
        }
        return this.constant + " - " + term;
    }

    /** {@return the power times |b|: "e^(…)", "3e^(…)", or "3·10^(…)" for a numeric base} */
    private String term(final String power, final String times) {
        final BigInteger size = this.coefficient.abs();
        if (size.equals(BigInteger.ONE)) {
            return power;
        }
        return size + (this.base == null ? "" : times) + power;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof ExactExponential that && Objects.equals(this.base, that.base)
                && this.exponent.equals(that.exponent) && this.constant.equals(that.constant)
                && this.coefficient.equals(that.coefficient) && this.denominator.equals(that.denominator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.base, this.exponent, this.constant, this.coefficient, this.denominator);
    }
}
