package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

//import com.google.common.collect.Range;// replacing with models.Range to keep external dependencies to a minimum
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericIntegration;

import java.util.List;

/**
 * Represents a mathematical function
 */
public interface Function {

    /*
     * Returns the name of the function
     */
    String getFuncName();

    /*
     * Returns the name of the independent variable of the function
     */
    String getVarName();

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
     * Returns the domain of the function
     */
    List<Range> getDomain();

    /**
     * Returns the range of the function
     */
    List<Range> getRange();

    /**
     * Evaluates the function at the given set of values
     */
    double evaluate(final Double ...values);

    /**
     * Simplifies / reduces the function
     * @return the simplified function
     */
    Function simplify();

    /**
     * Returns the derivative of the function with respect to its independent variable
     */
    Function derivative();

    /**
     * Returns the derivative of the function with respect to a given variable
     */
    default Function derivative(final String variable) {
        if (variable.equals(this.getVarName())) {
            return derivative();
        }
        return ConstantFunction.zeroFunction();
    }

    static Function defaultFunc() {
        return null;
    }

    /**
     * Returns the indefinite integral of the function with respect to its independent variable
     */
    Function integral();

    /**
     * Returns the definite integral of the function with respect to its independent variable
     * over [lowerBound, upperBound].
     *
     * <p>By default this is approximated numerically with
     * {@link NumericIntegration#integrate(Function, double, double)} (adaptive Simpson's rule,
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
     * Any exception thrown by {@link #evaluate(Double...)} inside the interval is passed on unchanged.
     */
    default double integral(final double lowerBound, final double upperBound) {
        NumericFallbackLog.definiteIntegral(this, lowerBound, upperBound);
        return NumericIntegration.integrate(this, lowerBound, upperBound);
    }

    /**
     * Returns the limit of the function as it approaches the given value
     */
    double limit(final double value);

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

    /*
     * Returns a deep copy of the function
     */
    Function deepCopy(final String newFuncName);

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
