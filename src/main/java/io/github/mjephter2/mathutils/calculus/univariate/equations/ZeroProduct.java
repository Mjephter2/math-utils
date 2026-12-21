package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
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
        } else if (function instanceof ComplexFunction nested) {
            final ComplexFunction sum = expanded(nested, varName);
            if (sum.getFunctions().size() == 1) {
                return of(sum.getFunctions().get(0), varName).map(single -> new ZeroProduct(function, single.factors, null));
            }
            final Optional<ZeroProduct> sharedPower = withoutCommonPower(sum, varName)
                    .map(rest -> new ZeroProduct(function, List.of(rest), rest));
            if (sharedPower.isPresent()) {
                return sharedPower;
            }
            // one term with the variable and numbers, such as 1/x - 2, is left to be isolated
            final long varying = sum.getFunctions().stream().filter(term -> {
                final List<UnivariateFunction> factors = new ArrayList<>();
                flatten(term, factors);
                return !factors.isEmpty();
            }).count();
            final boolean multipliedOut = nested.getFunctions().stream().anyMatch(ZeroProduct::hasSumInside);
            // ... unless a term has √x, whose powers are taken out first: √x/(2x) - 1 is x^(-1/2)·(1/2 - √x)
            return varying < 2 && !hasRootOfVariable(sum, varName) ? Optional.empty()
                    : withoutCommonFactor(function, sum, varName, multipliedOut);
        }
        return Optional.empty();
    }

    /**
     * {@return the sum written as x^k times what is left, when every term has x^k (k ≥ 1) as a
     * factor, or as a power times what is left, when every term has the same power as a factor;
     * what is left has any number times a sum in it multiplied out, so -x - 2x·(1 - ln(x)) is
     * x·(-1 - 2 + 2ln(x)) and is 0 where x or 2ln(x) - 3 is}
     */
    private static Optional<ZeroProduct> withoutCommonFactor(final UnivariateFunction whole, final ComplexFunction sum,
            final String varName, final boolean multipliedOut) {
        final List<Double> coefficients = new ArrayList<>();
        final List<List<UnivariateFunction>> termFactors = new ArrayList<>();
        final List<Integer> shifts = new ArrayList<>();
        final List<Integer> roots = new ArrayList<>();
        SquareRootFunction root = null;
        boolean changed = multipliedOut;
        for (final CompositeFunction term : sum.getFunctions()) {
            final List<UnivariateFunction> flat = new ArrayList<>();
            double coefficient = flatten(term, flat);
            int shift = 0;
            int rootCount = 0;
            final List<UnivariateFunction> factors = new ArrayList<>();
            for (final UnivariateFunction factor : flat) {
                final Optional<PolynomialTerm> monomial = factor instanceof RationalFunction fraction
                        ? GeneralEquation.asPolynomial(fraction.getDenominator(), varName)
                        .filter(denominator -> denominator.getTerms().size() == 1).map(d -> d.getTerms().get(0))
                        : Optional.empty();
                if (monomial.isPresent()) {
                    // p / (a·x^j) is (p / a)·x^(-j)
                    coefficient /= monomial.get().getCoefficient();
                    shift -= monomial.get().getExponent();
                    coefficient *= flatten(((RationalFunction) factor).getNumerator(), factors);
                    changed = true;
                } else {
                    factors.add(factor);
                }
            }
            for (final UnivariateFunction factor : List.copyOf(factors)) {
                if (isRootOfVariable(factor, varName)) {
                    // √x is x^(1/2)
                    root = (SquareRootFunction) factor;
                    factors.remove(factor);
                    rootCount++;
                }
            }
            // √x·√x is x
            shift += rootCount / 2;
            changed |= rootCount > 1;
            coefficients.add(coefficient);
            termFactors.add(factors);
            shifts.add(shift);
            roots.add(rootCount % 2);
        }
        if (root != null) {
            return withoutCommonHalfPower(whole, coefficients, termFactors, shifts, roots, root, varName, changed);
        }
        if (shifts.stream().allMatch(shift -> shift == 0)
                && termFactors.stream().allMatch(factors -> factors.stream().allMatch(PolynomialFunction.class::isInstance))) {
            PolynomialFunction polynomial = PolynomialFunction.constant(0, "p", varName);
            for (int i = 0; i < termFactors.size(); i++) {
                PolynomialFunction term = PolynomialFunction.constant(coefficients.get(i), "p", varName);
                for (final UnivariateFunction factor : termFactors.get(i)) {
                    term = term.multiplyBy((PolynomialFunction) factor);
                }
                polynomial = polynomial.add(term);
            }
            return Optional.of(new ZeroProduct(whole, List.of(polynomial), null));
        }
        int lowest = Integer.MAX_VALUE;
        for (int i = 0; i < termFactors.size(); i++) {
            lowest = Math.min(lowest, shifts.get(i) + powerOfVariable(termFactors.get(i)));
        }
        final Optional<ExponentialFunction> sharedPower = sharedPower(termFactors, varName);
        final boolean rewritten = multipliedOut || shifts.stream().anyMatch(shift -> shift != 0)
                || combined(sum.getFunctions()).size() < sum.getFunctions().size();
        if (lowest == 0 && sharedPower.isEmpty() && !rewritten) {
            return Optional.empty();
        }
        final List<CompositeFunction> restTerms = new ArrayList<>();
        for (int i = 0; i < termFactors.size(); i++) {
            final List<UnivariateFunction> factors = new ArrayList<>(termFactors.get(i));
            sharedPower.ifPresent(power -> divideByPower(factors, power, varName));
            final int toTake = lowest - shifts.get(i);
            if (toTake < 0) {
                factors.add(monomial(-toTake, varName));
            }
            expandInto(restTerms, coefficients.get(i), withoutPower(factors, Math.max(0, toTake), varName));
        }
        final List<UnivariateFunction> parts = new ArrayList<>();
        if (lowest > 0) {
            parts.add(monomial(lowest, varName));
        }
        sharedPower.ifPresent(parts::add);
        parts.add(new ComplexFunction("rest", varName, combined(restTerms)));
        return Optional.of(new ZeroProduct(whole, parts, null));
    }

    /** {@return whether a term of the sum has √x as a factor, also in the numerator of a fraction} */
    private static boolean hasRootOfVariable(final ComplexFunction sum, final String varName) {
        for (final CompositeFunction term : sum.getFunctions()) {
            final List<UnivariateFunction> factors = new ArrayList<>();
            flatten(term, factors);
            for (final UnivariateFunction factor : List.copyOf(factors)) {
                if (factor instanceof RationalFunction fraction) {
                    flatten(fraction.getNumerator(), factors);
                }
            }
            if (factors.stream().anyMatch(factor -> isRootOfVariable(factor, varName))) {
                return true;
            }
        }
        return false;
    }

    /** {@return whether the function is √x itself} */
    private static boolean isRootOfVariable(final UnivariateFunction function, final String varName) {
        return function instanceof SquareRootFunction root
                && GeneralEquation.asPolynomial(root.getBody(), varName).filter(body -> body.getTerms().size() == 1)
                .map(body -> body.getTerms().get(0))
                .filter(term -> term.getExponent() == 1 && term.getCoefficient() == 1).isPresent();
    }

    /**
     * {@return the sum as the lowest power of x that its terms have, counted in halves when some
     * term has √x as a factor, times what is left: ln(x)/(2√x) + 1/√x is x^(-1/2)·(ln(x)/2 + 1),
     * so it is 0 where ln(x)/2 + 1 is; a positive power, such as √x or x√x, is a factor of its own}
     * @param shifts each term's power of x outside its polynomial factors, in whole numbers
     * @param roots each term's power of x in halves beyond that: 1 for a √x left over, else 0
     * @param root a √x to use as a factor
     * @param changed whether the terms were rewritten, so that the sum is worth solving as it is now
     */
    private static Optional<ZeroProduct> withoutCommonHalfPower(final UnivariateFunction whole,
            final List<Double> coefficients, final List<List<UnivariateFunction>> termFactors,
            final List<Integer> shifts, final List<Integer> roots, final SquareRootFunction root, final String varName,
            final boolean changed) {
        final List<Integer> halves = new ArrayList<>();
        for (int i = 0; i < termFactors.size(); i++) {
            halves.add(2 * (shifts.get(i) + powerOfVariable(termFactors.get(i))) + roots.get(i));
        }
        final int lowest = halves.stream().mapToInt(Integer::intValue).min().orElseThrow();
        if (lowest == 0 && !changed) {
            // nothing to take out, as in √x - 1/2, which is left to be isolated
            return Optional.empty();
        }
        final List<CompositeFunction> restTerms = new ArrayList<>();
        for (int i = 0; i < termFactors.size(); i++) {
            final List<UnivariateFunction> factors =
                    new ArrayList<>(withoutPower(termFactors.get(i), powerOfVariable(termFactors.get(i)), varName));
            final int left = halves.get(i) - lowest;
            factors.add(monomial(left / 2, varName));
            if (left % 2 == 1) {
                factors.add(root);
            }
            expandInto(restTerms, coefficients.get(i), factors);
        }
        final List<UnivariateFunction> parts = new ArrayList<>();
        if (lowest > 0) {
            parts.add(monomial(lowest / 2, varName));
            if (lowest % 2 == 1) {
                parts.add(root);
            }
        }
        parts.add(new ComplexFunction("rest", varName, combined(restTerms)));
        return Optional.of(new ZeroProduct(whole, parts, null));
    }

    /**
     * {@return the power of the first term's base that every term has, b^g, with the exponent of
     * the first term, when every term has a power of that same base whose exponent is a polynomial:
     * e^x and e^(-x) share e^x, as e^(-x) is e^x·e^(-2x)}
     */
    private static Optional<ExponentialFunction> sharedPower(final List<List<UnivariateFunction>> termFactors,
            final String varName) {
        final Optional<ExponentialFunction> first = termFactors.get(0).stream()
                .filter(ExponentialFunction.class::isInstance).map(ExponentialFunction.class::cast)
                .filter(power -> GeneralEquation.asPolynomial(power.getExponent(), varName).isPresent())
                .findFirst();
        if (first.isEmpty() || !termFactors.stream().allMatch(factors -> powerOfBase(factors, first.get().getBase(), varName)
                .isPresent())) {
            return Optional.empty();
        }
        return first;
    }

    /** {@return the first factor that is a power of the base with a polynomial exponent} */
    private static Optional<ExponentialFunction> powerOfBase(final List<UnivariateFunction> factors, final double base,
            final String varName) {
        return factors.stream().filter(ExponentialFunction.class::isInstance).map(ExponentialFunction.class::cast)
                .filter(power -> power.getBase() == base)
                .filter(power -> GeneralEquation.asPolynomial(power.getExponent(), varName).isPresent())
                .findFirst();
    }

    /**
     * Replaces the term's power of the shared base, b^h, by b^(h - g), the term divided by the
     * shared power b^g, or removes it when h - g is 0.
     */
    private static void divideByPower(final List<UnivariateFunction> factors, final ExponentialFunction shared,
            final String varName) {
        final ExponentialFunction own = powerOfBase(factors, shared.getBase(), varName).orElseThrow();
        final int index = factors.indexOf(own);
        final PolynomialFunction exponent = GeneralEquation.asPolynomial(own.getExponent(), varName).orElseThrow()
                .subtract(GeneralEquation.asPolynomial(shared.getExponent(), varName).orElseThrow());
        if (exponent.isZeroFunction()) {
            factors.remove(index);
        } else {
            factors.set(index, ExponentialFunction.builder().funcName(own.getFuncName()).varName(varName)
                    .base(own.getBase()).exponent(exponent).build());
        }
    }

    /**
     * {@return the sum with every product of a sum multiplied out, so that its terms are products
     * of functions that are not sums, as derivatives of products and quotients are not}
     */
    private static ComplexFunction expanded(final ComplexFunction sum, final String varName) {
        final List<CompositeFunction> terms = new ArrayList<>();
        for (final CompositeFunction term : sum.getFunctions()) {
            final List<UnivariateFunction> factors = new ArrayList<>();
            final double coefficient = flatten(term, factors);
            if (coefficient != 0) {
                expandInto(terms, coefficient, factors);
            }
        }
        return terms.isEmpty() ? sum : new ComplexFunction("sum", varName, terms);
    }

    /** {@return the terms with like terms added together, such as 1 - 1 - 1 + ln(x) + ln(x) as -1 + 2ln(x)} */
    private static List<CompositeFunction> combined(final List<CompositeFunction> terms) {
        final List<List<UnivariateFunction>> kinds = new ArrayList<>();
        final List<Double> totals = new ArrayList<>();
        for (final CompositeFunction term : terms) {
            final List<UnivariateFunction> factors = new ArrayList<>();
            final double coefficient = flatten(term, factors);
            final int index = kinds.indexOf(factors);
            if (index < 0) {
                kinds.add(factors);
                totals.add(coefficient);
            } else {
                totals.set(index, totals.get(index) + coefficient);
            }
        }
        final List<CompositeFunction> result = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            if (totals.get(i) != 0) {
                final List<UnivariateFunction> all = new ArrayList<>();
                all.add(new ConstantFunction("c", totals.get(i)));
                all.addAll(kinds.get(i));
                result.add(new CompositeFunction("t", all));
            }
        }
        return result.isEmpty() ? List.of(new CompositeFunction("t", List.of(new ConstantFunction("c", 0)))) : result;
    }

    /** {@return whether a term of a sum has a sum among its factors, at any depth of products} */
    private static boolean hasSumInside(final CompositeFunction term) {
        final List<UnivariateFunction> factors = new ArrayList<>();
        flatten(term, factors);
        return factors.stream().anyMatch(ComplexFunction.class::isInstance);
    }

    /** {@return x^k} */
    private static PolynomialFunction monomial(final int power, final String varName) {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, varName, power))), "p", varName);
    }

    /** {@return the power of the variable that every polynomial factor of a term has in common, multiplied together} */
    private static int powerOfVariable(final List<UnivariateFunction> factors) {
        int power = 0;
        for (final UnivariateFunction factor : factors) {
            if (factor instanceof PolynomialFunction polynomial) {
                power += polynomial.getTerms().stream().mapToInt(PolynomialTerm::getExponent).min().orElse(0);
            }
        }
        return power;
    }

    /** {@return the factors of a term with x^k divided out of its polynomial factors} */
    private static List<UnivariateFunction> withoutPower(final List<UnivariateFunction> factors, final int power,
            final String varName) {
        final List<UnivariateFunction> left = new ArrayList<>();
        int toTake = power;
        for (final UnivariateFunction factor : factors) {
            if (factor instanceof PolynomialFunction polynomial && toTake > 0) {
                final int here = Math.min(toTake, polynomial.getTerms().stream().mapToInt(PolynomialTerm::getExponent).min().orElse(0));
                toTake -= here;
                final List<PolynomialTerm> lowered = new LinkedList<>();
                for (final PolynomialTerm term : polynomial.getTerms()) {
                    lowered.add(new PolynomialTerm(term.getCoefficient(), varName, term.getExponent() - here));
                }
                left.add(new PolynomialFunction(lowered, "p", varName));
            } else {
                left.add(factor);
            }
        }
        return left;
    }

    /**
     * Adds a term, c times its factors, to a list of terms; when its only factor with the variable
     * is a sum, each of the sum's terms is added times c instead.
     */
    private static void expandInto(final List<CompositeFunction> terms, final double coefficient,
            final List<UnivariateFunction> factors) {
        final List<UnivariateFunction> varying = factors.stream()
                .filter(factor -> !(factor instanceof PolynomialFunction polynomial && polynomial.getDegree() <= 0)).toList();
        double scale = coefficient;
        for (final UnivariateFunction factor : factors) {
            if (factor instanceof PolynomialFunction polynomial && polynomial.getDegree() <= 0) {
                scale *= polynomial.evaluate(0.0);
            }
        }
        if (scale == 0) {
            return;
        }
        final Optional<ComplexFunction> inner = varying.stream().filter(ComplexFunction.class::isInstance)
                .map(ComplexFunction.class::cast).findFirst();
        if (inner.isPresent()) {
            final List<UnivariateFunction> others = new ArrayList<>(varying);
            others.remove(inner.get());
            for (final CompositeFunction term : inner.get().getFunctions()) {
                final List<UnivariateFunction> innerFactors = new ArrayList<>(others);
                final double innerScale = flatten(term, innerFactors);
                expandInto(terms, scale * innerScale, innerFactors);
            }
            return;
        }
        final List<UnivariateFunction> all = new ArrayList<>();
        all.add(new ConstantFunction("c", scale));
        all.addAll(varying);
        terms.add(new CompositeFunction("t", all));
    }

    /**
     * Adds the factors of a function that have the variable in them to the list, taking apart
     * products inside products.
     * @param function the function to take apart
     * @param factors the list the factors are added to
     * @return the number the factors are multiplied by
     */
    static double flatten(final UnivariateFunction function, final List<UnivariateFunction> factors) {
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
