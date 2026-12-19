package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.text.DecimalFormat;
import java.util.LinkedList;

/**
 * Class implementing a Constant function. It never changes once built.
 */
@AllArgsConstructor
@Builder
@Getter
public class ConstantFunction implements UnivariateFunction {

    private final String funcName;
    private final double value;
    private final boolean isIndefiniteIntegral;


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

    @Override
    public double evaluate(Double... values) {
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

    public static UnivariateFunction defaultFunc() {
        return ConstantFunction.builder()
                .funcName("DefaultConstantFunction")
                .value(1)
                .isIndefiniteIntegral(false)
                .build();
    }

    public static UnivariateFunction zeroFunction() {
        return ConstantFunction.builder()
                .funcName("ZeroFunction")
                .value(0)
                .isIndefiniteIntegral(false)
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
                integralVarName,
                true);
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
    public String printBody() {
        return new DecimalFormat("#.##").format(this.value);
    }

    @Override
    public String toString() {
        return this.funcName + "()" + " = " + this.printBody();
    }

    @Override
    public UnivariateFunction deepCopy(final String newFuncName) {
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
        if (other instanceof ConstantFunction) {
            final ConstantFunction otherConstantFunction = (ConstantFunction) other;
            return this.value == otherConstantFunction.value;
        }
        return false;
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
}
