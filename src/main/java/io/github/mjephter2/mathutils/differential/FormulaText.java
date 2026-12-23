package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.FormulaSum.Atom;
import io.github.mjephter2.mathutils.differential.FormulaSum.Call;
import io.github.mjephter2.mathutils.differential.FormulaSum.Group;
import io.github.mjephter2.mathutils.differential.FormulaSum.Product;
import io.github.mjephter2.mathutils.differential.FormulaSum.Symbol;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Writes a {@link FormulaSum} as text that the parser reads, such as x^2*e^x/2 - 1/(3*(x + 1)). */
final class FormulaText {

    /** Symbols first, then sums, then function values. */
    private static final Comparator<Atom> ORDER = Comparator.comparingInt(atom -> atom instanceof Symbol ? 0
            : atom instanceof Group ? 1 : 2);

    private FormulaText() {
    }

    static String of(final FormulaSum sum) {
        final StringBuilder text = new StringBuilder();
        sum.terms().forEach((product, number) -> {
            final boolean isNegative = isNegative(number);
            final String size = of(product, isNegative ? number.negate() : number);
            if (!text.isEmpty()) {
                text.append(isNegative ? " - " : " + ").append(size);
            } else if (isNegative) {
                // without parentheses, the parser would read -x/2 as (-x)/2
                text.append(size.contains("/") ? "-(" + size + ")" : "-" + size);
            } else {
                text.append(size);
            }
        });
        return text.isEmpty() ? "0" : text.toString();
    }

    static String of(final Product product) {
        return of(product, ExactNumber.ONE);
    }

    /** {@return whether the number is written with a minus sign in front of all of it} */
    private static boolean isNegative(final ExactNumber number) {
        return number.signum() < 0 && (number.isRational() || number.wholePart().signum() == 0);
    }

    private static String of(final Product product, final ExactNumber number) {
        final List<String> top = new ArrayList<>();
        final List<String> bottom = new ArrayList<>();
        SolutionText.addNumber(number, top, bottom);
        product.powers().entrySet().stream().sorted(Map.Entry.comparingByKey(ORDER)).forEach(factor -> {
            final ExactNumber power = factor.getValue();
            (power.signum() < 0 ? bottom : top).add(power(factor.getKey(), power.signum() < 0 ? power.negate() : power));
        });
        if (!product.exponent().isZero()) {
            final String exponent = of(product.exponent());
            top.add(exponent.equals("1") ? "e" : exponent.matches("[a-z]|[0-9]+") ? "e^" + exponent : "e^(" + exponent + ")");
        }
        final String over = top.isEmpty() ? "1" : String.join("*", top);
        return bottom.isEmpty() ? over : over + "/" + (bottom.size() == 1 ? bottom.get(0)
                : "(" + String.join("*", bottom) + ")");
    }

    private static String power(final Atom atom, final ExactNumber power) {
        final String inside = atom instanceof Symbol symbol ? symbol.name() : atom instanceof Group group
                ? of(group.sum()) : of(((Call) atom).argument());
        if (power.equals(ExactNumber.fraction(1, 2))) {
            return "sqrt(" + (atom instanceof Call call ? call(call, inside) : inside) + ")";
        }
        final String base = atom instanceof Symbol ? inside : atom instanceof Group ? "(" + inside + ")"
                : call((Call) atom, inside);
        return power.equals(ExactNumber.ONE) ? base : base + "^" + (power.isInteger() ? power : "(" + power + ")");
    }

    private static String call(final Call call, final String argument) {
        return call.function().functionName() + "(" + argument + ")";
    }
}
