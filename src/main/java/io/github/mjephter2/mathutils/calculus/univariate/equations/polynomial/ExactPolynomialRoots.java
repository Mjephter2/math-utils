package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Works out the roots of a polynomial of degree 3 or more exactly, when its coefficients are
 * known exactly. Each rational root is found from the numeric roots, checked by putting it into
 * the polynomial with exact arithmetic, and divided out as many times as it repeats. What is left
 * is solved exactly when it is linear, quadratic, a·xⁿ + c (whose roots are n-th roots, such as
 * 2^(1/3)), or a·x²ᵏ + b·xᵏ + c whose xᵏ comes out as fractions (x⁴ - 5x² + 6 gives ±√2 and ±√3).
 * Otherwise it is split into factors with fractions as coefficients (see
 * {@link ComplexPolynomialRoots}), each solved the same way, so (x² - 2)(x² + x + 1) gives ±√2; a
 * factor that cannot be solved so keeps its roots as doubles.
 */
final class ExactPolynomialRoots {

    /** The largest denominator tried when a numeric root is rounded to a nearby fraction. */
    static final int LARGEST_GUESSED_DENOMINATOR = 12;

    private ExactPolynomialRoots() {
    }

    /**
     * {@return the roots of p = 0, each root known exactly where it can be, or nothing when a
     * coefficient of p is not known exactly}
     * @param polynomial p, of degree 3 or more
     */
    static Optional<EquationSolution> solve(final PolynomialFunction polynomial) {
        final Optional<ExactNumber[]> exact = coefficients(polynomial);
        if (exact.isEmpty()) {
            return Optional.empty();
        }
        ExactNumber[] c = exact.get();
        final Map<ExactValue, Integer> exactRoots = new LinkedHashMap<>();
        // x^m divides p when its m lowest coefficients are 0
        int zeros = 0;
        while (c[zeros].signum() == 0) {
            zeros++;
        }
        if (zeros > 0) {
            exactRoots.put(ExactNumber.ZERO, zeros);
            c = Arrays.copyOfRange(c, zeros, c.length);
        }
        if (solveRest(c, exactRoots)) {
            return Optional.of(EquationSolution.ofExactValues(exactRoots));
        }
        for (final double root : PolynomialFunction.realRoots(polynomial)) {
            for (final ExactNumber candidate : candidates(root)) {
                int multiplicity = 0;
                while (c.length > 1 && valueAt(c, candidate).signum() == 0) {
                    c = divideByRoot(c, candidate);
                    multiplicity++;
                }
                if (multiplicity > 0) {
                    exactRoots.merge(candidate, multiplicity, Integer::sum);
                    break;
                }
            }
        }
        final Map<Double, Integer> otherRoots = new HashMap<>();
        if (!solveRest(c, exactRoots)) {
            for (final ComplexPolynomialRoots.Factor factor : ComplexPolynomialRoots.factors(c)) {
                final int multiplicity = factor.multiplicity();
                final Map<ExactValue, Integer> simpleRoots = new LinkedHashMap<>();
                if (solveRest(factor.c(), simpleRoots)) {
                    simpleRoots.keySet().forEach(root -> exactRoots.put(root, multiplicity));
                } else {
                    PolynomialFunction.realRoots(polynomialOf(factor.c(), polynomial.getVarName()))
                            .forEach(root -> otherRoots.put(root, multiplicity));
                }
            }
        }
        return Optional.of(EquationSolution.ofExactValuesAndRoots(exactRoots, otherRoots));
    }

    /**
     * Adds the roots of the polynomial with coefficients c (c[k] for xᵏ, c[0] not 0) when they can
     * be worked out exactly: it has degree 0, 1 or 2, or it is a·xⁿ + c₀, or a·x²ᵏ + b·xᵏ + c₀ with
     * fractions for xᵏ.
     * @return whether the roots were worked out
     */
    private static boolean solveRest(final ExactNumber[] c, final Map<ExactValue, Integer> roots) {
        final int degree = c.length - 1;
        if (degree == 0) {
            return true;
        }
        if (degree == 1) {
            roots.merge(c[0].negate().divide(c[1]), 1, Integer::sum);
            return true;
        }
        if (degree == 2) {
            new QuadraticEquation.Coefficients(c[2], c[1], c[0]).roots()
                    .forEach((root, multiplicity) -> roots.merge(root, multiplicity, Integer::sum));
            return true;
        }
        if (!onlyPowersOf(c, degree)) {
            return degree % 2 == 0 && onlyPowersOf(c, degree / 2) && solveQuadraticInPower(c, degree / 2, roots);
        }
        // a·xⁿ + c₀ = 0 gives xⁿ = v
        final ExactNumber v = c[0].negate().divide(c[degree]);
        final boolean even = degree % 2 == 0;
        if (even && v.signum() < 0) {
            return true;
        }
        final ExactValue root = root(v.signum() < 0 ? v.negate() : v, degree);
        if (!even) {
            roots.put(v.signum() < 0 ? negate(root) : root, 1);
            return true;
        }
        roots.put(negate(root), 1);
        roots.put(root, 1);
        return true;
    }

