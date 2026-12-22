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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;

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
     * {@return each finite bound of a set mapped to its exact value} A bound takes the nearest known exact
     * value whose double is within a few units in the last place of it; otherwise it is recognized
     * as a fraction ({@link ExactNumber#recognize(double)}); a bound that is neither is left out.
     * @param set the set whose bounds are looked up; never null
     * @param known exact values the bounds may be, such as the exact roots that bound a domain;
     * never null
     */
    public static Map<Double, ExactNumber> of(final RealSet set, final Collection<ExactNumber> known) {
        final Map<Double, ExactNumber> exact = new HashMap<>();
        final Known<ExactNumber> sorted = new Known<>(known);
        for (final Range range : set.getIntervals()) {
            for (final double bound : new double[] {range.getLowerBound(), range.getUpperBound()}) {
                if (Double.isFinite(bound) && !exact.containsKey(bound)) {
                    final Optional<ExactNumber> match = sorted.at(bound);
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
        final Known<ExactValue> sorted = new Known<>(known);
        for (final Range range : set.getIntervals()) {
            for (final double bound : new double[] {range.getLowerBound(), range.getUpperBound()}) {
                if (Double.isFinite(bound) && !exact.containsKey(bound)) {
                    final Optional<ExactValue> match = sorted.at(bound);
                    (match.isPresent() ? match : ExactNumber.recognize(bound)).ifPresent(value -> exact.put(bound, value));
                }
            }
        }
        return exact;
    }

    /**
     * Known exact values, sorted by size so that the one a bound stands for is found without going
     * through all of them.
     * @param <T> the kind of the values
     */
    private static final class Known<T extends ExactValue> {

        /** The doubles of the values, each with the values that have it, in the order given. */
        private final NavigableMap<Double, List<T>> bySize = new TreeMap<>();

        Known(final Collection<? extends T> values) {
            values.forEach(value -> this.bySize.computeIfAbsent(value.doubleValue(), size -> new ArrayList<>(1)).add(value));
        }

        /**
         * {@return the known value that a bound is the double of, when there is one: the nearest, and the
         * first of those given} The double of a number may be a few units in the last place away, that of
         * a power {@value #POWER_TOLERANCE} relative, since it is worked out from an approximate base.
         */
        Optional<T> at(final double bound) {
            final double numberReach = CLOSE_ULPS * Math.ulp(bound);
            final double reach = Math.max(numberReach, POWER_TOLERANCE * Math.abs(bound));
            return this.bySize.subMap(bound - reach, true, bound + reach, true).values().stream().flatMap(List::stream)
                    .filter(value -> !(value instanceof ExactNumber) || distance(value, bound) <= numberReach)
                    .min(Comparator.comparingDouble(value -> distance(value, bound)));
        }

        private static double distance(final ExactValue value, final double bound) {
            return Math.abs(value.doubleValue() - bound);
        }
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
