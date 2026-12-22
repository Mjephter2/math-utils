package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.ComplexRoots;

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
            for (final Factor factor : factors(Arrays.copyOfRange(exact.get(), zeros, c.length))) {
                factor.roots().forEach(root -> roots.put(root, factor.multiplicity()));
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

    /**
     * A factor of a polynomial.
     * @param c its coefficients
     * @param roots its roots, all simple
     * @param multiplicity how many times the factor divides the polynomial
     */
    record Factor(ExactNumber[] c, List<ComplexNumber> roots, int multiplicity) { }

    /**
     * {@return factors of p that hold all its roots, each root in one factor} Factors of degree 1 and
     * 2 with fractions as coefficients are split off; the rest stays one factor for each multiplicity.
     * @param p the coefficients, of a polynomial that is not 0 at 0
     */
    static List<Factor> factors(final ExactNumber[] p) {
        final List<Factor> factors = new ArrayList<>();
        final List<ExactNumber[]> simple = byMultiplicity(p);
        for (int k = 0; k < simple.size(); k++) {
            addFactors(simple.get(k), k + 1, factors);
        }
        return factors;
    }

    /** Adds the factors of a polynomial whose roots are all simple and not 0. */
    private static void addFactors(final ExactNumber[] c, final int multiplicity, final List<Factor> factors) {
        final Optional<List<ComplexNumber>> form = solveForm(c);
        if (form.isPresent()) {
            factors.add(new Factor(c, form.get(), multiplicity));
            return;
        }
        final List<NumericComplexRoots.Point> numeric = NumericComplexRoots.simpleRoots(doubles(c));
        ExactNumber[] rest = c;
        for (final ExactNumber[] guess : guesses(numeric)) {
            if (guess.length <= rest.length && divides(guess, rest)) {
                rest = divide(rest, guess)[0];
                factors.add(new Factor(guess, solveForm(guess).orElseThrow(), multiplicity));
            }
        }
        if (rest == c) {
            factors.add(new Factor(c, numeric.stream().map(z -> ComplexNumber.approximate(z.re(), z.im())).toList(),
                    multiplicity));
        } else {
            addFactors(rest, multiplicity, factors);
        }
    }

    /**
     * {@return the factors the numeric roots point to: x - r for each real root r close to a fraction,
     * then x² - sx + q for each two real roots, and each conjugate pair, whose sum s and product q are}
     */
    private static List<ExactNumber[]> guesses(final List<NumericComplexRoots.Point> numeric) {
        final List<ExactNumber[]> guesses = new ArrayList<>();
        final double[] real = numeric.stream().filter(z -> z.im() == 0).mapToDouble(NumericComplexRoots.Point::re).toArray();
        for (final double root : real) {
            nearby(root).forEach(r -> guesses.add(new ExactNumber[] {r.negate(), ExactNumber.ONE}));
        }
        for (int i = 0; i < real.length; i++) {
            for (int j = 0; j < i; j++) {
                addQuadratics(real[i] + real[j], real[i] * real[j], guesses);
            }
        }
        for (final NumericComplexRoots.Point z : numeric) {
            // of a conjugate pair, the root above the real axis stands for both
            if (z.im() > 0) {
                addQuadratics(2 * z.re(), z.size() * z.size(), guesses);
            }
        }
        return guesses;
    }

    private static void addQuadratics(final double sum, final double product, final List<ExactNumber[]> guesses) {
        final List<ExactNumber> products = nearby(product);
        nearby(sum).forEach(s -> products.forEach(q -> guesses.add(new ExactNumber[] {q, s.negate(), ExactNumber.ONE})));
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
            return ComplexRoots.of(ComplexNumber.of(c[0].negate().divide(c[degree]), ExactNumber.ZERO), degree);
        }
        if (degree % 2 != 0 || !ExactPolynomialRoots.onlyPowersOf(c, degree / 2)) {
            return Optional.empty();
        }
        final List<ComplexNumber> roots = new ArrayList<>();
        for (final ComplexNumber y : new QuadraticEquation.Coefficients(c[degree], c[degree / 2], c[0]).complexRoots()) {
            final Optional<List<ComplexNumber>> powers = ComplexRoots.of(y, degree / 2);
            if (powers.isEmpty()) {
                return Optional.empty();
            }
            roots.addAll(powers.get());
        }
        return Optional.of(roots);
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
