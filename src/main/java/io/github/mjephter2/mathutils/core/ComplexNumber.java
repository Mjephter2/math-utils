package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.internal.ExactArithmetic;

import java.math.BigInteger;
import java.util.Optional;

/**
 * A complex number a + bi, where i² = -1. It is immutable.
 *
 * <p>The real part a and the imaginary part b are each kept exactly when they can be, as in
 * 1/2 + i√3/2, and as a double otherwise. Arithmetic keeps a part exact as long as it can be held
 * as an {@link ExactValue}: (1 + i√2)(1 - i√2) is 3, while the real part of √2 + √3 is a double.
 *
 * <p>Two complex numbers are {@link #equals equal} when the doubles nearest their parts are.
 *
 * @since 2.0.0
 */
public final class ComplexNumber {

    /** The number 0. */
    public static final ComplexNumber ZERO = of(ExactNumber.ZERO, ExactNumber.ZERO);

    /** The number 1. */
    public static final ComplexNumber ONE = of(ExactNumber.ONE, ExactNumber.ZERO);

    /** The imaginary unit i, whose square is -1. */
    public static final ComplexNumber I = of(ExactNumber.ZERO, ExactNumber.ONE);

    private final Part real;
    private final Part imaginary;

    private ComplexNumber(final Part real, final Part imaginary) {
        this.real = real;
        this.imaginary = imaginary;
    }

    /**
     * {@return the number a + bi with both parts exact}
     * @param real the real part a
     * @param imaginary the imaginary part b
     * @throws IllegalArgumentException when a part is null or too large for a double
     */
    public static ComplexNumber of(final ExactValue real, final ExactValue imaginary) {
        return new ComplexNumber(Part.given(real), Part.given(imaginary));
    }

    /**
     * {@return the number a + bi, each part read the way a person would write it} A part that
     * {@link ExactNumber#recognize(double)} can tell, such as 0.5 for 1/2, is exact; any other, such
     * as {@link Math#PI}, stays a double.
     * @param real the real part a
     * @param imaginary the imaginary part b
     * @throws IllegalArgumentException when a part is NaN (not a number) or infinite
     * @see #approximate(double, double)
     */
    public static ComplexNumber of(final double real, final double imaginary) {
        return new ComplexNumber(Part.read(real), Part.read(imaginary));
    }

    /**
     * {@return the number a + bi with both parts kept as doubles, for parts that a computation only
     * approximates}
     * @param real the real part a
     * @param imaginary the imaginary part b
     * @throws IllegalArgumentException when a part is NaN (not a number) or infinite
     */
    public static ComplexNumber approximate(final double real, final double imaginary) {
        return new ComplexNumber(Part.given(real), Part.given(imaginary));
    }

    /** {@return the real part a of a + bi, as the nearest double} */
    public double real() {
        return this.real.value;
    }

    /** {@return the imaginary part b of a + bi, as the nearest double} */
    public double imaginary() {
        return this.imaginary.value;
    }

    /** {@return the exact real part a of a + bi, or nothing when it is known only as a double} */
    public Optional<ExactValue> exactReal() {
        return Optional.ofNullable(this.real.exact);
    }

    /** {@return the exact imaginary part b of a + bi, or nothing when it is known only as a double} */
    public Optional<ExactValue> exactImaginary() {
        return Optional.ofNullable(this.imaginary.exact);
    }

    /** {@return whether both parts are known exactly} */
    public boolean isExact() {
        return this.real.exact != null && this.imaginary.exact != null;
    }

    /** {@return whether the imaginary part is 0, so that this is a real number} */
    public boolean isReal() {
        return this.imaginary.isZero();
    }

    /** {@return the number with its sign changed, -a - bi} */
    public ComplexNumber negate() {
        return new ComplexNumber(this.real.negate(), this.imaginary.negate());
    }

    /** {@return the conjugate a - bi, the mirror image across the real axis} */
    public ComplexNumber conjugate() {
        return new ComplexNumber(this.real, this.imaginary.negate());
    }

