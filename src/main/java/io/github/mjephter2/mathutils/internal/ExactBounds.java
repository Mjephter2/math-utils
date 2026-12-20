package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Finds the exact values of the finite bounds of a set of real numbers, such as the √2 in
 * (-∞, -√2] ∪ [√2, ∞), so the set can be written with {@link RealSet#toString(Map)}.
 */
public final class ExactBounds {

    /** How many units in the last place a known exact value may be from a bound and still name it. */
    private static final int CLOSE_ULPS = 4;

    /** How far, relative to its size, a bound may be from a known power and still name it. */
    private static final double POWER_TOLERANCE = 1e-12;

    private ExactBounds() {
    }

    /**
     * {@return each finite bound of a set mapped to its exact value} A bound takes the known exact
     * value whose double is within a few units in the last place of it; otherwise it is recognized
     * as a fraction ({@link ExactNumber#recognize(double)}); a bound that is neither is left out.
     * @param set the set whose bounds are looked up; never null
     * @param known exact values the bounds may be, such as the exact roots that bound a domain;
     * never null
     */
    public static Map<Double, ExactNumber> of(final RealSet set, final Collection<ExactNumber> known) {
        final Map<Double, ExactNumber> exact = new HashMap<>();
        for (final Range range : set.getIntervals()) {
            for (final double bound : new double[] {range.getLowerBound(), range.getUpperBound()}) {
                if (Double.isFinite(bound) && !exact.containsKey(bound)) {
                    final Optional<ExactNumber> match = known.stream().filter(value -> close(value, bound)).findFirst();
                    (match.isPresent() ? match : ExactNumber.recognize(bound)).ifPresent(value -> exact.put(bound, value));
                }
            }
        }
        return exact;
    }

    /**
     * {@return each finite bound of a set mapped to its exact value, as {@link #of(RealSet, Collection)}
     * finds it, where the known values may also be powers such as e²}
     * @param set the set whose bounds are looked up; never null
     * @param known exact values the bounds may be; never null
     */
    public static Map<Double, ExactValue> valuesOf(final RealSet set, final Collection<? extends ExactValue> known) {
        final Map<Double, ExactValue> exact = new HashMap<>();
        for (final Range range : set.getIntervals()) {
            for (final double bound : new double[] {range.getLowerBound(), range.getUpperBound()}) {
                if (Double.isFinite(bound) && !exact.containsKey(bound)) {
                    final Optional<ExactValue> match = known.stream().filter(value -> close(value, bound))
                            .map(ExactValue.class::cast).findFirst();
                    (match.isPresent() ? match : ExactNumber.recognize(bound)).ifPresent(value -> exact.put(bound, value));
                }
            }
        }
        return exact;
    }

    /**
     * {@return whether the bound is the value's double: within a few units in the last place for a
     * number, or within {@value #POWER_TOLERANCE} relative for a power, whose double is worked out
     * from an approximate base}
     */
    private static boolean close(final ExactValue value, final double bound) {
        final double difference = Math.abs(value.doubleValue() - bound);
        return value instanceof ExactNumber ? difference <= CLOSE_ULPS * Math.ulp(bound)
                : difference <= POWER_TOLERANCE * Math.abs(bound);
    }

    /**
     * {@return the roots of a function worked out exactly, when it is a polynomial (a constant, or
     * a product that multiplies out to one) whose coefficients are known exactly; empty otherwise}
     * @param function the function; never null
     */
    public static List<ExactNumber> rootsOf(final UnivariateFunction function) {
        final Optional<PolynomialFunction> polynomial = asPolynomial(function);
        if (polynomial.isEmpty() || polynomial.get().getDegree() == 0) {
            return List.of();
        }
        final PolynomialFunction zero = PolynomialFunction.constant(0, "zero", polynomial.get().getVarName());
        return List.copyOf(new PolynomialEquation(polynomial.get(), zero).solve().exactRoots().values());
    }

    /**
     * {@return the function as a polynomial: a polynomial, a constant, or a product of those; empty
     * for any other function}
     * @param function the function; never null
     */
    public static Optional<PolynomialFunction> asPolynomial(final UnivariateFunction function) {
        if (function instanceof PolynomialFunction polynomial) {
            return Optional.of(polynomial);
        } else if (function instanceof ConstantFunction constant) {
            return Optional.of(PolynomialFunction.constant(constant.getValue(), constant.getFuncName(), "x"));
        } else if (function instanceof CompositeFunction product) {
            return product.asPolynomial();
        }
        return Optional.empty();
    }

    /**
     * {@return the exact values of the finite bounds of the given functions' domains, together}
     * @param functions the functions; never null
     */
    public static List<ExactNumber> domainValuesOf(final Collection<? extends UnivariateFunction> functions) {
        final List<ExactNumber> values = new ArrayList<>();
        functions.forEach(function -> values.addAll(function.exactDomainValues().values()));
        return values;
    }
}
