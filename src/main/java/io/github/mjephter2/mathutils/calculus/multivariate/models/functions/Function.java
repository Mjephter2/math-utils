package io.github.mjephter2.mathutils.calculus.multivariate.models.functions;

import lombok.Getter;
import lombok.NonNull;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.core.Range;

import java.util.Set;
import java.util.List;
import java.util.Map;

@Getter
public abstract class Function {
    @NonNull private final String funcName;
    @NonNull private final Set<Variable> variableSet;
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
        this.variableSet = Set.copyOf(variableList);
        this.functionType = functionType;
        this.indefiniteIntegral = indefiniteIntegral;
    }

    public abstract boolean containsVariable(final Variable variable);

    public abstract boolean isConstant();

    /**
     * The values each variable can take. Computed when asked for, so a subclass can use its own
     * fields, which are not yet set while this class's constructor runs.
     */
    public Map<Variable, Range> getDomain() {
        return this.computeDomain();
    }

    /**
     * The values the function takes. Computed when asked for, like {@link #getDomain()}.
     */
    public List<Range> getRange() {
        return this.computeRange();
    }

    public abstract Map<Variable, Range> computeDomain();

    public abstract List<Range> computeRange();

    /**
     * A simpler form of this function with the same values. This function is not changed.
     */
    public abstract Function simplify();

    public abstract Function partialEvaluate(Map<Variable, Double> values);

    public abstract Double evaluate(Map<Variable, Double> values);

    public abstract Function partialDerivative(final Variable variable);

    public abstract Function add(Function other);

    public abstract Function subtract(Function other);

    public abstract Function multiply(Function other);

    public abstract Function divide(Function other);
}
