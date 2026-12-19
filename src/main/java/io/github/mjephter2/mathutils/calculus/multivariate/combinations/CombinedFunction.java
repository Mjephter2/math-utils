package io.github.mjephter2.mathutils.calculus.multivariate.combinations;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * The sum, difference, product or quotient of two functions of any number of variables, such as
 * x*y + sin x. The two functions can be of any type, including functions of one variable, so
 * x*y (a multivariate polynomial) times sin z (a function of one variable) is a function of x, y
 * and z.
 *
 * <p>{@link MultivariateFunctions} builds these and folds constants on the way, so 0 + f is f and
 * 2 * 3 is 6; this class keeps exactly the two functions it is given.
 *
 * <p>A combined function is immutable: every operation returns a new function.
 */
public final class CombinedFunction implements MultivariateFunction {

    /** The ways two functions are combined. */
    public enum Operation {
        /** f + g */
        ADD("+"),
        /** f - g */
        SUBTRACT("-"),
        /** f * g */
        MULTIPLY("*"),
        /** f / g */
        DIVIDE("/");

        private final String symbol;

        Operation(final String symbol) {
            this.symbol = symbol;
        }

        /** The symbol written between the two functions, such as "+". */
        public String getSymbol() {
            return this.symbol;
        }
    }

    /** The given name, or null to name the function after its two parts, such as "(f + g)". */
    private final String funcName;
    private final Operation operation;
    private final MultivariateFunction left;
    private final MultivariateFunction right;
    private final Set<Variable> variables;

    /**
     * The function left (operation) right, such as f + g, named after its two parts: "(f + g)".
     * @throws NullPointerException when an argument is null
     */
    public CombinedFunction(final Operation operation, final MultivariateFunction left,
                            final MultivariateFunction right) {
        this(null, operation, left, right);
    }

    /**
     * The function left (operation) right, such as f + g, with the given name.
     * @param funcName the name, or null to name it after its two parts, such as "(f + g)"
     * @throws NullPointerException when the operation or a function is null
     * @throws IllegalArgumentException when the name is empty
     */
    public CombinedFunction(final String funcName, final Operation operation, final MultivariateFunction left,
                            final MultivariateFunction right) {
        if (funcName != null && funcName.isEmpty()) {
            throw new IllegalArgumentException("A function's name cannot be empty");
        }
        this.funcName = funcName;
        this.operation = Objects.requireNonNull(operation, "operation");
        this.left = Objects.requireNonNull(left, "left");
        this.right = Objects.requireNonNull(right, "right");
        final Set<Variable> all = new TreeSet<>(left.getVariables());
        all.addAll(right.getVariables());
        this.variables = Collections.unmodifiableSet(all);
    }

    /** How the two functions are combined. */
    public Operation getOperation() {
        return this.operation;
    }

    /** The function on the left of the operation, such as f in f + g. */
    public MultivariateFunction getLeft() {
        return this.left;
    }

    /** The function on the right of the operation, such as g in f + g. */
    public MultivariateFunction getRight() {
        return this.right;
    }

    /**
     * The name given when the function was built, or else one made from the two parts' names,
     * such as "(f + g)".
     */
    @Override
    public String getFuncName() {
        if (this.funcName != null) {
            return this.funcName;
        }
        final StringBuilder name = new StringBuilder();
        this.appendName(name);
        return name.toString();
    }

    private void appendName(final StringBuilder name) {
        name.append('(');
        appendNameOf(this.left, name);
        name.append(' ').append(this.operation.getSymbol()).append(' ');
        appendNameOf(this.right, name);
        name.append(')');
    }

    private static void appendNameOf(final MultivariateFunction function, final StringBuilder name) {
        if (function instanceof CombinedFunction combined && combined.funcName == null) {
            combined.appendName(name);
        } else {
            name.append(function.getFuncName());
        }
    }

    /** Every variable of either function, in alphabetical order. The set cannot be changed. */
    @Override
    public Set<Variable> getVariables() {
        return this.variables;
    }

