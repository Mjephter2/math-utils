package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.FormulaSum.Atom;
import io.github.mjephter2.mathutils.differential.FormulaSum.Call;
import io.github.mjephter2.mathutils.differential.FormulaSum.Group;
import io.github.mjephter2.mathutils.differential.FormulaSum.Product;
import io.github.mjephter2.mathutils.differential.FormulaSum.Symbol;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.parser.MathFunction;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A formula in x and y written as f(x)·g(y).
 *
 * @param inVariable f, which holds no y
 * @param inFunction g, which holds no x
 */
record Separation(FormulaSum inVariable, FormulaSum inFunction) {

    /** {@return the formula split into two factors, or empty when it cannot be} */
    static Optional<Separation> of(final FormulaSum formula, final String variable, final String function) {
        // Σ X_i·(Σ c_ij·Y_j) is a product when the sums in y are multiples of each other
        final Map<Product, FormulaSum> sums = new LinkedHashMap<>();
        for (final Map.Entry<Product, ExactNumber> term : formula.terms().entrySet()) {
            final Optional<List<Product>> parts = split(term.getKey(), variable, function);
            if (parts.isEmpty()) {
                return Optional.empty();
            }
            sums.merge(parts.get().get(0), FormulaSum.term(parts.get().get(1), term.getValue()), FormulaSum::plus);
        }
        final FormulaSum first = sums.values().iterator().next();
        final FormulaSum unit = first.times(ExactNumber.ONE.divide(first.terms().values().iterator().next()));
        FormulaSum inVariable = FormulaSum.ZERO;
        for (final Map.Entry<Product, FormulaSum> sum : sums.entrySet()) {
            final Optional<ExactNumber> ratio = Factors.ratio(sum.getValue(), unit);
            if (ratio.isEmpty()) {
                return Optional.empty();
            }
            inVariable = inVariable.plus(FormulaSum.term(sum.getKey(), ratio.get()));
        }
        return Optional.of(new Separation(inVariable, unit));
    }

    /** {@return the part of a product without y and the part with it, unless one of its factors holds both x and y} */
    private static Optional<List<Product>> split(final Product product, final String variable, final String function) {
        final Map<Atom, ExactNumber> inVariable = new LinkedHashMap<>();
        final Map<Atom, ExactNumber> inFunction = new LinkedHashMap<>();
        for (final Map.Entry<Atom, ExactNumber> factor : product.powers().entrySet()) {
            final FormulaSum atom = FormulaSum.atom(factor.getKey());
            if (atom.holds(variable) && atom.holds(function)) {
                return Optional.empty();
            }
            (atom.holds(function) ? inFunction : inVariable).put(factor.getKey(), factor.getValue());
        }
        FormulaSum variableExponent = FormulaSum.ZERO;
        FormulaSum functionExponent = FormulaSum.ZERO;
        for (final Map.Entry<Product, ExactNumber> term : product.exponent().terms().entrySet()) {
            final FormulaSum part = FormulaSum.term(term.getKey(), term.getValue());
            if (part.holds(variable) && part.holds(function)) {
                return Optional.empty();
            }
            if (part.holds(function)) {
                functionExponent = functionExponent.plus(part);
            } else {
                variableExponent = variableExponent.plus(part);
            }
        }
        return Optional.of(List.of(new Product(inVariable, variableExponent), new Product(inFunction, functionExponent)));
    }

    /**
     * {@return y' = f(x)·g(y), split, for an equation that is linear in y'} It is empty when the equation cannot be
     * written that way.
     * @param equation the left side minus the right side of the equation
     * @param derivative the symbol for y'
     * @param variable the name of the variable
     * @param function the name of the unknown function
     */
    static Optional<Separation> ofEquation(final FormulaSum equation, final String derivative, final String variable,
                                           final String function) {
        final Symbol symbol = new Symbol(derivative);
        FormulaSum coefficient = FormulaSum.ZERO;
        FormulaSum rest = FormulaSum.ZERO;
        for (final Map.Entry<Product, ExactNumber> term : equation.terms().entrySet()) {
            final ExactNumber power = term.getKey().power(symbol);
            final Product other = term.getKey().times(symbol, power.negate());
            final FormulaSum part = FormulaSum.term(other, term.getValue());
            if (part.holds(derivative) || power.signum() != 0 && !power.equals(ExactNumber.ONE)) {
                return Optional.empty();
            }
            if (power.signum() == 0) {
                rest = rest.minus(part);
            } else {
                coefficient = coefficient.plus(part);
            }
        }
        if (coefficient.isZero() || rest.isZero()) {
            return Optional.empty();
        }
        final Optional<Separation> above = of(rest, variable, function);
        final Optional<Separation> below = of(coefficient, variable, function);
        return above.isPresent() && below.isPresent() ? Optional.of(new Separation(
                NormalForm.shorter(above.get().inVariable.times(below.get().inVariable.inverse()), variable),
                NormalForm.shorter(above.get().inFunction.times(below.get().inFunction.inverse()), function)))
                : of(rest.times(coefficient.inverse()), variable, function);
    }

    /**
     * {@return the numbers y with g(y) = 0 that come from powers of y, polynomials in y and logarithms} Those of
     * sin(y) and cos(y), of which there is no end, are left out.
     */
    List<FormulaSum> zeros(final String function) {
        final List<FormulaSum> factors = this.inFunction.terms().size() > 1 ? Factors.of(this.inFunction)
                : List.of(this.inFunction);
        return factors.stream().flatMap(factor -> factor.terms().size() > 1 ? Stream.of(factor) : atoms(factor))
                .flatMap(factor -> factor.polynomial(function).stream()).flatMap(Separation::zeros)
                .map(FormulaSum::number).distinct().filter(value -> isZero(function, value)).toList();
    }

    /** {@return whether g is defined at a value and 0 there} */
    boolean isZero(final String function, final FormulaSum value) {
        try {
            return this.inFunction.at(function, value).isZero();
        } catch (ArithmeticException | UnsupportedOperationException e) {
            return false;
        }
    }

    /** {@return formulas that are 0 where a product is, from its powers above 0} */
    private static Stream<FormulaSum> atoms(final FormulaSum product) {
        return product.terms().keySet().iterator().next().powers().entrySet().stream()
                .filter(factor -> factor.getValue().signum() > 0).map(Map.Entry::getKey)
                .map(atom -> atom instanceof Group group ? group.sum()
                        : atom instanceof Call call && call.function() == MathFunction.LN
                        ? call.argument().minus(FormulaSum.ONE) : FormulaSum.atom(atom));
    }

    /** {@return the zeros of a polynomial of degree 1 or 2 that have an exact form} */
    private static Stream<ExactNumber> zeros(final List<ExactNumber> polynomial) {
        return polynomial.size() > 3 ? Stream.of()
                : CharacteristicRoots.of(polynomial).stream().filter(root -> root.value().isReal())
                .flatMap(root -> CharacteristicRoots.exact(root).stream()).map(ExactComplex::re);
    }
}
