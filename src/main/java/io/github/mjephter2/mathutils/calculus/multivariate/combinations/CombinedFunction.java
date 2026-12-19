package io.github.mjephter2.mathutils.calculus.multivariate.combinations;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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

        /** {@return the symbol written between the two functions, such as "+"} */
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
     * @param operation the operation that joins the two functions
     * @param left the left operand
     * @param right the right operand
     * @throws NullPointerException when an argument is null
     */
    public CombinedFunction(final Operation operation, final MultivariateFunction left,
                            final MultivariateFunction right) {
        this(null, operation, left, right);
    }

    /**
     * The function left (operation) right, such as f + g, with the given name.
     * @param funcName the name, or null to name it after its two parts, such as "(f + g)"
     * @param operation the operation that joins the two functions
     * @param left the left operand
     * @param right the right operand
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

    /** {@return how the two functions are combined} */
    public Operation getOperation() {
        return this.operation;
    }

    /** {@return the function on the left of the operation, such as f in f + g} */
    public MultivariateFunction getLeft() {
        return this.left;
    }

    /** {@return the function on the right of the operation, such as g in f + g} */
    public MultivariateFunction getRight() {
        return this.right;
    }

    /**
     * {@return the name given when the function was built, or else one made from the two parts' names,
     * such as "(f + g)"}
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

    /**
     * Appends "(left op right)". Long chains such as ((f + g) + h) + ... nest on the left, so the
     * left side is walked in a loop rather than by recursion, which keeps deep chains from
     * overflowing the stack.
     */
    private void appendName(final StringBuilder name) {
        final List<CombinedFunction> spine = this.leftSpine(true);
        name.append("(".repeat(spine.size()));
        appendNameOf(spine.get(spine.size() - 1).left, name);
        for (int i = spine.size() - 1; i >= 0; i--) {
            final CombinedFunction combined = spine.get(i);
            name.append(' ').append(combined.operation.getSymbol()).append(' ');
            appendNameOf(combined.right, name);
            name.append(')');
        }
    }

    /**
     * {@return this function and the combinations down its left side, outermost first: f, then its left
     * side when that is a combination, and so on}
     * @param unnamedOnly whether to stop at a combination that has a name of its own
     */
    private List<CombinedFunction> leftSpine(final boolean unnamedOnly) {
        final List<CombinedFunction> spine = new ArrayList<>();
        CombinedFunction current = this;
        spine.add(current);
        while (current.left instanceof CombinedFunction next && !(unnamedOnly && next.funcName != null)) {
            current = next;
            spine.add(current);
        }
        return spine;
    }

    private static void appendNameOf(final MultivariateFunction function, final StringBuilder name) {
        if (function instanceof CombinedFunction combined && combined.funcName == null) {
            combined.appendName(name);
        } else {
            name.append(function.getFuncName());
        }
    }

    /** {@return every variable of either function, in alphabetical order} The set cannot be changed. */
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
        if (!(this.left instanceof CombinedFunction)) {
            return this.apply(this.left.evaluate(values), this.right.evaluate(values));
        }
        // a chain nested on the left is evaluated in a loop, so deep chains do not overflow the stack
        final List<CombinedFunction> spine = this.leftSpine(false);
        double value = spine.get(spine.size() - 1).left.evaluate(values);
        for (int i = spine.size() - 1; i >= 0; i--) {
            final CombinedFunction combined = spine.get(i);
            value = combined.apply(value, combined.right.evaluate(values));
        }
        return value;
    }

    private double apply(final double l, final double r) {
        return switch (this.operation) {
            case ADD -> l + r;
            case SUBTRACT -> l - r;
            case MULTIPLY -> l * r;
            case DIVIDE -> l / r;
        };
    }

    /**
     * {@return the partial derivative, by the sum, product and quotient rules:
     * (f ± g)' = f' ± g', (f * g)' = f' * g + f * g' and (f / g)' = (f' * g - f * g') / g²}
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
     * Where both functions are defined: for each variable, the values it can take in both. For a
     * quotient the divisor must also never be 0, which is known exactly when 0 is outside the
     * divisor's range.
     * @return the values each variable can take, by variable in alphabetical order; the map
     * cannot be changed
     * @throws UnsupportedOperationException when the domain of either function is not known
     * exactly, or the divisor of a quotient can be 0 (or its range is not known exactly)
     */
    public Map<Variable, RealSet> getDomain() {
        if (this.operation == Operation.DIVIDE && this.right.getRange().contains(0.0)) {
            throw new UnsupportedOperationException("The domain of " + this + " is not known exactly: "
                    + this.right.getFuncName() + " can be 0");
        }
        return MultivariateFunctions.intersectDomains(
                MultivariateFunctions.domain(this.left), MultivariateFunctions.domain(this.right));
    }

    /**
     * {@return the values the function takes, when they are simple to find exactly:
     * <ul>
     *   <li>a combination of two constants: its single value;</li>
     *   <li>a function f and a constant c: the values of f shifted (f + c, f - c, c + f, c - f)
     *   or scaled (c · f, f · c, f / c), so sin x + 1 gives [0, 2];</li>
     *   <li>the sum or difference of two functions with no variable in common, such as
     *   x² + sin y: every sum (or difference) of a value of one and a value of the other, so
     *   x² + sin y gives [-1, ∞).</li>
     * </ul>}
     * @throws UnsupportedOperationException for any other combination, such as x · sin x or
     * x / y, or when the range of one of the two functions is not known exactly
     * @throws ArithmeticException when the range's bounds are too large for a double
     */
    @Override
    public RealSet getRange() {
        if (this.variables.isEmpty()) {
            return RealSet.ofValues(this.evaluate(Map.of()));
        }
        if (this.right.getVariables().isEmpty()) {
            final double c = this.right.evaluate(Map.of());
            final RealSet values = this.left.getRange();
            return switch (this.operation) {
                case ADD -> RealSetArithmetic.shift(values, c);
                case SUBTRACT -> RealSetArithmetic.shift(values, -c);
                case MULTIPLY -> RealSetArithmetic.scale(values, c);
                case DIVIDE -> RealSetArithmetic.divide(values, c);
            };
        }
        if (this.left.getVariables().isEmpty() && this.operation != Operation.DIVIDE) {
            final double c = this.left.evaluate(Map.of());
            final RealSet values = this.right.getRange();
            return switch (this.operation) {
                case ADD -> RealSetArithmetic.shift(values, c);
                case SUBTRACT -> RealSetArithmetic.shift(RealSetArithmetic.scale(values, -1), c);
                default -> RealSetArithmetic.scale(values, c);
            };
        }
        final boolean independent = this.left.getVariables().stream()
                .noneMatch(this.right.getVariables()::contains);
        if (independent && this.operation == Operation.ADD) {
            return RealSetArithmetic.sum(this.left.getRange(), this.right.getRange());
        }
        if (independent && this.operation == Operation.SUBTRACT) {
            return RealSetArithmetic.sum(this.left.getRange(), RealSetArithmetic.scale(this.right.getRange(), -1));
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
     * {@return whether the other object is a combination with the same operation and equal functions on
     * each side; names are not compared}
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

    /** {@return the name, variables and formula, such as "h(x, y) = x * y + sin(x)"} */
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

    /** {@return the formula without the name, such as "x * y + sin(x)"} */
    public String formula() {
        final StringBuilder text = new StringBuilder();
        this.appendBody(text, false);
        return text.toString();
    }

    /** Appends "left op right", in parentheses when asked; the left side is walked in a loop. */
    private void appendBody(final StringBuilder text, final boolean parenthesize) {
        final List<CombinedFunction> spine = this.leftSpine(false);
        text.append("(".repeat(spine.size() - (parenthesize ? 0 : 1)));
        appendBodyOf(spine.get(spine.size() - 1).left, text);
        for (int i = spine.size() - 1; i >= 0; i--) {
            final CombinedFunction combined = spine.get(i);
            text.append(' ').append(combined.operation.getSymbol()).append(' ');
            appendBodyOf(combined.right, text);
            if (i > 0 || parenthesize) {
                text.append(')');
            }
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
