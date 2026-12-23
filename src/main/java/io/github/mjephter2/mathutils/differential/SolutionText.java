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
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes solutions as text that {@link ExpressionParser} reads, with every number exact.
 */
final class SolutionText {

    /** The largest denominator of a fraction that a decimal is taken for. */
    private static final int LARGEST_DENOMINATOR = 100;

    /** How far a decimal may be from a fraction, relative to its size, to be taken for it. */
    private static final double ROUNDING = 1e-14;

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
            final String power = exponential(root, variable);
            if (root.value().isReal()) {
                final String factor = polynomial(names, root.multiplicity(), variable);
                parts.add(power.isEmpty() ? factor : grouped(factor, root) + "*" + power);
            } else {
                final String angle = angle(root, variable);
                final String waves = grouped(polynomial(names, root.multiplicity(), variable), root) + "*cos" + angle
                        + " + " + grouped(polynomial(names, root.multiplicity(), variable), root) + "*sin" + angle;
                parts.add(power.isEmpty() ? waves : power + "*(" + waves + ")");
            }
        }
        return String.join(" + ", parts);
    }

    /** {@return e^(ax) for a root a + bi, or nothing when a is 0} */
    private static String exponential(final Root root, final String variable) {
        final double real = root.value().real();
        return real == 0 ? "" : "e^(" + multiple(root.value().exactReal(), real, variable) + ")";
    }

    /** {@return bx in parentheses for a root a + bi} */
    private static String angle(final Root root, final String variable) {
        return "(" + multiple(root.value().exactImaginary(), root.value().imaginary(), variable) + ")";
    }

    /**
     * {@return what each constant of the general solution multiplies, such as x*e^x, in the order of the
     * constants; empty for the number 1}
     */
    static List<String> products(final List<Root> roots, final String variable) {
        final List<String> products = new ArrayList<>();
        for (final Root root : roots) {
            final List<String> waves = root.value().isReal() ? List.of("")
                    : List.of("cos" + angle(root, variable), "sin" + angle(root, variable));
            for (final String wave : waves) {
                for (int power = 0; power < root.multiplicity(); power++) {
                    products.add(joined(power(variable, power), exponential(root, variable), wave));
                }
            }
        }
        return products;
    }

    static String power(final String variable, final int power) {
        return power == 0 ? "" : power == 1 ? variable : variable + "^" + power;
    }

    /** {@return the product of the factors that are not empty} */
    static String joined(final String... factors) {
        return Stream.of(factors).filter(factor -> !factor.isEmpty()).collect(Collectors.joining("*"));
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
        return isNegative(number) ? "-" + (number.denominator().equals(BigInteger.ONE)
                ? scaled(number.negate(), variable) : "(" + scaled(number.negate(), variable) + ")")
                : scaled(number, variable);
    }

    /**
     * {@return an exact number times a product, such as 2*sqrt(3)*x/3 or (1 + sqrt(5))*e^x/2, or the number
     * itself when the product is empty}
     * @param number the number; when it is not a sum, it is above 0
     * @param product the text of the product
     */
    private static String scaled(final ExactNumber number, final String product) {
        final ExactNumber top = number.multiply(ExactNumber.of(new BigDecimal(number.denominator())));
        final boolean isWhole = number.denominator().equals(BigInteger.ONE);
        final String text = readable(top.toString());
        final String written;
        if (product.isEmpty()) {
            written = isSum(top) && !isWhole ? "(" + text + ")" : text;
        } else if (top.equals(ExactNumber.ONE)) {
            written = product;
        } else {
            written = (isSum(top) ? "(" + text + ")" : text) + "*" + product;
        }
        return isWhole ? written : written + "/" + number.denominator();
    }

    /**
     * Adds the text of a number to the factors above and below a fraction line.
     * @param number the number, which is above 0 unless it is a sum such as 1 - sqrt(2)
     * @param top the factors above the line; a 1 is not added
     * @param bottom the factors below it
     */
    static void addNumber(final ExactNumber number, final List<String> top, final List<String> bottom) {
        final ExactNumber above = number.multiply(ExactNumber.of(new BigDecimal(number.denominator())));
        if (!above.equals(ExactNumber.ONE)) {
            top.add(isSum(above) ? "(" + readable(above.toString()) + ")" : readable(above.toString()));
        }
        if (!number.denominator().equals(BigInteger.ONE)) {
            bottom.add(number.denominator().toString());
        }
    }

    /** {@return whether the number is written with a minus sign in front of all of it} */
    private static boolean isNegative(final ExactNumber number) {
        return !isSum(number) && number.signum() < 0;
    }

    /**
     * {@return the text with terms added at its end, such as x^2*e^x/2 and -3*sin(2*x)/4}
     * @param text the text to add to
     * @param sum the terms to add
     * @param variable the name of the variable
     */
    static String plus(final String text, final ExponentialPolynomial sum, final String variable) {
        final StringBuilder written = new StringBuilder(text);
        for (final WrittenTerm term : terms(sum, variable)) {
            written.append(isNegative(term.coefficient()) ? " - " : " + ").append(size(term));
        }
        return written.toString();
    }

    /** {@return the sum of the terms, whose coefficients are not 0; 0 when there are none} */
    static String sum(final List<WrittenTerm> terms) {
        final StringBuilder written = new StringBuilder();
        for (final WrittenTerm term : terms) {
            final boolean isNegative = isNegative(term.coefficient());
            if (!written.isEmpty()) {
                written.append(isNegative ? " - " : " + ").append(size(term));
            } else if (!isNegative) {
                written.append(size(term));
            } else {
                // without parentheses, the parser would read -x/2 as (-x)/2
                written.append(term.coefficient().denominator().equals(BigInteger.ONE) ? "-" + size(term)
                        : "-(" + size(term) + ")");
            }
        }
        return written.isEmpty() ? "0" : written.toString();
    }

    /** {@return a number as text} */
    static String number(final ExactNumber value) {
        return value.signum() == 0 ? "0" : sum(List.of(new WrittenTerm(value, "")));
    }

    /**
     * {@return P·e^(ax), or e^(ax)·(P·cos(bx) + Q·sin(bx)) when b is not 0}
     * @param factors the texts of P and, when b is not 0, Q
     * @param rate a
     * @param frequency b
     * @param variable the name of the variable
     */
    static String wave(final List<String> factors, final ExactNumber rate, final ExactNumber frequency,
                       final String variable) {
        final String power = rate.signum() == 0 ? "" : "e^(" + multiple(Optional.of(rate), 0, variable) + ")";
        if (factors.size() == 1) {
            return joined(factors.get(0), power);
        }
        final String angle = "(" + multiple(Optional.of(frequency), 0, variable) + ")";
        final String waves = factors.get(0) + "*cos" + angle + " + " + factors.get(1) + "*sin" + angle;
        return power.isEmpty() ? waves : power + "*(" + waves + ")";
    }

    /** {@return the term without the minus sign in front of it, if it has one} */
    private static String size(final WrittenTerm term) {
        final ExactNumber coefficient = term.coefficient();
        return scaled(isNegative(coefficient) ? coefficient.negate() : coefficient, term.product());
    }

    /** A coefficient and the text of what it multiplies, empty for a constant term. */
    record WrittenTerm(ExactNumber coefficient, String product) {
    }

    /** {@return a number, given as the terms it is a sum of, times a product; no term for 0} */
    static List<WrittenTerm> multiplied(final List<WrittenTerm> number, final String product) {
        if (number.size() < 2) {
            return number.stream().map(part -> new WrittenTerm(part.coefficient(), joined(part.product(), product)))
                    .toList();
        }
        return List.of(new WrittenTerm(ExactNumber.ONE, joined("(" + sum(number) + ")", product)));
    }

    /**
     * {@return a number worked out in decimals, not 0} A number within rounding of a fraction with a
     * denominator up to {@value #LARGEST_DENOMINATOR}, such as 1.5000000000000009, is written as that fraction.
     */
    static WrittenTerm decimal(final double value) {
        for (int denominator = 1; denominator <= LARGEST_DENOMINATOR; denominator++) {
            final double top = value * denominator;
            if (Math.rint(top) != 0 && Math.abs(top - Math.rint(top)) <= ROUNDING * Math.abs(top)) {
                return new WrittenTerm(ExactNumber.fraction((long) Math.rint(top), denominator), "");
            }
        }
        return new WrittenTerm(ExactNumber.of(value < 0 ? -1 : 1),
                BigDecimal.valueOf(Math.abs(value)).toPlainString());
    }

    /** {@return the terms of a function; an empty variable stands for the value at 1} */
    static List<WrittenTerm> terms(final ExponentialPolynomial sum, final String variable) {
        final List<WrittenTerm> written = new ArrayList<>();
        sum.terms().forEach((key, coefficient) -> {
            final String rate = multiple(Optional.of(key.rate()), 0, variable);
            final String exponential = key.rate().signum() == 0 ? "" : rate.equals("1") ? "e" : "e^(" + rate + ")";
            final String power = power(variable, key.power());
            if (key.frequency().signum() == 0) {
                written.add(new WrittenTerm(coefficient.re(), joined(power, exponential)));
                return;
            }
            // the real part of (a + bi)·e^(iβx) is a·cos(βx) - b·sin(βx)
            final String angle = "(" + multiple(Optional.of(key.frequency()), 0, variable) + ")";
            if (coefficient.re().signum() != 0) {
                written.add(new WrittenTerm(coefficient.re(), joined(power, exponential, "cos" + angle)));
            }
            if (coefficient.im().signum() != 0) {
                written.add(new WrittenTerm(coefficient.im().negate(), joined(power, exponential, "sin" + angle)));
            }
        });
        return written;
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
