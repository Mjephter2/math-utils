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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Rewrites a {@link FormulaSum} so that formulas that are equal, such as x/(x + 1) and 1 - 1/(x + 1), or sin(x)² and
 * 1 - cos(x)², have the same terms. It divides out what can be divided, splits products of denominators into partial
 * fractions, and uses sin² + cos² = 1.
 */
final class NormalForm {

    private static final int MAX_STEPS = 3000;

    private static final ExactNumber ONE = ExactNumber.ONE;
    private static final ExactNumber MINUS_ONE = ExactNumber.of(-1);

    private NormalForm() {
    }

    /** {@return the formula or its normal form, whichever has the shorter text} */
    static FormulaSum shorter(final FormulaSum sum, final String variable) {
        final FormulaSum normal = FormulaSum.ofTerms(of(sum, new Symbol(variable)));
        return normal.toString().length() < sum.toString().length() ? normal : sum;
    }

    /** {@return the terms of the normal form} */
    static Map<Product, ExactNumber> of(final FormulaSum sum, final Symbol variable) {
        final Map<Product, ExactNumber> done = new LinkedHashMap<>();
        final Deque<Map.Entry<Product, ExactNumber>> open = new ArrayDeque<>(sum.terms().entrySet());
        for (int steps = 0; !open.isEmpty(); steps++) {
            if (steps > MAX_STEPS) {
                throw new UnsupportedOperationException("The formula gets too long");
            }
            final Map.Entry<Product, ExactNumber> term = open.remove();
            final Optional<FormulaSum> rewritten = rewrite(term.getKey(), variable);
            if (rewritten.isPresent()) {
                open.addAll(rewritten.get().times(term.getValue()).terms().entrySet());
            } else {
                FormulaSum.addTo(done, term.getKey(), term.getValue());
            }
        }
        return done;
    }

    private static Optional<FormulaSum> rewrite(final Product product, final Symbol variable) {
        final List<Atom> denominators = new ArrayList<>();
        for (final Map.Entry<Atom, ExactNumber> factor : product.powers().entrySet()) {
            final ExactNumber power = factor.getValue();
            if (factor.getKey() instanceof Group group) {
                if (power.signum() > 0) {
                    // √u is written as u/√u
                    return Optional.of(times(product.times(group, MINUS_ONE), group.sum()));
                }
                if (isDenominator(power)) {
                    final Optional<FormulaSum> divided = divide(product, group);
                    if (divided.isPresent()) {
                        return divided;
                    }
                }
            }
            if (factor.getKey() instanceof Call call) {
                final Optional<FormulaSum> wave = wave(product, call, power);
                if (wave.isPresent()) {
                    return wave;
                }
            }
            if (isDenominator(power) && polynomial(factor.getKey(), variable).isPresent()) {
                denominators.add(factor.getKey());
            }
        }
        return split(product, denominators, variable);
    }

    /** {@return whether a power stands for a denominator, and not just for one under a root} */
    private static boolean isDenominator(final ExactNumber power) {
        return power.doubleValue() <= -1;
    }

    private static FormulaSum times(final Product product, final FormulaSum sum) {
        return FormulaSum.term(product, ONE).times(sum);
    }

    /** {@return the product with sin² written as 1 - cos², where that brings it closer to the normal form} */
    private static Optional<FormulaSum> wave(final Product product, final Call call, final ExactNumber power) {
        final boolean isSine = call.function() == MathFunction.SIN;
        if (!isSine && call.function() != MathFunction.COS) {
            return Optional.empty();
        }
        final Call other = new Call(isSine ? MathFunction.COS : MathFunction.SIN, call.argument());
        final ExactNumber otherPower = product.power(other);
        final ExactNumber two = ExactNumber.of(2);
        if (power.doubleValue() >= 2 && (isSine || otherPower.signum() < 0)) {
            final Product lowered = product.times(call, two.negate());
            return Optional.of(FormulaSum.term(lowered, ONE).plus(FormulaSum.term(lowered.times(other, two), MINUS_ONE)));
        }
        if (isSine && power.signum() < 0 && otherPower.signum() < 0) {
            // 1/(sin·cos) = (sin² + cos²)/(sin·cos)
            return Optional.of(FormulaSum.term(product.times(call, two), ONE)
                    .plus(FormulaSum.term(product.times(other, two), ONE)));
        }
        return Optional.empty();
    }

    /** {@return the product with one factor L/u written as 1 - (u - L)/u, where L is the leading term of u} */
    private static Optional<FormulaSum> divide(final Product product, final Group group) {
        final Product leading = Factors.leading(group.sum());
        for (final Map.Entry<Atom, ExactNumber> factor : leading.powers().entrySet()) {
            if (factor.getValue().doubleValue() > product.power(factor.getKey()).doubleValue()) {
                return Optional.empty();
            }
        }
        if (!leading.exponent().isZero() && (product.exponent().isZero()
                || Factors.ratio(product.exponent(), leading.exponent()).filter(ratio -> ratio.doubleValue() >= 1).isEmpty())) {
            return Optional.empty();
        }
        final ExactNumber number = group.sum().terms().get(leading);
        final FormulaSum quotient = times(product, FormulaSum.term(leading, number).inverse());
        final FormulaSum rest = group.sum().minus(FormulaSum.term(leading, number));
        // L can itself have a denominator, and the quotient is then multiplied out into several terms
        return quotient.single().map(only -> FormulaSum.term(only.getKey().times(group, ONE), only.getValue())
                .minus(quotient.times(rest)));
    }

    private static Optional<List<ExactNumber>> polynomial(final Atom atom, final Symbol variable) {
        return atom.equals(variable) ? Optional.of(List.of(ExactNumber.ZERO, ONE))
                : atom instanceof Group group ? group.sum().polynomial(variable.name()) : Optional.empty();
    }

    /**
     * {@return the product split into two by partial fractions, when two of its denominators are different polynomials
     * and one of them is linear}
     */
    private static Optional<FormulaSum> split(final Product product, final List<Atom> denominators, final Symbol variable) {
        for (final Atom linear : denominators) {
            final List<ExactNumber> line = polynomial(linear, variable).orElseThrow();
            for (final Atom other : denominators) {
                if (line.size() == 2 && !linear.equals(other)) {
                    // h(x) = h(r) + (x - r)·s(x) at the zero r of ax + b, so h(r) = h - (ax + b)·s/a
                    final ExactNumber r = line.get(0).negate().divide(line.get(1));
                    final List<ExactNumber> h = polynomial(other, variable).orElseThrow();
                    final List<ExactNumber> s = new ArrayList<>();
                    ExactNumber value = ExactNumber.ZERO;
                    for (int i = h.size() - 1; i >= 0; i--) {
                        value = value.multiply(r).add(h.get(i));
                        if (i > 0) {
                            s.add(0, value);
                        }
                    }
                    return Optional.of(FormulaSum.term(product.times(other, ONE), ONE.divide(value)).minus(
                            FormulaSum.term(product.times(linear, ONE), ONE.divide(value.multiply(line.get(1))))
                                    .times(FormulaSum.polynomial(s, variable.name()))));
                }
            }
        }
        return Optional.empty();
    }
}
