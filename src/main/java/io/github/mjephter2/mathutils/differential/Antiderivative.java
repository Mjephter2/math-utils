package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.FormulaSum.Atom;
import io.github.mjephter2.mathutils.differential.FormulaSum.Call;
import io.github.mjephter2.mathutils.differential.FormulaSum.Group;
import io.github.mjephter2.mathutils.differential.FormulaSum.Product;
import io.github.mjephter2.mathutils.differential.FormulaSum.Symbol;
import io.github.mjephter2.mathutils.parser.MathFunction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Finds antiderivatives of a {@link FormulaSum}. It collects functions whose derivatives hold the products of the
 * formula, then the products those derivatives bring along, and so on, and looks for a combination of them whose
 * derivative is the formula. The numbers of that combination come from linear equations, solved exactly, so an
 * answer is never an approximation.
 */
final class Antiderivative {

    /** How often the products that the last derivatives brought along are looked at. */
    private static final int MAX_ROUNDS = 14;

    /** The most functions that are tried together. */
    private static final int MAX_CANDIDATES = 120;

    private static final ExactNumber MINUS_ONE = ExactNumber.of(-1);

    /** A function to try, and the terms of its derivative. */
    private record Candidate(FormulaSum function, Map<Product, ExactNumber> derivative) {
    }

    private final Symbol variable;
    private final FormulaSum formula;
    private final Set<FormulaSum> tried = new LinkedHashSet<>();
    private final List<Candidate> candidates = new ArrayList<>();
    private final Set<Product> seen = new LinkedHashSet<>();
    private final Deque<Product> open = new ArrayDeque<>();

    private Antiderivative(final FormulaSum formula, final String variable) {
        this.variable = new Symbol(variable);
        this.formula = formula;
    }

    /**
     * {@return a function with the given derivative, without a constant term, or empty when none is found} Logarithms
     * are of absolute values, unless the formula itself is only defined where these are not needed.
     * @param formula the derivative
     * @param variable the name of the variable
     */
    static Optional<FormulaSum> of(final FormulaSum formula, final String variable) {
        try {
            final Optional<FormulaSum> found = new Antiderivative(formula, variable).find();
            return found.isPresent() ? found
                    : Angles.ofOneAngle(formula).flatMap(other -> new Antiderivative(other, variable).find());
        } catch (ArithmeticException | UnsupportedOperationException e) {
            // two different square roots meet, or a formula gets too long
            return Optional.empty();
        }
    }

    /**
     * {@return a function with the given derivative, for solving an equation}
     * @throws UnsupportedOperationException when none is found
     */
    static FormulaSum required(final FormulaSum formula, final String variable, final DifferentialEquation equation) {
        return of(formula, variable).orElseThrow(() -> new UnsupportedOperationException("Solving this equation needs the "
                + "integral of " + formula + ", for which no formula was found: " + equation));
    }

    private Optional<FormulaSum> find() {
        if (this.formula.isZero()) {
            return Optional.of(FormulaSum.ZERO);
        }
        final Map<Product, ExactNumber> target = NormalForm.of(this.formula, this.variable);
        target.keySet().forEach(this::look);
        for (int round = 0; round < MAX_ROUNDS; round++) {
            for (int i = this.open.size(); i > 0; i--) {
                suggest(this.open.remove());
            }
            final Optional<FormulaSum> found = combine(target);
            if (found.isPresent() || this.candidates.size() >= MAX_CANDIDATES) {
                return found;
            }
        }
        return Optional.empty();
    }

    private void look(final Product product) {
        if (this.seen.add(product)) {
            this.open.add(product);
        }
    }

    /** Tries functions whose derivatives may hold a product. */
    private void suggest(final Product product) {
        final FormulaSum whole = FormulaSum.term(product, ExactNumber.ONE);
        final FormulaSum rate = product.exponent().derivative(this.variable.name());
        // e^u·g comes from e^u·g/u'
        rate.terms().keySet().forEach(part -> attempt(whole.times(FormulaSum.term(part, ExactNumber.ONE).inverse())));
        for (final Map.Entry<Atom, ExactNumber> factor : product.powers().entrySet()) {
            suggest(product, factor.getKey(), factor.getValue());
        }
        attempt(whole.times(FormulaSum.atom(this.variable)));
    }

    private void suggest(final Product product, final Atom atom, final ExactNumber power) {
        final FormulaSum whole = FormulaSum.term(product, ExactNumber.ONE);
        final FormulaSum base = atom instanceof Group group ? group.sum() : FormulaSum.atom(atom);
        if (!base.holds(this.variable.name())) {
            return;
        }
        if (atom instanceof Call call && (call.function() == MathFunction.SIN || call.function() == MathFunction.COS)) {
            final FormulaSum sine = call.argument().call(MathFunction.SIN);
            final FormulaSum cosine = call.argument().call(MathFunction.COS);
            attempt(call.function() == MathFunction.SIN ? whole.times(cosine).times(sine.inverse())
                    : whole.times(sine).times(cosine.inverse()));
            if (power.signum() < 0) {
                attempt(whole.times(sine).times(cosine));
                // the derivative of ln|sec(u) + tan(u)| is u'/cos(u), and that of ln|csc(u) + cot(u)| is -u'/sin(u)
                final boolean isSine = call.function() == MathFunction.SIN;
                attempt(logarithm(FormulaSum.ONE.plus(isSine ? cosine : sine)).minus(logarithm(base)),
                        call.argument().derivative(this.variable.name()).times(base.inverse())
                                .times(ExactNumber.of(isSine ? -1 : 1)));
            }
        } else {
            base.derivative(this.variable.name()).terms().keySet().forEach(part -> {
                // u^k·u' comes from u^(k + 1)
                final FormulaSum raised = whole.raised(atom, ExactNumber.ONE)
                        .times(FormulaSum.term(part, ExactNumber.ONE).inverse());
                attempt(raised);
                if (power.equals(MINUS_ONE) || power.signum() < 0 && !(atom instanceof Symbol)) {
                    attempt(raised.times(logarithm(base)));
                }
            });
        }
        if (power.equals(MINUS_ONE)) {
            attempt(logarithm(base));
            base.polynomial(this.variable.name()).filter(coefficients -> coefficients.size() == 3)
                    .ifPresent(this::suggestQuadratic);
        }
    }

