package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import java.util.Optional;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.text.DecimalFormat;
import java.util.LinkedList;

/**
 * Class implementing a Constant function. It never changes once built.
 */
public final class ConstantFunction implements UnivariateFunction {

    private final String funcName;
    private final double value;

    @Override
    public String getVarName() {
        return null;
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.CONSTANT;
    }

    @Override
    public RealSet getDomain() {
        return RealSet.of(Range.all());
    }

    @Override
    public RealSet getRange() {
        return RealSet.of(Range.singleton(value));
    }

    /** {@return the constant, when it is known exactly} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        ExactArithmetic.checked(x);
        return ExactArithmetic.constant(this.value);
    }

    /** {@return the constant, when it is known exactly, at any x} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        ExactArithmetic.checked(x);
        return ExactArithmetic.constant(this.value);
    }

    @Override
    public double evaluate(final double x) {
        return this.value;
    }

    /**
     * Does nothing, since a ConstantFunction is already in its simplest form
     * @return the current function
     */
    @Override
    public UnivariateFunction simplify() {
        return this;
    }

    @Override
    public UnivariateFunction derivative() {
        return ConstantFunction.builder()
                .funcName(this.funcName + "'")
                .value(0.0)
                .build();
    }

    @Override
    public UnivariateFunction derivative(String variable) {
        return derivative();
    }

    /** {@return the constant 0, named ZeroFunction} */
    public static UnivariateFunction zeroFunction() {
        return ConstantFunction.builder()
                .funcName("ZeroFunction")
                .value(0)
                .build();
    }

    /** The variable used by {@link #integral()}, since a constant has none of its own. */
    public static final String DEFAULT_INTEGRAL_VARIABLE = "x";

    /**
     * The antiderivative c·x, in the variable x, since a constant has no variable of its own;
     * the constant of integration is left out. Use {@link #integral(String)} for another variable.
     * @return c·x as a PolynomialFunction in x
     */
    @Override
    public UnivariateFunction integral() {
        return integral(DEFAULT_INTEGRAL_VARIABLE);
    }

    /**
     * Returns the integral of the function with respect to the given variable: c·v for the
     * variable v, with the constant of integration left out.
     *
     * @param integralVarName the name of the variable with respect to which the integral is taken
     * @return the integral of the function with respect to the given variable
     */
    public UnivariateFunction integral(final String integralVarName) {
        return new PolynomialFunction(
                new LinkedList<>() {{ add(new PolynomialTerm(value, integralVarName, 1)); }},
                "∫" + this.funcName,
                integralVarName);
    }

    @Override
    public double integral(final double lowerBound, final double upperBound) {
        final UnivariateFunction indefiniteIntegral = this.integral();
        return indefiniteIntegral.evaluate(upperBound) - indefiniteIntegral.evaluate(lowerBound);
    }

    @Override
    public double limit(final double value) {
        return this.value;
    }

    @Override
    public String formula() {
        return new DecimalFormat("0.##").format(this.value);
    }

    @Override
    public String toString() {
        return this.funcName + "()" + " = " + this.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return ConstantFunction.builder()
                .funcName(newFuncName)
                .value(this.value)
                .build();
    }

    /**
     * Checks if the given ConstantFunction is equal to the current one.
     * @param other -> the other ConstantFunction
     * @return true if the two functions are equal, false otherwise
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof ConstantFunction that
                && this.value == that.value;
    }

    @Override
    public int hashCode() {
        return Double.hashCode(this.value + 0.0);
    }

    @Override
    public double getMaxValue() {
        return this.value;
    }

    @Override
    public double getMaxValue(Range range) {
        return this.value;
    }

    @Override
    public double getMinValue() {
        return this.value;
    }

    @Override
    public double getMinValue(Range range) {
        return this.value;
    }

    /**
     * Builds a {@link ConstantFunction} one value at a time; see {@link ConstantFunction#builder()}.
     */
    public static class ConstantFunctionBuilder {
        private String funcName;
        private double value;

        ConstantFunctionBuilder() {
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public ConstantFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the value.
         * @param value the value
         * @return this builder
         */
        public ConstantFunctionBuilder value(final double value) {
            this.value = value;
            return this;
        }

        /**
         * {@return a new {@link ConstantFunction} with the values set on this builder}
         */
        public ConstantFunction build() {
            return new ConstantFunction(this.funcName, this.value);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static ConstantFunctionBuilder builder() {
        return new ConstantFunctionBuilder();
    }

    /**
     * A constant function.
     * @param funcName the name of the function
     * @param value the value it has everywhere
     */
    public ConstantFunction(final String funcName, final double value) {
        this.funcName = funcName;
        this.value = value;
    }

    /**
     * {@return the name of the function}
     */
    public String getFuncName() {
        return this.funcName;
    }

    /**
     * {@return the value}
     */
    public double getValue() {
        return this.value;
    }
}
