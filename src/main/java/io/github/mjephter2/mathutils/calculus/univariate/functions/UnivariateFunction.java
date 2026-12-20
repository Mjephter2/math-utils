package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.internal.ExactExtremes;
import io.github.mjephter2.mathutils.internal.ExactLimits;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
import io.github.mjephter2.mathutils.internal.NumericLimit;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A real-valued function of one variable, such as f(x) = x² + 1. It is a
 * {@link MultivariateFunction} with a single variable (or none, for a constant), so it can be used
 * wherever a function of any number of variables is expected.
 */
public interface UnivariateFunction extends MultivariateFunction {

    /**
     * {@return the name of the function, such as "f"}
     */
    @Override
    String getFuncName();

    /**
     * {@return the name of the variable, such as "x", or null for a constant, which has none}
     */
    String getVarName();

    /**
     * {@return the function's single variable, or no variables for a constant}
     */
    @Override
    default Set<Variable> getVariables() {
        return this.getVarName() == null ? Set.of() : Set.of(new Variable(this.getVarName()));
    }

    /**
     * {@return the value at the given value of the function's variable; values for other variables are
     * ignored} A constant needs no value.
     * @throws IllegalArgumentException when the function's variable has no value
     */
    @Override
    default double evaluate(final Map<Variable, Double> values) {
        if (this.getVarName() == null) {
            return this.evaluate(0.0);
        }
        final Double value = values.get(new Variable(this.getVarName()));
        if (value == null) {
            throw new IllegalArgumentException("Missing a value for " + this.getVarName());
        }
        return this.evaluate(value);
    }

    /**
     * {@return the derivative when the variable is the function's own, and 0 otherwise; see
     * {@link #derivative(String)}}
     */
    @Override
    default UnivariateFunction partialDerivative(final Variable variable) {
        return this.derivative(variable.getName());
    }

    /**
     * {@return the kind of function, such as polynomial or trigonometric}
     */
    FunctionType getFuncType();

    /**
     * {@return the values of the variable where the function is defined, such as (-∞, 0) ∪ (0, ∞) for 1/x}
     * The gaps of tan, sec, cot and csc, which repeat without end, are not taken out here, since a
     * set of finitely many intervals cannot hold them; {@link #getDomain(Range)} takes them out
     * within a window.
     */
    RealSet getDomain();

    /**
     * {@return the values of the variable in a window where the function is defined, with every gap
     * there taken out, including those of tan, sec, cot and csc: tan x over [0, 4] gives
     * [0, π/2) ∪ (π/2, 4]} By default this is {@link #getDomain()} cut down to the window; a
     * function made of other functions also takes out the gaps each of them has in the window.
     * @param window the values of the variable to look at
     * @throws UnsupportedOperationException when {@link #getDomain()} does
     */
    default RealSet getDomain(final Range window) {
        return getDomain().intersection(RealSet.of(window));
    }

    /**
     * {@return the values the function takes over its domain, such as [-1, 1] for sin x}
     */
    @Override
    RealSet getRange();

    /**
     * {@return the exact values of the finite bounds of {@link #getDomain()}, such as the √2 in
     * (-∞, -√2) ∪ (√2, ∞) for ln(x² - 2), for writing the domain with
     * {@link RealSet#toString(Map)}; a bound with no known exact value is left out}
     * By default a bound is recognized as a fraction when it is one ({@link ExactNumber#recognize(double)});
     * functions whose domain is bounded by the roots of a polynomial also give those roots exactly.
     * @throws UnsupportedOperationException when {@link #getDomain()} does
     */
    default Map<Double, ExactNumber> exactDomainValues() {
        return ExactBounds.of(getDomain(), List.of());
    }

    /**
     * {@return the exact values of the finite bounds of {@link #getDomain(Range)} in a window, such
     * as π/2 in [0, π/2) ∪ (π/2, 4] for tan x over [0, 4], for writing that set with
     * {@link RealSet#toString(Map)}; a bound with no known exact value is left out} By default
     * these are the bounds {@link #exactDomainValues()} gives, and fractions; a function made of
     * other functions also gives the exact values of their gaps.
     * @param window the values of the variable to look at
     * @throws UnsupportedOperationException when {@link #getDomain(Range)} does
     */
    default Map<Double, ExactValue> exactDomainValues(final Range window) {
        return ExactBounds.valuesOf(getDomain(window), exactDomainValues().values());
    }