    /** Tries the antiderivative of 1/(ax² + bx + c). */
    private void suggestQuadratic(final List<ExactNumber> coefficients) {
        final ExactNumber a = coefficients.get(2);
        final ExactNumber b = coefficients.get(1);
        final ExactNumber discriminant = b.multiply(b).subtract(ExactNumber.of(4).multiply(a).multiply(coefficients.get(0)));
        final Optional<ExactNumber> root = (discriminant.signum() < 0 ? discriminant.negate() : discriminant).sqrt();
        if (root.isEmpty() || discriminant.signum() == 0) {
            return;
        }
        final FormulaSum slope = FormulaSum.polynomial(List.of(b, a.add(a)), this.variable.name());
        final FormulaSum derivative = FormulaSum.polynomial(coefficients, this.variable.name()).inverse();
        if (discriminant.signum() < 0) {
            attempt(slope.times(ExactNumber.ONE.divide(root.get())).call(MathFunction.ARCTAN),
                    derivative.times(root.get()).times(ExactNumber.fraction(1, 2)));
        } else {
            final ExactNumber twice = a.add(a);
            final FormulaSum middle = slope.times(ExactNumber.ONE.divide(twice));
            final FormulaSum distance = FormulaSum.number(root.get().divide(twice));
            attempt(logarithm(middle.minus(distance)).minus(logarithm(middle.plus(distance))), derivative.times(root.get()));
        }
    }

    /** {@return ln|u|, or ln(u) where u is above 0 or the formula is only defined where it is} */
    private FormulaSum logarithm(final FormulaSum u) {
        return (Signs.isPositive(u) || Signs.needsPositive(this.formula, u) ? u : u.call(MathFunction.ABS))
                .call(MathFunction.LN);
    }

    private void attempt(final FormulaSum function) {
        attempt(function, null);
    }

    /** Adds a function to those that are tried, with its derivative if that is known. */
    private void attempt(final FormulaSum function, final FormulaSum known) {
        if (this.candidates.size() < MAX_CANDIDATES && !this.tried.contains(function)
                && function.holds(this.variable.name())) {
            this.tried.add(function);
            final Map<Product, ExactNumber> derivative = NormalForm.of(known == null
                    ? function.derivative(this.variable.name()) : known, this.variable);
            this.candidates.add(new Candidate(function, derivative));
            derivative.keySet().forEach(this::look);
        }
    }

    /** {@return the combination of the functions tried so far whose derivative is the target, if there is one} */
    private Optional<FormulaSum> combine(final Map<Product, ExactNumber> target) {
        // Each row is a combination of functions, with the terms of its derivative. The rows are kept so that every
        // pivot appears in no later row, and the target is then reduced by them.
        final Map<Product, Row> pivots = new LinkedHashMap<>();
        for (int i = 0; i < this.candidates.size(); i++) {
            final Row row = new Row(new HashMap<>(this.candidates.get(i).derivative()), new HashMap<>());
            row.numbers().put(i, ExactNumber.ONE);
            reduce(row, pivots);
            if (!row.terms().isEmpty()) {
                final Product pivot = target.keySet().stream().filter(row.terms()::containsKey).findFirst()
                        .orElseGet(() -> row.terms().keySet().iterator().next());
                pivots.put(pivot, row);
            }
        }
        final Row rest = new Row(new HashMap<>(target), new HashMap<>());
        reduce(rest, pivots);
        if (!rest.terms().isEmpty()) {
            return Optional.empty();
        }
        FormulaSum sum = FormulaSum.ZERO;
        for (int i = 0; i < this.candidates.size(); i++) {
            final ExactNumber number = rest.numbers().get(i);
            if (number != null) {
                sum = sum.plus(this.candidates.get(i).function().times(number.negate()));
            }
        }
        return Optional.of(withoutConstant(NormalForm.shorter(withoutConstant(sum), this.variable.name())));
    }

    private static FormulaSum withoutConstant(final FormulaSum sum) {
        return sum.minus(FormulaSum.term(Product.EMPTY, sum.terms().getOrDefault(Product.EMPTY, ExactNumber.ZERO)));
    }

    /**
     * The terms of a derivative, and the numbers of the functions that it is made from.
     */
    private record Row(Map<Product, ExactNumber> terms, Map<Integer, ExactNumber> numbers) {
    }

    /** Takes multiples of the pivot rows from a row, in order, until none of the pivots is left in it. */
    private static void reduce(final Row row, final Map<Product, Row> pivots) {
        pivots.forEach((pivot, other) -> {
            final ExactNumber value = row.terms().get(pivot);
            if (value != null) {
                final ExactNumber factor = value.divide(other.terms().get(pivot)).negate();
                other.terms().forEach((product, number) -> add(row.terms(), product, number.multiply(factor)));
                other.numbers().forEach((index, number) -> add(row.numbers(), index, number.multiply(factor)));
            }
        });
    }

    private static <K> void add(final Map<K, ExactNumber> numbers, final K key, final ExactNumber value) {
        final ExactNumber sum = numbers.getOrDefault(key, ExactNumber.ZERO).add(value);
        if (sum.signum() == 0) {
            numbers.remove(key);
        } else {
            numbers.put(key, sum);
        }
    }
}
