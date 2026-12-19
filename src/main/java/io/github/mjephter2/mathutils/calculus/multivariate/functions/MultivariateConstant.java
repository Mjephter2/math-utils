package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.Map;
import java.util.Set;

public final class MultivariateConstant implements MultivariateFunction {
    private final String funcName;
    private final double value;

    /**
     * A constant function with the given value.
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

    /** A constant has no variables, so this set is empty. */
    @Override
    public Set<Variable> getVariables() {
        return Set.of();
    }

    /** Always false: a constant has no variables. */
    public boolean containsVariable(final Variable variable) {
        return false;
    }

    /** Always true. */
    public boolean isConstant() {
        return true;
    }

    /** A constant has no variables, so its domain is empty. */
    public Map<Variable, RealSet> getDomain() {
        return Map.of();
    }

    /** The single value of the constant. */
    @Override
    public RealSet getRange() {
        return RealSet.ofValues(this.value);
    }

    /** A constant is already as simple as it gets, so this returns the constant itself. */
    @Override
    public MultivariateConstant simplify() {
        return this;
    }

    /** A constant has no variables to set, so this returns the constant itself. */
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

    public MultivariateConstant add(final MultivariateConstant other) {
        return new MultivariateConstant(this.value + other.value, String.format("(%s + %s)", this.funcName, other.funcName));
    }

    public MultivariateConstant subtract(final MultivariateConstant other) {
        return new MultivariateConstant(this.value - other.value, String.format("(%s - %s)", this.funcName, other.funcName));
    }

    public MultivariateConstant multiply(final MultivariateConstant other) {
        return new MultivariateConstant(this.value * other.value, String.format("(%s * %s)", this.funcName, other.funcName));
    }

    public MultivariateConstant divide(final MultivariateConstant other) {
        return new MultivariateConstant(this.value / other.value, String.format("(%s / %s)", this.funcName, other.funcName));
    }

    public double getValue() {
        return this.value;
    }
}