    /**
     * {@return the fractions a numeric root may stand for: the fraction it is recognized as, then
     * the nearest fractions with denominators 1 to {@value #LARGEST_GUESSED_DENOMINATOR}, since a
     * repeated root is found less precisely}
     */
    static List<ExactNumber> candidates(final double root) {
        final List<ExactNumber> candidates = new ArrayList<>();
        ExactNumber.recognize(root).filter(ExactNumber::isRational).ifPresent(candidates::add);
        for (int q = 1; q <= LARGEST_GUESSED_DENOMINATOR; q++) {
            final ExactNumber guess = ExactNumber.fraction(Math.round(root * q), q);
            if (!candidates.contains(guess)) {
                candidates.add(guess);
            }
        }
        return candidates;
    }

    /** {@return whether every term of the polynomial with coefficients c has an exponent that is a multiple of k} */
    static boolean onlyPowersOf(final ExactNumber[] c, final int k) {
        for (int j = 1; j < c.length; j++) {
            if (j % k != 0 && c[j].signum() != 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * Adds the roots of a·x²ᵏ + b·xᵏ + c₀ = 0, found from the roots y of a·y² + b·y + c₀ = 0 as
     * xᵏ = y, when every such y is a fraction.
     * @return whether the roots were worked out
     */
    private static boolean solveQuadraticInPower(final ExactNumber[] c, final int k,
                                                 final Map<ExactValue, Integer> roots) {
        final Map<ExactNumber, Integer> powers = new QuadraticEquation.Coefficients(c[2 * k], c[k], c[0]).roots();
        if (!powers.keySet().stream().allMatch(ExactNumber::isRational)) {
            return false;
        }
        powers.forEach((y, multiplicity) -> {
            final boolean even = k % 2 == 0;
            if (even && y.signum() < 0) {
                return;
            }
            final ExactValue root = root(y.signum() < 0 ? y.negate() : y, k);
            if (!even) {
                roots.merge(y.signum() < 0 ? negate(root) : root, multiplicity, Integer::sum);
            } else {
                roots.merge(negate(root), multiplicity, Integer::sum);
                roots.merge(root, multiplicity, Integer::sum);
            }
        });
        return true;
    }

    /**
     * {@return the positive n-th root of a positive fraction, with square roots taken first while
     * they are fractions, so that the 4th root of 9 is √3 rather than 9^(1/4)}
     */
    private static ExactValue root(final ExactNumber value, final int n) {
        ExactNumber base = value;
        int index = n;
        while (index % 2 == 0) {
            final ExactNumber squareRoot = base.sqrt().orElseThrow();
            if (!squareRoot.isRational()) {
                break;
            }
            base = squareRoot;
            index /= 2;
        }
        return ExactPower.power(base, ExactNumber.fraction(1, index));
    }

    private static ExactValue negate(final ExactValue value) {
        return value instanceof ExactNumber number ? number.negate()
                : ((ExactPower) value).multiply(ExactNumber.of(-1));
    }

    /** {@return the coefficients c[k] of xᵏ, when every one is known exactly} */
    static Optional<ExactNumber[]> coefficients(final PolynomialFunction polynomial) {
        final ExactNumber[] c = new ExactNumber[polynomial.getDegree() + 1];
        for (int k = 0; k < c.length; k++) {
            final Optional<ExactNumber> coefficient = PolynomialEquation.exactCoefficient(polynomial, k);
            if (coefficient.isEmpty()) {
                return Optional.empty();
            }
            c[k] = coefficient.get();
        }
        return Optional.of(c);
    }

    /** {@return the value of the polynomial with coefficients c at x, worked out exactly by Horner's rule} */
    static ExactNumber valueAt(final ExactNumber[] c, final ExactNumber x) {
        ExactNumber value = ExactNumber.ZERO;
        for (int k = c.length - 1; k >= 0; k--) {
            value = value.multiply(x).add(c[k]);
        }
        return value;
    }

    /** {@return the coefficients of p(x) / (x - r), for a root r of p (synthetic division)} */
    static ExactNumber[] divideByRoot(final ExactNumber[] c, final ExactNumber r) {
        final ExactNumber[] quotient = new ExactNumber[c.length - 1];
        ExactNumber carry = ExactNumber.ZERO;
        for (int k = c.length - 1; k >= 1; k--) {
            carry = carry.multiply(r).add(c[k]);
            quotient[k - 1] = carry;
        }
        return quotient;
    }

    /** {@return the polynomial with coefficients c, as doubles} */
    private static PolynomialFunction polynomialOf(final ExactNumber[] c, final String varName) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int k = c.length - 1; k >= 0; k--) {
            if (c[k].signum() != 0) {
                terms.add(new PolynomialTerm(c[k].doubleValue(), varName, k));
            }
        }
        return new PolynomialFunction(terms, "rest", varName);
    }
}
