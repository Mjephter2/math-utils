package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;

/**
 * A complex number re + im·i with both parts exact, for exact work on matrices and
 * differential equations. Unlike a
 * {@link ComplexNumber} it works out no doubles, so numbers on the way can be larger than a double.
 * The parts of numbers worked with together have at most one square root among them.
 *
 * @param re the real part
 * @param im the imaginary part
 */
public record ExactComplex(ExactNumber re, ExactNumber im) {

    /** The number 0. */
    public static final ExactComplex ZERO = real(ExactNumber.ZERO);

    /** The number 1. */
    public static final ExactComplex ONE = real(ExactNumber.ONE);

    /**
     * {@return a real number}
     * @param value the number
     */
    public static ExactComplex real(final ExactNumber value) {
        return new ExactComplex(value, ExactNumber.ZERO);
    }

    /**
     * {@return a number whose parts are both held as an {@link ExactNumber}}
     * @param number the number
     */
    public static ExactComplex of(final ComplexNumber number) {
        return new ExactComplex((ExactNumber) number.exactReal().orElseThrow(),
                (ExactNumber) number.exactImaginary().orElseThrow());
    }

    /** {@return whether the imaginary part is 0} */
    public boolean isReal() {
        return this.im.signum() == 0;
    }

    /** {@return whether both parts are 0} */
    public boolean isZero() {
        return this.re.signum() == 0 && isReal();
    }

    /** {@return the number with both signs changed} */
    public ExactComplex negate() {
        return new ExactComplex(this.re.negate(), this.im.negate());
    }

    /**
     * {@return the sum of this number and another}
     * @param other the number to add
     */
    public ExactComplex add(final ExactComplex other) {
        return new ExactComplex(this.re.add(other.re), this.im.add(other.im));
    }

    /**
     * {@return this number minus another}
     * @param other the number to subtract
     */
    public ExactComplex subtract(final ExactComplex other) {
        return new ExactComplex(this.re.subtract(other.re), this.im.subtract(other.im));
    }

    /**
     * {@return the product of this number and another}
     * @param other the number to multiply by
     */
    public ExactComplex multiply(final ExactComplex other) {
        if (isReal() && other.isReal()) {
            return real(this.re.multiply(other.re));
        }
        return new ExactComplex(this.re.multiply(other.re).subtract(this.im.multiply(other.im)),
                this.re.multiply(other.im).add(this.im.multiply(other.re)));
    }

    /** {@return 1 divided by this number, which is not 0} */
    public ExactComplex inverse() {
        if (isReal()) {
            return real(ExactNumber.ONE.divide(this.re));
        }
        final ExactNumber norm = this.re.multiply(this.re).add(this.im.multiply(this.im));
        return new ExactComplex(this.re.divide(norm), this.im.negate().divide(norm));
    }

    /**
     * {@return the number with its doubles}
     * @throws ArithmeticException when a part is too large for a double
     */
    public ComplexNumber toComplexNumber() {
        if (Double.isInfinite(Math.max(Math.abs(this.re.doubleValue()), Math.abs(this.im.doubleValue())))) {
            throw new ArithmeticException("A number in the result is too large for a double");
        }
        return ComplexNumber.of(this.re, this.im);
    }

    /** {@return the number as plain text, such as 1/2 or 1 - i} */
    @Override
    public String toString() {
        return isReal() ? this.re.toString() : ComplexNumber.of(this.re, this.im).toString();
    }

    /** {@return the number as LaTeX} */
    public String toLatex() {
        return isReal() ? this.re.toLatex() : ComplexNumber.of(this.re, this.im).toLatex();
    }
}
