package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.roots.RootFinding;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Where a function is defined within a window, worked out numerically when it cannot be worked out
 * exactly, as for 1/(x + sin(x)) and √(arctan(x)).
 *
 * <p>A function can only start or stop being defined at a zero of a denominator or of the body of a
 * root or logarithm, at an asymptote of tan, cot, sec or csc, or at an end of the domain of one of
 * its parts. Those x cut the window into pieces, and a piece belongs to the domain when the
 * function has a value at its middle. The zeros are found with {@link RootFinding#rootsIn}, so its
 * limits apply: two cuts closer together than one of its steps can be missed.
 */
public final class NumericDomains {

    /** How near 0 a denominator or body must come at a turning point for that to be a zero it only touches. */
    private static final double TOUCHES = 1e-12;

    private NumericDomains() {
    }

    /**
     * {@return where the function is defined within the window: {@link UnivariateFunction#getDomain(Range)}
     * where it is known, and otherwise the domain found numerically} The asymptotes of tan, cot, sec
     * and csc of anything but a polynomial, such as tan(√x), are only found numerically.
     * @param function the function
     * @param window the values of the variable to look at, closed and with finite bounds
     */
    public static RealSet within(final UnivariateFunction function, final Range window) {
        return known(function, window).orElseGet(() -> numeric(function, window));
    }

    /** {@return the function's own domain within the window, or nothing when it cannot give all its gaps} */
    private static Optional<RealSet> known(final UnivariateFunction function, final Range window) {
        if (hasOtherAsymptotes(function)) {
            return Optional.empty();
        }
        try {
            return Optional.of(function.getDomain(window));
        } catch (UnsupportedOperationException e) {
            return Optional.empty();
        }
    }

    /** {@return whether tan, cot, sec or csc of something other than a polynomial is in the function} */
    private static boolean hasOtherAsymptotes(final UnivariateFunction function) {
        return function instanceof TrigonometricFunction trigonometric && hasAsymptotes(trigonometric)
                && !(trigonometric.getInnerFunction() instanceof PolynomialFunction)
                || partsOf(function).stream().anyMatch(NumericDomains::hasOtherAsymptotes);
    }

    /** {@return whether the function is tan, cot, sec or csc} */
    private static boolean hasAsymptotes(final TrigonometricFunction function) {
        return function.getTrigonometricFunctionType() != TrigonometricFunctionType.SINE
                && function.getTrigonometricFunctionType() != TrigonometricFunctionType.COSINE;
    }

    private static RealSet numeric(final UnivariateFunction function, final Range window) {
        final Map<Double, Boolean> cuts = new TreeMap<>();
        cuts.put(window.getLowerBound(), true);
        cuts.put(window.getUpperBound(), true);
        addCuts(function, window, cuts, new HashSet<>());
        // 1/⌊x⌋ has no value from 0 up to 1, and starts and stops having one where ⌊x⌋ jumps
        Steps.places(function, window.getLowerBound(), window.getUpperBound()).forEach(x -> add(cuts, x, true));
        final List<Range> pieces = new ArrayList<>();
        Map.Entry<Double, Boolean> start = null;
        for (final Map.Entry<Double, Boolean> end : cuts.entrySet()) {
            if (start != null) {
                final double low = start.getKey();
                final double high = end.getKey();
                if (hasValue(function, low + (high - low) / 2)) {
                    pieces.add(new Range(low, high, start.getValue() && hasValue(function, low),
                            end.getValue() && hasValue(function, high)));
                }
            }
            start = end;
        }
        return RealSet.of(pieces);
    }

    /**
     * Adds the x in the window where the function can start or stop being defined, each with whether
     * the function may have a value there: it has none where a denominator is 0.
     * @param seen the functions whose cuts have been added, as a derivative repeats the same parts
     */
    private static void addCuts(final UnivariateFunction function, final Range window, final Map<Double, Boolean> cuts,
                                final Set<UnivariateFunction> seen) {
        if (!seen.add(function)) {
            return;
        }
        final Optional<RealSet> known = known(function, window);
        if (known.isPresent()) {
            for (final Range piece : known.get().getIntervals()) {
                add(cuts, piece.getLowerBound(), piece.isIncludeLowerBound());
                add(cuts, piece.getUpperBound(), piece.isIncludeUpperBound());
            }
            return;
        }
        // its domain comes from the domains of its parts and its own gaps
        for (final UnivariateFunction part : partsOf(function)) {
            addCuts(part, window, cuts, seen);
        }
        if (function instanceof RationalFunction quotient) {
            addZeros(quotient.getDenominator(), window, false, cuts);
        } else if (function instanceof LogFunction logarithm) {
            addZeros(logarithm.getBody(), window, false, cuts);
        } else if (function instanceof RadicalFunction root) {
            addZeros(root.getBody(), window, true, cuts);
        } else if (function instanceof TrigonometricFunction trigonometric && hasAsymptotes(trigonometric)) {
            addZeros(denominatorOf(trigonometric), window, false, cuts);
        }
    }

    /** {@return the functions the function is made of, none when it is not made of others} */
    static List<? extends UnivariateFunction> partsOf(final UnivariateFunction function) {
        if (function instanceof RationalFunction quotient) {
            return List.of(quotient.getNumerator(), quotient.getDenominator());
        } else if (function instanceof LogFunction logarithm) {
            return List.of(logarithm.getBody());
        } else if (function instanceof RadicalFunction root) {
            return List.of(root.getBody());
        } else if (function instanceof TrigonometricFunction trigonometric) {
            return List.of(trigonometric.getInnerFunction());
        } else if (function instanceof ArcTangentFunction arcTangent) {
            return List.of(arcTangent.getInnerFunction());
        } else if (function instanceof AbsoluteValueFunction absolute) {
            return List.of(absolute.getInnerFunction());
        } else if (function instanceof StepFunction step) {
            return List.of(step.getInnerFunction());
        } else if (function instanceof ExponentialFunction power) {
            return List.of(power.getExponent());
        } else if (function instanceof CompositeFunction product) {
            return Domains.factorsOf(product);
        } else if (function instanceof ComplexFunction sum) {
            return sum.getFunctions();
        }
        return List.of();
    }

    /** {@return cos u for tan u and sec u, and sin u for the others, whose zeros are gaps of cot u and csc u} */
    private static UnivariateFunction denominatorOf(final TrigonometricFunction function) {
        final TrigonometricFunctionType type = switch (function.getTrigonometricFunctionType()) {
            case TANGENT, SECANT -> TrigonometricFunctionType.COSINE;
            default -> TrigonometricFunctionType.SINE;
        };
        return TrigonometricFunction.builder().funcName("d").varName(function.getVarName())
                .trigonometricFunctionType(type).innerFunction(function.getInnerFunction()).build();
    }

    /** Adds the zeros of a function in the window, also those it touches without changing sign. */
    private static void addZeros(final UnivariateFunction function, final Range window, final boolean mayHaveValue,
                                 final Map<Double, Boolean> cuts) {
        if (function instanceof CompositeFunction product) {
            // a product is 0 where one of its factors is
            Domains.factorsOf(product).forEach(factor -> addZeros(factor, window, mayHaveValue, cuts));
            return;
        }
        if (function instanceof AbsoluteValueFunction absolute) {
            addZeros(absolute.getInnerFunction(), window, mayHaveValue, cuts);
            return;
        }
        final double from = window.getLowerBound();
        final double to = window.getUpperBound();
        RootFinding.rootsIn(function, from, to).forEach(x -> add(cuts, x, mayHaveValue));
        for (final double x : RootFinding.rootsIn(function.derivative(), from, to)) {
            if (Math.abs(valueAt(function, x)) <= TOUCHES) {
                add(cuts, x, mayHaveValue);
            }
        }
    }

    private static void add(final Map<Double, Boolean> cuts, final double x, final boolean mayHaveValue) {
        cuts.merge(x, mayHaveValue, Boolean::logicalAnd);
    }

    /** {@return whether f(x) is a finite number} */
    private static boolean hasValue(final UnivariateFunction function, final double x) {
        return Double.isFinite(valueAt(function, x));
    }

    /** {@return f(x), or NaN where f cannot be worked out there} */
    private static double valueAt(final UnivariateFunction function, final double x) {
        try {
            return function.evaluate(x);
        } catch (RuntimeException e) {
            return Double.NaN;
        }
    }
}
