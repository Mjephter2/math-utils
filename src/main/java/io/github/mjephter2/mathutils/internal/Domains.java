package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Works out where a function made of other functions is defined within a window.
 */
public final class Domains {

    private Domains() {
    }

    /**
     * {@return the function's own domain within the window, without the gaps any of its parts has
     * there} A part's gaps that a set of intervals cannot hold for all x, such as those of tan x,
     * are taken out this way.
     * @param function the function made of the parts
     * @param window the values of the variable to look at
     * @param parts the functions it is made of
     * @throws UnsupportedOperationException when the function's or a part's domain cannot be found
     */
    public static RealSet within(final UnivariateFunction function, final Range window,
                                 final Collection<? extends UnivariateFunction> parts) {
        RealSet domain = function.getDomain().intersection(RealSet.of(window));
        for (final UnivariateFunction part : parts) {
            domain = domain.intersection(part.getDomain(window));
        }
        return domain;
    }

    /**
     * {@return the exact value of each finite bound of {@link #within}'s set that has one: the
     * function's own exact domain bounds, and those each part gives within the window, such as π/2
     * for a gap of tan x}
     * @param function the function made of the parts
     * @param window the values of the variable to look at
     * @param parts the functions it is made of
     * @throws UnsupportedOperationException when the function's or a part's domain cannot be found
     */
    public static Map<Double, ExactValue> exactWithin(final UnivariateFunction function, final Range window,
                                                      final Collection<? extends UnivariateFunction> parts) {
        final List<ExactValue> known = new ArrayList<>(function.exactDomainValues().values());
        for (final UnivariateFunction part : parts) {
            known.addAll(part.exactDomainValues(window).values());
        }
        return ExactBounds.valuesOf(function.getDomain(window), known);
    }
}