    /**
     * {@return the sum of this number and another}
     * @param other the number to add
     * @throws IllegalArgumentException when the other number is null
     * @throws ArithmeticException when a part of the sum is too large for a double
     */
    public ComplexNumber add(final ComplexNumber other) {
        requireNumber(other);
        return new ComplexNumber(this.real.plus(other.real), this.imaginary.plus(other.imaginary));
    }

    /**
     * {@return this number minus another}
     * @param other the number to subtract
     * @throws IllegalArgumentException when the other number is null
     * @throws ArithmeticException when a part of the difference is too large for a double
     */
    public ComplexNumber subtract(final ComplexNumber other) {
        requireNumber(other);
        return add(other.negate());
    }

    /**
     * {@return the product of this number and another, (a + bi)(c + di) = (ac - bd) + (ad + bc)i}
     * @param other the number to multiply by
     * @throws IllegalArgumentException when the other number is null
     * @throws ArithmeticException when a part of the product is too large for a double
     */
    public ComplexNumber multiply(final ComplexNumber other) {
        requireNumber(other);
        return new ComplexNumber(
                this.real.times(other.real).plus(this.imaginary.times(other.imaginary).negate()),
                this.real.times(other.imaginary).plus(this.imaginary.times(other.real)));
    }

    /**
     * {@return this number divided by another: both are multiplied by the conjugate of the divisor,
     * so that (a + bi) / (c + di) = (a + bi)(c - di) / (c² + d²)}
     * @param other the number to divide by; never 0
     * @throws IllegalArgumentException when the other number is null
     * @throws ArithmeticException when the other number is 0, or a part of the quotient is too large
     * for a double
     */
    public ComplexNumber divide(final ComplexNumber other) {
        requireNumber(other);
        if (other.real.isZero() && other.imaginary.isZero()) {
            throw new ArithmeticException("Division by zero");
        }
        if (other.isReal()) {
            return new ComplexNumber(this.real.over(other.real), this.imaginary.over(other.real));
        }
        if (other.real.isZero()) {
            // (a + bi) / (di) = b/d - (a/d)i
            return new ComplexNumber(this.imaginary.over(other.imaginary),
                    this.real.over(other.imaginary).negate());
        }
        Optional<ExactValue> exactReal = Optional.empty();
        Optional<ExactValue> exactImaginary = Optional.empty();
        if (isExact() && other.isExact()) {
            final Optional<ExactValue> norm = sumOfProducts(other.real.exact, other.real.exact,
                    other.imaginary.exact, other.imaginary.exact);
            exactReal = norm.flatMap(bottom -> sumOfProducts(this.real.exact, other.real.exact,
                    this.imaginary.exact, other.imaginary.exact).flatMap(top -> ExactArithmetic.divide(top, bottom)));
            exactImaginary = norm.flatMap(bottom -> sumOfProducts(this.imaginary.exact, other.real.exact,
                    ExactArithmetic.negate(this.real.exact), other.imaginary.exact)
                    .flatMap(top -> ExactArithmetic.divide(top, bottom)));
        }
        // The divisor is scaled first so that c² + d² does not overflow
        final double scale = Math.max(Math.abs(other.real()), Math.abs(other.imaginary()));
        final double c = other.real() / scale;
        final double d = other.imaginary() / scale;
        final double norm = c * c + d * d;
        final double a = real() / scale;
        final double b = imaginary() / scale;
        return new ComplexNumber(Part.computed((a * c + b * d) / norm, exactReal),
                Part.computed((b * c - a * d) / norm, exactImaginary));
    }

    /** {@return the modulus |a + bi| = √(a² + b²), the distance from 0, as a double} */
    public double modulus() {
        return Math.hypot(real(), imaginary());
    }

    /**
     * {@return the exact modulus √(a² + b²), such as 5 for 3 + 4i and √2 for 1 + i, or nothing when a
     * part is not exact or the root cannot be held exactly}
     */
    public Optional<ExactValue> exactModulus() {
        if (!isExact()) {
            return Optional.empty();
        }
        if (isReal()) {
            return Optional.of(this.real.abs().exact);
        }
        if (this.real.isZero()) {
            return Optional.of(this.imaginary.abs().exact);
        }
        return sumOfProducts(this.real.exact, this.real.exact, this.imaginary.exact, this.imaginary.exact)
                .flatMap(square -> ExactArithmetic.root(square, 2));
    }

