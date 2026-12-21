package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

/**
 * Antiderivatives of a polynomial times or over a root of a power of x, R = ⁿ√(c·x^m), which is
 * c^(1/n)·x^(m/n): each term a·x^k of the polynomial gives a·x^(k + 1)·R / (k + 1 + m/n) for P·R,
 * and a·x^(k + 1) / ((k + 1 - m/n)·R) for P/R. So ∫∛x·(x - 4) = (3/7)x²∛x - 3x∛x and
 * ∫1/∛x = (3/2)x/∛x.
 */
public final class RootPowerIntegrals {

    private RootPowerIntegrals() {
    }

    /** {@return the power m of x under the root, when the root's body is one term c·x^m} */
    private static Optional<Integer> powerUnder(final RadicalFunction root) {
        return root.getBody() instanceof PolynomialFunction body && body.getTerms().size() == 1
                ? Optional.of(body.getTerms().get(0).getExponent()) : Optional.empty();
    }

    /**
     * {@return ∫P·R, when R is a root of one term c·x^m}
     * @param polynomial the polynomial P
     * @param root the root R
     * @param name the name of the antiderivative
     */
    public static Optional<UnivariateFunction> ofProduct(final PolynomialFunction polynomial, final RadicalFunction root,
            final String name) {
        return powerUnder(root).map(m -> new CompositeFunction(name, List.of(
                stepped(polynomial, (double) m / root.getRootIndex(), name, root.getVarName()), root)));
    }

    /**
     * {@return ∫P/R, when R is a root of one term c·x^m and no term of P is a multiple of x^(m/n - 1),
     * whose antiderivative is a logarithm}
     * @param polynomial the polynomial P
     * @param root the root R
     * @param name the name of the antiderivative
     */
    public static Optional<UnivariateFunction> ofQuotient(final PolynomialFunction polynomial, final RadicalFunction root,
            final String name) {
        final Optional<Integer> m = powerUnder(root);
        if (m.isEmpty()) {
            return Optional.empty();
        }
        final double power = -(double) m.get() / root.getRootIndex();
        if (polynomial.getTerms().stream().anyMatch(term -> term.getExponent() + 1 + power == 0)) {
            return Optional.empty();
        }
        return Optional.of(RationalFunction.builder().funcName(name).varName(root.getVarName())
                .numerator(stepped(polynomial, power, name, root.getVarName())).denominator(root).build());
    }

    /** {@return Σ a/(k + 1 + p)·x^(k + 1) over the terms a·x^k of the polynomial} */
    private static PolynomialFunction stepped(final PolynomialFunction polynomial, final double p, final String name,
            final String varName) {
        final List<PolynomialTerm> terms = new LinkedList<>();
        for (final PolynomialTerm term : polynomial.getTerms()) {
            final int k = term.getExponent();
            terms.add(new PolynomialTerm(term.getCoefficient() / (k + 1 + p), varName, k + 1));
        }
        return new PolynomialFunction(terms, name, varName);
    }
}
