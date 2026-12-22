package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;

/**
 * A complex number re + im·i with both parts exact, for exact row reduction. Unlike a
 * {@link ComplexNumber} it works out no doubles, so numbers on the way can be larger than a double.
 * The parts of numbers worked with together have at most one square root among them.
 *
 * @param re the real part
 * @param im the imaginary part
 */
record ExactComplex(ExactNumber re, ExactNumber im) {

    static final ExactComplex ZERO = real(ExactNumber.ZERO);

    static final ExactComplex ONE = real(ExactNumber.ONE);

    static ExactComplex real(final ExactNumber value) {
        return new ExactComplex(value, ExactNumber.ZERO);
    }

    /** {@return a number whose parts are both held as an {@link ExactNumber}} */
    static ExactComplex of(final ComplexNumber number) {
        return new ExactComplex((ExactNumber) number.exactReal().orElseThrow(),
                (ExactNumber) number.exactImaginary().orElseThrow());
    }

    boolean isReal() {
        return this.im.signum() == 0;
    }

    boolean isZero() {
        return this.re.signum() == 0 && isReal();
    }

    ExactComplex negate() {
        return new ExactComplex(this.re.negate(), this.im.negate());
    }

    ExactComplex subtract(final ExactComplex other) {
        return new ExactComplex(this.re.subtract(other.re), this.im.subtract(other.im));
    }

    ExactComplex multiply(final ExactComplex other) {
        if (isReal() && other.isReal()) {
            return real(this.re.multiply(other.re));
        }
        return new ExactComplex(this.re.multiply(other.re).subtract(this.im.multiply(other.im)),
                this.re.multiply(other.im).add(this.im.multiply(other.re)));
    }

    /** {@return 1 divided by this number, which is not 0} */
    ExactComplex inverse() {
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
    ComplexNumber toComplexNumber() {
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

    String toLatex() {
        return isReal() ? this.re.toLatex() : ComplexNumber.of(this.re, this.im).toLatex();
    }
}
