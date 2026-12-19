package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.List;
import java.util.Map;

public final class MultivariateConstant extends AbstractMultivariateFunction {
    private final Double value;

    public MultivariateConstant(final Double funcValue, final String funcName, final boolean indefiniteIntegral) {
        super(funcName, List.of(), FunctionType.CONSTANT, indefiniteIntegral);
        this.value = funcValue;
    }

    @Override
    public boolean containsVariable(final Variable variable) {
        // Will always be false regardless of variable
        return false;
    }

    @Override
    public boolean isConstant() {
        return true;
    }

    /** A constant has no variables, so its domain is empty. */
    @Override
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

    @Override
    public AbstractMultivariateFunction partialEvaluate(final Map<Variable, Double> values) {
        return new MultivariateConstant(value, this.getFuncName(), this.isIndefiniteIntegral());
    }

    @Override
    public double evaluate(final Map<Variable, Double> values) {
        return this.value;
    }

    @Override
    public AbstractMultivariateFunction partialDerivative(final Variable variable) {
        return new MultivariateConstant(0.0, this.getFuncName() + "'", this.isIndefiniteIntegral());
    }

    @Override
    public AbstractMultivariateFunction add(final AbstractMultivariateFunction other) {
        if (other instanceof MultivariateConstant) {
            return new MultivariateConstant(
                    this.value + ((MultivariateConstant) other).value,
                    String.format("(%s + %s)", this.getFuncName(), other.getFuncName()),
                    this.isIndefiniteIntegral());
        } else {
            throw new UnsupportedOperationException(
                    String.format("Unable to add a constant to a non-constant function: %s!", other.getClass().getName()));
        }
    }

    @Override
    public AbstractMultivariateFunction subtract(final AbstractMultivariateFunction other) {
        if (other instanceof MultivariateConstant) {
            return new MultivariateConstant(
                    this.value - ((MultivariateConstant) other).value,
                    String.format("(%s - %s)", this.getFuncName(), other.getFuncName()),
                    this.isIndefiniteIntegral());
        } else {
            throw new UnsupportedOperationException(
                    String.format("Unable to subtract a constant from a non-constant function: %s!", other.getClass().getName()));
        }
    }

    @Override
    public AbstractMultivariateFunction multiply(final AbstractMultivariateFunction other) {
        if (other instanceof MultivariateConstant) {
            return new MultivariateConstant(
                    this.value * ((MultivariateConstant) other).value,
                    String.format("(%s * %s)", this.getFuncName(), other.getFuncName()),
                    this.isIndefiniteIntegral());
        } else {
            throw new UnsupportedOperationException(
                    String.format("Unable to multiply a constant with a non-constant function: %s!", other.getClass().getName()));
        }
    }

    @Override
    public AbstractMultivariateFunction divide(final AbstractMultivariateFunction other) {
        if (other instanceof MultivariateConstant) {
            return new MultivariateConstant(
                    this.value / ((MultivariateConstant) other).value,
                    String.format("(%s / %s)", this.getFuncName(), other.getFuncName()),
                    this.isIndefiniteIntegral());
        } else {
            throw new UnsupportedOperationException(
                    String.format("Unable to divide a constant by a non-constant function: %s!", other.getClass().getName()));
        }
    }

    public Double getValue() {
        return this.value;
    }
}
