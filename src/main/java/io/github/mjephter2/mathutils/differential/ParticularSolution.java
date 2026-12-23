package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.ExponentialPolynomial.Key;
import io.github.mjephter2.mathutils.internal.ExactComplex;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds one solution of a_n·y⁽ⁿ⁾ + … + a_1·y' + a_0·y = f(x) for a sum f of powers of x, exponentials,
 * sines and cosines, by the method of undetermined coefficients.
 *
 * <p>The terms of f with the same r = a + bi are the real part of P(x)·e^(rx), and the solution that belongs
 * to them is the real part of U(x)·e^(rx) for a polynomial U. With the characteristic polynomial p,
 * the left side turns U(x)·e^(rx) into (q_0·U + q_1·U' + q_2·U'' + …)·e^(rx), where q_k = p⁽ᵏ⁾(r)/k!. When r
 * is an s-fold root of p, q_0 to q_(s-1) are 0, and U is xˢ times a polynomial of the degree of P. Its
 * coefficients follow one by one from the highest power down.
 */
final class ParticularSolution {

    /** The rate a and the frequency b that some terms share. */
    private record Exponent(ExactNumber rate, ExactNumber frequency) {
    }

    private ParticularSolution() {
    }

    /**
     * {@return one solution}
     * @param coefficients a_0 to a_n, where a_n is not 0
     * @param rightSide f
     * @throws ArithmeticException when it holds two different square roots
     */
    static ExponentialPolynomial of(final List<ExactNumber> coefficients, final ExponentialPolynomial rightSide) {
        final Map<Exponent, Integer> degrees = new LinkedHashMap<>();
        rightSide.terms().keySet().forEach(key -> degrees.merge(new Exponent(key.rate(), key.frequency()), key.power(),
                Math::max));
        final Map<Key, ExactComplex> solution = new LinkedHashMap<>();
        degrees.forEach((exponent, degree) -> {
            final ExactComplex[] right = new ExactComplex[degree + 1];
            for (int power = 0; power <= degree; power++) {
                right[power] = rightSide.terms().getOrDefault(new Key(power, exponent.rate(), exponent.frequency()),
                        ExactComplex.ZERO);
            }
            final ExactComplex[] found = polynomial(expandedAt(coefficients,
                    new ExactComplex(exponent.rate(), exponent.frequency())), right);
            for (int power = found.length - 1; power >= 0; power--) {
                ExponentialPolynomial.addTo(solution, power, exponent.rate(), exponent.frequency(), found[power]);
            }
        });
        return new ExponentialPolynomial(solution);
    }

    /** {@return q_0 to q_n, the coefficients of the characteristic polynomial in powers of (r - point)} */
    private static ExactComplex[] expandedAt(final List<ExactNumber> coefficients, final ExactComplex point) {
        final ExactComplex[] q = coefficients.stream().map(ExactComplex::real).toArray(ExactComplex[]::new);
        for (int k = 0; k < q.length; k++) {
            for (int i = q.length - 2; i >= k; i--) {
                q[i] = q[i].add(q[i + 1].multiply(point));
            }
        }
        return q;
    }

    /** {@return the coefficients of the polynomial U with q_0·U + q_1·U' + … = P, given those of P} */
    private static ExactComplex[] polynomial(final ExactComplex[] q, final ExactComplex[] right) {
        int multiplicity = 0;
        while (q[multiplicity].isZero()) {
            multiplicity++;
        }
        final ExactComplex[] u = new ExactComplex[right.length + multiplicity];
        Arrays.fill(u, ExactComplex.ZERO);
        for (int j = right.length - 1; j >= 0; j--) {
            ExactComplex rest = right[j];
            for (int k = multiplicity + 1; k < q.length && j + k < u.length; k++) {
                rest = rest.subtract(q[k].multiply(u[j + k]).multiply(derivativeFactor(j, k)));
            }
            u[j + multiplicity] = rest.multiply(q[multiplicity].multiply(derivativeFactor(j, multiplicity)).inverse());
        }
        return u;
    }

    /** {@return (j + k)!/j!, which the k-th derivative puts in front of xʲ when it is taken of x^(j+k)} */
    private static ExactComplex derivativeFactor(final int j, final int k) {
        ExactNumber factor = ExactNumber.ONE;
        for (int i = j + 1; i <= j + k; i++) {
            factor = factor.multiply(ExactNumber.of(i));
        }
        return ExactComplex.real(factor);
    }
}
