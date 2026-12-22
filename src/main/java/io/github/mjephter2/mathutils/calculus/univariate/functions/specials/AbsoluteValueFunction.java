package io.github.mjephter2.mathutils.calculus.univariate.functions.specials;

import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import java.util.Optional;
import io.github.mjephter2.mathutils.core.ExactValue;
import java.util.ArrayList;
import java.util.Map;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumericExtremes;
import io.github.mjephter2.mathutils.internal.Zeros;

import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

/**
 * Class implementing an Absolute Value function
 */
public final class AbsoluteValueFunction implements UnivariateFunction {

    private final String varName;
    private final String funcName;
    private final UnivariateFunction innerFunction;

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.ABSOLUTE_VALUE;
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

    /** {@inheritDoc} These are the exact zeros of the inner function, so |sin x| gives 0, π and 2π over [0, 7]. */
    @Override
    public Map<Double, ExactValue> exactZerosIn(final Range window) {
        return Zeros.ofParts(this, window, List.of(this.innerFunction));
    }

    @Override
    public RealSet getRange() {
        return RealSet.of(this.innerFunction.getRange().getIntervals().stream().map(Range::abs).toList());
    }

    /** {@inheritDoc} The inner function's exact domain bounds are kept. */
    @Override
    public Map<Double, ExactNumber> exactDomainValues() {
        return ExactBounds.of(getDomain(), this.innerFunction.exactDomainValues().values());
    }

    /** {@inheritDoc} The sizes of the inner function's exact range bounds are kept. */
    @Override
    public Map<Double, ExactValue> exactRangeValues() {
        final RealSet range = getRange();
        return ExactBounds.valuesOf(range, this.innerFunction.exactRangeValues().values().stream()
                .map(value -> value.signum() < 0 ? ExactArithmetic.negate(value) : value).toList());
    }

    /** {@return the size of the inner function's exact value, such as |cos(3π/4)| = √2/2} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        return this.innerFunction.exactValueAt(ExactArithmetic.checked(x))
                .map(value -> value.signum() < 0 ? ExactArithmetic.negate(value) : value);
    }

    /** {@return the size of the inner function's exact value} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        return exactValueAt((ExactValue) ExactArithmetic.checked(x));
    }

    @Override
    public double evaluate(final double x) {
        return Math.abs(this.innerFunction.evaluate(x));
    }

    @Override
    /**
     * |c| for a constant inner function c, as a ConstantFunction; otherwise the absolute value of
     * the simplified inner function.
     */
    public UnivariateFunction simplify() {
        final UnivariateFunction inner = this.innerFunction.simplify();
        if (inner instanceof ConstantFunction) {
            return ConstantFunction.builder()
                    .funcName(this.funcName)
                    .value(Math.abs(inner.evaluate(0.0)))
                    .build();
        }
        return AbsoluteValueFunction.builder()
                .funcName(this.funcName)
                .varName(this.varName)
                .innerFunction(inner)
                .build();
    }

    /**
     * Derivative of |g(x)| by the chain rule: g'(x) · g(x) / |g(x)|.
     * The factor g(x) / |g(x)| is the sign of g, so the derivative is g'(x) where g is positive
     * and -g'(x) where g is negative. Where g(x) = 0 the derivative usually does not exist
     * (|x| has a corner at 0), and the result evaluates to NaN there.
     * The absolute value of a constant is a constant, so its derivative is the constant 0.
     * The result is a {@link CompositeFunction} (a product of factors), except for a constant inner function.
     */
    @Override
    public UnivariateFunction derivative() {
        if (this.innerFunction instanceof ConstantFunction) {
            return PolynomialFunction.constant(0, this.funcName + "'", this.varName);
        }
        final UnivariateFunction innerDerivative = this.innerFunction.derivative();
        final RationalFunction signOfInner = RationalFunction.builder()
                .funcName("sign")
                .varName(this.varName)
                .numerator(this.innerFunction)
                .denominator(this)
                .build();
        return new CompositeFunction(this.funcName + "'", List.of(innerDerivative, signOfInner));
    }

