package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/**
 * A fraction with a power of one factor below the line: P(s)/(s - a)ⁿ or P(s)/((s - a)² + d)ⁿ, such as
 * (2s + 1)/(s² + 4). The transforms of powers, exponentials and waves are sums of these.
 *
 * @param numerator the coefficients of P, from the constant up, not all 0 and the last one not 0
 * @param center a
 * @param distance d, or 0 for the factor s - a
 * @param power n, at least 1
 */
record RationalTerm(List<ExactNumber> numerator, ExactNumber center, ExactNumber distance, int power) {

    RationalTerm {
        numerator = List.copyOf(numerator);
    }

    /** {@return the text of a sum of such fractions, 0 when there are none} */
    static String sum(final List<RationalTerm> terms, final String variable) {
        final StringBuilder text = new StringBuilder();
        for (final RationalTerm term : terms) {
            final boolean isNegative = term.isNegative();
            final String size = term.size(variable);
            if (!text.isEmpty()) {
                text.append(isNegative ? " - " : " + ").append(size);
            } else {
                // without parentheses, the parser would read -1/s as (-1)/s
                text.append(isNegative ? "-(" + size + ")" : size);
            }
        }
        return text.isEmpty() ? "0" : text.toString();
    }

    /** {@return whether the fraction is written with a minus sign in front} */
    private boolean isNegative() {
        return this.numerator.get(this.numerator.size() - 1).signum() < 0;
    }

    /** {@return the fraction without the minus sign in front of it, if it has one} */
    private String size(final String variable) {
        BigInteger common = BigInteger.ONE;
        for (final ExactNumber coefficient : this.numerator) {
            common = common.multiply(coefficient.denominator().divide(common.gcd(coefficient.denominator())));
        }
        final ExactNumber factor = ExactNumber.of(new BigDecimal(isNegative() ? common.negate() : common));
        final List<ExactNumber> whole = this.numerator.stream().map(factor::multiply).toList();
        final ExactNumber constant = whole.get(0);
        // 1 + √5 is a sum as well
        final boolean isSum = whole.stream().filter(coefficient -> coefficient.signum() != 0).count() > 1
                || !constant.isRational() && constant.wholePart().signum() != 0;
        final String top = polynomial(whole, variable);
        final String bottom = denominator(variable);
        return (isSum ? "(" + top + ")" : top) + "/"
                + (common.equals(BigInteger.ONE) ? bottom : "(" + common + "*" + bottom + ")");
    }

    /** {@return the text of what is below the line, such as (s - 1)^2} */
    String denominator(final String variable) {
        final String base = factor(this.center, this.distance, variable);
        return this.power == 1 ? base : base + "^" + this.power;
    }

    /** {@return the text of s - a or (s - a)² + d, in parentheses unless it is s} */
    private static String factor(final ExactNumber center, final ExactNumber distance, final String variable) {
        final String shifted = center.signum() == 0 ? variable
                : "(" + polynomial(List.of(center.negate(), ExactNumber.ONE), variable) + ")";
        return distance.signum() == 0 ? shifted : "(" + SolutionText.sum(List.of(
                new WrittenTerm(ExactNumber.ONE, shifted + "^2"), new WrittenTerm(distance, ""))) + ")";
    }

    /** {@return the text of a polynomial with at least one coefficient, the highest power first} */
    static String polynomial(final List<ExactNumber> coefficients, final String variable) {
        final List<WrittenTerm> terms = new ArrayList<>();
        for (int power = coefficients.size() - 1; power > 0; power--) {
            terms.add(new WrittenTerm(coefficients.get(power), SolutionText.power(variable, power)));
        }
        final ExactNumber constant = coefficients.get(0);
        final ExactNumber whole = ExactNumber.of(new BigDecimal(constant.wholePart()))
                .divide(ExactNumber.of(new BigDecimal(constant.denominator())));
        terms.add(new WrittenTerm(whole, ""));
        terms.add(new WrittenTerm(constant.subtract(whole), ""));
        terms.removeIf(term -> term.coefficient().signum() == 0);
        return SolutionText.sum(terms);
    }
}
