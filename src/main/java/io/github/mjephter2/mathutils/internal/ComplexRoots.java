package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The n-th roots of a complex number known exactly.
 */
public final class ComplexRoots {

    /** Above this, not every whole number is a double. */
    private static final double LARGEST_WHOLE = 0x1p53;

    private ComplexRoots() {
    }

    /**
     * {@return the n solutions of xⁿ = y in no particular order, when at least the size or one of
     * them can be worked out exactly} A part is a double when it has no exact form even then, as for
     * the fifth roots of 1. The roots are found from:
     * <ul>
     *   <li>the polar form, when the angle of y is a multiple of π/6 or π/4;</li>
     *   <li>the two square roots of y, for an even n;</li>
     *   <li>a root whose parts are fractions, such as 2 + i for the cube roots of 2 + 11i.</li>
     * </ul>
     * @param y the number, exact and not 0
     * @param n the index of the roots, 1 or more
     */
    public static Optional<List<ComplexNumber>> of(final ComplexNumber y, final int n) {
        if (n == 1) {
            return Optional.of(List.of(y));
        }
        return fromPolarForm(y, n)
                .or(() -> n % 2 == 0 ? fromSquareRoots(y, n) : Optional.empty())
                .or(() -> fractionRoot(y, n).map(root -> turnsOf(root, ExactNumber.ZERO, n)));
    }

    /**
     * {@return cos(tπ) + i·sin(tπ); a part that has no exact form is a double}
     * @param t the angle as a multiple of π
     */
    public static ComplexNumber unit(final ExactNumber t) {
        // the angles t and -t give parts that are the same but for a sign
        final ExactNumber size = t.signum() < 0 ? t.negate() : t;
        final ComplexNumber cosine = sine(size.add(ExactNumber.fraction(1, 2)));
        final ComplexNumber point = cosine.add(ComplexNumber.I.multiply(sine(size)));
        return t.signum() < 0 ? point.conjugate() : point;
    }

    /** {@return sin(tπ) as a real number, exact when it is known exactly} */
    private static ComplexNumber sine(final ExactNumber t) {
        return ExactArithmetic.sineOfPiTimes(t).map(exact -> ComplexNumber.of(exact, ExactNumber.ZERO))
                .orElseGet(() -> ComplexNumber.approximate(Math.sin(t.doubleValue() * Math.PI), 0));
    }

    /** {@return the roots of r·(cos(tπ) + i·sin(tπ)), when t and the n-th root of r are known exactly} */
    private static Optional<List<ComplexNumber>> fromPolarForm(final ComplexNumber y, final int n) {
        final Optional<ExactNumber> t = y.exactArgument().map(ComplexRoots::multipleOfPi);
        return t.flatMap(angle -> y.exactModulus().flatMap(size -> rootOfSize(size, n))
                .map(size -> turnsOf(ComplexNumber.of(size, ExactNumber.ZERO), angle.divide(ExactNumber.of(n)), n)));
    }

    /** {@return the r for which an exact argument is r·π} */
    private static ExactNumber multipleOfPi(final ExactValue argument) {
        return argument instanceof ExactPower power ? power.piMultiple().orElseThrow() : ExactNumber.ZERO;
    }

    /**
     * {@return the n-th root of a size above 0, worked out as the 2n-th root of its square when it is a
     * square root; nothing when that cannot be turned into a double}
     */
    private static Optional<ExactValue> rootOfSize(final ExactValue size, final int n) {
        return ExactArithmetic.root(size, n)
                .or(() -> ExactArithmetic.multiply(size, size).flatMap(square -> ExactArithmetic.root(square, 2 * n)))
                .filter(root -> root.doubleValue() > 0 && Double.isFinite(root.doubleValue()));
    }

    /** {@return the root turned by tπ, tπ + 2π/n, tπ + 4π/n, .., for a t in (-1, 1]} */
    private static List<ComplexNumber> turnsOf(final ComplexNumber root, final ExactNumber t, final int n) {
        return IntStream.range(0, n).mapToObj(k -> {
            final ExactNumber angle = t.add(ExactNumber.fraction(2L * k, n));
            final boolean pastHalf = angle.subtract(ExactNumber.ONE).signum() > 0;
            return root.multiply(unit(pastHalf ? angle.subtract(ExactNumber.of(2)) : angle));
        }).toList();
    }

    /** {@return the n/2-th roots of both square roots, for an even n} */
    private static Optional<List<ComplexNumber>> fromSquareRoots(final ComplexNumber y, final int n) {
        return squareRoot(y).flatMap(root -> of(root, n / 2).flatMap(first -> of(root.negate(), n / 2).map(second -> {
            final List<ComplexNumber> all = new ArrayList<>(first);
            all.addAll(second);
            return all;
        })));
    }

    /**
     * {@return a square root of a + bi, b not 0, when it can be held exactly: with m = |a + bi| it is
     * √((m + a)/2) ± i√((m - a)/2), with the sign of b}
     */
    private static Optional<ComplexNumber> squareRoot(final ComplexNumber z) {
        final ExactValue a = z.exactReal().orElseThrow();
        final Optional<ExactValue> m = z.exactModulus();
        final Optional<ExactNumber> real = m.flatMap(size -> rootOfHalf(size.plus(a)));
        final Optional<ExactNumber> imaginary = m.flatMap(size -> rootOfHalf(size.plus(ExactArithmetic.negate(a))));
        return real.flatMap(x -> imaginary.map(y -> ComplexNumber.of(x, z.imaginary() < 0 ? y.negate() : y)));
    }

    private static Optional<ExactNumber> rootOfHalf(final Optional<ExactValue> value) {
        return value.filter(ExactValue::isRational)
                .flatMap(number -> ((ExactNumber) number).divide(ExactNumber.of(2)).sqrt());
    }

    /**
     * {@return a root whose parts are fractions, when there is one} When the parts of y have the
     * common denominator d, those of such a root can be written over d too, so each numeric root times
     * d is rounded and checked exactly.
     */
    private static Optional<ComplexNumber> fractionRoot(final ComplexNumber y, final int n) {
        final ExactValue a = y.exactReal().orElseThrow();
        final ExactValue b = y.exactImaginary().orElseThrow();
        if (!a.isRational() || !b.isRational()) {
            return Optional.empty();
        }
        final BigInteger p = ((ExactNumber) a).denominator();
        final BigInteger q = ((ExactNumber) b).denominator();
        final double d = p.divide(p.gcd(q)).multiply(q).doubleValue();
        final double size = Math.pow(y.modulus(), 1.0 / n) * d;
        if (size >= LARGEST_WHOLE) {
            return Optional.empty();
        }
        final ComplexNumber denominator = ComplexNumber.of(d, 0);
        return IntStream.range(0, n).mapToObj(k -> {
            final double angle = (y.argument() + 2 * Math.PI * k) / n;
            final double re = size * Math.cos(angle);
            final double im = size * Math.sin(angle);
            final boolean whole = Math.max(Math.abs(re - Math.rint(re)), Math.abs(im - Math.rint(im))) <= 1e-9 * Math.max(1, size);
            return whole ? ComplexNumber.of(Math.rint(re), Math.rint(im)).divide(denominator) : ComplexNumber.ZERO;
        }).filter(root -> isExactRoot(root, y, n)).findFirst();
    }

    private static boolean isExactRoot(final ComplexNumber root, final ComplexNumber y, final int n) {
        final ComplexNumber power = root.pow(n);
        return List.of(power.exactReal(), power.exactImaginary()).equals(List.of(y.exactReal(), y.exactImaginary()));
    }
}
