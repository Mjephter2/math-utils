package io.github.mjephter2.mathutils.calculus.multivariate.models.functions;

import lombok.Getter;
import lombok.NonNull;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.Set;
import java.util.List;
import java.util.Map;

/**
 * Base class of the multivariate function types (constants and polynomials of several
 * variables), with the arithmetic they share.
 */
@Getter
public abstract class Function implements MultivariateFunction {
    @NonNull private final String funcName;
    @NonNull private final Set<Variable> variables;
    @NonNull private final FunctionType functionType;
    private final boolean indefiniteIntegral;

    protected Function(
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
    public abstract Function simplify();

    public abstract Function partialEvaluate(Map<Variable, Double> values);

    @Override
    public abstract double evaluate(Map<Variable, Double> values);

    @Override
    public abstract Function partialDerivative(Variable variable);

    public abstract Function add(Function other);

    public abstract Function subtract(Function other);

    public abstract Function multiply(Function other);

    public abstract Function divide(Function other);
}
