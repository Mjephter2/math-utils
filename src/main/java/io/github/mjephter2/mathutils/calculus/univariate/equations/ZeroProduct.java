package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A function set equal to 0 that is solved one factor at a time:
 * <ul>
 *   <li>a product, such as 2x·e^(x² + 1) or x·ln(x): it is 0 exactly when one of its factors is 0
 *   and every factor is defined there. A power with a positive base is never 0, so it gives no
 *   solutions;</li>
 *   <li>a fraction whose numerator is not a polynomial, such as the derivative of √(4 - x²): it is
 *   0 where its numerator is, except where the denominator is 0 (outside its domain);</li>
 *   <li>a power with a positive base, such as e^x, which is never 0;</li>
 *   <li>a sum whose terms all have the same power of e (or of another base) as a factor, such as
 *   e^(-x) - x·e^(-x): that power is never 0, so the sum is 0 where what is left, 1 - x, is.</li>
 * </ul>
 */
final class ZeroProduct {

    private final UnivariateFunction whole;
    private final List<UnivariateFunction> factors;
    private final PolynomialFunction afterCommonPower;

    private ZeroProduct(final UnivariateFunction whole, final List<UnivariateFunction> factors,
                        final PolynomialFunction afterCommonPower) {
        this.whole = whole;
        this.factors = factors;
        this.afterCommonPower = afterCommonPower;
    }

    /**
     * {@return the function, set equal to 0, as a product to solve one factor at a time, or empty
     * when it is not a product, a fraction with a numerator that is not a polynomial, or a sum
     * sharing a power}
     * @param function the side that is not 0
     * @param varName the variable of the equation
     */
    static Optional<ZeroProduct> of(final UnivariateFunction function, final String varName) {
        if (function instanceof CompositeFunction product) {
            final List<UnivariateFunction> factors = new ArrayList<>();
            if (flatten(product, factors) == 0) {
                return Optional.empty();
            }
            return Optional.of(new ZeroProduct(function, factors, null));
        } else if (function instanceof ExponentialFunction power && power.getBase() > 0) {
            return Optional.of(new ZeroProduct(function, List.of(power), null));
        } else if (function instanceof RationalFunction fraction
                && GeneralEquation.asPolynomial(fraction.getNumerator(), varName).isEmpty()) {
            final List<UnivariateFunction> factors = new ArrayList<>();
            if (flatten(fraction.getNumerator(), factors) == 0) {
                return Optional.empty();
            }
            return Optional.of(new ZeroProduct(function, factors, null));
        } else if (function instanceof ComplexFunction sum) {
            return withoutCommonPower(sum, varName)
                    .map(rest -> new ZeroProduct(function, List.of(rest), rest));
        }
        return Optional.empty();
    }

    /**
     * Adds the factors of a function that have the variable in them to the list, taking apart
     * products inside products.
     * @param function the function to take apart
     * @param factors the list the factors are added to
     * @return the number the factors are multiplied by
     */
    private static double flatten(final UnivariateFunction function, final List<UnivariateFunction> factors) {
        if (function instanceof CompositeFunction product) {
            double coefficient = 1;
            for (final ConstantFunction constant : product.getConstantFunctions()) {
                coefficient *= constant.getValue();
            }
            final List<UnivariateFunction> parts = new ArrayList<>();
            parts.addAll(product.getPolynomialFactors());
            parts.addAll(product.getRadicalFactors());
            parts.addAll(product.getExponentialFunctions());
            parts.addAll(product.getRationalFunctions());
            parts.addAll(product.getTrigonometricFunctions());
            parts.addAll(product.getOthers());
            for (final UnivariateFunction part : parts) {
                coefficient *= flatten(part, factors);
            }
            return coefficient;
        } else if (function instanceof PolynomialFunction polynomial && polynomial.getDegree() <= 0) {
            return polynomial.evaluate(0.0);
        }
        factors.add(function);
        return 1;
    }

