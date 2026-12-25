package io.github.mjephter2.mathutils.calculus.univariate.functions.specials;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.internal.NumericExtremes;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A step function: the value of another function rounded to a whole number, always down (the floor,
 * ⌊g(x)⌋) or always up (the ceiling, ⌈g(x)⌉). Its graph is flat, with a jump wherever g(x) passes a
 * whole number: ⌊x⌋ is 2 from x = 2 up to, but not including, x = 3, where it jumps to 3.
 *
 * @since 2.0.0
 */
public final class StepFunction implements UnivariateFunction {

    /** Which way a step function rounds. */
    public enum Rounding {
        /** Down to the nearest whole number that is not larger, the floor: ⌊2.7⌋ = 2 and ⌊-2.7⌋ = -3. */
        DOWN,
        /** Up to the nearest whole number that is not smaller, the ceiling: ⌈2.2⌉ = 3 and ⌈-2.2⌉ = -2. */
        UP
    }

    /** The most values {@link #getRange()} lists. */
    public static final int MAX_VALUES = 1_000;

    /**
     * How close to a whole number, relative to its size, a value worked out with doubles must be to
     * count as that number: x/49 at x = 49 comes out just below 1, and its floor is 1, not 0.
     */
    private static final double ROUNDING_NOISE = 1e-12;

    /** The largest difference from a whole number that is taken for rounding noise, however large the number. */
    private static final double MAX_ROUNDING_NOISE = 1e-9;

    private final Rounding rounding;
    private final String funcName;
    private final String varName;
    private final UnivariateFunction innerFunction;

    /**
     * Creates the step function that rounds the values of another function.
     * @param rounding down for the floor, up for the ceiling
     * @param funcName the name of the function, such as "f"
     * @param varName the name of its variable, such as "x"
     * @param innerFunction the function whose values are rounded
     * @throws NullPointerException when the rounding or the inner function is null
     */
    public StepFunction(final Rounding rounding, final String funcName, final String varName,
                        final UnivariateFunction innerFunction) {
        this.rounding = Objects.requireNonNull(rounding, "rounding");
        this.funcName = funcName;
        this.varName = varName;
        this.innerFunction = Objects.requireNonNull(innerFunction, "innerFunction");
    }

    /**
     * {@return which way the values are rounded}
     */
    public Rounding getRounding() {
        return this.rounding;
    }

    /**
     * {@return the function whose values are rounded}
     */
    public UnivariateFunction getInnerFunction() {
        return this.innerFunction;
    }

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    @Override
    public String getVarName() {
        return this.varName;
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.STEP;
    }

    @Override
    public RealSet getDomain() {
        return this.innerFunction.getDomain();
    }

    /** {@inheritDoc} The gaps the inner function has in the window are taken out too. */
    @Override
    public RealSet getDomain(final Range window) {
        return Domains.within(this, window, List.of(this.innerFunction));
    }

    /** {@inheritDoc} The exact values of its parts' gaps in the window are kept too. */
    @Override
    public Map<Double, ExactValue> exactDomainValues(final Range window) {
        return Domains.exactWithin(this, window, List.of(this.innerFunction));
    }

    /** {@inheritDoc} The inner function's exact domain bounds are kept. */
    @Override
    public Map<Double, ExactNumber> exactDomainValues() {
        return ExactBounds.of(getDomain(), this.innerFunction.exactDomainValues().values());
    }

    /**
     * {@return the whole numbers the function takes, each on its own, such as {-3, -2, -1, 0, 1, 2, 3}
     * for ⌊3sin x⌋}
     * @throws UnsupportedOperationException when there are more than {@value #MAX_VALUES} of them, as for
     * ⌊x⌋, which takes every whole number: a set of finitely many intervals cannot hold those
     */
    @Override
    public RealSet getRange() {
        final List<Range> steps = steps();
        if (steps.stream().mapToDouble(step -> step.getUpperBound() - step.getLowerBound() + 1).sum() > MAX_VALUES) {
            throw new UnsupportedOperationException("The range of a step function is only listed when it has at most "
                    + MAX_VALUES + " values");
        }
        final List<Range> values = new ArrayList<>();
        for (final Range step : steps) {
            for (double value = step.getLowerBound(); value <= step.getUpperBound(); value++) {
                values.add(Range.singleton(value));
            }
        }
        return RealSet.of(values);
    }

    /** {@return the lowest and highest value the function takes on each piece of the inner function's range} */
    private List<Range> steps() {
        return this.innerFunction.getRange().getIntervals().stream().map(this::steps).toList();
    }

    private Range steps(final Range inner) {
        final double low = inner.getLowerBound();
        final double high = inner.getUpperBound();
        final double lowest;
        final double highest;
        if (this.rounding == Rounding.DOWN) {
            lowest = down(low);
            // values just below an end that is left out: up to 3 without 3 itself gives 2
            highest = inner.isIncludeUpperBound() ? down(high) : up(high) - 1;
        } else {
            lowest = inner.isIncludeLowerBound() ? up(low) : down(low) + 1;
            highest = up(high);
        }
        return new Range(lowest, highest, Double.isFinite(lowest), Double.isFinite(highest));
    }

    /** {@return the value rounded to a whole number, down or up as the function does; NaN where it has no value} */
    @Override
    public double evaluate(final double x) {
        return round(this.innerFunction.evaluate(x));
    }

    private double round(final double value) {
        return this.rounding == Rounding.DOWN ? down(value) : up(value);
    }

