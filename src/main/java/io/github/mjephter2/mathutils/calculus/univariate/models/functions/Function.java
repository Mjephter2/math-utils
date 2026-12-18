package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

//import com.google.common.collect.Range;// replacing with models.Range to keep external dependencies to a minimum
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericIntegration;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericLimit;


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
     * The values of the variable where the function is defined, such as (-∞, 0) ∪ (0, ∞) for 1/x.
     */
    RealSet getDomain();

    /**
     * The values the function takes over its domain, such as [-1, 1] for sin x.
     */
    RealSet getRange();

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
     * Returns the two-sided limit of the function as its variable approaches {@code value}.
     *
     * <p>By default this is approximated numerically with
     * {@link NumericLimit#limit(Function, double)}: both sides are approached with shrinking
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
