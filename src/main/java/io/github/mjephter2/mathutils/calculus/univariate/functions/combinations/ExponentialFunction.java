package io.github.mjephter2.mathutils.calculus.univariate.functions.combinations;

import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import java.util.Optional;
import io.github.mjephter2.mathutils.core.ExactValue;
import java.util.ArrayList;
import java.util.Map;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.core.ExactLogarithm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumberUtils;
import io.github.mjephter2.mathutils.internal.NumericExtremes;

import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Represents an exponential function
 */
public final class ExponentialFunction implements UnivariateFunction {

    private final double base;
    private final String funcName;
    private final String varName;
    private final UnivariateFunction exponent;

    @Override
    public FunctionType getFuncType() {
        return FunctionType.EXPONENTIAL;
    }

    @Override
    /**
     * base^g(x) is defined wherever the exponent g is, for a positive base.
     * @throws UnsupportedOperationException for a base of 0 or less, where base^g is only
     * defined for some values of g (0^g needs g > 0, and a negative base needs a whole-number g)
     */
    public RealSet getDomain() {
        if (!(this.base > 0)) {
            throw new UnsupportedOperationException("getDomain is only supported for a positive base, not " + this.base);
        }
        return this.exponent.getDomain();
    }

    /** {@inheritDoc} The gaps the exponent has in the window are taken out too. */
    @Override
    public RealSet getDomain(final Range window) {
        return Domains.within(this, window, List.of(this.exponent));
    }

    /** {@inheritDoc} The exact values of its parts' gaps in the window are kept too. */
    @Override
    public Map<Double, ExactValue> exactDomainValues(final Range window) {
        return Domains.exactWithin(this, window, List.of(this.exponent));
    }

    /**
     * {@return the exponent's range mapped through t ↦ base^t, which is increasing for a base above 1
     * and decreasing for a base below 1, so each range of the exponent maps to one range with
     * its bounds kept (an infinite bound becomes 0 or ∞, never reached)} Base 1 gives {1}.
     * @throws UnsupportedOperationException for a base of 0 or less, as getDomain does
     */
    @Override
    public RealSet getRange() {
        if (!(this.base > 0)) {
            throw new UnsupportedOperationException("getRange is only supported for a positive base, not " + this.base);
        }
        if (this.base == 1) {
            return RealSet.of(Range.singleton(1.0));
        }
        final boolean increasing = this.base > 1;
        final List<Range> mapped = new LinkedList<>();
        for (final Range range : this.exponent.getRange().getIntervals()) {
            final double low = Math.pow(this.base, range.getLowerBound());
            final double high = Math.pow(this.base, range.getUpperBound());
            final double start = increasing ? low : high;
            final double end = increasing ? high : low;
            final boolean includeStart = (increasing ? range.isIncludeLowerBound() : range.isIncludeUpperBound())
                    && Double.isFinite(start) && start > 0;
            final boolean includeEnd = (increasing ? range.isIncludeUpperBound() : range.isIncludeLowerBound())
                    && Double.isFinite(end);
            // Every value is above the largest double, so the image is (largest double, ∞)
            final Range image = start == Double.POSITIVE_INFINITY
                    ? Range.greaterThan(Double.MAX_VALUE)
                    : new Range(start, end, includeStart, includeEnd);
            mapped.add(image);
        }
        return RealSet.of(mapped);
    }

    /** {@inheritDoc} The exponent's exact domain bounds are kept. */
    @Override
    public Map<Double, ExactNumber> exactDomainValues() {
        return ExactBounds.of(getDomain(), this.exponent.exactDomainValues().values());
    }

    /**
     * {@inheritDoc} A bound b^k, for the exponent's exact range bound k, is given exactly, so
     * e^(x² + 1) has the range [e, ∞) and 2^(x² - 1) has the range [1/2, ∞).
     */
    @Override
    public Map<Double, ExactValue> exactRangeValues() {
        final List<ExactValue> known = new ArrayList<>();
        for (final ExactValue bound : this.exponent.exactRangeValues().values()) {
            if (bound.isRational()) {
                powerOf((ExactNumber) bound).ifPresent(known::add);
            }
        }
        return ExactBounds.valuesOf(getRange(), known);
    }