    /**
     * {@return the number as plain text, with a part that is 0 left out: {@code "1/2 + 3i"},
     * {@code "-i"}, {@code "1 - i√2"}, {@code "-1/2 + i√3/2"} or {@code "2"}} An imaginary part that
     * is not a fraction or a multiple of one square root is written after a dot, as in
     * {@code "i·(1 + √2)"} and {@code "i·e^2"}. A part known only as a double is written as a decimal.
     */
    @Override
    public String toString() {
        return written(this.real.toString(), this.imaginary.abs().timesI());
    }

    /**
     * {@return the number as LaTeX, as {@link #toString()} writes it as plain text, such as
     * {@code -\frac{1}{2} + \frac{i\sqrt{3}}{2}}}
     */
    public String toLatex() {
        return written(this.real.toLatex(), this.imaginary.abs().timesILatex());
    }

    /** {@return a + bi put together from the text of a and that of |b|i} */
    private String written(final String realText, final String imaginaryText) {
        if (isReal()) {
            return realText;
        }
        final boolean negative = this.imaginary.signum() < 0;
        if (this.real.isZero()) {
            return (negative ? "-" : "") + imaginaryText;
        }
        return realText + (negative ? " - " : " + ") + imaginaryText;
    }

    /**
     * {@return whether the other object is a complex number whose parts have the same nearest
     * doubles} Whether a part is known exactly does not count.
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof ComplexNumber that && real() == that.real() && imaginary() == that.imaginary();
    }

    /** {@return a hash code that matches {@link #equals(Object)}} */
    @Override
    public int hashCode() {
        return 31 * Double.hashCode(real()) + Double.hashCode(imaginary());
    }

    /** {@return a·b + c·d for b and d other than 0, when it can be held exactly} */
    private static Optional<ExactValue> sumOfProducts(final ExactValue a, final ExactValue b,
                                                      final ExactValue c, final ExactValue d) {
        return product(a, b).flatMap(first -> product(c, d).flatMap(second -> sum(first, second)));
    }

    /** {@return x + y, when it can be held exactly; not every kind of exact value can add 0 or its own negative} */
    private static Optional<ExactValue> sum(final ExactValue x, final ExactValue y) {
        if (x.signum() == 0) {
            return Optional.of(y);
        }
        if (y.signum() == 0) {
            return Optional.of(x);
        }
        return x.equals(ExactArithmetic.negate(y)) ? Optional.of(ExactNumber.ZERO) : x.plus(y);
    }

    /** {@return x · y for a y other than 0, when it can be held exactly} */
    private static Optional<ExactValue> product(final ExactValue x, final ExactValue y) {
        return x.signum() == 0 ? Optional.of(ExactNumber.ZERO) : x.times(y);
    }

    private static void requireNumber(final ComplexNumber other) {
        if (other == null) {
            throw new IllegalArgumentException("A complex number is needed");
        }
    }

    /**
     * The real or imaginary part of a complex number.
     * @param value the nearest double, finite and never -0.0
     * @param exact the exact value, or null when only the double is known
     */
    private record Part(double value, ExactValue exact) {

        private static final Part ZERO = new Part(0, ExactNumber.ZERO);

        static Part given(final ExactValue exact) {
            if (exact == null) {
                throw new IllegalArgumentException("Both parts are needed");
            }
            final double value = exact.doubleValue();
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("A part must fit in a double, not " + exact);
            }
            // Adding 0.0 turns -0.0 into 0.0
            return new Part(value + 0.0, exact);
        }