    /**
     * {@return what is left of a sum when a power that every term has as a factor is taken out,
     * when what is left is a polynomial}
     */
    private static Optional<PolynomialFunction> withoutCommonPower(final ComplexFunction sum, final String varName) {
        final List<Double> coefficients = new ArrayList<>();
        final List<List<UnivariateFunction>> termFactors = new ArrayList<>();
        for (final CompositeFunction term : sum.getFunctions()) {
            final List<UnivariateFunction> factors = new ArrayList<>();
            coefficients.add(flatten(term, factors));
            termFactors.add(factors);
        }
        final Optional<ExponentialFunction> common = termFactors.get(0).stream()
                .filter(ExponentialFunction.class::isInstance).map(ExponentialFunction.class::cast)
                .filter(power -> termFactors.stream().allMatch(factors -> factors.contains(power)))
                .findFirst();
        if (common.isEmpty()) {
            return Optional.empty();
        }
        PolynomialFunction rest = PolynomialFunction.constant(0, "p", varName);
        for (int i = 0; i < termFactors.size(); i++) {
            final List<UnivariateFunction> factors = new ArrayList<>(termFactors.get(i));
            factors.remove(common.get());
            PolynomialFunction term = PolynomialFunction.constant(coefficients.get(i), "p", varName);
            for (final UnivariateFunction factor : factors) {
                if (!(factor instanceof PolynomialFunction polynomial)) {
                    return Optional.empty();
                }
                term = term.multiplyBy(polynomial);
            }
            rest = rest.add(term);
        }
        return Optional.of(rest);
    }

    /** {@return the polynomial left once the common power is taken out, or null when there was none} */
    PolynomialFunction afterCommonPower() {
        return this.afterCommonPower;
    }

    /**
     * {@return the values where a factor is 0 and the whole function is defined, each factor solved
     * as an equation of its own}
     * @throws UnsupportedOperationException when a factor cannot be solved, or is 0 on a whole
     * interval
     */
    EquationSolution solve() {
        final Map<Double, Integer> multiplicities = new TreeMap<>();
        final Map<Double, ExactValue> exactValues = new LinkedHashMap<>();
        for (final UnivariateFunction factor : this.factors) {
            if (factor instanceof ExponentialFunction power && power.getBase() > 0) {
                continue;
            }
            final EquationSolution zeros = factor instanceof PolynomialFunction polynomial
                    ? new PolynomialEquation(polynomial, PolynomialFunction.constant(0, "z", polynomial.getVarName()))
                    .solve()
                    : GeneralEquation.builder().leftSide(factor).rightSide(new ConstantFunction("z", 0)).build().solve();
            if (!zeros.intervals().isEmpty()) {
                throw new UnsupportedOperationException(
                        "GeneralEquation does not solve a product with a factor that is 0 on a whole interval: "
                                + factor.formula());
            }
            zeros.roots().forEach((root, multiplicity) -> {
                if (isDefinedAt(root)) {
                    multiplicities.merge(root, multiplicity, Integer::sum);
                    final ExactValue exact = zeros.exactValues().get(root);
                    if (exact != null) {
                        exactValues.putIfAbsent(root, exact);
                    }
                }
            });
        }
        final Map<ExactValue, Integer> exact = new LinkedHashMap<>();
        final Map<Double, Integer> approximate = new TreeMap<>();
        multiplicities.forEach((root, multiplicity) -> {
            if (exactValues.containsKey(root)) {
                exact.put(exactValues.get(root), multiplicity);
            } else {
                approximate.put(root, multiplicity);
            }
        });
        return EquationSolution.ofExactValuesAndRoots(exact, approximate);
    }

    /** {@return whether the whole function is defined at x, which for a fraction leaves out where its denominator is 0} */
    private boolean isDefinedAt(final double x) {
        return this.whole.getDomain().contains(x);
    }
}
