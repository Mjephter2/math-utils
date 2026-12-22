package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.core.ExactExponential;
import io.github.mjephter2.mathutils.core.ExactLogarithm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactScaledPower;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Optional;

/**
 * Sums, products, quotients and roots of exact values, for working out a function's value
 * exactly. Each gives nothing when the result has no exact form these values can hold, such as
 * √2 + √3 (two different square roots) or e² + 2^(1/3) (two different powers).
 */
public final class ExactArithmetic {

    /** The largest denominator of the fraction a constant is of π or e. */
    private static final long LARGEST_CONSTANT_DENOMINATOR = 1000;

    private ExactArithmetic() {
    }

    /**
     * {@return x itself, checked}
     * @param x the exact number a function is asked for its value at
     * @throws IllegalArgumentException when x is null
     */
    public static ExactNumber checked(final ExactNumber x) {
        if (x == null) {
            throw new IllegalArgumentException("An exact number is needed");
        }
        return x;
    }

    /**
     * {@return x itself, checked}
     * @param x the exact value a function is asked for its value at
     * @throws IllegalArgumentException when x is null
     */
    public static ExactValue checked(final ExactValue x) {
        if (x == null) {
            throw new IllegalArgumentException("An exact value is needed");
        }
        return x;
    }

    /**
     * {@return a constant's exact value: the fraction it is ({@link ExactNumber#recognize(double)}),
     * or a fraction with a denominator up to {@value #LARGEST_CONSTANT_DENOMINATOR} times π or e,
     * such as π/2 for 1.5707963267948966; nothing for any other number}
     * @param value the constant
     */
    public static Optional<ExactValue> constant(final double value) {
        final Optional<ExactNumber> fraction = ExactNumber.recognize(value);
        if (fraction.isPresent()) {
            return Optional.of(fraction.get());
        }
        final Optional<ExactNumber> ofPi = simpleFraction(value / Math.PI);
        if (ofPi.isPresent()) {
            return Optional.of(ExactPower.pi().multiply(ofPi.get()));
        }
        return simpleFraction(value / Math.E).map(q -> ((ExactPower) ExactPower.exp(ExactNumber.ONE)).multiply(q));
    }

    private static Optional<ExactNumber> simpleFraction(final double value) {
        return ExactNumber.recognize(value)
                .filter(q -> q.denominator().compareTo(BigInteger.valueOf(LARGEST_CONSTANT_DENOMINATOR)) <= 0);
    }

    /**
     * {@return a + b, when it can be held exactly}
     * @param a an exact value
     * @param b an exact value
     */
    public static Optional<ExactValue> add(final ExactValue a, final ExactValue b) {
        if (a instanceof ExactExponential || b instanceof ExactExponential) {
            final ExactExponential exponential = a instanceof ExactExponential first ? first : (ExactExponential) b;
            final ExactValue other = exponential == a ? b : a;
            return other.isRational() ? Optional.of(exponential.add((ExactNumber) other)) : Optional.empty();
        }
        if (a instanceof ExactScaledPower || b instanceof ExactScaledPower) {
            return Optional.empty();
        }
        if (a instanceof ExactLogarithm || b instanceof ExactLogarithm) {
            return addLogarithm(a, b);
        }
        final ExactValue first = b instanceof ExactPower ? b : a;
        final ExactValue second = first == b ? a : b;
        if (first instanceof ExactPower power) {
            if (second instanceof ExactPower other) {
                return power.addPower(other);
            }
            return second.isRational() ? Optional.of(power.add((ExactNumber) second)) : Optional.empty();
        }
        final ExactNumber x = (ExactNumber) first;
        final ExactNumber y = (ExactNumber) second;
        return combinable(x, y) ? Optional.of(x.add(y)) : Optional.empty();
    }

    /**
     * {@return a · b, when it can be held exactly}
     * @param a an exact value
     * @param b an exact value
     */
    public static Optional<ExactValue> multiply(final ExactValue a, final ExactValue b) {
        if (a instanceof ExactExponential || b instanceof ExactExponential) {
            final ExactExponential exponential = a instanceof ExactExponential first ? first : (ExactExponential) b;
            final ExactValue other = exponential == a ? b : a;
            return other.isRational() ? Optional.of(exponential.multiply((ExactNumber) other)) : Optional.empty();
        }
        if (a instanceof ExactScaledPower || b instanceof ExactScaledPower) {
            final ExactScaledPower scaled = a instanceof ExactScaledPower first ? first : (ExactScaledPower) b;
            final ExactValue other = scaled == a ? b : a;
            return other instanceof ExactNumber number ? scaled.multiply(number)
                    : other instanceof ExactPower power ? scaled.multiply(power) : Optional.empty();
        }
        if (a instanceof ExactLogarithm || b instanceof ExactLogarithm) {
            final ExactLogarithm logarithm = a instanceof ExactLogarithm first ? first : (ExactLogarithm) b;
            final ExactValue other = logarithm == a ? b : a;
            return other.isRational() ? Optional.of(logarithm.multiply((ExactNumber) other)) : Optional.empty();
        }
        final ExactValue first = b instanceof ExactPower ? b : a;
        final ExactValue second = first == b ? a : b;
        if (first instanceof ExactPower power) {
            if (second instanceof ExactPower other) {
                return power.multiplyPower(other);
            }
            return ExactScaledPower.of((ExactNumber) second, power);
        }
        final ExactNumber x = (ExactNumber) first;
        final ExactNumber y = (ExactNumber) second;
        return combinable(x, y) ? Optional.of(x.multiply(y)) : multiplyRoots(x, y);
    }