        static Part given(final double value) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("A part must be a finite number, not " + value);
            }
            return new Part(value + 0.0, null);
        }

        static Part read(final double value) {
            final Part part = given(value);
            return new Part(part.value, ExactNumber.recognize(value).orElse(null));
        }

        /** {@return the result of a computation: the exact one when there is one, else the double} */
        static Part computed(final double approximate, final Optional<ExactValue> exact) {
            final double value = exact.map(ExactValue::doubleValue).orElse(approximate);
            if (!Double.isFinite(value)) {
                throw new ArithmeticException("The result is too large for a double");
            }
            return new Part(value + 0.0, exact.orElse(null));
        }

        boolean isZero() {
            return signum() == 0;
        }

        /** {@return -1, 0 or 1; an exact part can be too small for a double and still not be 0} */
        int signum() {
            return this.exact != null ? this.exact.signum() : (int) Math.signum(this.value);
        }

        Part negate() {
            return new Part(0.0 - this.value, this.exact == null ? null : ExactArithmetic.negate(this.exact));
        }

        Part abs() {
            return signum() < 0 ? negate() : this;
        }

        Part plus(final Part other) {
            // A part of 0 leaves the other as it is, exact or not
            if (isZero()) {
                return other;
            }
            if (other.isZero()) {
                return this;
            }
            return computed(this.value + other.value, both(other) ? sum(this.exact, other.exact) : Optional.empty());
        }

        Part times(final Part other) {
            if (isZero() || other.isZero()) {
                return ZERO;
            }
            return computed(this.value * other.value, both(other) ? this.exact.times(other.exact) : Optional.empty());
        }

        Part over(final Part other) {
            if (isZero()) {
                return ZERO;
            }
            return computed(this.value / other.value,
                    both(other) ? ExactArithmetic.divide(this.exact, other.exact) : Optional.empty());
        }

        private boolean both(final Part other) {
            return this.exact != null && other.exact != null;
        }

        @Override
        public String toString() {
            return this.exact != null ? this.exact.toString() : Latex.decimal(this.value);
        }

        String toLatex() {
            return this.exact != null ? this.exact.toLatex() : Latex.decimal(this.value);
        }

        /** {@return this part, which is positive, times i as plain text} */
        String timesI() {
            if (this.exact == null) {
                return this.value == 1 ? "i" : this + "i";
            }
            final Optional<ExactNumber> simple = singleTerm();
            if (simple.isEmpty()) {
                return isSum() ? "i\u00B7(" + this + ")" : "i\u00B7" + this;
            }
            final ExactNumber number = simple.get();
            final String top = coefficient(number) + "i"
                    + (number.isRational() ? "" : "\u221A" + number.radicand());
            return number.denominator().equals(BigInteger.ONE) ? top : top + "/" + number.denominator();
        }

        /** {@return this part, which is positive, times i as LaTeX} */
        String timesILatex() {
            if (this.exact == null) {
                return this.value == 1 ? "i" : toLatex() + "i";
            }
            final Optional<ExactNumber> simple = singleTerm();
            if (simple.isEmpty()) {
                return "i \\cdot " + (isSum() ? "\\left(" + toLatex() + "\\right)" : toLatex());
            }
            final ExactNumber number = simple.get();
            final String top = coefficient(number) + "i"
                    + (number.isRational() ? "" : "\\sqrt{" + number.radicand() + "}");
            return number.denominator().equals(BigInteger.ONE) ? top
                    : "\\frac{" + top + "}{" + number.denominator() + "}";
        }

        /** {@return this part when it is a fraction or a multiple of one square root, such as 3√2/4} */
        private Optional<ExactNumber> singleTerm() {
            return this.exact instanceof ExactNumber number && (number.isRational() || number.wholePart().signum() == 0)
                    ? Optional.of(number) : Optional.empty();
        }

        /** {@return the whole number in front of i, left out when it is 1} */
        private static String coefficient(final ExactNumber number) {
            final BigInteger coefficient = number.isRational() ? number.wholePart() : number.rootCoefficient();
            return coefficient.equals(BigInteger.ONE) ? "" : coefficient.toString();
        }

        /** {@return whether the text is a sum such as 1 + √2, with a sign outside any parentheses} */
        private boolean isSum() {
            final String text = toString();
            int depth = 0;
            for (int k = 0; k < text.length(); k++) {
                final char c = text.charAt(k);
                if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                } else if (c == ' ' && depth == 0) {
                    return true;
                }
            }
            return false;
        }
    }
}
