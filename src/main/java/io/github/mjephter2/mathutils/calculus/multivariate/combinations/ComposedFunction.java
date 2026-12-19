package io.github.mjephter2.mathutils.calculus.multivariate.combinations;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * A function with some of its variables replaced by other functions, such as sin u with
 * u = x·y, which is sin(x·y). The outer function and the functions put in can be of any type,
 * including functions of one variable, so f(u, v) = u² + v with u = sin x and v = x·y is a
 * function of x and y. Variables of the outer function that are not replaced stay as they are.
 *
 * <p>{@link MultivariateFunctions#compose} builds these and skips the composition when nothing
 * is replaced or the outer function is a constant.
 *
 * <p>A composed function is immutable: every operation returns a new function.
 */
public final class ComposedFunction implements MultivariateFunction {

    /** The given name, or null to name the function after its parts, such as "f(g, y)". */
    private final String funcName;
    private final MultivariateFunction outer;
    private final SortedMap<Variable, MultivariateFunction> substitutions;
    private final Set<Variable> variables;

    /**
     * The outer function with each of the given variables replaced by its function, named after
     * its parts, such as "f(g, y)".
     * @param outer the outer function
     * @param substitutions the function that replaces each variable of the outer function
     * @throws NullPointerException when an argument, a variable or a function is null
     * @throws IllegalArgumentException when no variable of the outer function is replaced
     */
    public ComposedFunction(final MultivariateFunction outer,
                            final Map<Variable, ? extends MultivariateFunction> substitutions) {
        this(null, outer, substitutions);
    }

    /**
     * The outer function with each of the given variables replaced by its function. Variables
     * the outer function does not have are ignored.
     * @param funcName the name, or null to name it after its parts, such as "f(g, y)"
     * @param outer the outer function
     * @param substitutions the function that replaces each variable of the outer function
     * @throws NullPointerException when the outer function, the map, a variable or a function is
     * null
     * @throws IllegalArgumentException when the name is empty, or when no variable of the outer
     * function is replaced
     */
    public ComposedFunction(final String funcName, final MultivariateFunction outer,
                            final Map<Variable, ? extends MultivariateFunction> substitutions) {
        if (funcName != null && funcName.isEmpty()) {
            throw new IllegalArgumentException("A function's name cannot be empty");
        }
        Objects.requireNonNull(outer, "outer");
        Objects.requireNonNull(substitutions, "substitutions");
        final SortedMap<Variable, MultivariateFunction> kept = new TreeMap<>();
        substitutions.forEach((variable, function) -> {
            Objects.requireNonNull(variable, "variable");
            Objects.requireNonNull(function, "function");
            if (outer.getVariables().contains(variable)) {
                kept.put(variable, function);
            }
        });
        if (kept.isEmpty()) {
            throw new IllegalArgumentException("No variable of " + outer.getFuncName() + " is replaced");
        }
        final Set<Variable> all = new TreeSet<>();
        for (final Variable variable : outer.getVariables()) {
            final MultivariateFunction inner = kept.get(variable);
            if (inner == null) {
                all.add(variable);
            } else {
                all.addAll(inner.getVariables());
            }
        }
        this.funcName = funcName;
        this.outer = outer;
        this.substitutions = Collections.unmodifiableSortedMap(kept);
        this.variables = Collections.unmodifiableSet(all);
    }

    /** {@return the function whose variables are replaced, such as sin u in sin(x·y)} */
    public MultivariateFunction getOuter() {
        return this.outer;
    }

    /**
     * {@return the function that replaces each replaced variable of the outer function, by variable in
     * alphabetical order} The map cannot be changed.
     */
    public SortedMap<Variable, MultivariateFunction> getSubstitutions() {
        return this.substitutions;
    }

    /**
     * {@return the name given when the function was built, or else the outer function's name followed by
     * what goes in for each of its variables, in alphabetical order: f(g, y) for f(x, y) with x
     * replaced by g}
     */
    @Override
    public String getFuncName() {
        if (this.funcName != null) {
            return this.funcName;
        }
        final StringBuilder name = new StringBuilder(this.outer.getFuncName()).append('(');
        boolean first = true;
        for (final Variable variable : new TreeSet<>(this.outer.getVariables())) {
            if (!first) {
                name.append(", ");
            }
            final MultivariateFunction inner = this.substitutions.get(variable);
            name.append(inner == null ? variable.getName() : inner.getFuncName());
            first = false;
        }
        return name.append(')').toString();
    }

    /**
     * {@return the variables of the functions put in, and the outer function's variables that are not
     * replaced, in alphabetical order} The set cannot be changed.
     */
    @Override
    public Set<Variable> getVariables() {
        return this.variables;
    }

    /**
     * Evaluates each function put in, then the outer function at those values.
     * @throws IllegalArgumentException when one of the variables has no value
     */
    @Override
    public double evaluate(final Map<Variable, Double> values) {
        final Map<Variable, Double> outerValues = new HashMap<>();
        for (final Variable variable : this.outer.getVariables()) {
            final MultivariateFunction inner = this.substitutions.get(variable);
            final Double value = inner == null ? values.get(variable) : Double.valueOf(inner.evaluate(values));
            if (value == null) {
                throw new IllegalArgumentException("Missing a value for " + variable.getName());
            }
            outerValues.put(variable, value);
        }
        return this.outer.evaluate(outerValues);
    }

    /**
     * {@return the partial derivative, by the chain rule: for f with u replaced by g(x, y), the derivative
     * with respect to x is (∂f/∂u)(g) · ∂g/∂x, summed over every variable u of f} A variable of f
     * that is not replaced counts as replaced by itself. Parts that are 0 are left out, and the
     * derivative with respect to a variable this function does not have is the constant 0.
     */
    @Override
    public MultivariateFunction partialDerivative(final Variable variable) {
        if (!this.variables.contains(variable)) {
            return MultivariateFunctions.constant(0);
        }
        MultivariateFunction derivative = MultivariateFunctions.constant(0);
        for (final Variable u : new TreeSet<>(this.outer.getVariables())) {
            final MultivariateFunction inner = this.substitutions.get(u);
            final MultivariateFunction innerDerivative;
            if (inner != null) {
                innerDerivative = inner.partialDerivative(variable);
            } else {
                innerDerivative = MultivariateFunctions.constant(u.equals(variable) ? 1 : 0);
            }
            final MultivariateFunction outerDerivative =
                    MultivariateFunctions.compose(this.outer.partialDerivative(u), this.substitutions);
            derivative = MultivariateFunctions.sum(derivative,
                    MultivariateFunctions.product(outerDerivative, innerDerivative));
        }
        return derivative;
    }

    /**
     * Where the composition is defined, when every function put in only takes values where the
     * outer function is defined (so sin x put into √u is not handled, while x² + 1 is): for each
     * variable, the values it can take in every function put in, and in the outer function for
     * the outer variables that are not replaced.
     * @return the values each variable can take, by variable in alphabetical order; the map
     * cannot be changed
     * @throws UnsupportedOperationException when a function put in can take a value where the
     * outer function is not defined, or a domain or range needed is not known exactly
     */
    public Map<Variable, RealSet> getDomain() {
        final Map<Variable, RealSet> outerDomain = MultivariateFunctions.domain(this.outer);
        Map<Variable, RealSet> domain = new TreeMap<>();
        for (final Variable variable : this.outer.getVariables()) {
            final RealSet allowed = outerDomain.getOrDefault(variable, RealSet.all());
            final MultivariateFunction inner = this.substitutions.get(variable);
            if (inner == null) {
                domain = MultivariateFunctions.intersectDomains(domain, Map.of(variable, allowed));
            } else if (allowed.containsAll(inner.getRange())) {
                domain = MultivariateFunctions.intersectDomains(domain, MultivariateFunctions.domain(inner));
            } else {
                throw new UnsupportedOperationException("The domain of " + this + " is not known exactly: "
                        + inner.getFuncName() + " can take values where " + this.outer.getFuncName()
                        + " is not defined");
            }
        }
        return domain;
    }

    /**
     * {@return the values the function takes, when they are simple to find exactly:
     * <ul>
     *   <li>a composition without variables: its single value;</li>
     *   <li>a function of one variable with that variable replaced by g, when g takes every
     *   value where the outer function is defined: the outer function's range, so sin(x + y)
     *   gives [-1, 1];</li>
     *   <li>a polynomial of one variable with that variable replaced by g: the polynomial's
     *   values over the range of g, so (x + y)² gives [0, ∞).</li>
     * </ul>}
     * @throws UnsupportedOperationException for any other composition, or when a domain or range
     * needed is not known exactly
     */
    @Override
    public RealSet getRange() {
        if (this.variables.isEmpty()) {
            return RealSet.ofValues(this.evaluate(Map.of()));
        }
        if (this.outer instanceof UnivariateFunction univariate) {
            final RealSet innerValues = this.substitutions.values().iterator().next().getRange();
            if (innerValues.containsAll(univariate.getDomain())) {
                return univariate.getRange();
            }
            if (univariate instanceof PolynomialFunction polynomial) {
                RealSet values = RealSet.empty();
                for (final Range interval : innerValues.getIntervals()) {
                    values = values.union(polynomial.getRange(interval));
                }
                return values;
            }
        }
        throw new UnsupportedOperationException("The range of " + this + " is not known exactly");
    }

    /**
     * Simplifies the outer function and every function put in, and composes them again through
     * {@link MultivariateFunctions#compose}. A result that is still a composition keeps this
     * function's name. This function is not changed.
     */
    @Override
    public MultivariateFunction simplify() {
        final Map<Variable, MultivariateFunction> simplified = new TreeMap<>();
        this.substitutions.forEach((variable, function) -> simplified.put(variable, function.simplify()));
        final MultivariateFunction result = MultivariateFunctions.compose(this.outer.simplify(), simplified);
        if (result instanceof ComposedFunction composed) {
            return new ComposedFunction(this.funcName, composed.outer, composed.substitutions);
        }
        return result;
    }

    /**
     * {@return whether the other object is a composition of an equal outer function with equal functions
     * put in for the same variables; names are not compared}
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof ComposedFunction composed
                && this.outer.equals(composed.outer)
                && this.substitutions.equals(composed.substitutions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.outer, this.substitutions);
    }

    /**
     * {@return the name, variables and formula, such as "h(x, y) = sin(u) where u = x^1.0 * y^1.0"}
     */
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
        return text.append(") = ").append(this.formula()).toString();
    }

    /** {@return the formula without the name, such as "sin(u) where u = x^1.0 * y^1.0"} */
    public String formula() {
        final StringBuilder text = new StringBuilder(MultivariateFunctions.formula(this.outer)).append(" where ");
        boolean first = true;
        for (final Map.Entry<Variable, MultivariateFunction> entry : this.substitutions.entrySet()) {
            if (!first) {
                text.append(", ");
            }
            final String inner = MultivariateFunctions.formula(entry.getValue());
            final boolean nested = entry.getValue() instanceof ComposedFunction;
            text.append(entry.getKey().getName()).append(" = ").append(nested ? "(" + inner + ")" : inner);
            first = false;
        }
        return text.toString();
    }
}
