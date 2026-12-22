package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Finds the parts of a function that are 0 wherever they are defined, such as 0/x and 0·ln(x). They
 * add nothing to a value, but the function has no value where they have none.
 */
public final class ZeroTerms {

    private ZeroTerms() {
    }

    /**
     * {@return the function without its terms that are 0 wherever they are defined: x for
     * x + 0·ln(x), and 0 for 0/x; nothing when it has no such term} What is left is a
     * {@link PolynomialFunction} when all of its terms are polynomials. A polynomial or a
     * constant has no such terms, since it is defined everywhere.
     * @param function the function; never null
     * @param varName the variable of the function
     */
    public static Optional<UnivariateFunction> leaveOut(final UnivariateFunction function, final String varName) {
        if (ExactBounds.asPolynomial(function).isPresent()) {
            return Optional.empty();
        } else if (isZero(function)) {
            return Optional.of(PolynomialFunction.constant(0, "z", varName));
        } else if (function instanceof ComplexFunction sum) {
            final List<CompositeFunction> rest = sum.getFunctions().stream().filter(term -> !isZero(term)).toList();
            return rest.size() == sum.getFunctions().size() ? Optional.empty() : Optional.of(sumOf(rest, varName));
        }
        return Optional.empty();
    }

    /** {@return the sum of the terms, as a polynomial when each of them is one} */
    private static UnivariateFunction sumOf(final List<CompositeFunction> terms, final String varName) {
        PolynomialFunction total = PolynomialFunction.constant(0, "p", varName);
        for (final CompositeFunction term : terms) {
            final Optional<PolynomialFunction> polynomial = ExactBounds.asPolynomial(term);
            if (polynomial.isEmpty()) {
                return terms.size() == 1 ? withoutOnes(term) : new ComplexFunction("s", varName, terms);
            }
            total = total.add(polynomial.get());
        }
        return total;
    }

    /** {@return the one factor of a product of 1 and one function, and any other product as it is} */
    private static UnivariateFunction withoutOnes(final CompositeFunction product) {
        final List<? extends UnivariateFunction> factors = factorsOf(product).filter(factor ->
                !(factor instanceof ConstantFunction constant && constant.getValue() == 1)).toList();
        return factors.size() == 1 ? factors.get(0) : product;
    }

    /** {@return every factor of the product} */
    private static Stream<? extends UnivariateFunction> factorsOf(final CompositeFunction product) {
        return Stream.of(product.getConstantFunctions(), product.getPolynomialFactors(), product.getRadicalFactors(),
                product.getExponentialFunctions(), product.getRationalFunctions(), product.getTrigonometricFunctions(),
                product.getOthers()).flatMap(List::stream);
    }

    /** {@return whether the function is 0 wherever it is defined, as its zero factors tell} */
    private static boolean isZero(final UnivariateFunction function) {
        if (function instanceof ConstantFunction constant) {
            return constant.getValue() == 0;
        } else if (function instanceof PolynomialFunction polynomial) {
            return polynomial.isZeroFunction();
        } else if (function instanceof RationalFunction fraction) {
            return isZero(fraction.getNumerator());
        } else if (function instanceof CompositeFunction product) {
            return factorsOf(product).anyMatch(ZeroTerms::isZero);
        }
        return function instanceof ComplexFunction sum && sum.getFunctions().stream().allMatch(ZeroTerms::isZero);
    }
}
