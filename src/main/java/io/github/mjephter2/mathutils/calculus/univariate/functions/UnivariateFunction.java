package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
import io.github.mjephter2.mathutils.internal.NumericLimit;

import java.util.Map;
import java.util.Set;

/**
 * A real-valued function of one variable, such as f(x) = x² + 1. It is a
 * {@link MultivariateFunction} with a single variable (or none, for a constant), so it can be used
 * wherever a function of any number of variables is expected.
 */
public interface UnivariateFunction extends MultivariateFunction {

    /**
     * The name of the function, such as "f".
     */
    @Override
    String getFuncName();

    /**
     * The name of the variable, such as "x", or null for a constant, which has none.
     */
    String getVarName();

    /**
     * The function's single variable, or no variables for a constant.
     */
    @Override
    default Set<Variable> getVariables() {
        return this.getVarName() == null ? Set.of() : Set.of(new Variable(this.getVarName()));
    }

    /**
     * The value at the given value of the function's variable; values for other variables are
     * ignored. A constant needs no value.
     * @throws IllegalArgumentException when the function's variable has no value
     */
    @Override
    default double evaluate(final Map<Variable, Double> values) {
        if (this.getVarName() == null) {
            return this.evaluate(0.0);
        }
        final Double value = values.get(new Variable(this.getVarName()));
        if (value == null) {
            throw new IllegalArgumentException("Missing a value for " + this.getVarName());
        }
        return this.evaluate(value);
    }

    /**
     * The derivative when the variable is the function's own, and 0 otherwise; see
     * {@link #derivative(String)}.
     */
    @Override
    default UnivariateFunction partialDerivative(final Variable variable) {
        return this.derivative(variable.getName());
    }

    /**
     * Returns the type of the function
     */
    FunctionType getFuncType();

    /**
     * Returns whether the function is an indefinite integral
     * @return true if the function is an indefinite integral
     *        false otherwise
     *        (default is false)
     * Needed for the indefinite integral of a function
     */
    boolean isIndefiniteIntegral();

    /**
     * The values of the variable where the function is defined, such as (-∞, 0) ∪ (0, ∞) for 1/x.
     */
    RealSet getDomain();

    /**
     * The values the function takes over its domain, such as [-1, 1] for sin x.
     */
    @Override
    RealSet getRange();

    /**
     * The value of the function at x: NaN where it is not defined, or ±∞ at some singularities.
     * A constant has the same value at every x.
     * @param x the value of the variable
     * @return the value of the function at x
     */
    double evaluate(double x);

    /**
     * Simplifies / reduces the function
     * @return the simplified function
     */
    @Override
    UnivariateFunction simplify();

    /**
     * Returns the derivative of the function with respect to its independent variable
     */
    UnivariateFunction derivative();

    /**
     * Returns the derivative of the function with respect to a given variable
     */
    default UnivariateFunction derivative(final String variable) {
        if (variable.equals(this.getVarName())) {
            return derivative();
        }
        return ConstantFunction.zeroFunction();
    }

    /**
     * Returns the indefinite integral of the function with respect to its independent variable
     */
    UnivariateFunction integral();

    /**
     * Returns the definite integral of the function with respect to its independent variable
     * over [lowerBound, upperBound].
     *
     * <p>By default this is approximated numerically with
     * {@link NumericIntegration#integrate(UnivariateFunction, double, double)} (adaptive Simpson's rule,
     * absolute error around 1e-10). Classes that know an exact antiderivative override it.</p>
     *
     * <p>Reversed bounds give the negated value and equal bounds give 0.</p>
     *
     * <p>Each use of the numeric fallback is logged through {@code java.util.logging}: once at
     * INFO per function class, and at FINE on every call (see {@code NumericFallbackLog}).</p>
     *
     * @param lowerBound lower bound of integration (finite)
     * @param upperBound upper bound of integration (finite)
     * @return the value of the definite integral
     * @throws IllegalArgumentException if a bound is not finite
     * @throws ArithmeticException      if the function is not finite (undefined, or a singularity)
     *                                  somewhere in the interval
     * Any exception thrown by {@link #evaluate(double)} inside the interval is passed on unchanged.
     */
    default double integral(final double lowerBound, final double upperBound) {
        NumericFallbackLog.definiteIntegral(this, lowerBound, upperBound);
        return NumericIntegration.integrate(this, lowerBound, upperBound);
    }

    /**
     * Returns the two-sided limit of the function as its variable approaches {@code value}.
     *
     * <p>By default this is approximated numerically with
     * {@link NumericLimit#limit(UnivariateFunction, double)}: both sides are approached with shrinking
     * steps and Richardson extrapolation, without evaluating the function at {@code value}
     * itself. Classes that know the exact limit override it.</p>
     *
     * <p>Each use of the numeric fallback is logged through {@code java.util.logging}: once at
     * INFO per function class, and at FINE on every call (see {@code NumericFallbackLog}).</p>
     *
     * @param value the finite point approached
     * @return the limit, possibly {@code ±Infinity} when both sides grow without bound the same way
     * @throws IllegalArgumentException if {@code value} is not finite
     * @throws ArithmeticException      if the limit does not exist (the two sides differ, a side
     *                                  is undefined, or the values never settle)
     */
    default double limit(final double value) {
        NumericFallbackLog.limit(this, value);
        return NumericLimit.limit(this, value);
    }

    /**
     * Returns the string representation of the function
     */
    default String printFunc() {
        return this.getFuncName() + "(" + this.getVarName() + ")" + " = " + this.printBody();
    };

    /*
     * Returns only the function's expression
     */
    String printBody();

    /**
     * The same function under another name. Functions cannot be changed, so the copy shares its
     * parts with this one.
     * @param newFuncName the name of the copy, such as "g"
     * @return the function with the new name
     */
    UnivariateFunction withName(String newFuncName);

    /**
     * Returns true if the given function is equal to this function
     */
    boolean equals(Object other);

    /**
     * Return the maximum value of this function
     */
    double getMaxValue();

    /**
     * Return the maximum valus of this function within the given range
     */
    double getMaxValue(final Range range);

    /**
     * Return the minimum value of this function
     */
    double getMinValue();

    /**
     * Return the minimum value of this function within the given range
     */
    double getMinValue(final Range range);
}