    /**
     * {@return zeros of the function in a window that are known exactly, each keyed by its value as
     * a double, such as 0, π and 2π for sin x over [0, 7]} Zeros with no known exact value are
     * left out, so the map can miss zeros that a numeric search finds. By default it is empty;
     * sin, cos, tan and cot of a linear a·x + b with a and b known exactly give their zeros, and
     * products, sums and quotients give the zeros of their parts where the whole is 0.
     * @param window the values of the variable to look at
     * @throws IllegalArgumentException when the window holds too many zeros to list
     */
    default Map<Double, ExactValue> exactZerosIn(final Range window) {
        return Map.of();
    }

    /**
     * {@return the exact values of the finite bounds of {@link #getRange()}, such as the -1/3 in
     * [-1/3, ∞) for 3x² - 2x, for writing the range with {@link RealSet#toString(Map)}; a bound
     * with no known exact value is left out}
     * By default a bound is recognized as a fraction when it is one ({@link ExactNumber#recognize(double)}).
     * @throws UnsupportedOperationException when {@link #getRange()} does
     */
    default Map<Double, ExactValue> exactRangeValues() {
        return ExactBounds.valuesOf(getRange(), List.of());
    }

    /**
     * {@return the value of the function at an exact x, worked out exactly, such as √2 for √x at 2,
     * e² for eˣ at 2, or 7/12 for x² + 1/3 at 1/2; nothing where the function is not defined at x,
     * or where its value has no exact form that {@link ExactNumber} or
     * {@link io.github.mjephter2.mathutils.core.ExactPower} can hold (ln(2), √2 + √3, or the sine
     * of any x but 0)} The coefficients and constants in the function must be known exactly
     * ({@link ExactNumber#recognize(double)}); a function with π in it gives nothing. By default
     * nothing is known exactly.
     * @param x the value of the variable; never null
     * @throws IllegalArgumentException when x is null
     */
    default Optional<ExactValue> exactValueAt(final ExactNumber x) {
        if (x == null) {
            throw new IllegalArgumentException("An exact number is needed");
        }
        return Optional.empty();
    }

    /**
     * {@return the value of the function at an exact x that may be a power, such as e^(-1), worked
     * out exactly, such as -e^(-1) for x·ln(x) at e^(-1) or e^(-2) for x² there} An x that is an
     * {@link ExactNumber} gives {@link #exactValueAt(ExactNumber)}. At a power, polynomials,
     * logarithms of base e or of a fraction, constants, and their sums, products and quotients are
     * worked out, when the result can be held exactly (e² + e cannot); by default nothing is known.
     * @param x the value of the variable; never null
     * @throws IllegalArgumentException when x is null
     */
    default Optional<ExactValue> exactValueAt(final ExactValue x) {
        if (x == null) {
            throw new IllegalArgumentException("An exact value is needed");
        }
        return x instanceof ExactNumber number ? exactValueAt(number) : Optional.empty();
    }

    /**
     * The value of the function at x: NaN where it is not defined, or ±∞ at some singularities.
     * A constant has the same value at every x.
     * @param x the value of the variable
     * @return the value of the function at x
     */
    double evaluate(double x);

    /**
     * Simplifies / reduces the function
     * @return the simplified function
     */
    @Override
    UnivariateFunction simplify();

    /**
     * {@return the derivative of the function with respect to its variable}
     */
    UnivariateFunction derivative();

    /**
     * {@return the derivative of the function with respect to the given variable}
     * @param variable the variable to differentiate by
     */
    default UnivariateFunction derivative(final String variable) {
        if (variable.equals(this.getVarName())) {
            return derivative();
        }
        return ConstantFunction.zeroFunction();
    }

    /**
     * {@return an antiderivative of the function with respect to its variable; the constant of
     * integration (+ C) is left out}
     */
    UnivariateFunction integral();