    /**
     * Combines the two functions' values. Division follows Java's {@code double} arithmetic, so
     * dividing by 0 gives an infinity, or NaN (not a number) for 0 / 0.
     * @throws IllegalArgumentException when one of the variables has no value
     */
    @Override
    public double evaluate(final Map<Variable, Double> values) {
        final double l = this.left.evaluate(values);
        final double r = this.right.evaluate(values);
        return switch (this.operation) {
            case ADD -> l + r;
            case SUBTRACT -> l - r;
            case MULTIPLY -> l * r;
            case DIVIDE -> l / r;
        };
    }

    /**
     * The partial derivative, by the sum, product and quotient rules:
     * (f ± g)' = f' ± g', (f * g)' = f' * g + f * g' and (f / g)' = (f' * g - f * g') / g².
     * Parts that are 0 are left out, and the derivative with respect to a variable this function
     * does not have is the constant 0.
     */
    @Override
    public MultivariateFunction partialDerivative(final Variable variable) {
        if (!this.variables.contains(variable)) {
            return MultivariateFunctions.constant(0);
        }
        final MultivariateFunction dl = this.left.partialDerivative(variable);
        final MultivariateFunction dr = this.right.partialDerivative(variable);
        return switch (this.operation) {
            case ADD -> MultivariateFunctions.sum(dl, dr);
            case SUBTRACT -> MultivariateFunctions.difference(dl, dr);
            case MULTIPLY -> MultivariateFunctions.sum(
                    MultivariateFunctions.product(dl, this.right),
                    MultivariateFunctions.product(this.left, dr));
            case DIVIDE -> MultivariateFunctions.quotient(
                    MultivariateFunctions.difference(
                            MultivariateFunctions.product(dl, this.right),
                            MultivariateFunctions.product(this.left, dr)),
                    MultivariateFunctions.product(this.right, this.right));
        };
    }

    /**
     * The single value of a combination of two constants.
     * @throws UnsupportedOperationException when the function has variables: the range of a
     * combination of functions is not known exactly yet
     */
    @Override
    public RealSet getRange() {
        if (this.variables.isEmpty()) {
            return RealSet.ofValues(this.evaluate(Map.of()));
        }
        throw new UnsupportedOperationException("The range of " + this + " is not known exactly");
    }

    /**
     * Simplifies both functions and combines them again through {@link MultivariateFunctions},
     * which folds constants: (x*y + 0) * 1 becomes x*y. A result that is still a combination
     * keeps this function's name. This function is not changed.
     */
    @Override
    public MultivariateFunction simplify() {
        final MultivariateFunction simplified =
                MultivariateFunctions.combine(this.operation, this.left.simplify(), this.right.simplify());
        if (simplified instanceof CombinedFunction combined) {
            return new CombinedFunction(this.funcName, combined.operation, combined.left, combined.right);
        }
        return simplified;
    }

    /**
     * Whether the other object is a combination with the same operation and equal functions on
     * each side; names are not compared.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof CombinedFunction combined
                && this.operation == combined.operation
                && this.left.equals(combined.left)
                && this.right.equals(combined.right);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.operation, this.left, this.right);
    }

    /** The name, variables and formula, such as "h(x, y) = x * y + sin(x)". */
    @Override
    public String toString() {
        final StringBuilder text = new StringBuilder(this.getFuncName()).append('(');
        boolean first = true;
        for (final Variable variable : this.variables) {
            if (!first) {
                text.append(", ");
            }
            text.append(variable.getName());
            first = false;
        }
        text.append(") = ");
        this.appendBody(text, false);
        return text.toString();
    }

    /** The formula without the name, such as "x * y + sin(x)". */
    public String formula() {
        final StringBuilder text = new StringBuilder();
        this.appendBody(text, false);
        return text.toString();
    }

    private void appendBody(final StringBuilder text, final boolean parenthesize) {
        if (parenthesize) {
            text.append('(');
        }
        appendBodyOf(this.left, text);
        text.append(' ').append(this.operation.getSymbol()).append(' ');
        appendBodyOf(this.right, text);
        if (parenthesize) {
            text.append(')');
        }
    }

    private static void appendBodyOf(final MultivariateFunction function, final StringBuilder text) {
        if (function instanceof CombinedFunction combined) {
            combined.appendBody(text, true);
        } else {
            final String formula = MultivariateFunctions.formula(function);
            final boolean severalParts = function instanceof ComposedFunction
                    || formula.contains(" + ") || formula.contains(" - ");
            text.append(severalParts ? "(" + formula + ")" : formula);
        }
    }

}
