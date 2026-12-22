package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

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
     * {@return where every part is defined within the window} This is the domain within the window
     * of a sum or product of the parts, found even when a part's domain over all reals is not
     * known, as for a part with a sin x denominator.
     * @param window the values of the variable to look at
     * @param parts the functions it is made of
     * @throws UnsupportedOperationException when a part's domain within the window cannot be found
     */
    public static RealSet ofParts(final Range window, final Collection<? extends UnivariateFunction> parts) {
        RealSet domain = RealSet.of(window);
        for (final UnivariateFunction part : parts) {
            domain = domain.intersection(part.getDomain(window));
        }
        return domain;
    }

    /**
     * {@return the x in the window where the function is 0, when they can all be found} They are
     * found when function = 0 can be solved exactly, for sin, cos, tan and cot of a polynomial
     * (see {@link TrigonometricFunction#zerosIn}), for |g| when they are found for g, and for a product when they are found for every factor; for
     * example |sin x| over [-4, 4] gives {-π, 0, π}.
     * @param function the function
     * @param window the values of the variable to look at
     */
    public static Optional<RealSet> zerosIn(final UnivariateFunction function, final Range window) {
        final Optional<RealSet> solved = zerosOf(function);
        if (solved.isPresent()) {
            return Optional.of(solved.get().intersection(RealSet.of(window)));
        }
        if (function instanceof AbsoluteValueFunction absolute) {
            return zerosIn(absolute.getInnerFunction(), window);
        }
        if (function instanceof TrigonometricFunction trigonometric) {
            return trigonometric.zerosIn(window);
        }
        if (function instanceof CompositeFunction product) {
            // a product is 0 where one of its factors is
            RealSet zeros = RealSet.of();
            for (final UnivariateFunction factor : factorsOf(product)) {
                final Optional<RealSet> factorZeros = zerosIn(factor, window);
                if (factorZeros.isEmpty()) {
                    return Optional.empty();
                }
                zeros = zeros.union(factorZeros.get());
            }
            return Optional.of(zeros);
        }
        return Optional.empty();
    }

    /**
     * {@return every factor of a product}
     * @param product the product
     */
    public static List<UnivariateFunction> factorsOf(final CompositeFunction product) {
        return Stream.of(product.getConstantFunctions(), product.getPolynomialFactors(), product.getRadicalFactors(),
                        product.getRationalFunctions(), product.getExponentialFunctions(),
                        product.getTrigonometricFunctions(), product.getOthers())
                .filter(Objects::nonNull)
                .<UnivariateFunction>flatMap(List::stream)
                .toList();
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

    /**
     * {@return every x where the function is 0, found by solving f(x) = 0 exactly: e^x never is,
     * and ln(x) is at x = 1; nothing when the equation cannot be solved exactly}
     * @param function the function
     */
    public static Optional<RealSet> zerosOf(final UnivariateFunction function) {
        try {
            final EquationSolution zeros = GeneralEquation.builder().leftSide(function)
                    .rightSide(new ConstantFunction("zero", 0)).build().solve();
            return Optional.of(zeros.solutionSet());
        } catch (UnsupportedOperationException e) {
            return Optional.empty();
        }
    }
}