    private static double down(final double value) {
        return isWhole(value) ? Math.rint(value) + 0.0 : Math.floor(value);
    }

    private static double up(final double value) {
        // + 0.0 turns the -0.0 that rounding -0.5 up gives into 0.0
        return (isWhole(value) ? Math.rint(value) : Math.ceil(value)) + 0.0;
    }

    /** {@return whether the value is a whole number up to rounding noise} */
    private static boolean isWhole(final double value) {
        return Math.abs(value - Math.rint(value))
                <= Math.min(MAX_ROUNDING_NOISE, ROUNDING_NOISE * Math.max(1, Math.abs(value)));
    }

    /** {@return the whole number the inner function's exact value is rounded to, such as ⌊√2⌋ = 1} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        return this.innerFunction.exactValueAt(ExactArithmetic.checked(x)).flatMap(this::round);
    }

    /** {@return the whole number the inner function's exact value is rounded to} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        return exactValueAt((ExactValue) ExactArithmetic.checked(x));
    }

    private Optional<ExactValue> round(final ExactValue value) {
        if (value instanceof ExactNumber number && number.isRational()) {
            final BigInteger[] parts = number.wholePart().divideAndRemainder(number.denominator());
            final int remainder = parts[1].signum();
            final int shift = this.rounding == Rounding.DOWN ? Math.min(remainder, 0) : Math.max(remainder, 0);
            return Optional.of(ExactNumber.of(new BigDecimal(parts[0].add(BigInteger.valueOf(shift)))));
        }
        final double near = value.doubleValue();
        // an irrational number is never whole, but one too near a whole number, as every double from 2^52 on is,
        // can round either way
        return isWhole(near) ? Optional.empty()
                : Optional.of(ExactNumber.of((long) round(near)));
    }

    /** {@return the rounded number for a constant inner function; otherwise the same rounding of the simplified inner function} */
    @Override
    public UnivariateFunction simplify() {
        final UnivariateFunction inner = this.innerFunction.simplify();
        if (inner instanceof ConstantFunction constant) {
            return ConstantFunction.builder().funcName(this.funcName).value(round(constant.getValue())).build();
        }
        return new StepFunction(this.rounding, this.funcName, this.varName, inner);
    }

    /**
     * {@return 0, the slope of every flat part of the graph} At a jump the derivative does not exist;
     * the 0 returned says nothing about those points.
     */
    @Override
    public UnivariateFunction derivative() {
        return PolynomialFunction.constant(0, this.funcName + "'", this.varName);
    }

    /**
     * {@return an antiderivative when the inner function is linear, g = ax + b, and so continuous that it
     * holds across the jumps} With a ≠ 0 it is (g·⌊g⌋ - ⌊g⌋²/2 - ⌊g⌋/2)/a for the floor and
     * (g·⌈g⌉ - ⌈g⌉²/2 + ⌈g⌉/2)/a for the ceiling. With a = 0 the function is a constant c, and its
     * antiderivative is c·x.
     * @throws UnsupportedOperationException when the inner function is not linear; definite integrals of
     * such functions still use the numeric fallback
     */
    @Override
    public UnivariateFunction integral() {
        final double slope = PolynomialFunction.linearSlope(this.innerFunction).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of a step function is only implemented for a linear inner function (ax + b)"));
        final String name = "∫" + this.funcName;
        if (slope == 0) {
            return new PolynomialFunction(List.of(new PolynomialTerm(this.evaluate(0.0), this.varName, 1)), name, this.varName);
        }
        final double half = (this.rounding == Rounding.DOWN ? -1 : 1) / (2 * slope);
        return new ComplexFunction(name, this.varName, List.of(
                new CompositeFunction(name, List.of(number(1 / slope), this.innerFunction, this)),
                new CompositeFunction(name, List.of(number(-1 / (2 * slope)), this, this)),
                new CompositeFunction(name, List.of(number(half), this))));
    }

    private UnivariateFunction number(final double value) {
        return PolynomialFunction.constant(value, this.funcName, this.varName);
    }

    @Override
    public String formula() {
        return this.rounding == Rounding.DOWN ? "⌊" + this.innerFunction.formula() + "⌋"
                : "⌈" + this.innerFunction.formula() + "⌉";
    }

    @Override
    public String toString() {
        return this.funcName + "(" + this.varName + ") = " + formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return new StepFunction(this.rounding, newFuncName, this.varName, this.innerFunction);
    }

    /** {@return the highest value over the whole domain, or +∞ when there is none, as for ⌊x⌋} */
    @Override
    public double getMaxValue() {
        return steps().stream().mapToDouble(Range::getUpperBound).max().orElse(Double.NaN);
    }

    /**
     * {@return the highest value over a range, found numerically by
     * {@link NumericExtremes#max(UnivariateFunction, Range)}}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMaxValue(final Range range) {
        return NumericExtremes.max(this, range);
    }

    /** {@return the lowest value over the whole domain, or -∞ when there is none, as for ⌊x⌋} */
    @Override
    public double getMinValue() {
        return steps().stream().mapToDouble(Range::getLowerBound).min().orElse(Double.NaN);
    }

    /**
     * {@return the lowest value over a range, found numerically by
     * {@link NumericExtremes#min(UnivariateFunction, Range)}}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMinValue(final Range range) {
        return NumericExtremes.min(this, range);
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof StepFunction that && this.rounding == that.rounding
                && Objects.equals(this.varName, that.varName) && this.innerFunction.equals(that.innerFunction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.rounding, this.varName, this.innerFunction);
    }
}