    /**
     * {@return a / b, when b is not 0 and the quotient can be held exactly; a power b such as e^2
     * divides when it is a multiple of the power alone}
     * @param a an exact value
     * @param b an exact value
     */
    public static Optional<ExactValue> divide(final ExactValue a, final ExactValue b) {
        if (a instanceof ExactScaledPower scaled) {
            return b instanceof ExactNumber number && number.signum() != 0
                    ? divide(ExactNumber.ONE, number).flatMap(inverse -> scaled.multiply((ExactNumber) inverse))
                    : Optional.empty();
        }
        if (b instanceof ExactLogarithm || b instanceof ExactExponential || b instanceof ExactScaledPower) {
            return Optional.empty();
        }
        if (b instanceof ExactPower power) {
            return power.reciprocal().flatMap(inverse -> multiply(a, inverse));
        }
        final ExactNumber y = (ExactNumber) b;
        if (y.signum() == 0) {
            return Optional.empty();
        }
        if (a instanceof ExactLogarithm logarithm) {
            return y.isRational() ? Optional.of(logarithm.divide(y)) : Optional.empty();
        }
        if (a instanceof ExactExponential exponential) {
            return y.isRational() ? Optional.of(exponential.multiply(ExactNumber.ONE.divide(y))) : Optional.empty();
        }
        if (a instanceof ExactPower power) {
            // 1/(q√n/r) is r√n/(qn), so a multiple of a root divides as a multiple of a root
            return y.isRational() ? Optional.of(power.divide(y))
                    : y.wholePart().signum() == 0 ? power.multiplyRoot(ExactNumber.ONE.divide(y)) : Optional.empty();
        }
        final ExactNumber x = (ExactNumber) a;
        // √2/√3 is √2·√3/3
        return combinable(x, y) ? Optional.of(x.divide(y))
                : multiplyRoots(x, y).map(product -> ((ExactNumber) product).divide(y.multiply(y)));
    }

    /**
     * {@return -a}
     * @param a an exact value
     */
    public static ExactValue negate(final ExactValue a) {
        if (a instanceof ExactExponential exponential) {
            return exponential.multiply(ExactNumber.of(-1));
        }
        if (a instanceof ExactScaledPower scaled) {
            return scaled.multiply(ExactNumber.of(-1)).orElseThrow();
        }
        if (a instanceof ExactLogarithm logarithm) {
            return logarithm.multiply(ExactNumber.of(-1));
        }
        return a instanceof ExactNumber number ? number.negate() : ((ExactPower) a).multiply(ExactNumber.of(-1));
    }

    /**
     * {@return the n-th root of a value, when it is a fraction (as a negative fraction is for an odd
     * n) or a square root is asked of a positive fraction: square roots are taken first while they
     * are fractions, so that the 4th root of 9 is √3 and the cube root of -8 is -2; nothing for an
     * even root of a negative number, or a root of a value that is not a fraction}
     * @param value the value
     * @param n the root's index, 1 or more
     */
    public static Optional<ExactValue> root(final ExactValue value, final int n) {
        if (value instanceof ExactPower power) {
            return power.root(n);
        }
        if (!value.isRational() || (n % 2 == 0 && value.signum() < 0)) {
            return Optional.empty();
        }
        final ExactNumber number = (ExactNumber) value;
        if (number.signum() < 0) {
            return root(number.negate(), n).map(ExactArithmetic::negate);
        }
        ExactNumber base = number;
        int index = n;
        while (index % 2 == 0) {
            final ExactNumber squareRoot = base.sqrt().orElseThrow();
            if (!squareRoot.isRational()) {
                break;
            }
            base = squareRoot;
            index /= 2;
        }
        return Optional.of(base.signum() == 0 ? ExactNumber.ZERO : ExactPower.power(base, ExactNumber.fraction(1, index)));
    }

