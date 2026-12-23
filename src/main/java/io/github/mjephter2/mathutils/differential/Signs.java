package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.FormulaSum.Atom;
import io.github.mjephter2.mathutils.differential.FormulaSum.Call;
import io.github.mjephter2.mathutils.differential.FormulaSum.Group;
import io.github.mjephter2.mathutils.differential.FormulaSum.Product;
import io.github.mjephter2.mathutils.differential.FormulaSum.Symbol;
import io.github.mjephter2.mathutils.parser.MathConstant;
import io.github.mjephter2.mathutils.parser.MathFunction;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Tells where a {@link FormulaSum} is above 0, for writing ln(x² + 1) without an absolute value. */
final class Signs {

    private static final Symbol PI = new Symbol(MathConstant.PI.constantName());

    private Signs() {
    }

    /** {@return whether the formula is known to be above 0 wherever it is defined} */
    static boolean isPositive(final FormulaSum sum) {
        return !sum.isZero() && sum.terms().entrySet().stream().allMatch(term -> term.getValue().signum() > 0
                && term.getKey().powers().entrySet().stream().allMatch(factor -> isPositive(factor.getKey(), factor.getValue())))
                && sum.terms().keySet().stream().anyMatch(product -> product.powers().keySet().stream().allMatch(PI::equals))
                || isPositiveQuadratic(sum);
    }

    private static boolean isPositive(final Atom atom, final ExactNumber power) {
        return atom.equals(PI) || !power.isInteger() || power.multiply(ExactNumber.fraction(1, 2)).isInteger()
                || atom instanceof Call call && call.function() == MathFunction.ABS
                || atom instanceof Group group && isPositive(group.sum());
    }

    private static boolean isPositiveQuadratic(final FormulaSum sum) {
        final Set<Atom> atoms = sum.terms().keySet().stream().flatMap(product -> product.powers().keySet().stream())
                .collect(Collectors.toSet());
        if (atoms.size() != 1 || !(atoms.iterator().next() instanceof Symbol symbol)) {
            return false;
        }
        final Optional<List<ExactNumber>> c = sum.polynomial(symbol.name()).filter(numbers -> numbers.size() == 3
                && numbers.stream().allMatch(ExactNumber::isRational));
        return c.isPresent() && c.get().get(2).signum() > 0 && c.get().get(1).multiply(c.get().get(1)).subtract(
                ExactNumber.of(4).multiply(c.get().get(2)).multiply(c.get().get(0))).signum() < 0;
    }

    /** {@return u, when a formula is |u|, and the formula itself otherwise} */
    static FormulaSum withoutAbsoluteValue(final FormulaSum formula) {
        return onlyAtom(formula).filter(atom -> atom instanceof Call call && call.function() == MathFunction.ABS)
                .map(atom -> ((Call) atom).argument()).orElse(formula);
    }

    /** {@return the atom that a formula consists of, when it is just one} */
    static Optional<Atom> onlyAtom(final FormulaSum formula) {
        return formula.single().flatMap(term -> term.getKey().powers().keySet().stream().findFirst())
                .filter(atom -> formula.equals(FormulaSum.atom(atom)));
    }

    /** {@return whether a formula takes the logarithm or a root of u, and so is only defined where u is above 0} */
    static boolean needsPositive(final FormulaSum formula, final FormulaSum u) {
        for (final Product product : formula.terms().keySet()) {
            if (needsPositive(product.exponent(), u)) {
                return true;
            }
            for (final Map.Entry<Atom, ExactNumber> factor : product.powers().entrySet()) {
                final Atom atom = factor.getKey();
                final FormulaSum base = atom instanceof Group group ? group.sum() : FormulaSum.atom(atom);
                if (!factor.getValue().isInteger() && base.equals(u) || atom instanceof Call call
                        && (call.function() == MathFunction.LN && call.argument().equals(u)
                        || needsPositive(call.argument(), u))) {
                    return true;
                }
            }
        }
        return false;
    }
}
