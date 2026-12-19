package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.Map;
import java.util.Set;

/**
 * A function of no variables that always has the same value. It never changes once built.
 */
public final class MultivariateConstant implements MultivariateFunction {
    private final String funcName;
    private final double value;

    /**
     * A constant function with the given value.
     * @param funcValue the constant value
     * @param funcName the function name
     * @throws IllegalArgumentException when the name is null, empty or starts with a digit
     */
    public MultivariateConstant(final double funcValue, final String funcName) {
        this.funcName = MultivariatePolynomial.checkedName(funcName);
        this.value = funcValue;
    }

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    /** {@return a constant has no variables, so this set is empty} */
    @Override
    public Set<Variable> getVariables() {
        return Set.of();
    }

    /**
     * {@return false: a constant has no variables}
     * @param variable the variable to look for
     */
    public boolean containsVariable(final Variable variable) {
        return false;
    }

    /** {@return true} */
    public boolean isConstant() {
        return true;
    }

    /** {@return a constant has no variables, so its domain is empty} */
    public Map<Variable, RealSet> getDomain() {
        return Map.of();
    }

    /** {@return the single value of the constant} */
    @Override
    public RealSet getRange() {
        return RealSet.ofValues(this.value);
    }

    /** {@return a constant is already as simple as it gets, so this returns the constant itself} */
    @Override
    public MultivariateConstant simplify() {
        return this;
    }

    /**
     * {@return a constant has no variables to set, so this returns the constant itself}
     * @param values the value of each variable
     */
    public MultivariateConstant partialEvaluate(final Map<Variable, Double> values) {
        return this;
    }

    @Override
    public double evaluate(final Map<Variable, Double> values) {
        return this.value;
    }

    @Override
    public MultivariateConstant partialDerivative(final Variable variable) {
        return new MultivariateConstant(0.0, this.funcName + "'");
    }

    /**
     * {@return the sum of the two constants}
     * @param other the constant to add
     */
    public MultivariateConstant add(final MultivariateConstant other) {
        return new MultivariateConstant(this.value + other.value, String.format("(%s + %s)", this.funcName, other.funcName));
    }

    /**
     * {@return the difference of the two constants}
     * @param other the constant to subtract
     */
    public MultivariateConstant subtract(final MultivariateConstant other) {
        return new MultivariateConstant(this.value - other.value, String.format("(%s - %s)", this.funcName, other.funcName));
    }

    /**
     * {@return the product of the two constants}
     * @param other the constant to multiply by
     */
    public MultivariateConstant multiply(final MultivariateConstant other) {
        return new MultivariateConstant(this.value * other.value, String.format("(%s * %s)", this.funcName, other.funcName));
    }

    /**
     * {@return the quotient of the two constants; dividing by 0 gives an infinite or NaN value}
     * @param other the constant to divide by
     */
    public MultivariateConstant divide(final MultivariateConstant other) {
        return new MultivariateConstant(this.value / other.value, String.format("(%s / %s)", this.funcName, other.funcName));
    }

    /**
     * {@return the value}
     */
    public double getValue() {
        return this.value;
    }
}