    /**
     * {@return sin(r·π) exactly, when the fraction r has a denominator of 1, 2, 3, 4 or 6}
     * The angle is brought into [0, 2) turns of π, then to its reference angle in [0, 1/2].
     * @param r the fraction r
     */
    public static Optional<ExactNumber> sineOfPiTimes(final ExactNumber r) {
        final ExactNumber half = ExactNumber.fraction(1, 2);
        // taking away the even part of r's whole number (rounded toward 0) leaves r mod 2 in (-2, 2)
        final BigInteger turns = r.wholePart().divide(r.denominator());
        ExactNumber reduced = r.subtract(ExactNumber.of(new BigDecimal(turns.subtract(turns.mod(BigInteger.TWO)))));
        if (reduced.signum() < 0) {
            reduced = reduced.add(ExactNumber.of(2));
        }
        final boolean negative = reduced.subtract(ExactNumber.ONE).signum() >= 0;
        if (negative) {
            reduced = reduced.subtract(ExactNumber.ONE);
        }
        final ExactNumber reference = reduced.subtract(half).signum() > 0 ? ExactNumber.ONE.subtract(reduced) : reduced;
        final Optional<ExactNumber> value = firstQuadrantSine(reference);
        return negative ? value.map(ExactNumber::negate) : value;
    }

    /** {@return sin(t·π) for t of 0, 1/6, 1/4, 1/3 or 1/2} */
    private static Optional<ExactNumber> firstQuadrantSine(final ExactNumber t) {
        final ExactNumber half = ExactNumber.fraction(1, 2);
        if (t.signum() == 0) {
            return Optional.of(ExactNumber.ZERO);
        } else if (t.equals(ExactNumber.fraction(1, 6))) {
            return Optional.of(half);
        } else if (t.equals(ExactNumber.fraction(1, 4))) {
            return ExactNumber.of(2).sqrt().map(root -> root.multiply(half));
        } else if (t.equals(ExactNumber.fraction(1, 3))) {
            return ExactNumber.of(3).sqrt().map(root -> root.multiply(half));
        }
        return t.equals(half) ? Optional.of(ExactNumber.ONE) : Optional.empty();
    }

    /**
     * {@return the angle in (-π/2, π/2) whose tangent is the value, when it is 0 or ±π/6, ±π/4 or ±π/3}
     * @param tangent the tangent
     */
    public static Optional<ExactValue> arcTangent(final ExactValue tangent) {
        if (tangent.signum() == 0) {
            return Optional.of(ExactNumber.ZERO);
        }
        if (tangent.signum() < 0) {
            return arcTangent(negate(tangent)).map(ExactArithmetic::negate);
        }
        final ExactNumber root3 = ExactNumber.of(3).sqrt().orElseThrow();
        final int sixths;
        if (tangent.equals(root3.divide(ExactNumber.of(3)))) {
            sixths = 1;
        } else if (tangent.equals(ExactNumber.ONE)) {
            return Optional.of(ExactPower.pi().divide(ExactNumber.of(4)));
        } else if (tangent.equals(root3)) {
            sixths = 2;
        } else {
            return Optional.empty();
        }
        return Optional.of(ExactPower.pi().multiply(ExactNumber.fraction(sixths, 6)));
    }

    /** {@return a + b where one of them is a logarithm: with a fraction, or with a logarithm of the same number} */
    private static Optional<ExactValue> addLogarithm(final ExactValue a, final ExactValue b) {
        final ExactLogarithm logarithm = a instanceof ExactLogarithm first ? first : (ExactLogarithm) b;
        final ExactValue other = logarithm == a ? b : a;
        if (other instanceof ExactLogarithm second) {
            return logarithm.addLogarithm(second);
        }
        return other.isRational() ? Optional.of(logarithm.add((ExactNumber) other)) : Optional.empty();
    }

    /**
     * {@return x · y for multiples of two different square roots, as √2 · √3 = √6 and
     * 2√6 · √2 = 4√3; nothing when a whole number is added to either root, as in (1 + √2) · √3}
     */
    private static Optional<ExactValue> multiplyRoots(final ExactNumber x, final ExactNumber y) {
        if (x.wholePart().signum() != 0 || y.wholePart().signum() != 0) {
            return Optional.empty();
        }
        // x² and y² are fractions, and |x·y| is the root of their product
        final ExactNumber size = x.multiply(x).multiply(y.multiply(y)).sqrt().orElseThrow();
        return Optional.of(x.signum() == y.signum() ? size : size.negate());
    }

    /** {@return whether two exact numbers hold at most one square root between them, so they can be combined} */
    private static boolean combinable(final ExactNumber x, final ExactNumber y) {
        if (x.isRational() || y.isRational()) {
            return true;
        }
        try {
            x.add(y);
            return true;
        } catch (ArithmeticException e) {
            return false;
        }
    }
}
