package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.ComposedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Polynomials in several variables with exact coefficients, read from functions such as the ones
 * {@code Functions.parse} builds, for working out their integrals exactly.
 *
 * <p>A polynomial is a map from each monomial, written as each variable's whole-number power
 * (variables with power 0 left out), to its coefficient, with no zero coefficients.
 */
public final class ExactPolynomials {

    /** The highest total degree read, so that powers such as (x + y)^1000 are left to numbers. */
    public static final int MAX_DEGREE = 60;
    /** The most terms a polynomial read may have. */
    public static final int MAX_TERMS = 5_000;

    private ExactPolynomials() {
    }

    /**
     * {@return the function as a polynomial with exact coefficients, or nothing when it is not one
     * that these can hold} A function is read as a polynomial when it is built from constants,
     * polynomials with whole-number powers, sums, differences, products, quotients by a nonzero
     * constant, and whole-number powers of these. Its coefficients must be numbers
     * {@link ExactNumber#recognize(double)} reads exactly, such as 3, 0.5 or 1/3. A polynomial of degree above {@value #MAX_DEGREE} or with more than
     * {@value #MAX_TERMS} terms gives nothing.
     * @param function the function to read
     */
    public static Optional<Map<Map<Variable, Integer>, ExactNumber>> of(final MultivariateFunction function) {
        return Optional.ofNullable(read(function));
    }

    private static Map<Map<Variable, Integer>, ExactNumber> read(final MultivariateFunction function) {
        if (function instanceof ConstantFunction constant) {
            return constant(constant.getValue());
        }
        if (function instanceof MultivariatePolynomial polynomial) {
            final Map<Map<Variable, Integer>, ExactNumber> sum = new HashMap<>();
            for (final MultivariatePolynomialTerm term : polynomial.getTerms()) {
                final Optional<ExactNumber> coefficient = ExactNumber.recognize(term.getCoefficient());
                if (coefficient.isEmpty()) {
                    return null;
                }
                final SortedMap<Variable, Integer> powers = new TreeMap<>();
                for (final Map.Entry<Variable, Double> power : term.getVariableToExponentMap().entrySet()) {
                    final double exponent = power.getValue();
                    if (exponent < 0 || exponent != Math.rint(exponent) || exponent > MAX_DEGREE) {
                        return null;
                    }
                    // The polynomial has already dropped powers of 0.
                    powers.put(power.getKey(), (int) exponent);
                }
                addTerm(sum, powers, coefficient.get());
            }
            return sum.size() > MAX_TERMS ? null : sum;
        }
        if (function instanceof CombinedFunction combined) {
            final Map<Map<Variable, Integer>, ExactNumber> left = read(combined.getLeft());
            final Map<Map<Variable, Integer>, ExactNumber> right = left == null ? null : read(combined.getRight());
            if (right == null) {
                return null;
            }
            return switch (combined.getOperation()) {
                case ADD -> add(left, right);
                case SUBTRACT -> add(left, scale(right, ExactNumber.ONE.negate()));
                case MULTIPLY -> multiply(left, right);
                case DIVIDE -> right.size() == 1 && right.containsKey(Map.of())
                        ? scale(left, ExactNumber.ONE.divide(right.get(Map.of())))
                        : null;
            };
        }
        if (function instanceof ComposedFunction composed
                && composed.getOuter() instanceof PolynomialFunction outer) {
            // A composition always replaces the one variable of a polynomial of one variable.
            final Map<Map<Variable, Integer>, ExactNumber> inner =
                    read(composed.getSubstitutions().get(outer.getVariables().iterator().next()));
            return inner == null ? null : substitute(outer, inner);
        }
        return null;
    }

    /** {@return the outer polynomial of one variable with the inner polynomial put in for its variable} */
    private static Map<Map<Variable, Integer>, ExactNumber> substitute(final PolynomialFunction outer,
            final Map<Map<Variable, Integer>, ExactNumber> inner) {
        Map<Map<Variable, Integer>, ExactNumber> sum = new HashMap<>();
        for (final PolynomialTerm term : outer.getTerms()) {
            final Map<Map<Variable, Integer>, ExactNumber> coefficient = constant(term.getCoefficient());
            // A term's exponent is never negative.
            if (coefficient == null || term.getExponent() > MAX_DEGREE) {
                return null;
            }
            Map<Map<Variable, Integer>, ExactNumber> power = coefficient;
            for (int k = 0; k < term.getExponent() && power != null; k++) {
                power = multiply(power, inner);
            }
            sum = power == null ? null : add(sum, power);
            if (sum == null) {
                return null;
            }
        }
        return sum;
    }

    /** {@return the constant as a polynomial, empty for 0, or null when its value has no exact form} */
    private static Map<Map<Variable, Integer>, ExactNumber> constant(final double value) {
        final Optional<ExactNumber> exact = ExactNumber.recognize(value);
        if (exact.isEmpty()) {
            return null;
        }
        return exact.get().signum() == 0 ? new HashMap<>() : new HashMap<>(Map.of(Map.of(), exact.get()));
    }

    private static Map<Map<Variable, Integer>, ExactNumber> scale(final Map<Map<Variable, Integer>, ExactNumber> p,
                                                              final ExactNumber factor) {
        // The factor is never 0: it is -1, or 1 over a nonzero constant.
        final Map<Map<Variable, Integer>, ExactNumber> result = new HashMap<>();
        p.forEach((monomial, coefficient) -> result.put(monomial, coefficient.multiply(factor)));
        return result;
    }

    private static Map<Map<Variable, Integer>, ExactNumber> add(final Map<Map<Variable, Integer>, ExactNumber> p,
                                                            final Map<Map<Variable, Integer>, ExactNumber> q) {
        final Map<Map<Variable, Integer>, ExactNumber> result = new HashMap<>(p);
        q.forEach((monomial, coefficient) -> addTerm(result, monomial, coefficient));
        return result.size() > MAX_TERMS ? null : result;
    }

    /** Adds one term to a polynomial in place, dropping the term when its coefficient becomes 0. */
    private static void addTerm(final Map<Map<Variable, Integer>, ExactNumber> p, final Map<Variable, Integer> monomial,
                                final ExactNumber coefficient) {
        final ExactNumber sum = p.containsKey(monomial) ? p.get(monomial).add(coefficient) : coefficient;
        if (sum.signum() == 0) {
            p.remove(monomial);
        } else {
            p.put(monomial, sum);
        }
    }

    private static Map<Map<Variable, Integer>, ExactNumber> multiply(final Map<Map<Variable, Integer>, ExactNumber> p,
                                                                 final Map<Map<Variable, Integer>, ExactNumber> q) {
        final Map<Map<Variable, Integer>, ExactNumber> result = new HashMap<>();
        for (final Map.Entry<Map<Variable, Integer>, ExactNumber> a : p.entrySet()) {
            for (final Map.Entry<Map<Variable, Integer>, ExactNumber> b : q.entrySet()) {
                final SortedMap<Variable, Integer> powers = new TreeMap<>(a.getKey());
                b.getKey().forEach((variable, power) -> powers.merge(variable, power, Integer::sum));
                if (powers.values().stream().mapToInt(Integer::intValue).sum() > MAX_DEGREE) {
                    return null;
                }
                addTerm(result, powers, a.getValue().multiply(b.getValue()));
            }
            if (result.size() > MAX_TERMS) {
                return null;
            }
        }
        return result;
    }
}
