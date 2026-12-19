package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.Matrix;
import io.github.mjephter2.mathutils.linalg.RealVector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Derivatives of functions of several variables: the gradient, the Jacobian, the Hessian and the
 * directional derivative. Each comes in two forms:
 * <ul>
 *   <li>as functions, built from {@link MultivariateFunction#partialDerivative}, such as the
 *   gradient of x²·y as the list (2x·y, x²);</li>
 *   <li>at a point, as a {@link RealVector} or {@link Matrix} of numbers.</li>
 * </ul>
 * The variables are given as a list, which fixes the order of the entries: the gradient with
 * respect to (x, y) lists ∂f/∂x first. A point is a {@link RealVector} with one entry per variable,
 * in the same order. A variable the function does not have is allowed; its derivative is 0.
 */
public final class MultivariateDerivatives {

    private MultivariateDerivatives() {
    }

    /**
     * {@return the gradient: the partial derivative with respect to each variable, in order, such as
     * (2x·y, x²) for x²·y and the variables (x, y)} The list cannot be changed.
     * @param function the function
     * @param variables the variables, in the order of the result
     * @throws NullPointerException when an argument or a variable is null
     * @throws IllegalArgumentException when there are no variables or a variable is listed twice
     */
    public static List<MultivariateFunction> gradient(final MultivariateFunction function,
                                                      final List<Variable> variables) {
        Objects.requireNonNull(function, "function");
        checkVariables(variables);
        final List<MultivariateFunction> gradient = new ArrayList<>();
        for (final Variable variable : variables) {
            gradient.add(function.partialDerivative(variable));
        }
        return List.copyOf(gradient);
    }

    /**
     * {@return the gradient at a point, such as (12, 4) for x²·y at (x, y) = (2, 3)}
     * @param point the value of each variable, in the order of the variables
     * @param function the function
     * @param variables the variables, in the order of the result
     * @throws NullPointerException when an argument or a variable is null
     * @throws IllegalArgumentException when there are no variables, a variable is listed twice,
     * or the point has a different number of entries than there are variables
     * @throws ArithmeticException when a partial derivative is not a finite number at the point
     */
    public static RealVector gradient(final MultivariateFunction function, final List<Variable> variables,
                                  final RealVector point) {
        final List<MultivariateFunction> gradient = gradient(function, variables);
        final Map<Variable, Double> values = values(variables, point);
        final double[] entries = new double[gradient.size()];
        for (int i = 0; i < entries.length; i++) {
            entries[i] = finite(gradient.get(i).evaluate(values), "∂/∂" + variables.get(i).getName());
        }
        return RealVector.of(entries);
    }

    /**
     * {@return the Jacobian: row i holds the partial derivatives of function i with respect to each
     * variable, in order, so for (x·y, x + y) and the variables (x, y) it is ((y, x), (1, 1))}
     * The lists cannot be changed.
     * @param functions the functions, one per row
     * @param variables the variables, one per column
     * @throws NullPointerException when an argument, a function or a variable is null
     * @throws IllegalArgumentException when there are no functions or no variables, or a
     * variable is listed twice
     */
    public static List<List<MultivariateFunction>> jacobian(final List<? extends MultivariateFunction> functions,
                                                            final List<Variable> variables) {
        Objects.requireNonNull(functions, "functions");
        if (functions.isEmpty()) {
            throw new IllegalArgumentException("The Jacobian needs at least one function");
        }
        checkVariables(variables);
        final List<List<MultivariateFunction>> jacobian = new ArrayList<>();
        for (final MultivariateFunction function : functions) {
            jacobian.add(gradient(function, variables));
        }
        return List.copyOf(jacobian);
    }

    /**
     * {@return the Jacobian at a point, as a matrix with one row per function and one column per
     * variable}
     * @param point the value of each variable, in the order of the variables
     * @param functions the functions, one per row
     * @param variables the variables, one per column
     * @throws NullPointerException when an argument, a function or a variable is null
     * @throws IllegalArgumentException when there are no functions or no variables, a variable is
     * listed twice, or the point has a different number of entries than there are variables
     * @throws ArithmeticException when a partial derivative is not a finite number at the point
     */
    public static Matrix jacobian(final List<? extends MultivariateFunction> functions,
                                  final List<Variable> variables, final RealVector point) {
        return evaluate(jacobian(functions, variables), variables, point);
    }

    /**
     * {@return the Hessian: the entry in row i and column j is the second partial derivative with respect
     * to variable i and then variable j} For x²·y and the variables (x, y) it is
     * ((2y, 2x), (2x, 0)). Each mixed derivative is found once and used on both sides of the
     * diagonal, since the two orders agree wherever the second derivatives are continuous. The
     * lists cannot be changed.
     * @param function the function
     * @param variables the variables, in the order of the result
     * @throws NullPointerException when an argument or a variable is null
     * @throws IllegalArgumentException when there are no variables or a variable is listed twice
     */
    public static List<List<MultivariateFunction>> hessian(final MultivariateFunction function,
                                                           final List<Variable> variables) {
        final List<MultivariateFunction> gradient = gradient(function, variables);
        final int n = variables.size();
        final MultivariateFunction[][] hessian = new MultivariateFunction[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = i; j < n; j++) {
                hessian[i][j] = gradient.get(i).partialDerivative(variables.get(j));
                hessian[j][i] = hessian[i][j];
            }
        }
        final List<List<MultivariateFunction>> rows = new ArrayList<>();
        for (final MultivariateFunction[] row : hessian) {
            rows.add(List.of(row));
        }
        return List.copyOf(rows);
    }

    /**
     * {@return the Hessian at a point, as a symmetric matrix with one row and one column per variable}
     * @param point the value of each variable, in the order of the variables
     * @param function the function
     * @param variables the variables, in the order of the result
     * @throws NullPointerException when an argument or a variable is null
     * @throws IllegalArgumentException when there are no variables, a variable is listed twice,
     * or the point has a different number of entries than there are variables
     * @throws ArithmeticException when a second partial derivative is not a finite number at the
     * point
     */
    public static Matrix hessian(final MultivariateFunction function, final List<Variable> variables,
                                 final RealVector point) {
        return evaluate(hessian(function, variables), variables, point);
    }

    /**
     * {@return the rate of change of the function at the point when moving in the given direction at unit
     * speed: the gradient's dot product with the direction scaled to length 1} Only the
     * direction's direction counts, not its length, so (1, 1) and (5, 5) give the same value.
     * @param point the value of each variable, in the order of the variables
     * @param direction the direction to move in, with one entry per variable
     * @param function the function
     * @param variables the variables, in the order of the entries of the point and the direction
     * @throws NullPointerException when an argument or a variable is null
     * @throws IllegalArgumentException when there are no variables, a variable is listed twice,
     * or the point or the direction has a different number of entries than there are variables
     * @throws ArithmeticException when the direction is the zero vector, a partial derivative is
     * not a finite number at the point, or the result overflows
     */
    public static double directionalDerivative(final MultivariateFunction function, final List<Variable> variables,
                                               final RealVector point, final RealVector direction) {
        Objects.requireNonNull(direction, "direction");
        checkVariables(variables);
        if (direction.dimension() != variables.size()) {
            throw new IllegalArgumentException("The direction has " + direction.dimension()
                    + " entries but there are " + variables.size() + " variables");
        }
        final RealVector unit = direction.normalize();
        return gradient(function, variables, point).dot(unit);
    }

    private static Matrix evaluate(final List<List<MultivariateFunction>> functions, final List<Variable> variables,
                                   final RealVector point) {
        final Map<Variable, Double> values = values(variables, point);
        final Map<MultivariateFunction, Double> known = new IdentityHashMap<>();
        final double[][] entries = new double[functions.size()][];
        for (int i = 0; i < entries.length; i++) {
            final List<MultivariateFunction> row = functions.get(i);
            entries[i] = new double[row.size()];
            for (int j = 0; j < row.size(); j++) {
                final MultivariateFunction entry = row.get(j);
                Double value = known.get(entry);
                if (value == null) {
                    value = finite(entry.evaluate(values), "entry (" + i + ", " + j + ")");
                    known.put(entry, value);
                }
                entries[i][j] = value;
            }
        }
        return Matrix.of(entries);
    }

    private static void checkVariables(final List<Variable> variables) {
        Objects.requireNonNull(variables, "variables");
        if (variables.isEmpty()) {
            throw new IllegalArgumentException("At least one variable is needed");
        }
        final HashSet<Variable> seen = new HashSet<>();
        for (final Variable variable : variables) {
            Objects.requireNonNull(variable, "variable");
            if (!seen.add(variable)) {
                throw new IllegalArgumentException("The variable " + variable.getName() + " is listed twice");
            }
        }
    }

    private static Map<Variable, Double> values(final List<Variable> variables, final RealVector point) {
        Objects.requireNonNull(point, "point");
        if (point.dimension() != variables.size()) {
            throw new IllegalArgumentException("The point has " + point.dimension()
                    + " entries but there are " + variables.size() + " variables");
        }
        final Map<Variable, Double> values = new HashMap<>();
        for (int i = 0; i < variables.size(); i++) {
            values.put(variables.get(i), point.get(i));
        }
        return values;
    }

    private static double finite(final double value, final String what) {
        if (!Double.isFinite(value)) {
            throw new ArithmeticException("The value of " + what + " is " + value + " at this point");
        }
        return value;
    }
}
