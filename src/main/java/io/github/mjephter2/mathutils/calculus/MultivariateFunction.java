package io.github.mjephter2.mathutils.calculus;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.Map;
import java.util.Set;

/**
 * A real-valued function of any number of variables, such as f(x, y) = x² + y. It is the common
 * type of every function in the library: a function of one variable
 * ({@link UnivariateFunction}) is one
 * with a single variable, and a constant is one with none.
 *
 * <p>Functions are immutable: every operation returns a new function.
 */
public interface MultivariateFunction {

    /**
     * {@return the function's name, such as "f"}
     */
    String getFuncName();

    /**
     * {@return the variables the function depends on; empty for a constant} The set cannot be changed.
     */
    Set<Variable> getVariables();

    /**
     * {@return the value of the function when each of its variables takes the given value} Values for
     * variables the function does not have are ignored.
     * @param values - a value for each of the function's variables
     * @throws IllegalArgumentException when one of the function's variables has no value
     */
    double evaluate(Map<Variable, Double> values);

    /**
     * {@return the partial derivative with respect to one variable, treating the others as constants}
     * The derivative with respect to a variable the function does not have is 0.
     * @param variable the variable to differentiate with respect to
     */
    MultivariateFunction partialDerivative(Variable variable);

    /**
     * {@return the values the function takes over its domain}
     * @throws UnsupportedOperationException when the range is not known exactly for this function
     */
    RealSet getRange();

    /**
     * {@return a simpler form of the function with the same values} This function is not changed.
     */
    MultivariateFunction simplify();
}
