package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.Asymptotes;
import io.github.mjephter2.mathutils.calculus.univariate.Limits;
import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The range of a function that is continuous on each interval of its domain, found with calculus:
 * on each interval the function takes every value between its smallest and largest, and those are
 * among its values at the turning points (where f'(x) = 0), its values where it has no slope, as |x|
 * and x^(2/3) at 0, its values at the closed ends, and its limits at the open or infinite ends. A limit that is the smallest or largest value is not taken
 * unless a turning point or a closed end gives it too. So x·e^(-x) has the range (-∞, e^(-1)], with
 * its turning point at x = 1 and its limits -∞ and 0, and x·ln(x) has [-e^(-1), ∞).
 *
 * <p>The turning points come from solving f'(x) = 0 exactly with {@link GeneralEquation}, which
 * gives every solution or throws, so none are missed. For a quotient f/g only the numerator of
 * its derivative, f'g - fg', is set to 0, so ln(x)/x turns where 1 - ln(x) = 0, at x = e. The
 * points with no slope are the ends of the pieces of the domain of f'.
 */
public final class CalculusRange {

    /** Values this close, relative to their size, are the same value. */
    private static final double SAME = 1e-9;

    private CalculusRange() {
    }

    /**
     * The range and the exact values it was found from.
     * @param range the range
     * @param known the exact values at the turning points and where the function has no slope
     */
    public record Result(RealSet range, List<ExactValue> known) {

        /** {@return the exact values of the range's finite bounds, where they are known} */
        public Map<Double, ExactValue> exactValues() {
            return ExactBounds.valuesOf(this.range, this.known);
        }
    }

    /**
     * {@return the range of the function, or nothing when f'(x) = 0 cannot be solved exactly, f' is
     * 0 on a whole interval, the domain of f' cannot be found, or a limit at an end of the domain does not exist}
     * Nothing is found either for a function with a step function in it, which jumps inside its domain;
     * any other function must be continuous on each interval of its domain.
     * @param function the function
     */
    public static Optional<Result> of(final UnivariateFunction function) {
        if (Steps.in(function)) {
            return Optional.empty();
        }
        final EquationSolution turning;
        final Map<Double, Optional<ExactValue>> points = new TreeMap<>();
        try {
            final UnivariateFunction slope = function.derivative();
            final Map<Double, ? extends ExactValue> exactEnds = slope.exactDomainValues();
            for (final Range piece : slope.getDomain().getIntervals()) {
                for (final double end : new double[] {piece.getLowerBound(), piece.getUpperBound()}) {
                    points.put(end, Optional.ofNullable(exactEnds.get(end)));
                }
            }
            turning = GeneralEquation.builder().leftSide(slopeZeros(function))
                    .rightSide(new ConstantFunction("zero", 0)).build().solve();
        } catch (UnsupportedOperationException | ArithmeticException e) {
            return Optional.empty();
        }
        if (!turning.intervals().isEmpty()) {
            return Optional.empty();
        }
        final Map<Double, ExactValue> exactRoots = turning.exactValues();
        turning.roots().keySet().forEach(x -> points.put(x, Optional.ofNullable(exactRoots.get(x))));
        final List<ExactValue> known = new ArrayList<>();
        final List<Range> parts = new ArrayList<>();
        try {
            for (final Range interval : function.getDomain().getIntervals()) {
                parts.add(rangeOn(function, interval, points, known));
            }
        } catch (ArithmeticException e) {
            return Optional.empty();
        }
        return Optional.of(new Result(RealSet.of(parts), known));
    }

    /**
     * {@return a function that is 0 exactly where the slope of the function is 0, inside its domain:
     * f' itself, or for a quotient f/g the numerator f'g - fg' of its derivative, since the
     * denominator g² is never 0 inside the domain}
     */
    private static UnivariateFunction slopeZeros(final UnivariateFunction function) {
        if (!(function instanceof RationalFunction quotient)) {
            return function.derivative();
        }
        final UnivariateFunction f = quotient.getNumerator();
        final UnivariateFunction g = quotient.getDenominator();
        final String varName = function.getVarName();
        return ComplexFunction.builder().funcName("f'g - fg'").varName(varName)
                .functions(new LinkedList<>(List.of(
                        new CompositeFunction("f'g", List.of(f.derivative(), g)),
                        new CompositeFunction("-fg'", List.of(new ConstantFunction("-1", -1), f, g.derivative())))))
                .build();
    }

    /** A value the function takes, or a limit it only comes near. */
    private record Candidate(double value, boolean taken) {
    }

    /**
     * {@return the range of the function on one interval of its domain}
     * @param function the function
     * @param interval the interval
     * @param points the x where the slope is 0 or not defined, each with its exact value when known
     * @param known the list the exact values of the function at those points are added to
     */
    private static Range rangeOn(final UnivariateFunction function, final Range interval,
            final Map<Double, Optional<ExactValue>> points, final List<ExactValue> known) {
        final double low = interval.getLowerBound();
        final double high = interval.getUpperBound();
        final List<Candidate> candidates = new ArrayList<>();
        candidates.add(end(function, low, interval.isIncludeLowerBound(), true));
        candidates.add(end(function, high, interval.isIncludeUpperBound(), false));
        for (final Map.Entry<Double, Optional<ExactValue>> point : points.entrySet()) {
            final double x = point.getKey();
            if (RealSet.of(interval).contains(x)) {
                final Optional<ExactValue> value = point.getValue().flatMap(function::exactValueAt);
                value.ifPresent(known::add);
                candidates.add(new Candidate(value.map(ExactValue::doubleValue).orElseGet(() -> function.evaluate(x)), true));
            }
        }
        final Candidate least = candidates.stream().min((a, b) -> Double.compare(a.value(), b.value())).orElseThrow();
        final Candidate most = candidates.stream().max((a, b) -> Double.compare(a.value(), b.value())).orElseThrow();
        return new Range(least.value(), most.value(), isTaken(least, candidates), isTaken(most, candidates));
    }

    /** {@return the value at a closed end, or the limit at an open or infinite end} */
    private static Candidate end(final UnivariateFunction function, final double x, final boolean closed,
            final boolean lower) {
        if (closed) {
            final double value = function.evaluate(x);
            if (!Double.isNaN(value)) {
                return new Candidate(value, true);
            }
            // an end such as √3 is rounded, and √(x³ - 3x) is not defined at the double just below it
            return new Candidate(lower ? Limits.right(function, x) : Limits.left(function, x), true);
        }
        if (Double.isInfinite(x)) {
            return new Candidate(Limits.atInfinity(function, lower ? Asymptotes.End.LEFT : Asymptotes.End.RIGHT), false);
        }
        return new Candidate(lower ? Limits.right(function, x) : Limits.left(function, x), false);
    }

    /** {@return whether the function takes this smallest or largest value somewhere} */
    private static boolean isTaken(final Candidate extreme, final List<Candidate> candidates) {
        return Double.isFinite(extreme.value()) && candidates.stream().anyMatch(candidate -> candidate.taken()
                && Math.abs(candidate.value() - extreme.value()) <= SAME * Math.max(1, Math.abs(extreme.value())));
    }
}
