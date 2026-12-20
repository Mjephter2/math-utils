package io.github.mjephter2.mathutils.core;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.Optional;

/**
 * A real number kept exactly, as a fraction or a fraction with one square root in it: a value
 * of the form (a + b&radic;n) / d, where a, b and d are whole numbers, d is positive and n is a
 * whole number with no square factor. Examples are 1/3, &radic;2, 2&radic;3 and (1 + &radic;5) / 2.
 *
 * <p>Solvers use it to give answers such as {@code 1/3} or {@code √2} instead of the decimals
 * 0.3333333333333333 and 1.4142135623730951. The value is always kept in lowest terms, so two
 * exact numbers are {@link #equals equal} exactly when they are the same number.
 *
 * <p>Sums, differences, products and quotients stay exact as long as at most one square root
 * is involved: √2 + 1/3 and √2 &middot; √2 can be worked out, √2 + √3 cannot.
 */
public final class ExactNumber implements ExactValue {

    /** The digits a decimal can have and still be read as written by {@link #of(double)}. */
    private static final int WRITTEN_DIGITS = 15;

    /** The digits from which a decimal is read as the simple fraction whose double it is, when it is one. */
    private static final int FRACTION_DIGITS = 13;

    /** The largest denominator {@link #of(double)} looks for in a long decimal. */
    private static final long LARGEST_DENOMINATOR = 1_000_000;

    /** The largest prime tried when taking square factors out from under a square root. */
    private static final int LARGEST_TRIAL_FACTOR = 100_000;

    /** The number 0. */
    public static final ExactNumber ZERO = new ExactNumber(BigInteger.ZERO, BigInteger.ZERO, BigInteger.ONE,
            BigInteger.ONE);

    /** The number 1. */
    public static final ExactNumber ONE = new ExactNumber(BigInteger.ONE, BigInteger.ZERO, BigInteger.ONE,
            BigInteger.ONE);

    /** The whole-number part a of (a + b√n) / d. */
    private final BigInteger rational;
    /** The coefficient b of the square root in (a + b√n) / d; 0 for a fraction. */
    private final BigInteger surd;
    /** The number n under the square root in (a + b√n) / d; 1 for a fraction. */
    private final BigInteger radicand;
    /** The denominator d of (a + b√n) / d; always positive. */
    private final BigInteger denominator;

    private ExactNumber(final BigInteger rational, final BigInteger surd, final BigInteger radicand,
                        final BigInteger denominator) {
        this.rational = rational;
        this.surd = surd;
        this.radicand = radicand;
        this.denominator = denominator;
    }

    /**
     * Puts (a + b√n) / d in lowest terms: d positive, no common factor of a, b and d, and a
     * fraction written with b = 0 and n = 1.
     */
    private static ExactNumber reduced(BigInteger a, BigInteger b, BigInteger n, BigInteger d) {
        if (d.signum() == 0) {
            throw new ArithmeticException("Division by zero");
        }
        if (n.equals(BigInteger.ONE)) {
            a = a.add(b);
            b = BigInteger.ZERO;
        }
        if (b.signum() == 0) {
            n = BigInteger.ONE;
        }
        if (d.signum() < 0) {
            a = a.negate();
            b = b.negate();
            d = d.negate();
        }
        final BigInteger common = a.gcd(b).gcd(d);
        if (!common.equals(BigInteger.ONE)) {
            a = a.divide(common);
            b = b.divide(common);
            d = d.divide(common);
        }
        return new ExactNumber(a, b, n, d);
    }

    /**
     * {@return the whole number}
     * @param value the number
     */
    public static ExactNumber of(final long value) {
        return reduced(BigInteger.valueOf(value), BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE);
    }

    /**
     * {@return the fraction numerator / denominator, in lowest terms}
     * @param numerator the numerator
     * @param denominator the denominator; never 0
     * @throws ArithmeticException when the denominator is 0
     */
    public static ExactNumber fraction(final long numerator, final long denominator) {
        return reduced(BigInteger.valueOf(numerator), BigInteger.ZERO, BigInteger.ONE,
                BigInteger.valueOf(denominator));
    }

