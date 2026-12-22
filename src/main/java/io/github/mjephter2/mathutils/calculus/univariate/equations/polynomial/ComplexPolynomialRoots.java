package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Works out all the complex roots of a polynomial of degree 1 or more, exactly where it can.
 *
 * <p>With coefficients known exactly, the polynomial is first split by multiplicity into factors
 * whose roots are all simple. Each factor is solved exactly when it has a form that can be (see
 * {@link #solveForm}). Otherwise its numeric roots point to factors x - r and x² - sx + q with
 * fractions r, s and q, which are checked by exact division and taken out, and what is left is
 * solved the same way; only a part with no such factor keeps its numeric roots.
 *
 * <p>A polynomial is an array with c[k] the coefficient of xᵏ.
 */
final class ComplexPolynomialRoots {

    /** The prime 2^31 - 1, small enough that products of two remainders fit in a long. */
    private static final long PRIME = Integer.MAX_VALUE;

    /** The largest coefficient the numeric method is given as it is. */
    private static final double LARGEST_COEFFICIENT = 1e200;

    private ComplexPolynomialRoots() {
    }

    /**
     * {@return the roots of p, each mapped to its multiplicity}
     * @param polynomial p, of degree 1 or more
     */
    static Map<ComplexNumber, Integer> solve(final PolynomialFunction polynomial) {
        final Optional<ExactNumber[]> exact = ExactPolynomialRoots.coefficients(polynomial);
        final double[] c = IntStream.rangeClosed(0, polynomial.getDegree())
                .mapToDouble(k -> PolynomialEquation.coefficient(polynomial, k)).toArray();
        int zeros = 0;
        while (c[zeros] == 0) {
            zeros++;
        }
        final Map<ComplexNumber, Integer> roots = new HashMap<>();
        if (exact.isEmpty()) {
            roots.putAll(NumericComplexRoots.rootsWithMultiplicity(Arrays.copyOfRange(c, zeros, c.length)));
        } else {
            final List<ExactNumber[]> factors = byMultiplicity(Arrays.copyOfRange(exact.get(), zeros, c.length));
            for (int k = 0; k < factors.size(); k++) {
                for (final ComplexNumber root : solveSimple(factors.get(k))) {
                    roots.put(root, k + 1);
                }
            }
        }
        if (zeros > 0) {
            roots.put(ComplexNumber.ZERO, zeros);
        }
        return roots;
    }

    /**
     * {@return the polynomials f₁, f₂, .. with p = a·f₁·f₂²·f₃³·.., whose roots are all simple: the
     * roots of f₂ are those p has twice (Yun's algorithm)}
     */
    private static List<ExactNumber[]> byMultiplicity(final ExactNumber[] p) {
        final List<ExactNumber[]> factors = new ArrayList<>();
        final ExactNumber[] slope = derivative(p);
        if (areCoprimeModulo(p, slope)) {
            return Collections.singletonList(p);
        }
        final ExactNumber[] common = commonDivisor(p, slope);
        ExactNumber[] rest = divide(p, common)[0];
        ExactNumber[] difference = subtract(divide(slope, common)[0], derivative(rest));
        while (rest.length > 1) {
            final ExactNumber[] factor = commonDivisor(rest, difference);
            factors.add(factor);
            rest = divide(rest, factor)[0];
            difference = subtract(divide(difference, factor)[0], derivative(rest));
        }
        return factors;
    }

    /** {@return the roots of a polynomial that are all simple and not 0} */
    private static List<ComplexNumber> solveSimple(final ExactNumber[] c) {
        final Optional<List<ComplexNumber>> form = solveForm(c);
        if (form.isPresent()) {
            return form.get();
        }
        final List<NumericComplexRoots.Point> numeric = NumericComplexRoots.simpleRoots(doubles(c));
        final List<ComplexNumber> roots = new ArrayList<>();
        ExactNumber[] rest = c;
        for (final NumericComplexRoots.Point z : numeric) {
            // of a conjugate pair, the root above the real axis stands for both
            final Optional<ExactNumber[]> factor = z.im() < 0 ? Optional.empty() : factorAt(rest, z);
            if (factor.isPresent()) {
                rest = divide(rest, factor.get())[0];
                roots.addAll(solveForm(factor.get()).orElseThrow());
            }
        }
        if (roots.isEmpty()) {
            return numeric.stream().map(z -> ComplexNumber.approximate(z.re(), z.im())).toList();
        }
        roots.addAll(solveSimple(rest));
        return roots;
    }

    /**
     * {@return the factor x - z for a real z, or x² - 2Re(z)x + |z|² for any other, when its
     * coefficients are close to simple fractions that make it divide the polynomial exactly}
     */
    private static Optional<ExactNumber[]> factorAt(final ExactNumber[] c, final NumericComplexRoots.Point z) {
        if (z.im() == 0) {
            return nearby(z.re()).stream().map(r -> new ExactNumber[] {r.negate(), ExactNumber.ONE})
                    .filter(factor -> divides(factor, c)).findFirst();
        }
        final double size = z.size();
        for (final ExactNumber sum : nearby(2 * z.re())) {
            for (final ExactNumber product : nearby(size * size)) {
                final ExactNumber[] factor = {product, sum.negate(), ExactNumber.ONE};
                if (divides(factor, c)) {
                    return Optional.of(factor);
                }
            }
        }
        return Optional.empty();
    }

    /** {@return the simple fractions a numeric value may stand for} */
    private static List<ExactNumber> nearby(final double value) {
        return ExactPolynomialRoots.candidates(value).stream()
                .filter(guess -> Math.abs(guess.doubleValue() - value) <= 1e-8 * Math.max(1, Math.abs(value))).toList();
    }

    /**
     * {@return the roots of a polynomial of degree 0, 1 or 2, of the form a·xⁿ + c₀, or of the form
     * a·x²ᵏ + b·xᵏ + c₀ when the solutions y = xᵏ have exact k-th roots; nothing for any other} The
     * roots are simple and not 0.
     */
    private static Optional<List<ComplexNumber>> solveForm(final ExactNumber[] c) {
        final int degree = c.length - 1;
        if (degree == 0) {
            return Optional.of(List.of());
        }
        if (ExactPolynomialRoots.onlyPowersOf(c, degree)) {
            return rootsOf(ComplexNumber.of(c[0].negate().divide(c[degree]), ExactNumber.ZERO), degree);
        }
        if (degree % 2 != 0 || !ExactPolynomialRoots.onlyPowersOf(c, degree / 2)) {
            return Optional.empty();
        }
        final List<ComplexNumber> roots = new ArrayList<>();
        for (final ComplexNumber y : new QuadraticEquation.Coefficients(c[degree], c[degree / 2], c[0]).complexRoots()) {
            final Optional<List<ComplexNumber>> powers = rootsOf(y, degree / 2);
            if (powers.isEmpty()) {
                return Optional.empty();
            }
            roots.addAll(powers.get());
        }
        return Optional.of(roots);
    }

    /** {@return the n solutions of xⁿ = y, for an exact y other than 0, when they can be worked out} */
    private static Optional<List<ComplexNumber>> rootsOf(final ComplexNumber y, final int n) {
        if (n == 1) {
            return Optional.of(List.of(y));
        }
        if (y.isReal()) {
            return rootsOfReal(y.exactReal().orElseThrow(), n);
        }
        // The n-th roots for an even n are the n/2-th roots of the two square roots
        return n % 2 != 0 ? Optional.empty() : squareRoot(y).flatMap(root -> rootsOf(root, n / 2)
                .flatMap(first -> rootsOf(root.negate(), n / 2).map(second -> {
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
     * {@return the n solutions of xⁿ = v for a real v other than 0, when |v| has an exact n-th root r:
     * r·(cos(tπ) + i·sin(tπ)), where t is 0, 2/n, 4/n, .. for a positive v and 1/n, 3/n, .. for a
     * negative one} A part whose sine or cosine has no exact form is a double.
     */
    private static Optional<List<ComplexNumber>> rootsOfReal(final ExactValue v, final int n) {
        return ExactArithmetic.root(v.signum() < 0 ? ExactArithmetic.negate(v) : v, n).map(r -> {
            final ComplexNumber size = ComplexNumber.of(r, ExactNumber.ZERO);
            final List<ComplexNumber> roots = new ArrayList<>();
            for (int k = v.signum() < 0 ? 1 : 0; k <= n; k += 2) {
                final ExactNumber turn = ExactNumber.fraction(k, n);
                final ComplexNumber cosine = sine(turn.add(ExactNumber.fraction(1, 2)));
                final ComplexNumber root = size.multiply(cosine.add(ComplexNumber.I.multiply(sine(turn))));
                roots.add(root);
                if (!root.isReal()) {
                    roots.add(root.conjugate());
                }
            }
            return roots;
        });
    }

    /** {@return sin(tπ) as a real number, exact when it is known exactly} */
    private static ComplexNumber sine(final ExactNumber t) {
        return ExactArithmetic.sineOfPiTimes(t).map(exact -> ComplexNumber.of(exact, ExactNumber.ZERO))
                .orElseGet(() -> ComplexNumber.approximate(Math.sin(t.doubleValue() * Math.PI), 0));
    }

    // ---- arithmetic on polynomials ----

    /** {@return the coefficients as doubles, all divided by the largest when it is so large that sums could overflow} */
    private static double[] doubles(final ExactNumber[] c) {
        ExactNumber largest = ExactNumber.ZERO;
        for (final ExactNumber coefficient : c) {
            final ExactNumber size = coefficient.signum() < 0 ? coefficient.negate() : coefficient;
            largest = size.subtract(largest).signum() > 0 ? size : largest;
        }
        final ExactNumber divisor = largest.doubleValue() > LARGEST_COEFFICIENT ? largest : ExactNumber.ONE;
        final double[] doubles = new double[c.length];
        for (int k = 0; k < c.length; k++) {
            doubles[k] = c[k].divide(divisor).doubleValue();
        }
        return doubles;
    }

    private static ExactNumber[] derivative(final ExactNumber[] c) {
        final ExactNumber[] derivative = new ExactNumber[c.length - 1];
        for (int k = 1; k < c.length; k++) {
            derivative[k - 1] = c[k].multiply(ExactNumber.of(k));
        }
        return derivative;
    }

    /** {@return p - q, for a q no longer than p} */
    private static ExactNumber[] subtract(final ExactNumber[] p, final ExactNumber[] q) {
        final ExactNumber[] difference = p.clone();
        for (int k = 0; k < q.length; k++) {
            difference[k] = p[k].subtract(q[k]);
        }
        return trimmed(difference);
    }

    /** {@return the coefficients without zeros at the high end; an empty array for the polynomial 0} */
    private static ExactNumber[] trimmed(final ExactNumber[] c) {
        int length = c.length;
        while (length > 0 && c[length - 1].signum() == 0) {
            length--;
        }
        return Arrays.copyOf(c, length);
    }

    /** {@return the common divisor of p and q of the highest degree, with leading coefficient 1 (Euclid)} */
    private static ExactNumber[] commonDivisor(final ExactNumber[] p, final ExactNumber[] q) {
        ExactNumber[] a = p;
        ExactNumber[] b = q;
        while (b.length > 0) {
            final ExactNumber[] remainder = divide(a, b)[1];
            a = b;
            b = monic(remainder);
        }
        return monic(a);
    }

    /**
     * {@return whether p and q are found to have no common divisor by working modulo the prime
     * {@value #PRIME}} When they have none modulo a prime that does not divide p's leading
     * coefficient, they have none at all. This is much faster than {@link #commonDivisor}, whose
     * fractions grow long, and settles nearly every polynomial with simple roots; false tells nothing.
     */
    private static boolean areCoprimeModulo(final ExactNumber[] p, final ExactNumber[] q) {
        long[] a = residues(p);
        long[] b = residues(q);
        if (a.length < p.length) {
            return false;
        }
        while (b.length > 0) {
            final long[] rest = a.clone();
            final long inverse = BigInteger.valueOf(b[b.length - 1]).modInverse(BigInteger.valueOf(PRIME)).longValue();
            for (int k = a.length - b.length; k >= 0; k--) {
                final long factor = rest[k + b.length - 1] * inverse % PRIME;
                for (int j = 0; j < b.length; j++) {
                    rest[k + j] = Math.floorMod(rest[k + j] - factor * b[j], PRIME);
                }
            }
            a = b;
            b = trimmed(rest);
        }
        return a.length == 1;
    }

    /**
     * {@return the coefficients modulo {@value #PRIME}, without zeros at the high end} The denominator
     * of a coefficient read from a double is at most a million or a power of 10, so it has an inverse.
     */
    private static long[] residues(final ExactNumber[] c) {
        final BigInteger prime = BigInteger.valueOf(PRIME);
        return trimmed(Arrays.stream(c)
                .mapToLong(value -> value.wholePart().multiply(value.denominator().modInverse(prime)).mod(prime).longValue())
                .toArray());
    }

    private static long[] trimmed(final long[] c) {
        int length = c.length;
        while (length > 0 && c[length - 1] == 0) {
            length--;
        }
        return Arrays.copyOf(c, length);
    }

    private static ExactNumber[] monic(final ExactNumber[] c) {
        final ExactNumber[] monic = new ExactNumber[c.length];
        for (int k = 0; k < c.length; k++) {
            monic[k] = c[k].divide(c[c.length - 1]);
        }
        return monic;
    }

    private static boolean divides(final ExactNumber[] factor, final ExactNumber[] c) {
        return divide(c, factor)[1].length == 0;
    }

    /** {@return the quotient and the remainder of p divided by d, by long division} */
    private static ExactNumber[][] divide(final ExactNumber[] p, final ExactNumber[] d) {
        final ExactNumber[] rest = p.clone();
        final ExactNumber[] quotient = new ExactNumber[Math.max(0, p.length - d.length + 1)];
        for (int k = quotient.length - 1; k >= 0; k--) {
            quotient[k] = rest[k + d.length - 1].divide(d[d.length - 1]);
            for (int j = 0; j < d.length; j++) {
                rest[k + j] = rest[k + j].subtract(quotient[k].multiply(d[j]));
            }
        }
        return new ExactNumber[][] {quotient, trimmed(rest)};
    }
}
