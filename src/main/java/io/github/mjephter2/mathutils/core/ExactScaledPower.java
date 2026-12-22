package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.internal.ExactArithmetic;

import java.math.BigInteger;
import java.util.Objects;
import java.util.Optional;

/**
 * A number s·B^k: a number with a square root that has a whole part, s = (a + b√n)/d, times a
 * power B^k of e, π or a positive fraction, such as (7 - 3√5)/2·e^(-3 + √5), the height of x²·ln(x)²
 * where it changes its bend. A fraction or a bare multiple of a root, such as √2/2, times a power
 * is an {@link ExactPower} instead; {@link #of(ExactNumber, ExactPower)} picks the right one.
 */
public final class ExactScaledPower implements ExactValue {

    /** The number s, with a whole part and a square root. */
    private final ExactNumber scale;
    /** The power B^k, with no number added and no coefficient. */
    private final ExactPower power;

    private ExactScaledPower(final ExactNumber scale, final ExactPower power) {
        this.scale = scale;
        this.power = power;
    }

    /**
     * {@return a number times a power, when it can be held exactly: an {@link ExactPower} when the
     * number is a fraction or a bare multiple of a root that combines with the power's own, s·B^k
     * when it has a whole part and a square root; nothing when a whole number is added to the power,
     * as in e + 1, or the number's root does not combine with the power's, as for √2 times √3·e}
     * @param number the number s
     * @param power the power
     * @throws IllegalArgumentException when either is null
     */
    public static Optional<ExactValue> of(final ExactNumber number, final ExactPower power) {
        if (number == null || power == null) {
            throw new IllegalArgumentException("A number and a power are needed");
        }
        final Optional<ExactValue> simple = power.multiplyRoot(number);
        if (simple.isPresent()) {
            return simple;
        }
        return power.scale().flatMap(own -> ExactArithmetic.multiply(own, number))
                // the number has a whole part and a root, and the power's own scale q√m is a fraction
                // or shares that root, so the product keeps both parts
                .map(product -> new ExactScaledPower((ExactNumber) product, power.unit()));
    }

    /** {@return the number s, which has a whole part and a square root} */
    public ExactNumber scale() {
        return this.scale;
    }

    /** {@return the power B^k, with no number added and no coefficient} */
    public ExactPower power() {
        return this.power;
    }

    /**
     * {@return this number times another number, when the product can be held exactly}
     * @param number the number to multiply by
     * @throws IllegalArgumentException when the number is null
     */
    public Optional<ExactValue> multiply(final ExactNumber number) {
        if (number == null) {
            throw new IllegalArgumentException("A number is needed");
        }
        if (number.signum() == 0) {
            return Optional.of(ExactNumber.ZERO);
        }
        return ExactArithmetic.multiply(this.scale, number).flatMap(product -> of((ExactNumber) product, this.power));
    }

    /**
     * {@return this number times a power, when the product can be held exactly: s·B^k times
     * c·B^m is (s·c)·B^(k + m), as for a power of the same base with no number added}
     * @param other the power to multiply by
     * @throws IllegalArgumentException when the power is null
     */
    public Optional<ExactValue> multiply(final ExactPower other) {
        if (other == null) {
            throw new IllegalArgumentException("A power is needed");
        }
        return other.scale().flatMap(factor -> this.power.multiplyPower(other.unit())
                .flatMap(product -> ExactArithmetic.multiply(product, this.scale))
                .flatMap(product -> ExactArithmetic.multiply(product, factor)));
    }

    @Override
    public double doubleValue() {
        return this.scale.doubleValue() * this.power.doubleValue();
    }

    /** {@return false: a power such as e^(-3 + √5) times a number is no fraction} */
    @Override
    public boolean isRational() {
        return false;
    }

    @Override
    public int signum() {
        return this.scale.signum() * this.power.signum();
    }

    /**
     * {@return the number as LaTeX, such as {@code \frac{7 - 3\sqrt{5}}{2} e^{-3 + \sqrt{5}}} or
     * {@code \left(1 + \sqrt{2}\right) \cdot 2^{\frac{1}{3}}}}
     */
    @Override
    public String toLatex() {
        final String number = this.scale.denominator().equals(BigInteger.ONE)
                ? "\\left(" + this.scale.toLatex() + "\\right)" : this.scale.toLatex();
        return number + " \\cdot " + this.power.toLatex();
    }

    /** {@return the number as plain text, such as {@code "(7 - 3√5)/2·e^(-3 + √5)"} or {@code "(1 + √2)·e"}} */
    @Override
    public String toString() {
        final String number = this.scale.denominator().equals(BigInteger.ONE) ? "(" + this.scale + ")" : this.scale.toString();
        return number + "\u00B7" + this.power;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof ExactScaledPower that && this.scale.equals(that.scale) && this.power.equals(that.power);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.scale, this.power);
    }
}