    /**
     * Returns the definite integral of the function with respect to its independent variable
     * over [lowerBound, upperBound].
     *
     * <p>By default this is approximated numerically with
     * {@link NumericIntegration#integrate(UnivariateFunction, double, double)} (adaptive Simpson's rule,
     * absolute error around 1e-10). Classes that know an exact antiderivative override it.</p>
     *
     * <p>Reversed bounds give the negated value and equal bounds give 0.</p>
     *
     * <p>Each use of the numeric fallback is logged through {@code java.util.logging}: once at
     * INFO per function class, and at FINE on every call (see {@code NumericFallbackLog}).</p>
     *
     * @param lowerBound lower bound of integration (finite)
     * @param upperBound upper bound of integration (finite)
     * @return the value of the definite integral
     * @throws IllegalArgumentException if a bound is not finite
     * @throws ArithmeticException      if the function is not finite (undefined, or a singularity)
     *                                  somewhere in the interval
     * Any exception thrown by {@link #evaluate(double)} inside the interval is passed on unchanged.
     */
    default double integral(final double lowerBound, final double upperBound) {
        NumericFallbackLog.definiteIntegral(this, lowerBound, upperBound);
        return NumericIntegration.integrate(this, lowerBound, upperBound);
    }

    /**
     * {@return the definite integral over [a, b] worked out exactly, as F(b) - F(a) for the
     * antiderivative F = {@link #integral()}, such as 1/3 for x² over [0, 1] or e - 1 for eˣ over
     * [0, 1]; nothing when F(a) or F(b) has no exact value, their difference has no exact form
     * here (e² - e), F is not known, or the function is not defined on all of [a, b]} As a check
     * that F holds over the whole interval, the result must agree with the numeric
     * {@link #integral(double, double)}; a function with a jump or a singularity in [a, b] gives
     * nothing.
     * @param lowerBound a; never null
     * @param upperBound b; never null
     * @throws IllegalArgumentException when a bound is null
     */
    default Optional<ExactValue> exactIntegral(final ExactNumber lowerBound, final ExactNumber upperBound) {
        return exactIntegral((ExactValue) lowerBound, (ExactValue) upperBound);
    }

    /**
     * {@return the definite integral over [a, b] worked out exactly, as
     * {@link #exactIntegral(ExactNumber, ExactNumber)} does, for bounds that may also be powers or
     * multiples of π, such as 2 for sin x over [0, π] or 1/2 for cos x over [0, π/6]}
     * @param lowerBound a; never null
     * @param upperBound b; never null
     * @throws IllegalArgumentException when a bound is null
     */
    default Optional<ExactValue> exactIntegral(final ExactValue lowerBound, final ExactValue upperBound) {
        if (lowerBound == null || upperBound == null) {
            throw new IllegalArgumentException("Exact bounds are needed");
        }
        try {
            final double a = lowerBound.doubleValue();
            final double b = upperBound.doubleValue();
            if (!getDomain().containsAll(RealSet.of(Range.closed(Math.min(a, b), Math.max(a, b))))) {
                return Optional.empty();
            }
            final UnivariateFunction antiderivative = integral();
            final Optional<ExactValue> upper = antiderivative.exactValueAt(upperBound);
            final Optional<ExactValue> lower = antiderivative.exactValueAt(lowerBound);
            if (upper.isEmpty() || lower.isEmpty()) {
                return Optional.empty();
            }
            final Optional<ExactValue> difference = ExactArithmetic.add(upper.get(), ExactArithmetic.negate(lower.get()));
            final double numeric = NumericIntegration.integrate(this, a, b);
            return difference.filter(value -> Math.abs(value.doubleValue() - numeric)
                    <= 1e-6 * Math.max(1, Math.abs(numeric)));
        } catch (UnsupportedOperationException | ArithmeticException e) {
            // F is not known, or the function is not finite somewhere in [a, b]
            return Optional.empty();
        }
    }

    /**
     * Returns the two-sided limit of the function as its variable approaches {@code value}.
     *
     * <p>By default this is approximated numerically with
     * {@link NumericLimit#limit(UnivariateFunction, double)}: both sides are approached with shrinking
     * steps and Richardson extrapolation, without evaluating the function at {@code value}
     * itself. Classes that know the exact limit override it.</p>
     *
     * <p>Each use of the numeric fallback is logged through {@code java.util.logging}: once at
     * INFO per function class, and at FINE on every call (see {@code NumericFallbackLog}).</p>
     *
     * @param value the finite point approached
     * @return the limit, possibly {@code ±Infinity} when both sides grow without bound the same way
     * @throws IllegalArgumentException if {@code value} is not finite
     * @throws ArithmeticException      if the limit does not exist (the two sides differ, a side
     *                                  is undefined, or the values never settle)
     */
    default double limit(final double value) {
        NumericFallbackLog.limit(this, value);
        return NumericLimit.limit(this, value);
    }

