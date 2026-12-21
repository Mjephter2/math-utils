package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Limits at -∞ and +∞ of sums of terms p(x)·e^(g(x)), with p and g polynomials, such as
 * e^(2x) - 2eˣ or x·eˣ - eˣ, where the terms grow without bound in opposite directions, so the
 * doubles give ∞ - ∞ far out. The term whose exponent g grows fastest decides the limit.
 */
public final class ExponentialSums {

    /** Coefficients smaller than this, relative to the largest one, are rounding error from adding terms. */
    private static final double NOISE = 1e-12;

    private ExponentialSums() {
    }

    /** A term p(x)·e^(g(x)): the polynomial in front and the exponent, written for base e. */
    private record Term(PolynomialFunction factor, PolynomialFunction exponent) {
    }

    /**
     * {@return the limit of the function as x goes to +∞ (right) or -∞, when it is a sum, or a
     * single product, of terms that are constants, polynomials and powers with a polynomial
     * exponent; nothing for any other function} It may be ±∞.
     * @param function the function
     * @param right whether x goes to +∞ rather than -∞
     */
    public static OptionalDouble limitAtInfinity(final UnivariateFunction function, final boolean right) {
        final List<CompositeFunction> products;
        if (function instanceof ComplexFunction sum) {
            products = sum.getFunctions();
        } else if (function instanceof CompositeFunction product) {
            products = List.of(product);
        } else {
            return OptionalDouble.empty();
        }
        final List<Term> terms = new ArrayList<>();
        for (final CompositeFunction product : products) {
            final Optional<Term> term = termOf(product, function.getVarName());
            if (term.isEmpty()) {
                return OptionalDouble.empty();
            }
            addInto(terms, term.get());
        }
        terms.removeIf(term -> isZero(term.factor()));
        if (terms.isEmpty()) {
            return OptionalDouble.of(0.0);
        }
        Term top = terms.get(0);
        for (final Term term : terms) {
            if (signAtEnd(term.exponent().subtract(top.exponent()), right) > 0) {
                top = term;
            }
        }
        // every other term over the top one is q(x)·e^(g(x) - G(x)) with g - G going to -∞, so it goes to 0
        if (grows(top.exponent())) {
            return OptionalDouble.of(signAtEnd(top.exponent(), right) < 0 ? 0.0
                    : signAtEnd(top.factor(), right) * Double.POSITIVE_INFINITY);
        }
        final double scale = Math.exp(top.exponent().evaluate(0.0));
        return OptionalDouble.of(grows(top.factor()) ? signAtEnd(top.factor(), right) * Double.POSITIVE_INFINITY
                : top.factor().evaluate(0.0) * scale);
    }

    /** {@return the product as c·p(x)·e^(g(x)), when each factor is a constant, a polynomial or a power with a polynomial exponent} */
    private static Optional<Term> termOf(final CompositeFunction product, final String varName) {
        PolynomialFunction factor = PolynomialFunction.constant(1, "p", varName);
        PolynomialFunction exponent = PolynomialFunction.constant(0, "g", varName);
        if (!product.getRadicalFactors().isEmpty() || !product.getRationalFunctions().isEmpty()
                || !product.getTrigonometricFunctions().isEmpty() || !product.getOthers().isEmpty()) {
            return Optional.empty();
        }
        for (final ConstantFunction constant : product.getConstantFunctions()) {
            factor = factor.multiplyBy(PolynomialFunction.constant(constant.getValue(), "c", varName));
        }
        for (final PolynomialFunction polynomial : product.getPolynomialFactors()) {
            factor = factor.multiplyBy(polynomial);
        }
        for (final ExponentialFunction power : product.getExponentialFunctions()) {
            final Optional<PolynomialFunction> g = polynomialOf(power.getExponent(), varName);
            if (g.isEmpty() || !(power.getBase() > 0)) {
                return Optional.empty();
            }
            exponent = exponent.add(g.get().multiplyBy(PolynomialFunction.constant(Math.log(power.getBase()), "b", varName)));
        }
        return Optional.of(new Term(factor, exponent));
    }

    /** {@return the function as a polynomial, when it is one, a constant, or a product of those} */
    private static Optional<PolynomialFunction> polynomialOf(final UnivariateFunction function, final String varName) {
        if (function instanceof PolynomialFunction polynomial) {
            return Optional.of(polynomial);
        }
        if (function instanceof ConstantFunction constant) {
            return Optional.of(PolynomialFunction.constant(constant.getValue(), "c", varName));
        }
        return function instanceof CompositeFunction product ? product.asPolynomial() : Optional.empty();
    }

    /**
     * Adds the term to the list, into a term whose exponent differs from its own by a constant c
     * when there is one: p·e^(g + c) is (p·e^c)·e^g.
     */
    private static void addInto(final List<Term> terms, final Term term) {
        for (int i = 0; i < terms.size(); i++) {
            final Term other = terms.get(i);
            final PolynomialFunction difference = term.exponent().subtract(other.exponent());
            if (!grows(difference)) {
                final PolynomialFunction scaled = term.factor().multiplyBy(PolynomialFunction.constant(
                        Math.exp(difference.evaluate(0.0)), "c", difference.getVarName()));
                terms.set(i, new Term(other.factor().add(scaled), other.exponent()));
                return;
            }
        }
        terms.add(term);
    }

    /** {@return whether every coefficient of the polynomial is 0, or rounding error next to the largest} */
    private static boolean isZero(final PolynomialFunction polynomial) {
        return leading(polynomial).isEmpty();
    }

    /** {@return the term of highest power whose coefficient is not rounding error} */
    private static Optional<PolynomialTerm> leading(final PolynomialFunction polynomial) {
        double largest = 0;
        for (final PolynomialTerm term : polynomial.getTerms()) {
            largest = Math.max(largest, Math.abs(term.getCoefficient()));
        }
        final double noise = NOISE * Math.max(1, largest);
        return polynomial.getTerms().stream().filter(term -> Math.abs(term.getCoefficient()) > noise)
                .max(Comparator.comparingInt(PolynomialTerm::getExponent));
    }

    /**
     * {@return 1, -1 or 0: the sign the polynomial ends up with as x goes to the end, which is
     * the sign of a constant, and 0 for the zero polynomial}
     */
    private static int signAtEnd(final PolynomialFunction polynomial, final boolean right) {
        return leading(polynomial).map(term -> {
            final int sign = (int) Math.signum(term.getCoefficient());
            return right || term.getExponent() % 2 == 0 ? sign : -sign;
        }).orElse(0);
    }

    /** {@return whether the polynomial grows without bound one way or the other, that is, it is not a constant} */
    private static boolean grows(final PolynomialFunction polynomial) {
        return leading(polynomial).filter(term -> term.getExponent() > 0).isPresent();
    }
}
