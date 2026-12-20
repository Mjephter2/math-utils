package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/**
 * Finds the exact zeros of a function made of other functions from the exact zeros of its parts.
 */
public final class Zeros {

    /** How close to 0 a value worked out with doubles must be to count as 0. */
    private static final double TOLERANCE = 1e-9;

    private Zeros() {
    }

    /**
     * {@return each exact zero of a part in the window at which the whole function is defined and
     * is 0, as worked out with doubles}
     * @param function the function made of the parts
     * @param window the values of the variable to look at
     * @param parts the functions it is made of
     */
    public static Map<Double, ExactValue> ofParts(final UnivariateFunction function, final Range window,
                                                  final Collection<? extends UnivariateFunction> parts) {
        final Map<Double, ExactValue> candidates = new TreeMap<>();
        for (final UnivariateFunction part : parts) {
            candidates.putAll(part.exactZerosIn(window));
        }
        if (candidates.isEmpty()) {
            return candidates;
        }
        final RealSet domain = domainIn(function, window);
        candidates.keySet().removeIf(x -> !(domain.contains(x) && Math.abs(function.evaluate(x)) <= TOLERANCE));
        return candidates;
    }

    /** {@return where the function is defined in the window, or the whole window when that is not known} */
    private static RealSet domainIn(final UnivariateFunction function, final Range window) {
        try {
            return function.getDomain(window);
        } catch (UnsupportedOperationException e) {
            return RealSet.of(window);
        }
    }
}