    /**
     * {@return the number a double stands for, read the way a person would write it}
     *
     * <p>A double whose shortest decimal has at most 15 significant digits is that decimal, so
     * 0.1 is 1/10 and 2.5 is 5/2, unless it has 13 or more and is the double of a fraction with a
     * denominator up to a million, as 0.0196078431372549 is of 1/51. A longer decimal is usually the result of a sum or a division
     * that the double could not hold exactly, so it is read as the fraction with the smallest
     * denominator, up to a million, that lies within two units in the last place of it:
     * 0.3333333333333333 is 1/3 and 0.30000000000000004 is 3/10. When there is no such fraction,
     * the number is the double's shortest decimal; so it is, too, for a long decimal of a
     * trillion or more.
     *
     * @param value the double; must be finite
     * @throws IllegalArgumentException when the double is NaN (not a number) or infinite
     * @see #recognize(double)
     */
    public static ExactNumber of(final double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Only a finite number can be exact: " + value);
        }
        return recognize(value).orElseGet(() -> ofDecimal(BigDecimal.valueOf(value)));
    }

    /**
     * {@return the number a double stands for when that can be told, read as {@link #of(double)}
     * reads it: a decimal with at most 15 significant digits (or the fraction a decimal of 13 to 15
     * digits stands for, as 0.0196078431372549 does for 1/51), or a longer one within two units in
     * the last place of a simple fraction; nothing for any other long decimal, such as
     * 7.3890560989306495 for e² or 3.141592653589793 for π, which the double only approximates,
     * and nothing for NaN (not a number) or an infinite double} Solvers use it to work exactly only
     * from numbers that are known exactly.
     * @param value the double
     */
    public static Optional<ExactNumber> recognize(final double value) {
        if (!Double.isFinite(value)) {
            return Optional.empty();
        }
        if (value == 0) {
            return Optional.of(ZERO);
        }
        final BigDecimal decimal = BigDecimal.valueOf(value).stripTrailingZeros();
        if (decimal.precision() > WRITTEN_DIGITS) {
            return nearbyFraction(value);
        }
        // A decimal of 13 to 15 digits that is a simple fraction's double, such as 0.0196078431372549
        // for 1/51, is that fraction
        final Optional<ExactNumber> fraction = decimal.precision() >= FRACTION_DIGITS ? nearbyFraction(value)
                : Optional.empty();
        return Optional.of(fraction.orElseGet(() -> ofDecimal(decimal)));
    }

    /**
     * {@return exactly the decimal, as a fraction in lowest terms, so 0.25 is 1/4}
     * @param decimal the decimal; never null
     * @throws IllegalArgumentException when the decimal is null
     */
    public static ExactNumber of(final BigDecimal decimal) {
        if (decimal == null) {
            throw new IllegalArgumentException("A decimal is needed");
        }
        return ofDecimal(decimal);
    }

    private static ExactNumber ofDecimal(final BigDecimal decimal) {
        final BigInteger unscaled = decimal.unscaledValue();
        final int scale = decimal.scale();
        return scale <= 0
                ? reduced(unscaled.multiply(BigInteger.TEN.pow(-scale)), BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE)
                : reduced(unscaled, BigInteger.ZERO, BigInteger.ONE, BigInteger.TEN.pow(scale));
    }

    /**
     * {@return the fraction with the smallest denominator, up to {@link #LARGEST_DENOMINATOR},
     * within two units in the last place of the value, found from the value's continued fraction;
     * nothing for a value of a trillion or more}
     */
    static Optional<ExactNumber> nearbyFraction(final double value) {
        final double tolerance = 2 * Math.ulp(value);
        final double magnitude = Math.abs(value);
        if (magnitude >= 1e12) {
            return Optional.empty();
        }
        long previousNumerator = 1;
        long previousDenominator = 0;
        long numerator = (long) Math.floor(magnitude);
        long denominator = 1;
        double remainder = magnitude - Math.floor(magnitude);
        while (denominator <= LARGEST_DENOMINATOR) {
            if (Math.abs((double) numerator / denominator - magnitude) <= tolerance) {
                return Optional.of(fraction(value < 0 ? -numerator : numerator, denominator));
            }
            // A remainder of 0 gives an infinite inverse, and the expansion ends there too.
            final double inverse = 1 / remainder;
            if (inverse > LARGEST_DENOMINATOR) {
                break;
            }
            final long term = (long) Math.floor(inverse);
            remainder = inverse - Math.floor(inverse);
            final long nextNumerator = term * numerator + previousNumerator;
            final long nextDenominator = term * denominator + previousDenominator;
            previousNumerator = numerator;
            previousDenominator = denominator;
            numerator = nextNumerator;
            denominator = nextDenominator;
        }
        return Optional.empty();
    }

    /** {@return true when the number is a fraction (a whole number included), with no square root} */
    @Override
    public boolean isRational() {
        return this.surd.signum() == 0;
    }

    /** {@return true when the number is a whole number} */
    public boolean isInteger() {
        return isRational() && this.denominator.equals(BigInteger.ONE);
    }

    /** {@return -1, 0 or 1 as the number is negative, zero or positive} */
    @Override
    public int signum() {
        if (isRational()) {
            return this.rational.signum();
        }
        final int a = this.rational.signum();
        final int b = this.surd.signum();
        if (a == 0 || a == b) {
            return b;
        }
        // a and b√n have opposite signs: the larger of a² and b²n wins.
        final int compared = this.rational.pow(2).compareTo(this.surd.pow(2).multiply(this.radicand));
        return compared > 0 ? a : b;
    }

    /** {@return a, the whole-number top of a fraction a/d; only for a rational number} */
    BigInteger numerator() {
        return this.rational;
    }

    /** {@return the number with its sign changed} */
    public ExactNumber negate() {
        return new ExactNumber(this.rational.negate(), this.surd.negate(), this.radicand, this.denominator);
    }

    /**
     * {@return the sum of this number and another}
     * @param other the number to add
     * @throws ArithmeticException when both numbers hold different square roots, such as √2 + √3
     */
    public ExactNumber add(final ExactNumber other) {
        final BigInteger n = commonRadicand(other);
        return reduced(this.rational.multiply(other.denominator).add(other.rational.multiply(this.denominator)),
                this.surd.multiply(other.denominator).add(other.surd.multiply(this.denominator)), n,
                this.denominator.multiply(other.denominator));
    }

    /**
     * {@return this number minus another}
     * @param other the number to subtract
     * @throws ArithmeticException when both numbers hold different square roots, such as √2 − √3
     */
    public ExactNumber subtract(final ExactNumber other) {
        return add(other.negate());
    }

    /**
     * {@return the product of this number and another}
     * @param other the number to multiply by
     * @throws ArithmeticException when both numbers hold different square roots, such as √2 · √3
     */
    public ExactNumber multiply(final ExactNumber other) {
        final BigInteger n = commonRadicand(other);
        // (a + b√n)(c + e√n) = ac + be·n + (ae + bc)√n
        return reduced(this.rational.multiply(other.rational).add(this.surd.multiply(other.surd).multiply(n)),
                this.rational.multiply(other.surd).add(this.surd.multiply(other.rational)), n,
                this.denominator.multiply(other.denominator));
    }

    /**
     * {@return this number divided by another}
     * @param other the number to divide by; never 0
     * @throws ArithmeticException when the other number is 0, or when both numbers hold different
     *                             square roots, such as √2 / √3
     */
    public ExactNumber divide(final ExactNumber other) {
        if (other.signum() == 0) {
            throw new ArithmeticException("Division by zero");
        }
        // Multiply by the conjugate (c − e√n)/d over itself: the denominator becomes c² − e²n.
        final ExactNumber conjugate = new ExactNumber(other.rational, other.surd.negate(), other.radicand,
                BigInteger.ONE);
        final BigInteger norm = other.rational.pow(2).subtract(other.surd.pow(2).multiply(other.radicand));
        final ExactNumber top = multiply(conjugate);
        return reduced(top.rational.multiply(other.denominator), top.surd.multiply(other.denominator),
                top.radicand, top.denominator.multiply(norm));
    }

    private BigInteger commonRadicand(final ExactNumber other) {
        if (this.isRational()) {
            return other.radicand;
        }
        if (other.isRational() || this.radicand.equals(other.radicand)) {
            return this.radicand;
        }
        throw new ArithmeticException("√" + this.radicand + " and √" + other.radicand
                + " cannot be combined into one exact number");
    }

    /**
     * {@return the square root of this number, simplified so that no square factor is left under
     * the root (√8 is 2√2 and √(1/2) is √2/2), or nothing when the number is negative or already
     * holds a square root}
     */
    public Optional<ExactNumber> sqrt() {
        if (!isRational() || this.rational.signum() < 0) {
            return Optional.empty();
        }
        // √(a/d) = √(a·d) / d, and a·d = s²·m with m free of square factors.
        final BigInteger[] split = splitSquare(this.rational.multiply(this.denominator));
        return Optional.of(reduced(BigInteger.ZERO, split[0], split[1], this.denominator));
    }

    /**
     * {@return s and m with value = s²·m, taking every square of a prime up to
     * {@link #LARGEST_TRIAL_FACTOR} out of m, and what is left too when it is itself a square}
     * A square of a larger prime can stay in m; the root is then still exact, just not fully simplified.
     */
    private static BigInteger[] splitSquare(final BigInteger value) {
        if (value.signum() == 0) {
            return new BigInteger[] {BigInteger.ZERO, BigInteger.ONE};
        }
        BigInteger rest = value;
        BigInteger outside = BigInteger.ONE;
        for (int p = 2; p <= LARGEST_TRIAL_FACTOR; p += p == 2 ? 1 : 2) {
            final BigInteger prime = BigInteger.valueOf(p);
            final BigInteger square = prime.multiply(prime);
            if (square.compareTo(rest) > 0) {
                break;
            }
            while (rest.mod(square).signum() == 0) {
                rest = rest.divide(square);
                outside = outside.multiply(prime);
            }
        }
        final BigInteger root = integerSqrt(rest);
        if (root.multiply(root).equals(rest)) {
            return new BigInteger[] {outside.multiply(root), BigInteger.ONE};
        }
        return new BigInteger[] {outside, rest};
    }

    /** {@return the largest whole number whose square is at most the value, which is not negative} */
    private static BigInteger integerSqrt(final BigInteger value) {
        if (value.bitLength() <= 52) {
            return BigInteger.valueOf((long) Math.sqrt(value.doubleValue()));
        }
        // Newton's method from above: x falls to ⌊√value⌋ and then stops.
        BigInteger x = BigInteger.ONE.shiftLeft(value.bitLength() / 2 + 1);
        while (true) {
            final BigInteger next = x.add(value.divide(x)).shiftRight(1);
            if (next.compareTo(x) >= 0) {
                return x;
            }
            x = next;
        }
    }

    /** {@return the number as a double, the nearest one to it} */
    @Override
    public double doubleValue() {
        if (isRational()) {
            return new BigDecimal(this.rational).divide(new BigDecimal(this.denominator), MathContext.DECIMAL128)
                    .doubleValue();
        }
        // Write √n to enough digits that a + b√n keeps 34 correct digits even when a and b√n nearly cancel.
        final int digits = 40 + 2 * (this.rational.abs().toString().length() + this.surd.abs().toString().length()
                + this.radicand.toString().length());
        final BigInteger scale = BigInteger.TEN.pow(digits);
        final BigInteger root = integerSqrt(this.radicand.multiply(scale).multiply(scale));
        final BigInteger top = this.rational.multiply(scale).add(this.surd.multiply(root));
        return new BigDecimal(top).divide(new BigDecimal(this.denominator.multiply(scale)), MathContext.DECIMAL128)
                .doubleValue();
    }

    /** {@return the whole number a of (a + b√n) / d, in lowest terms; the number itself times d for a fraction} */
    public BigInteger wholePart() {
        return this.rational;
    }

    /** {@return the coefficient b of the square root in (a + b√n) / d, in lowest terms; 0 for a fraction} */
    public BigInteger rootCoefficient() {
        return this.surd;
    }

    /** {@return the number n under the square root in (a + b√n) / d, with no square factor; 1 for a fraction} */
    public BigInteger radicand() {
        return this.radicand;
    }

    /** {@return the denominator d of (a + b√n) / d, in lowest terms; always positive} */
    public BigInteger denominator() {
        return this.denominator;
    }

    /**
     * {@return the number as LaTeX, such as {@code 2}, {@code -\frac{1}{3}}, {@code \sqrt{2}},
     * {@code \frac{3\sqrt{2}}{4}} or {@code \frac{1 + \sqrt{5}}{2}}}
     */
    @Override
    public String toLatex() {
        if (this.rational.signum() == 0 || isRational()) {
            final boolean negative = signOfLeadingPart() < 0;
            final String top = isRational() ? this.rational.abs().toString() : surdLatex(this.surd.abs());
            if (this.denominator.equals(BigInteger.ONE)) {
                return (negative ? "-" : "") + top;
            }
            return (negative ? "-" : "") + "\\frac{" + top + "}{" + this.denominator + "}";
        }
        final String top = this.rational + (this.surd.signum() < 0 ? " - " : " + ") + surdLatex(this.surd.abs());
        return this.denominator.equals(BigInteger.ONE) ? top : "\\frac{" + top + "}{" + this.denominator + "}";
    }

    private String surdLatex(final BigInteger coefficient) {
        return (coefficient.equals(BigInteger.ONE) ? "" : coefficient.toString()) + "\\sqrt{" + this.radicand + "}";
    }

    /**
     * {@return the number as plain text, such as {@code 2}, {@code -1/3}, {@code √2},
     * {@code 3√2/4} or {@code (1 + √5)/2}}
     */
    @Override
    public String toString() {
        if (this.rational.signum() == 0 || isRational()) {
            final String sign = signOfLeadingPart() < 0 ? "-" : "";
            final String top = isRational() ? this.rational.abs().toString() : surdText(this.surd.abs());
            return sign + top + (this.denominator.equals(BigInteger.ONE) ? "" : "/" + this.denominator);
        }
        final String top = this.rational + (this.surd.signum() < 0 ? " - " : " + ") + surdText(this.surd.abs());
        return this.denominator.equals(BigInteger.ONE) ? top : "(" + top + ")/" + this.denominator;
    }

    private String surdText(final BigInteger coefficient) {
        return (coefficient.equals(BigInteger.ONE) ? "" : coefficient.toString()) + "\u221A" + this.radicand;
    }

    /** {@return the sign of the one part of a number that is a fraction or a multiple of one root} */
    private int signOfLeadingPart() {
        return isRational() ? this.rational.signum() : this.surd.signum();
    }

    /**
     * {@return true when the other object is an exact number with the same value}
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof ExactNumber that
                && this.rational.equals(that.rational) && this.surd.equals(that.surd)
                && this.radicand.equals(that.radicand) && this.denominator.equals(that.denominator);
    }

    /** {@return a hash code that matches {@link #equals(Object)}} */
    @Override
    public int hashCode() {
        return ((this.rational.hashCode() * 31 + this.surd.hashCode()) * 31 + this.radicand.hashCode()) * 31
                + this.denominator.hashCode();
    }
}
