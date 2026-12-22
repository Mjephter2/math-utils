package io.github.mjephter2.mathutils.core;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;
import java.util.Optional;

/**
 * An exact value (a + b·ln(r)) / d with whole numbers a, b ≠ 0 and d &gt; 0 in lowest terms, and a
 * fraction r &gt; 1 that is not a power of another fraction, such as ln(2), ln(3)/2 or 1 + ln(2).
 * ln(4) is kept as 2·ln(2) and ln(1/2) as -ln(2), so that equal values are written the same way.
 */
public final class ExactLogarithm implements ExactValue {

    /** The largest power looked for when a fraction is written as a power of a smaller one. */
    private static final int LARGEST_POWER = 64;

    /** The argument r, a fraction above 1 that is not a power of another fraction. */
    private final ExactNumber argument;
    /** The whole number a. */
    private final BigInteger constant;
    /** The coefficient b of the logarithm; never 0. */
    private final BigInteger coefficient;
    /** The denominator d; always positive. */
    private final BigInteger denominator;

    private ExactLogarithm(final ExactNumber argument, final BigInteger constant, final BigInteger coefficient,
                           final BigInteger denominator) {
        this.argument = argument;
        this.constant = constant;
        this.coefficient = coefficient;
        this.denominator = denominator;
    }

    /** {@return (a + b·ln(r)) / d in lowest terms with a positive d, for this value's r} */
    private ExactLogarithm with(final BigInteger a, final BigInteger b, final BigInteger d) {
        final BigInteger sign = BigInteger.valueOf(d.signum());
        final BigInteger common = a.gcd(b).gcd(d).multiply(sign);
        return new ExactLogarithm(this.argument, a.divide(common), b.divide(common), d.divide(common));
    }

    /**
     * {@return the natural logarithm of a positive value v known exactly: 0 for 1, and otherwise
     * k·ln(r) for v = r^k, such as ln(2) for 2, 2·ln(2) for 4 and -ln(2) for 1/2; a square root such as
     * √2/2 gives half the logarithm of its square, -ln(2)/2; nothing for 0, a negative value, a
     * fraction plus a square root, such as 1 + √2, or a value that is not an {@link ExactNumber}}
     * @param value v
     */
    public static Optional<ExactValue> ln(final ExactValue value) {
        if (!(value instanceof ExactNumber number) || number.signum() <= 0) {
            return Optional.empty();
        }
        if (!number.isRational()) {
            if (number.wholePart().signum() != 0) {
                return Optional.empty(); // no power of 1 + √2 is a fraction
            }
            final ExactNumber square = number.multiply(number);
            // the square is a fraction other than 1, whose logarithm is an ExactLogarithm
            return ln(square).map(log -> ((ExactLogarithm) log).divide(ExactNumber.of(2)));
        }
        if (number.equals(ExactNumber.ONE)) {
            return Optional.of(ExactNumber.ZERO);
        }
        BigInteger top = number.wholePart();
        BigInteger bottom = number.denominator();
        BigInteger sign = BigInteger.ONE;
        if (top.compareTo(bottom) < 0) {
            final BigInteger swap = top;
            top = bottom;
            bottom = swap;
            sign = sign.negate();
        }
        // r^k with the largest k: take out k-th roots while top and bottom both have them
        BigInteger power = sign;
        for (int k = 2; k <= LARGEST_POWER; k++) {
            Optional<BigInteger> topRoot = wholeRoot(top, k);
            Optional<BigInteger> bottomRoot = topRoot.isEmpty() ? Optional.empty() : wholeRoot(bottom, k);
            while (topRoot.isPresent() && bottomRoot.isPresent()) {
                top = topRoot.get();
                bottom = bottomRoot.get();
                power = power.multiply(BigInteger.valueOf(k));
                topRoot = wholeRoot(top, k);
                bottomRoot = topRoot.isEmpty() ? Optional.empty() : wholeRoot(bottom, k);
            }
        }
        return Optional.of(new ExactLogarithm(fraction(top, bottom), BigInteger.ZERO, power, BigInteger.ONE));
    }

    private static ExactNumber fraction(final BigInteger top, final BigInteger bottom) {
        return ExactNumber.of(new BigDecimal(top)).divide(ExactNumber.of(new BigDecimal(bottom)));
    }

    /** {@return the whole k-th root of a positive whole number, when it has one} */
    private static Optional<BigInteger> wholeRoot(final BigInteger value, final int k) {
        BigInteger low = BigInteger.ONE;
        BigInteger high = BigInteger.ONE.shiftLeft(value.bitLength() / k + 1);
        while (low.compareTo(high) <= 0) {
            final BigInteger middle = low.add(high).shiftRight(1);
            final int compared = middle.pow(k).compareTo(value);
            if (compared == 0) {
                return Optional.of(middle);
            } else if (compared < 0) {
                low = middle.add(BigInteger.ONE);
            } else {
                high = middle.subtract(BigInteger.ONE);
            }
        }
        return Optional.empty();
    }