    /**
     * {@return b^k for the exponent's exact value k, when k is a fraction and the base b is e or a
     * positive fraction: e² for eˣ at 2, √2 for 2ˣ at 1/2}
     */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        ExactArithmetic.checked(x);
        final Optional<ExactValue> exponent = this.exponent.exactValueAt(x).filter(ExactValue::isRational);
        if (exponent.isEmpty()) {
            return Optional.empty();
        }
        return powerOf((ExactNumber) exponent.get());
    }

    /**
     * {@return the exact value at x, as {@link #exactValueAt(ExactNumber)} gives it for a number;
     * for a logarithm, e to an exponent that works out to k·ln(r) is r^k, so e^x at ln(2) is 2 and
     * e^(-2x) at ln(2) is 1/4}
     */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        if (x instanceof ExactNumber number) {
            return exactValueAt(number);
        }
        ExactArithmetic.checked(x);
        final Optional<ExactValue> exponent = this.exponent.exactValueAt(x);
        if (exponent.isPresent() && exponent.get() instanceof ExactLogarithm logarithm && this.base == Math.E) {
            return logarithm.exp();
        }
        return exponent.filter(ExactValue::isRational).flatMap(value -> powerOf((ExactNumber) value));
    }

    /** {@return the base to a fractional power k, when the base is e or a positive fraction} */
    private Optional<ExactValue> powerOf(final ExactNumber k) {
        if (this.base == Math.E) {
            return Optional.of(ExactPower.exp(k));
        }
        return ExactNumber.recognize(this.base).map(base -> ExactPower.power(base, k));
    }

    @Override
    public double evaluate(final double x) {
        return Math.pow(base, exponent.evaluate(x));
    }

    @Override
    public UnivariateFunction simplify() {
        if (this.exponent instanceof ConstantFunction) {
            return ConstantFunction.builder()
                    .funcName(this.funcName)
                    .value(Math.pow(base, exponent.evaluate(0.0)))
                    .build();
        } else {
            return ExponentialFunction.builder()
                    .funcName(this.funcName)
                    .varName(this.varName)
                    .base(this.base)
                    .exponent(this.exponent.simplify())
                    .build();
        }
    }

    @Override
    // This implementation assumes that the base is a constant
    public UnivariateFunction derivative() {
        return new CompositeFunction(this.funcName + "'",
                Stream.of(
                        new PolynomialFunction(new LinkedList<>() {{
                            add(PolynomialTerm.builder()
                                .varName(exponent.getVarName())
                                .coefficient(Math.log(base))
                                .exponent(0)
                            .build());
                        }}, this.funcName, this.varName),
                        exponent.derivative(),
                        this
        ).collect(Collectors.toList()));
    }

    /**
     * Antiderivative when the exponent is linear, u = ax + b (a PolynomialFunction of degree at
     * most 1, or a ConstantFunction): ∫ base^u = base^u / (a · ln(base)), constant of integration
     * left out. When a = 0 or base = 1 the function is a constant k, and the antiderivative is k·x.
     * Other exponents (such as e^(x²)) generally have no antiderivative in terms of these
     * functions, so they throw; their definite integrals still use the numeric fallback.
     * @throws UnsupportedOperationException when the exponent is not linear
     * @throws ArithmeticException when the base is not a positive number
     */
    @Override
    public UnivariateFunction integral() {
        final double slope = PolynomialFunction.linearSlope(this.exponent).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of an exponential function is only implemented for a linear exponent (ax + b)"));
        if (!(this.base > 0)) {
            throw new ArithmeticException("The base of an exponential function must be positive, but is " + this.base);
        }
        final String name = "∫" + this.funcName;
        if (slope == 0 || this.base == 1) {
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(this.evaluate(0.0), this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName);
        }
        return new CompositeFunction(name, List.of(
                PolynomialFunction.constant(1 / (slope * Math.log(this.base)), name, this.varName),
                this));
    }

    /**
     * {@return the limit of base^(exponent) as x approaches a value: base raised to the exponent's limit,
     * since b^y is continuous in y} The special cases:
     * <ul>
     *   <li>an exponent going to ±∞ gives ∞ or 0: 2^(1/x²) gives ∞ at 0, 2^(-1/x²) gives 0,
     *   and a base between 0 and 1 swaps them;</li>
     *   <li>a base of 1 gives 1 even when the exponent goes to ±∞ (where {@link Math#pow} gives
     *   NaN);</li>
     *   <li>when the exponent has no limit (its two sides differ), the function may still have
     *   one, so it falls back to the numeric limit of the whole function (see
     *   {@link UnivariateFunction#limit(double)}): 1^(1/x) gives 1 at 0, and 2^(1/x) throws.</li>
     * </ul>
     * @throws UnsupportedOperationException when the base is not positive, as for
     * {@link #getDomain()}
     * @throws ArithmeticException when the limit does not exist
     */
    @Override
    public double limit(final double value) {
        if (!(this.base > 0)) {
            throw new UnsupportedOperationException("limit is only supported for a positive base, not " + this.base);
        }
        final double exponentLimit;
        try {
            exponentLimit = this.exponent.limit(value);
        } catch (final ArithmeticException e) {
            return UnivariateFunction.super.limit(value);
        }
        if (this.base == 1) {
            return 1.0;
        }
        return Math.pow(this.base, exponentLimit);
    }

    @Override
    public String formula() {
        return String.format("%s^(%s)", NumberUtils.round(base, 2), exponent.formula());
    }

    @Override
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return ExponentialFunction.builder()
                .funcName(newFuncName)
                .varName(this.varName)
                .base(this.base)
                .exponent(this.exponent)
                .build();
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof ExponentialFunction that
                && this.base == that.base && this.exponent.formula().equals(that.exponent.formula());
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.base + 0.0, this.exponent.formula());
    }

    /**
     * {@return the largest value over the whole domain: the top of {@link #getRange()}, so 2^x gives +∞ and
     * (1/2)^(x²) gives 1}
     * @throws UnsupportedOperationException for a base of 0 or less, as getRange does
     */
    @Override
    public double getMaxValue() {
        return this.getRange().supremum();
    }

    /**
     * {@return the highest value over a range, found numerically by
     * {@link NumericExtremes#max(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMaxValue(final Range range) {
        return NumericExtremes.max(this, range);
    }

    /**
     * {@return the smallest value over the whole domain: the bottom of {@link #getRange()}, so 2^x gives 0
     * (approached, never reached) and (1/2)^(x²) gives 0 too}
     * @throws UnsupportedOperationException for a base of 0 or less, as getRange does
     */
    @Override
    public double getMinValue() {
        return this.getRange().infimum();
    }

    /**
     * {@return the lowest value over a range, found numerically by
     * {@link NumericExtremes#min(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMinValue(final Range range) {
        return NumericExtremes.min(this, range);
    }

    ExponentialFunction(final double base, final String funcName, final String varName, final UnivariateFunction exponent) {
        this.base = base;
        this.funcName = funcName;
        this.varName = varName;
        this.exponent = exponent;
    }

    /**
     * Builds a {@link ExponentialFunction} one value at a time; see {@link ExponentialFunction#builder()}.
     */
    public static class ExponentialFunctionBuilder {
        private double base;
        private String funcName;
        private String varName;
        private UnivariateFunction exponent;

        ExponentialFunctionBuilder() {
        }

        /**
         * Sets the base.
         * @param base the base
         * @return this builder
         */
        public ExponentialFunctionBuilder base(final double base) {
            this.base = base;
            return this;
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public ExponentialFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public ExponentialFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * Sets the exponent.
         * @param exponent the exponent
         * @return this builder
         */
        public ExponentialFunctionBuilder exponent(final UnivariateFunction exponent) {
            this.exponent = exponent;
            return this;
        }

        /**
         * {@return a new {@link ExponentialFunction} with the values set on this builder}
         */
        public ExponentialFunction build() {
            return new ExponentialFunction(this.base, this.funcName, this.varName, this.exponent);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static ExponentialFunctionBuilder builder() {
        return new ExponentialFunctionBuilder();
    }

    /**
     * {@return the base}
     */
    public double getBase() {
        return this.base;
    }

    /**
     * {@return the name of the function}
     */
    public String getFuncName() {
        return this.funcName;
    }

    /**
     * {@return the name of the variable}
     */
    public String getVarName() {
        return this.varName;
    }

    /**
     * {@return the exponent}
     */
    public UnivariateFunction getExponent() {
        return this.exponent;
    }
}
