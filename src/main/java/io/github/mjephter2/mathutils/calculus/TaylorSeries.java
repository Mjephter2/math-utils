package io.github.mjephter2.mathutils.calculus;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.Vector;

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
 * Taylor polynomials: the polynomial of a given degree that matches a function and its
 * derivatives at a point, such as 1 + x + x²/2 for eˣ around 0 to degree 2.
 *
 * <p>For a function of one variable this is Σ f⁽ᵏ⁾(a) / k! · (x - a)ᵏ for k up to the degree; for
 * several variables, Σ ∂ᵅf(a) / α! · (x - a)ᵅ over every combination of partial derivatives α
 * of total order up to the degree. The derivatives are exact (taken symbolically, then evaluated
 * at the point), and the result is written out in powers of the variables, so (x - 1)² becomes
 * x² - 2x + 1.
 */
public final class TaylorSeries {

    private TaylorSeries() {
    }

    /**
     * The Taylor polynomial of a function of one variable around a point, as a polynomial in the
     * function's variable (x for a constant).
     * @param center the point a the polynomial is built around
     * @param degree the highest power, 0 or more
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when the center is not finite or the degree is below 0
     * @throws ArithmeticException when the function or one of its derivatives is not a finite
     * number at the center
     * Any exception thrown when taking a derivative is passed on unchanged.
     */
    public static PolynomialFunction taylorPolynomial(final Function function, final double center, final int degree) {
        Objects.requireNonNull(function, "function");
        if (!Double.isFinite(center)) {
            throw new IllegalArgumentException("The center must be finite, got " + center);
        }
        checkDegree(degree);
        // coefficients in powers of (x - center)
        final double[] coefficients = new double[degree + 1];
        Function derivative = function;
        double factorial = 1;
        for (int k = 0; k <= degree; k++) {
            if (k > 0) {
                derivative = derivative.derivative();
                factorial *= k;
            }
            coefficients[k] = finite(derivative.evaluate(center), k) / factorial;
        }
        // rewrite p(x - center) in powers of x (Taylor shift)
        for (int i = 0; i < degree; i++) {
            for (int j = degree - 1; j >= i; j--) {
                coefficients[j] -= center * coefficients[j + 1];
            }
        }
        final String variable = function.getVarName() == null ? "x" : function.getVarName();
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int k = 0; k <= degree; k++) {
            if (coefficients[k] != 0) {
                terms.add(new PolynomialTerm(coefficients[k], variable, k));
            }
        }
        return new PolynomialFunction(terms, "T" + degree + "_" + function.getFuncName(), variable);
    }

    /**
     * The Taylor polynomial of a function of several variables around a point, as a
     * multivariate polynomial in the given variables.
     * @param variables the variables, in the order of the center's entries
     * @param center the point a the polynomial is built around, one entry per variable
     * @param degree the highest total power, 0 or more
     * @throws NullPointerException when an argument or a variable is null
     * @throws IllegalArgumentException when there are no variables, a variable is listed twice,
     * the function has a variable that is not listed, the center has a different number of
     * entries than there are variables, or the degree is below 0
     * @throws ArithmeticException when the function or one of its partial derivatives is not a
     * finite number at the center
     */
    public static io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction
            taylorPolynomial(final MultivariateFunction function, final List<Variable> variables, final Vector center,
                             final int degree) {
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
        final List<io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm> terms =
                new ArrayList<>();
        coefficients.forEach((exponents, coefficient) -> {
            if (coefficient != 0) {
                final Map<Variable, Double> powers = new HashMap<>();
                for (int i = 0; i < n; i++) {
                    if (exponents.get(i) != 0) {
                        powers.put(variables.get(i), (double) exponents.get(i));
                    }
                }
                terms.add(new io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm(
                        powers, coefficient));
            }
        });
        return new io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction(
                "T" + degree + "_" + function.getFuncName(), variables, false, terms);
    }

    /** Every list of n orders, each 0 or more, adding up to at most the degree, lowest total first. */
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

    /** The partial derivative with the given orders, built from one of lower order already known. */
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
    private static void expand(final double coefficient, final int[] alpha, final Vector center,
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

    private static double finite(final double value, final int order) {
        if (!Double.isFinite(value)) {
            throw new ArithmeticException("Derivative " + order + " is not finite at the center (value: " + value + ")");
        }
        return value;
    }
}
