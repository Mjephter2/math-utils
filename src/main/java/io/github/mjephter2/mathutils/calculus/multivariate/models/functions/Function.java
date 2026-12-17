package io.github.mjephter2.mathutils.calculus.multivariate.models.functions;

import lombok.Getter;
import lombok.NonNull;
import io.github.mjephter2.mathutils.calculus.univariate.models.Variable;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;

import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Getter
public abstract class Function {
    @NonNull private final String funcName;
    @NonNull private final Set<Variable> variableSet;
    @NonNull private final FunctionType functionType;
    private final Boolean isIndefiniteIntegral;
    private final Boolean isEval;
    private Map<Variable, Double> evalValues = null;

    public Function(
            final String funcName,
            final List<Variable> variableList,
            final FunctionType functionType,
            final Boolean isIndefiniteIntegral) {
        this.isEval = false;

        // Minor validations
        if (funcName == null || funcName.isEmpty() || Character.isDigit(funcName.charAt(0))) {
            throw new IllegalArgumentException("Function Name cannot be empty and must start with a letter!");
        }

        this.funcName = funcName;
        this.variableSet = new HashSet<>(variableList);
        this.functionType = functionType;
        this.isIndefiniteIntegral = isIndefiniteIntegral;
    }

    public Function(
            final String funcName,
            final List<Variable> variableList,
            final FunctionType functionType,
            final Boolean isIndefiniteIntegral,
            final Map<Variable, Double> evalValues
    ) {
        this.isEval = true;
        this.evalValues = evalValues;

        // Minor validations
        if (funcName == null || funcName.isEmpty() || Character.isDigit(funcName.charAt(0))) {
            throw new IllegalArgumentException("Function Name cannot be empty and must start with a letter!");
        }

        this.funcName = funcName;
        this.variableSet = new HashSet<>(variableList);
        this.functionType = functionType;
        this.isIndefiniteIntegral = isIndefiniteIntegral;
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

    public abstract void simplify();

    public abstract Function partialEvaluate(Map<Variable, Double> values);

    public abstract Double evaluate(Map<Variable, Double> values);

    public abstract Function partialDerivative(final Variable variable);

    public abstract Function add(Function other);

    public abstract Function substract(Function other);

    public abstract Function multiply(Function other);

    public abstract Function divide(Function other);
}
