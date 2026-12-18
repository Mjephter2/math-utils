package io.github.mjephter2.mathutils.calculus.multivariate.models.functions;

import lombok.Getter;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.List;
import java.util.Map;

@Getter
public final class ConstantFunction extends Function {
    private final Double value;

    public ConstantFunction(final Double funcValue, final String funcName, final boolean indefiniteIntegral) {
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
    public ConstantFunction simplify() {
        return this;
    }

    @Override
    public Function partialEvaluate(final Map<Variable, Double> values) {
        return new ConstantFunction(value, this.getFuncName(), this.isIndefiniteIntegral());
    }

    @Override
    public double evaluate(final Map<Variable, Double> values) {
        return this.value;
    }

    @Override
    public Function partialDerivative(final Variable variable) {
        return new ConstantFunction(0.0, this.getFuncName() + "'", this.isIndefiniteIntegral());
    }

    @Override
    public Function add(final Function other) {
        if (other instanceof ConstantFunction) {
            return new ConstantFunction(
                    this.value + ((ConstantFunction) other).value,
                    String.format("(%s + %s)", this.getFuncName(), other.getFuncName()),
                    this.isIndefiniteIntegral());
        } else {
            throw new UnsupportedOperationException(
                    String.format("Unable to add a constant to a non-constant function: %s!", other.getClass().getName()));
        }
    }

    @Override
    public Function subtract(final Function other) {
        if (other instanceof ConstantFunction) {
            return new ConstantFunction(
                    this.value - ((ConstantFunction) other).value,
                    String.format("(%s - %s)", this.getFuncName(), other.getFuncName()),
                    this.isIndefiniteIntegral());
        } else {
            throw new UnsupportedOperationException(
                    String.format("Unable to subtract a constant from a non-constant function: %s!", other.getClass().getName()));
        }
    }

    @Override
    public Function multiply(final Function other) {
        if (other instanceof ConstantFunction) {
            return new ConstantFunction(
                    this.value * ((ConstantFunction) other).value,
                    String.format("(%s * %s)", this.getFuncName(), other.getFuncName()),
                    this.isIndefiniteIntegral());
        } else {
            throw new UnsupportedOperationException(
                    String.format("Unable to multiply a constant with a non-constant function: %s!", other.getClass().getName()));
        }
    }

    @Override
    public Function divide(final Function other) {
        if (other instanceof ConstantFunction) {
            return new ConstantFunction(
                    this.value / ((ConstantFunction) other).value,
                    String.format("(%s / %s)", this.getFuncName(), other.getFuncName()),
                    this.isIndefiniteIntegral());
        } else {
            throw new UnsupportedOperationException(
                    String.format("Unable to divide a constant by a non-constant function: %s!", other.getClass().getName()));
        }
    }
}