    /**
     * Antiderivative when the inner function is linear, g = ax + b (a PolynomialFunction of degree
     * at most 1, or a ConstantFunction). With a ≠ 0, the constant of integration left out:
     * ∫|g| = g·|g| / (2a), which is smooth through the corner where g = 0.
     * With a = 0 the function is the constant |b|, and the antiderivative is |b|·x.
     * Other inner functions (such as |x² - 4|) throw; their definite integrals still use the
     * numeric fallback.
     * @throws UnsupportedOperationException when the inner function is not linear
     */
    @Override
    public UnivariateFunction integral() {
        final double slope = PolynomialFunction.linearSlope(this.innerFunction).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of an absolute value is only implemented for a linear inner function (ax + b)"));
        final String name = "∫" + this.funcName;
        if (slope == 0) {
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(this.evaluate(0.0), this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName);
        }
        return new CompositeFunction(name, List.of(
                PolynomialFunction.constant(1 / (2 * slope), name, this.varName),
                this.innerFunction,
                this));
    }

    @Override
    public String formula() {
        return "| " + this.innerFunction.formula() + " |";
    }

    @Override
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return AbsoluteValueFunction.builder()
                .funcName(newFuncName)
                .varName(this.varName)
                .innerFunction(this.innerFunction)
                .build();
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof AbsoluteValueFunction that
                && this.varName.equals(that.varName) && this.innerFunction.equals(that.innerFunction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.varName, this.innerFunction);
    }

    /**
     * {@return the largest value over the whole domain: the top of {@link #getRange()}, so |x² - 4| gives +∞
     * and |sin x| gives 1}
     */
    @Override
    public double getMaxValue() {
        return this.getRange().supremum();
    }

    /**
     * {@return the highest value of the absolute value over a range, found numerically by
     * {@link NumericExtremes#max(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMaxValue(final Range range) {
        return NumericExtremes.max(this, range);
    }

    /**
     * {@return the smallest value over the whole domain: the bottom of {@link #getRange()}, so |x| and
     * |x² - 4| give 0 and |x² + 1| gives 1}
     */
    @Override
    public double getMinValue() {
        return this.getRange().infimum();
    }

    /**
     * {@return the lowest value of the absolute value over a range, found numerically by
     * {@link NumericExtremes#min(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMinValue(final Range range) {
        return NumericExtremes.min(this, range);
    }

    AbsoluteValueFunction(final String varName, final String funcName, final UnivariateFunction innerFunction) {
        this.varName = varName;
        this.funcName = funcName;
        this.innerFunction = innerFunction;
    }

    /**
     * Builds a {@link AbsoluteValueFunction} one value at a time; see {@link AbsoluteValueFunction#builder()}.
     */
    public static class AbsoluteValueFunctionBuilder {
        private String varName;
        private String funcName;
        private UnivariateFunction innerFunction;

        AbsoluteValueFunctionBuilder() {
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public AbsoluteValueFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public AbsoluteValueFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the inner function.
         * @param innerFunction the inner function
         * @return this builder
         */
        public AbsoluteValueFunctionBuilder innerFunction(final UnivariateFunction innerFunction) {
            this.innerFunction = innerFunction;
            return this;
        }

        /**
         * {@return a new {@link AbsoluteValueFunction} with the values set on this builder}
         */
        public AbsoluteValueFunction build() {
            return new AbsoluteValueFunction(this.varName, this.funcName, this.innerFunction);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static AbsoluteValueFunctionBuilder builder() {
        return new AbsoluteValueFunctionBuilder();
    }

    /**
     * {@return the name of the variable}
     */
    public String getVarName() {
        return this.varName;
    }

    /**
     * {@return the inner function}
     */
    public UnivariateFunction getInnerFunction() {
        return this.innerFunction;
    }
}