    /**
     * {@return the two-sided limit at an exact point, worked out exactly, such as √2 for √x at 2,
     * 2 for (x² - 1)/(x - 1) at 1, or 1/2 for (1 - cos x)/x² at 0; nothing when the limit does
     * not exist, is infinite, or has no exact form here} By default the limit is the function's
     * exact value at the point ({@link #exactValueAt(ExactNumber)}); a quotient whose top and
     * bottom are both 0 there uses L'Hôpital's rule. As a check, the result must agree with the
     * numeric {@link #limit(double)}, so a jump or a hole with no exact value gives nothing.
     * @param point the point approached; never null
     * @throws IllegalArgumentException when the point is null
     */
    default Optional<ExactValue> exactLimit(final ExactNumber point) {
        return ExactLimits.agreeing(this, point, () -> exactValueAt(point));
    }

    /**
     * The function's expression alone, such as {@code x² + 1} for f(x) = x² + 1. Every function's
     * {@code toString()} gives the whole definition, such as {@code f(x) = x² + 1}.
     * @return the expression
     */
    String formula();

    /**
     * The same function under another name. Functions cannot be changed, so the copy shares its
     * parts with this one.
     * @param newFuncName the name of the copy, such as "g"
     * @return the function with the new name
     */
    UnivariateFunction withName(String newFuncName);

    /**
     * Returns true if the given function is equal to this function
     */
    boolean equals(Object other);

    /**
     * {@return the largest value of the function over its domain}
     */
    double getMaxValue();

    /**
     * {@return the largest value of the function over the given range}
     * @param range the range to search
     */
    double getMaxValue(final Range range);

    /**
     * {@return the smallest value of the function over its domain}
     */
    double getMinValue();

    /**
     * {@return the smallest value of the function over the given range}
     * @param range the range to search
     */
    double getMinValue(final Range range);

    /**
     * {@return the largest value of the function over its domain, exactly, such as 9/4 for
     * 2 + x - x² or 1 for sin(x); nothing when the largest value is infinite, not known, or has no
     * exact form here} It is the exact top bound of the range ({@link #exactRangeValues()}) that
     * {@link #getMaxValue()} names.
     */
    default Optional<ExactValue> exactMaxValue() {
        return ExactExtremes.overDomain(this, true);
    }

    /**
     * {@return the largest value of the function over a range, exactly, such as 2 for x³ - 3x on
     * [-2, 2] or 1/2 for x/(x² + 1) on [0, 5]; nothing when it is infinite, not known, or has no
     * exact form here} The value must agree with {@link #getMaxValue(Range)}; candidates are the
     * exact values at the ends of the range and at the turning points (where the derivative is 0,
     * when it is a polynomial or the function is a quotient of polynomials), and the exact bounds
     * of {@link #getRange()}.
     * @param range the range to search; never null
     * @throws IllegalArgumentException when the range is null
     */
    default Optional<ExactValue> exactMaxValue(final Range range) {
        return ExactExtremes.onRange(this, range, true);
    }

    /**
     * {@return the smallest value of the function over its domain, exactly, such as -1/3 for
     * 3x² - 2x; nothing when it is infinite, not known, or has no exact form here} See
     * {@link #exactMaxValue()}.
     */
    default Optional<ExactValue> exactMinValue() {
        return ExactExtremes.overDomain(this, false);
    }

    /**
     * {@return the smallest value of the function over a range, exactly; nothing when it is
     * infinite, not known, or has no exact form here} See {@link #exactMaxValue(Range)}.
     * @param range the range to search; never null
     * @throws IllegalArgumentException when the range is null
     */
    default Optional<ExactValue> exactMinValue(final Range range) {
        return ExactExtremes.onRange(this, range, false);
    }
}
