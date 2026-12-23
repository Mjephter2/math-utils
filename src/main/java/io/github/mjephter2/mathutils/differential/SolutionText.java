package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import io.github.mjephter2.mathutils.parser.ExpressionParser;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/**
 * Writes solutions as text that {@link ExpressionParser} reads, with every number exact.
 */
final class SolutionText {

    private SolutionText() {
    }

    /**
     * {@return the general solution that belongs to the roots of a characteristic equation}
     *
     * <p>A real root r that occurs m times gives (C_1 + C_2·x + … + C_m·x^(m-1))·e^(rx). A pair a ± bi that
     * occurs m times gives e^(ax)·(P·cos(bx) + Q·sin(bx)), where P and Q are sums of that same kind.
     * @param roots the roots
     * @param constants as many names as the roots need
     * @param variable the name of the variable
     */
    static String homogeneous(final List<Root> roots, final List<Variable> constants, final String variable) {
        final Iterator<Variable> names = constants.iterator();
        final List<String> parts = new ArrayList<>();
        for (final Root root : roots) {
            final double real = root.value().real();
            final String power = real == 0 ? ""
                    : "e^(" + multiple(root.value().exactReal(), real, variable) + ")";
            if (root.value().isReal()) {
                final String factor = polynomial(names, root.multiplicity(), variable);
                parts.add(power.isEmpty() ? factor : grouped(factor, root) + "*" + power);
            } else {
                final String angle = multiple(root.value().exactImaginary(), root.value().imaginary(), variable);
                final String waves = grouped(polynomial(names, root.multiplicity(), variable), root) + "*cos(" + angle
                        + ") + " + grouped(polynomial(names, root.multiplicity(), variable), root) + "*sin(" + angle + ")";
                parts.add(power.isEmpty() ? waves : power + "*(" + waves + ")");
            }
        }
        return String.join(" + ", parts);
    }

    private static String grouped(final String factor, final Root root) {
        return root.multiplicity() == 1 ? factor : "(" + factor + ")";
    }

    /** {@return C_1 + C_2·x + C_3·x^2 + … with the given number of terms} */
    private static String polynomial(final Iterator<Variable> names, final int terms, final String variable) {
        final StringBuilder text = new StringBuilder(names.next().getName());
        for (int power = 1; power < terms; power++) {
            text.append(" + ").append(names.next().getName()).append('*').append(variable);
            if (power > 1) {
                text.append('^').append(power);
            }
        }
        return text.toString();
    }

    /**
     * {@return a number times a variable, such as -(x/2), 2*sqrt(3)*x or (1 + sqrt(5))*x/2}
     * @param exact the number, when it is known exactly
     * @param decimal the number as a decimal, for when it is not
     * @param variable the name of the variable
     */
    static String multiple(final Optional<ExactValue> exact, final double decimal, final String variable) {
        if (exact.isEmpty()) {
            return BigDecimal.valueOf(decimal).toPlainString() + "*" + variable;
        }
        if (!(exact.get() instanceof ExactNumber number)) {
            final boolean isNegative = exact.get().signum() < 0;
            final ExactValue size = isNegative ? exact.get().times(ExactNumber.of(-1)).orElseThrow() : exact.get();
            return (isNegative ? "-(" : "(") + readable(size.toString()) + ")*" + variable;
        }
        if (number.denominator().equals(BigInteger.ONE)) {
            return times(number, variable);
        }
        final ExactNumber top = number.multiply(ExactNumber.of(new BigDecimal(number.denominator())));
        final boolean isNegative = !isSum(top) && top.signum() < 0;
        final String fraction = times(isNegative ? top.negate() : top, variable) + "/" + number.denominator();
        return isNegative ? "-(" + fraction + ")" : fraction;
    }

    /** {@return a whole number, a multiple of a square root, or a sum of both, times the variable} */
    private static String times(final ExactNumber number, final String variable) {
        if (number.equals(ExactNumber.ONE)) {
            return variable;
        }
        if (number.equals(ExactNumber.ONE.negate())) {
            return "-" + variable;
        }
        final String text = readable(number.toString());
        return (isSum(number) ? "(" + text + ")" : text) + "*" + variable;
    }

    /** {@return whether the number is written as a sum, as 1 + √5 is} */
    private static boolean isSum(final ExactNumber number) {
        return !number.isRational() && number.wholePart().signum() != 0;
    }

    /** {@return the text of an exact number with √5 written as sqrt(5) and · as *, as the parser reads them} */
    private static String readable(final String text) {
        final StringBuilder written = new StringBuilder();
        boolean isInRoot = false;
        for (final char c : text.toCharArray()) {
            if (isInRoot && !Character.isDigit(c)) {
                written.append(')');
                isInRoot = false;
            }
            if (c == '\u221a') {
                written.append("sqrt(");
                isInRoot = true;
            } else {
                written.append(c == '\u00b7' ? '*' : c);
            }
        }
        return written.append(isInRoot ? ")" : "").toString();
    }
}
