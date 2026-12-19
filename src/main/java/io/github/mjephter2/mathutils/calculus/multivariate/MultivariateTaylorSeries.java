package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.RealVector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Taylor polynomials of functions of several variables: the polynomial of a given total degree
 * that matches a function and its partial derivatives at a point, such as 1 + x + y for eˣ⁺ʸ
 * around (0, 0) to degree 1.
 *
 * <p>The polynomial is Σ ∂ᵅf(a) / α! · (x - a)ᵅ over every combination of partial derivatives α
 * of total order up to the degree. The derivatives are exact (taken symbolically, then evaluated
 * at the point), and the result is written out in powers of the variables, so (x - 1)·y becomes
 * x·y - y. For functions of one variable, see
 * {@link io.github.mjephter2.mathutils.calculus.univariate.TaylorSeries}.
 */
public final class MultivariateTaylorSeries {

    private MultivariateTaylorSeries() {
    }

    /**
     * {@return the Taylor polynomial of a function of several variables around a point, as a
     * multivariate polynomial in the given variables}
     * @param variables the variables, in the order of the center's entries
     * @param center the point a the polynomial is built around, one entry per variable
     * @param degree the highest total power, 0 or more
     * @param function the function to expand
     * @throws NullPointerException when an argument or a variable is null
     * @throws IllegalArgumentException when there are no variables, a variable is listed twice,
     * the function has a variable that is not listed, the center has a different number of
     * entries than there are variables, or the degree is below 0
     * @throws ArithmeticException when the function or one of its partial derivatives is not a
     * finite number at the center
     */
    public static MultivariatePolynomial taylorPolynomial(final MultivariateFunction function,
                                                          final List<Variable> variables,
                                                          final RealVector center, final int degree) {
        Objects.requireNonNull(function, "function");
        Objects.requireNonNull(variables, "variables");
        Objects.requireNonNull(center, "center");
        if (variables.isEmpty()) {
            throw new IllegalArgumentException("At least one variable is needed");
        }
        final Set<Variable> seen = new HashSet<>();
        for (final Variable variable : variables) {
            Objects.requireNonNull(variable, "variable");
            if (!seen.add(variable)) {
                throw new IllegalArgumentException("The variable " + variable.getName() + " is listed twice");
            }
        }
        for (final Variable variable : function.getVariables()) {
            if (!seen.contains(variable)) {
                throw new IllegalArgumentException(function.getFuncName() + " depends on " + variable.getName()
                        + ", which is not listed");
            }
        }
        if (center.dimension() != variables.size()) {
            throw new IllegalArgumentException("The center has " + center.dimension() + " entries but there are "
                    + variables.size() + " variables");
        }
        checkDegree(degree);

        final int n = variables.size();
        final Map<Variable, Double> point = new HashMap<>();
        for (int i = 0; i < n; i++) {
            point.put(variables.get(i), center.get(i));
        }
        final Map<List<Integer>, MultivariateFunction> derivatives = new HashMap<>();
        derivatives.put(Collections.nCopies(n, 0), function);
        // coefficient of each power of the variables, by the exponents
        final Map<List<Integer>, Double> coefficients = new LinkedHashMap<>();
        for (final int[] alpha : multiIndices(n, degree)) {
            final MultivariateFunction derivative = derivative(derivatives, alpha, variables);
            double coefficient = derivative.evaluate(point);
            if (!Double.isFinite(coefficient)) {
                throw new ArithmeticException("The partial derivative " + Arrays.toString(alpha)
                        + " is not finite at the center");
            }
            for (final int order : alpha) {
                coefficient /= factorial(order);
            }
            if (coefficient != 0) {
                expand(coefficient, alpha, center, coefficients);
            }
        }
        final List<MultivariatePolynomialTerm> terms = new ArrayList<>();
        coefficients.forEach((exponents, coefficient) -> {
            if (coefficient != 0) {
                final Map<Variable, Double> powers = new HashMap<>();
                for (int i = 0; i < n; i++) {
                    if (exponents.get(i) != 0) {
                        powers.put(variables.get(i), (double) exponents.get(i));
                    }
                }
                terms.add(new MultivariatePolynomialTerm(powers, coefficient));
            }
        });
        return new MultivariatePolynomial("T" + degree + "_" + function.getFuncName(), variables, terms);
    }

    /** {@return every list of n orders, each 0 or more, adding up to at most the degree, lowest total first} */
    private static List<int[]> multiIndices(final int n, final int degree) {
        final List<int[]> all = new ArrayList<>();
        for (int total = 0; total <= degree; total++) {
            addMultiIndices(new int[n], 0, total, all);
        }
        return all;
    }

    private static void addMultiIndices(final int[] current, final int position, final int remaining,
                                        final List<int[]> all) {
        if (position == current.length - 1) {
            current[position] = remaining;
            all.add(current.clone());
            return;
        }
        for (int order = remaining; order >= 0; order--) {
            current[position] = order;
            addMultiIndices(current, position + 1, remaining - order, all);
        }
    }

    /** {@return the partial derivative with the given orders, built from one of lower order already known} */
    private static MultivariateFunction derivative(final Map<List<Integer>, MultivariateFunction> known,
                                                   final int[] alpha, final List<Variable> variables) {
        final List<Integer> key = Arrays.stream(alpha).boxed().toList();
        final MultivariateFunction found = known.get(key);
        if (found != null) {
            return found;
        }
        int last = alpha.length - 1;
        while (alpha[last] == 0) {
            last--;
        }
        final int[] lower = alpha.clone();
        lower[last]--;
        final MultivariateFunction result = derivative(known, lower, variables).partialDerivative(variables.get(last));
        known.put(key, result);
        return result;
    }

    /** Adds coefficient · Π (xᵢ - aᵢ)^αᵢ, written out in powers of the xᵢ, to the coefficients. */
    private static void expand(final double coefficient, final int[] alpha, final RealVector center,
                               final Map<List<Integer>, Double> coefficients) {
        Map<List<Integer>, Double> product = new HashMap<>();
        product.put(List.of(), coefficient);
        for (int i = 0; i < alpha.length; i++) {
            final Map<List<Integer>, Double> next = new HashMap<>();
            for (final Map.Entry<List<Integer>, Double> entry : product.entrySet()) {
                for (int j = 0; j <= alpha[i]; j++) {
                    // C(αᵢ, j) xᵢʲ (-aᵢ)^(αᵢ - j)
                    final double factor = binomial(alpha[i], j) * Math.pow(-center.get(i), alpha[i] - j);
                    final List<Integer> exponents = new ArrayList<>(entry.getKey());
                    exponents.add(j);
                    next.merge(List.copyOf(exponents), entry.getValue() * factor, Double::sum);
                }
            }
            product = next;
        }
        product.forEach((exponents, value) -> coefficients.merge(exponents, value, Double::sum));
    }

    private static double binomial(final int n, final int k) {
        double result = 1;
        for (int i = 1; i <= k; i++) {
            result = result * (n - k + i) / i;
        }
        return result;
    }

    private static double factorial(final int n) {
        double result = 1;
        for (int i = 2; i <= n; i++) {
            result *= i;
        }
        return result;
    }

    private static void checkDegree(final int degree) {
        if (degree < 0) {
            throw new IllegalArgumentException("The degree must be 0 or more, got " + degree);
        }
    }

}
