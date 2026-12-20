package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Exact largest and smallest values. The numeric value is found first; the exact value is the
 * candidate that agrees with it. Candidates are the function's exact values at the ends of the
 * range and at its turning points, and the exact bounds of its whole range.
 */
public final class ExactExtremes {

    private ExactExtremes() {
    }

    /**
     * {@return the exact largest (or smallest) value of f over its whole domain: the exact bound
     * of its range that the numeric value names; nothing when that value is infinite or has no
     * exact bound}
     * @param f       the function
     * @param largest true for the largest value, false for the smallest
     */
    public static Optional<ExactValue> overDomain(final UnivariateFunction f, final boolean largest) {
        try {
            final double value = largest ? f.getMaxValue() : f.getMinValue();
            return matching(value, f.exactRangeValues().values());
        } catch (UnsupportedOperationException | ArithmeticException e) {
            // the value is not known for this function
            return Optional.empty();
        }
    }

    /**
     * {@return the exact largest (or smallest) value of f over a range; nothing when the numeric
     * value is infinite or no candidate is known to be it}
     * When f is defined on the whole range and every turning point is known exactly (a
     * polynomial, or a quotient of polynomials on a bounded range, whose derivative's zeros all
     * have exact forms), the answer is the largest (or smallest) of the values at the ends and at
     * the turning points. Otherwise the answer is the candidate that
     * equals the numeric value within 1e-9: a value at an end, or an exact bound of the range.
     * @param f       the function
     * @param range   where to look; never null
     * @param largest true for the largest value, false for the smallest
     * @throws IllegalArgumentException when the range is null
     */
    public static Optional<ExactValue> onRange(final UnivariateFunction f, final Range range, final boolean largest) {
        if (range == null) {
            throw new IllegalArgumentException("A range is needed");
        }
        try {
            final double value = largest ? f.getMaxValue(range) : f.getMinValue(range);
            if (!Double.isFinite(value)) {
                return Optional.empty();
            }
            final List<ExactValue> points = new ArrayList<>();
            final boolean endsKnown = addEnd(f, range.getLowerBound(), range.isIncludeLowerBound(), points)
                    & addEnd(f, range.getUpperBound(), range.isIncludeUpperBound(), points);
            final boolean bounded = Double.isFinite(range.getLowerBound()) && Double.isFinite(range.getUpperBound());
            final boolean continuous = f.getDomain().containsAll(RealSet.of(range));
            final Optional<List<ExactNumber>> turning = endsKnown && continuous && (bounded || f instanceof PolynomialFunction)
                    ? known(() -> turningPoints(f)) : Optional.empty();
            if (turning.isPresent()) {
                addValuesInRange(f, turning.get(), range, points);
                if (!points.isEmpty()) {
                    // f is continuous on the range, so its extremes are at the ends or the turning points
                    return Optional.of(largest
                            ? points.stream().max(Comparator.comparingDouble(ExactValue::doubleValue)).orElseThrow()
                            : points.stream().min(Comparator.comparingDouble(ExactValue::doubleValue)).orElseThrow());
                }
            }
            points.addAll(known(() -> Optional.of(f.exactRangeValues().values())).orElse(List.of()));
            return matching(value, points);
        } catch (UnsupportedOperationException | ArithmeticException e) {
            // the value is not known for this function on this range
            return Optional.empty();
        }
    }

    /** {@return the values, or nothing when they are not known for this function} */
    private static <T> Optional<T> known(final Supplier<Optional<T>> values) {
        try {
            return values.get();
        } catch (UnsupportedOperationException e) {
            // no range or derivative known for this function
            return Optional.empty();
        }
    }

    /**
     * {@return whether the value at a finite end of the range (or approached there, at an open end)
     * is known exactly; it is then added} An infinite end adds nothing and counts as known.
     */
    private static boolean addEnd(final UnivariateFunction f, final double end, final boolean included,
                                  final List<ExactValue> candidates) {
        if (Double.isInfinite(end)) {
            return true;
        }
        final Optional<ExactValue> value = ExactNumber.recognize(end)
                .flatMap(x -> included ? f.exactValueAt(x) : f.exactLimit(x));
        value.ifPresent(candidates::add);
        return value.isPresent();
    }

    /** Adds f's exact value at each point inside the range. */
    private static void addValuesInRange(final UnivariateFunction f, final List<ExactNumber> xs, final Range range,
                                         final List<ExactValue> candidates) {
        for (final ExactNumber x : xs) {
            if (range.includes(x.doubleValue())) {
                // a polynomial, or a quotient of polynomials where it is defined, has an exact value at an exact x
                candidates.add(f.exactValueAt(x).orElseThrow());
            }
        }
    }

    /**
     * {@return every zero of f's derivative, worked out exactly, when f is a polynomial or a
     * quotient of polynomials (the zeros of p'q - pq'); nothing when f is another function or a
     * zero has no exact form here}
     */
    static Optional<List<ExactNumber>> turningPoints(final UnivariateFunction f) {
        final Optional<PolynomialFunction> slope;
        if (f instanceof RationalFunction quotient) {
            final Optional<PolynomialFunction> p = ExactBounds.asPolynomial(quotient.getNumerator());
            final Optional<PolynomialFunction> q = ExactBounds.asPolynomial(quotient.getDenominator());
            slope = p.flatMap(top -> q.map(bottom ->
                    derivativeOf(top).multiplyBy(bottom).subtract(top.multiplyBy(derivativeOf(bottom)))));
        } else {
            slope = ExactBounds.asPolynomial(f).map(ExactExtremes::derivativeOf);
        }
        if (slope.isEmpty()) {
            return Optional.empty();
        }
        if (slope.get().getDegree() == 0) {
            return Optional.of(List.of());
        }
        final PolynomialFunction zero = PolynomialFunction.constant(0, "zero", slope.get().getVarName());
        final EquationSolution zeros = new PolynomialEquation(slope.get(), zero).solve();
        return zeros.exactRoots().size() == zeros.roots().size()
                ? Optional.of(List.copyOf(zeros.exactRoots().values())) : Optional.empty();
    }

    private static PolynomialFunction derivativeOf(final PolynomialFunction p) {
        return ExactBounds.asPolynomial(p.derivative()).orElseThrow();
    }

    /** {@return the first candidate within 1e-9 of the value (relative to values above 1)} */
    static Optional<ExactValue> matching(final double value, final Collection<? extends ExactValue> candidates) {
        if (!Double.isFinite(value)) {
            return Optional.empty();
        }
        for (final ExactValue candidate : candidates) {
            if (Math.abs(candidate.doubleValue() - value) <= 1e-9 * Math.max(1, Math.abs(value))) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }
}