    /**
     * {@return e to the power of this value, when it is a fraction times ln(r) with nothing added,
     * k·ln(r), which is r^k: 2 for ln(2), 1/4 for -2ln(2) and √2 for ln(2)/2; nothing when a
     * number is added, as in 1 + ln(2)}
     */
    public Optional<ExactValue> exp() {
        if (this.constant.signum() != 0) {
            return Optional.empty();
        }
        return Optional.of(ExactPower.power(this.argument, fraction(this.coefficient, this.denominator)));
    }

    /** {@return the argument r of ln(r)} */
    public ExactNumber argument() {
        return this.argument;
    }

    /**
     * {@return this value plus a fraction}
     * @param fraction a fraction; must not hold a square root
     * @throws IllegalArgumentException when the value is not a fraction
     */
    public ExactLogarithm add(final ExactNumber fraction) {
        requireFraction(fraction);
        final BigInteger top = fraction.wholePart();
        final BigInteger bottom = fraction.denominator();
        return with(this.constant.multiply(bottom).add(top.multiply(this.denominator)),
                this.coefficient.multiply(bottom), this.denominator.multiply(bottom));
    }

    /**
     * {@return this value plus another, when both are logarithms of the same r; the result is a
     * fraction when the logarithms cancel, as ln(2) - ln(2) does}
     * @param other the other value
     */
    public Optional<ExactValue> addLogarithm(final ExactLogarithm other) {
        if (!this.argument.equals(other.argument)) {
            return Optional.empty();
        }
        final BigInteger d = this.denominator.multiply(other.denominator);
        final BigInteger a = this.constant.multiply(other.denominator).add(other.constant.multiply(this.denominator));
        final BigInteger b = this.coefficient.multiply(other.denominator).add(other.coefficient.multiply(this.denominator));
        return Optional.of(b.signum() == 0 ? fraction(a, d) : with(a, b, d));
    }

    /**
     * {@return this value times a fraction: 0 for 0}
     * @param fraction a fraction; must not hold a square root
     * @throws IllegalArgumentException when the value is not a fraction
     */
    public ExactValue multiply(final ExactNumber fraction) {
        requireFraction(fraction);
        if (fraction.signum() == 0) {
            return ExactNumber.ZERO;
        }
        return with(this.constant.multiply(fraction.wholePart()), this.coefficient.multiply(fraction.wholePart()),
                this.denominator.multiply(fraction.denominator()));
    }

    /**
     * {@return this value divided by a fraction other than 0}
     * @param fraction a fraction other than 0; must not hold a square root
     * @throws IllegalArgumentException when the value is not a fraction other than 0
     */
    public ExactLogarithm divide(final ExactNumber fraction) {
        requireFraction(fraction);
        if (fraction.signum() == 0) {
            throw new IllegalArgumentException("Cannot divide by 0");
        }
        return with(this.constant.multiply(fraction.denominator()), this.coefficient.multiply(fraction.denominator()),
                this.denominator.multiply(fraction.wholePart()));
    }

    private static void requireFraction(final ExactNumber fraction) {
        if (fraction == null || !fraction.isRational()) {
            throw new IllegalArgumentException("A fraction is needed, not " + fraction);
        }
    }

    @Override
    public double doubleValue() {
        return (this.constant.doubleValue() + this.coefficient.doubleValue() * Math.log(this.argument.doubleValue()))
                / this.denominator.doubleValue();
    }

    @Override
    public boolean isRational() {
        return false;
    }

    @Override
    public int signum() {
        return (int) Math.signum(doubleValue());
    }

    @Override
    public String toLatex() {
        return write("\\ln ", this.argument.isInteger() ? this.argument.toLatex()
                : "\\left(" + this.argument.toLatex() + "\\right)", true);
    }

    @Override
    public String toString() {
        return write("ln", "(" + this.argument + ")", false);
    }

    /** {@return the value written with the given logarithm and argument, as LaTeX or as text} */
    private String write(final String ln, final String argumentText, final boolean latex) {
        final BigInteger size = this.coefficient.abs();
        final String term = (size.equals(BigInteger.ONE) ? "" : size + (latex ? " " : "")) + ln + argumentText;
        final String top;
        if (this.constant.signum() == 0) {
            top = (this.coefficient.signum() < 0 ? "-" : "") + term;
        } else if (this.coefficient.signum() > 0) {
            top = term + (this.constant.signum() < 0 ? " - " : " + ") + this.constant.abs();
        } else {
            top = this.constant + " - " + term;
        }
        if (this.denominator.equals(BigInteger.ONE)) {
            return top;
        }
        if (latex) {
            final boolean negative = this.constant.signum() == 0 && this.coefficient.signum() < 0;
            return (negative ? "-" : "") + "\\frac{" + (negative ? term : top) + "}{" + this.denominator + "}";
        }
        return (this.constant.signum() == 0 ? top : "(" + top + ")") + "/" + this.denominator;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof ExactLogarithm that && this.argument.equals(that.argument)
                && this.constant.equals(that.constant) && this.coefficient.equals(that.coefficient)
                && this.denominator.equals(that.denominator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.argument, this.constant, this.coefficient, this.denominator);
    }
}
