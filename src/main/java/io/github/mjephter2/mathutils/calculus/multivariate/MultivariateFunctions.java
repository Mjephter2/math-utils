package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction.Operation;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.ComposedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Builds functions of any number of variables from other functions: sums, differences, products
 * and quotients, such as x*y + sin x, and compositions, such as sin(x*y). The functions combined
 * can be of any type, including functions of one variable.
 *
 * <p>Constants are folded as the function is built, so the result stays small:
 * <ul>
 *   <li>two constants give their sum, difference, product or quotient as a constant;</li>
 *   <li>0 + f, f + 0 and f - 0 give f, and 0 - f gives -1 * f;</li>
 *   <li>0 * f and f * 0 give 0, and 1 * f, f * 1 and f / 1 give f.</li>
 * </ul>
 * Here 0 is a constant 0 or a polynomial whose every coefficient is 0. Every other combination is
 * a {@link CombinedFunction}, and every composition a {@link ComposedFunction}.
 */
public final class MultivariateFunctions {

    private MultivariateFunctions() {
    }

    /**
     * {@return the constant function with the given value, named after the value, such as "2" or "0.5"}
     * @param value the value of the constant
     * @throws IllegalArgumentException when the value is NaN (not a number) or infinite
     */
    public static MultivariateFunction constant(final double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("A constant must be a finite number, not " + value);
        }
        return ConstantFunction.builder()
                .funcName(format(value))
                .value(value + 0.0)
                .build();
    }

    /**
     * {@return the function whose value is the given variable's, such as x: a polynomial named after the
     * variable, with the single term x}
     * @param variable the variable
     * @throws NullPointerException when the variable is null
     */
    public static MultivariateFunction variable(final Variable variable) {
        Objects.requireNonNull(variable, "variable");
        return new MultivariatePolynomial(variable.getName(), List.of(variable),
                List.of(new MultivariatePolynomialTerm(Map.of(variable, 1.0), 1.0)));
    }

    /**
     * {@return the outer function with each of the given variables replaced by its function, such as
     * sin u with u = x*y, which is sin(x*y)} Variables the outer function does not have are
     * ignored. When the outer function is a constant, or none of its variables is replaced, the
     * outer function itself is returned.
     * @param outer the outer function
     * @param substitutions the function that replaces each variable of the outer function
     * @throws NullPointerException when an argument, a variable or a function is null
     */
    public static MultivariateFunction compose(final MultivariateFunction outer,
                                               final Map<Variable, ? extends MultivariateFunction> substitutions) {
        Objects.requireNonNull(outer, "outer");
        Objects.requireNonNull(substitutions, "substitutions");
        boolean replacesAVariable = false;
        for (final Map.Entry<Variable, ? extends MultivariateFunction> entry : substitutions.entrySet()) {
            Objects.requireNonNull(entry.getKey(), "variable");
            Objects.requireNonNull(entry.getValue(), "function");
            replacesAVariable |= outer.getVariables().contains(entry.getKey());
        }
        return replacesAVariable ? new ComposedFunction(outer, substitutions) : outer;
    }

    /**
     * {@return the outer function with its one variable replaced by the inner function, such as sin u
     * with u = x*y, which is sin(x*y)} A constant outer function is returned as it is.
     * @param outer the outer function
     * @param inner the function that replaces the outer function's only variable
     * @throws NullPointerException when an argument is null
     * @throws IllegalArgumentException when the outer function has more than one variable
     */
    public static MultivariateFunction compose(final MultivariateFunction outer, final MultivariateFunction inner) {
        Objects.requireNonNull(outer, "outer");
        Objects.requireNonNull(inner, "inner");
        if (outer.getVariables().size() > 1) {
            throw new IllegalArgumentException(outer.getFuncName() + " has more than one variable; "
                    + "say which to replace with compose(outer, substitutions)");
        }
        if (outer.getVariables().isEmpty()) {
            return outer;
        }
        return new ComposedFunction(outer, Map.of(outer.getVariables().iterator().next(), inner));
    }

    /**
     * {@return f + g, with constants folded (see the class description)}
     * @param f the first function
     * @param g the second function
     */
    public static MultivariateFunction sum(final MultivariateFunction f, final MultivariateFunction g) {
        return combine(Operation.ADD, f, g);
    }

    /**
     * {@return f - g, with constants folded (see the class description)}
     * @param f the function to subtract from
     * @param g the function to subtract
     */
    public static MultivariateFunction difference(final MultivariateFunction f, final MultivariateFunction g) {
        return combine(Operation.SUBTRACT, f, g);
    }

    /**
     * {@return f * g, with constants folded (see the class description)}
     * @param f the first function
     * @param g the second function
     */
    public static MultivariateFunction product(final MultivariateFunction f, final MultivariateFunction g) {
        return combine(Operation.MULTIPLY, f, g);
    }

    /**
     * {@return f / g, with constants folded (see the class description)}
     * @param f the numerator
     * @param g the denominator
     * @throws ArithmeticException when g is the constant 0 or a polynomial whose every
     * coefficient is 0
     */
    public static MultivariateFunction quotient(final MultivariateFunction f, final MultivariateFunction g) {
        return combine(Operation.DIVIDE, f, g);
    }

    /**
     * {@return f (operation) g, with constants folded (see the class description)}
     * @param operation the operation to apply
     * @param f the left operand
     * @param g the right operand
     * @throws NullPointerException when an argument is null
     * @throws ArithmeticException when dividing by the constant 0 or by a polynomial whose every
     * coefficient is 0
     * @throws IllegalArgumentException when two constants give a result that is not finite, such
     * as an overflow
     */
    public static MultivariateFunction combine(final Operation operation, final MultivariateFunction f,
                                               final MultivariateFunction g) {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(f, "f");
        Objects.requireNonNull(g, "g");
        if (operation == Operation.DIVIDE && isZero(g)) {
            throw new ArithmeticException("Division by the zero function " + g.getFuncName());
        }
        if (isConstant(f) && isConstant(g)) {
            return constant(new CombinedFunction(operation, f, g).evaluate(Map.of()));
        }
        switch (operation) {
            case ADD:
                if (isZero(f)) {
                    return g;
                }
                if (isZero(g)) {
                    return f;
                }
                break;
            case SUBTRACT:
                if (isZero(g)) {
                    return f;
                }
                if (isZero(f)) {
                    return new CombinedFunction(Operation.MULTIPLY, constant(-1), g);
                }
                break;
            case MULTIPLY:
                if (isZero(f) || isZero(g)) {
                    return constant(0);
                }
                if (isOne(f)) {
                    return g;
                }
                if (isOne(g)) {
                    return f;
                }
                break;
            default:
                if (isOne(g)) {
                    return f;
                }
                break;
        }
        return new CombinedFunction(operation, f, g);
    }

    /**
     * {@return the formula of a function without its name, such as "x * y + sin(x)": a constant's value,
     * a polynomial's terms, the body of a function of one variable, the outer formula and what
     * replaces each variable for a composition ("sin(u) where u = x^1.0 * y^1.0"), or the name
     * and variables ("g(x, y)") of any other function}
     * @param function the function
     */
    public static String formula(final MultivariateFunction function) {
        if (isConstant(function)) {
            return format(function.evaluate(Map.of()));
        }
        if (function instanceof CombinedFunction combined) {
            return combined.formula();
        }
        if (function instanceof ComposedFunction composed) {
            return composed.formula();
        }
        if (function instanceof UnivariateFunction univariate) {
            return univariate.formula();
        }
        if (function instanceof MultivariatePolynomial polynomial) {
            final String text = polynomial.toString();
            return text.substring(text.indexOf(" = ") + 3);
        }
        return function.getFuncName() + function.getVariables().stream()
                .map(Variable::getName)
                .sorted()
                .collect(StringUtils.joining(", ", "(", ")"));
    }

    /**
     * {@return the values each variable of the function can take, by variable in alphabetical order: the
     * domain of a function of one variable under its variable's name, a multivariate polynomial's
     * domain, the domain of a combination or composition, and nothing for a constant} The map
     * cannot be changed.
     * @param function the function
     * @throws UnsupportedOperationException when the domain is not known exactly, or the function
     * is of a type whose domain is not known
     */
    public static Map<Variable, RealSet> domain(final MultivariateFunction function) {
        Objects.requireNonNull(function, "function");
        if (isConstant(function)) {
            return Collections.emptySortedMap();
        }
        final Map<Variable, RealSet> domain;
        if (function instanceof UnivariateFunction univariate) {
            domain = Map.of(new Variable(univariate.getVarName()), univariate.getDomain());
        } else if (function instanceof MultivariatePolynomial polynomial) {
            domain = polynomial.getDomain();
        } else if (function instanceof CombinedFunction combined) {
            domain = combined.getDomain();
        } else if (function instanceof ComposedFunction composed) {
            domain = composed.getDomain();
        } else {
            throw new UnsupportedOperationException("The domain of " + function.getFuncName() + " is not known");
        }
        return intersectDomains(Map.of(), domain);
    }

    /**
     * {@return the values each variable can take in both domains: for a variable in both, the values in
     * both sets; for a variable in one, its values there} The map cannot be changed.
     * @param first the first domain
     * @param second the second domain
     */
    public static Map<Variable, RealSet> intersectDomains(final Map<Variable, RealSet> first,
                                                          final Map<Variable, RealSet> second) {
        final SortedMap<Variable, RealSet> domain = new TreeMap<>(first);
        second.forEach((variable, values) -> domain.merge(variable, values, RealSet::intersection));
        return Collections.unmodifiableSortedMap(domain);
    }

    private static boolean isConstant(final MultivariateFunction function) {
        return function.getVariables().isEmpty();
    }

    private static boolean isZero(final MultivariateFunction function) {
        if (isConstant(function)) {
            return function.evaluate(Map.of()) == 0.0;
        }
        return function instanceof MultivariatePolynomial polynomial
                && polynomial.getTerms().stream().allMatch(term -> term.getCoefficient() == 0.0);
    }

    private static boolean isOne(final MultivariateFunction function) {
        return isConstant(function) && function.evaluate(Map.of()) == 1.0;
    }

    /** {@return a whole number without ".0" ("2"), any other number as Java writes it ("0.5")} */
    private static String format(final double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1e15) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }
}
