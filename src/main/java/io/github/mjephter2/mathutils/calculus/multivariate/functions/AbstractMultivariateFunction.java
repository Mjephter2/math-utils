package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Base class of the multivariate function types (constants and polynomials of several
 * variables), with the arithmetic they share.
 */
public abstract class AbstractMultivariateFunction implements MultivariateFunction {
    private final String funcName;
    private final Set<Variable> variables;
    private final FunctionType functionType;
    private final boolean indefiniteIntegral;

    protected AbstractMultivariateFunction(
            final String funcName,
            final List<Variable> variableList,
            final FunctionType functionType,
            final boolean indefiniteIntegral) {
        if (funcName == null || funcName.isEmpty() || Character.isDigit(funcName.charAt(0))) {
            throw new IllegalArgumentException("Function Name cannot be empty and must start with a letter!");
        }

        this.funcName = funcName;
        this.variables = Set.copyOf(variableList);
        this.functionType = functionType;
        this.indefiniteIntegral = indefiniteIntegral;
    }

    public abstract boolean containsVariable(final Variable variable);

    public abstract boolean isConstant();

    /**
     * The values each variable can take, by variable. A constant has no variables, so its domain
     * is empty.
     * @throws UnsupportedOperationException when the domain is not known exactly for this function
     */
    public abstract Map<Variable, RealSet> getDomain();

    @Override
    public abstract RealSet getRange();

    /**
     * A simpler form of this function with the same values. This function is not changed.
     */
    @Override
    public abstract AbstractMultivariateFunction simplify();

    public abstract AbstractMultivariateFunction partialEvaluate(Map<Variable, Double> values);

    @Override
    public abstract double evaluate(Map<Variable, Double> values);

    @Override
    public abstract AbstractMultivariateFunction partialDerivative(Variable variable);

    public abstract AbstractMultivariateFunction add(AbstractMultivariateFunction other);

    public abstract AbstractMultivariateFunction subtract(AbstractMultivariateFunction other);

    public abstract AbstractMultivariateFunction multiply(AbstractMultivariateFunction other);

    public abstract AbstractMultivariateFunction divide(AbstractMultivariateFunction other);

    public String getFuncName() {
        return this.funcName;
    }

    public Set<Variable> getVariables() {
        return this.variables;
    }

    public FunctionType getFunctionType() {
        return this.functionType;
    }

    public boolean isIndefiniteIntegral() {
        return this.indefiniteIntegral;
    }
}
