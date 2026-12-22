package io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic;

import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import java.util.Optional;
import io.github.mjephter2.mathutils.core.ExactValue;
import java.util.Map;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.core.ExactLogarithm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.GeneralInequality;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumericExtremes;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

/**
 * A logarithm log_b(g(x)) of a function g, for a base b. It never changes once built.
 */
public class LogFunction implements UnivariateFunction {

    private final String funcName;
    private final String varName;
    private final UnivariateFunction body;
    private final double base;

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
        return FunctionType.LOGARITHMIC;
    }

    @Override
    public RealSet getDomain() {
        final GeneralInequality inequality = GeneralInequality.builder()
                .type(InequalityType.GREATER_THAN)
                .leftSide(body)
                .rightSide(new PolynomialFunction(new LinkedList<>(), this.funcName + "body", this.varName))
                .build();
        return inequality.solve();
    }

    /** {@inheritDoc} The gaps the body has in the window are taken out too. */
    @Override
    public RealSet getDomain(final Range window) {
        return Domains.within(this, window, List.of(this.body));
    }

    /** {@inheritDoc} The exact values of its parts' gaps in the window are kept too. */
    @Override
    public Map<Double, ExactValue> exactDomainValues(final Range window) {
        return Domains.exactWithin(this, window, List.of(this.body));
    }

    /**
     * {@return the body's positive values mapped through the logarithm, which is increasing for a base
     * above 1 and decreasing for a base between 0 and 1} A bound of 0 maps to ∓∞, so ln x gives
     * all reals, ln(x² + 1) gives [0, ∞) and log base 1/2 of (x² + 1) gives (-∞, 0].
     * @throws UnsupportedOperationException when the base is not positive or is 1
     */
    @Override
    public RealSet getRange() {
        if (!(this.base > 0) || this.base == 1) {
            throw new UnsupportedOperationException("A logarithm needs a positive base other than 1, not " + this.base);
        }
        final boolean increasing = this.base > 1;
        final RealSet positiveValues = this.body.getRange().intersection(RealSet.of(Range.greaterThan(0)));
        final List<Range> values = new ArrayList<>();
        for (final Range range : positiveValues.getIntervals()) {
            final double low = Math.log(range.getLowerBound()) / Math.log(this.base) + 0.0;
            final double high = Math.log(range.getUpperBound()) / Math.log(this.base) + 0.0;
            // An included bound is finite and above 0 (Range never includes ±∞, and 0 is cut off),
            // so its logarithm is finite and can stay included.
            values.add(increasing
                    ? new Range(low, high, range.isIncludeLowerBound(), range.isIncludeUpperBound())
                    : new Range(high, low, range.isIncludeUpperBound(), range.isIncludeLowerBound()));
        }
        return RealSet.of(values);
    }

    /**
     * {@inheritDoc} The roots of a polynomial body are given exactly, so ln(x² - 2) has the domain
     * (-∞, -√2) ∪ (√2, ∞).
     */
    @Override
    public Map<Double, ExactNumber> exactDomainValues() {
        final List<ExactNumber> known = new ArrayList<>(ExactBounds.rootsOf(this.body));
        known.addAll(this.body.exactDomainValues().values());
        return ExactBounds.of(getDomain(), known);
    }

    /**
     * {@return the logarithm at x, when the body's value v at x is a fraction or a power of the base:
     * log_b(v) = k for a fraction b and a fraction k with b^k = v (log(100) = 2, log_4(8) = 3/2),
     * ln(1) = 0, ln(x²) at e^(-1) is -2, and log₂(x) at 2^(1/3) is 1/3} Other logarithms, such as
     * ln(2) or log(3), have no exact form here.
     */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        return this.body.exactValueAt(ExactArithmetic.checked(x)).flatMap(this::logOf);
    }

    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        return exactValueAt((ExactValue) ExactArithmetic.checked(x));
    }

    /** {@return log_b(v) for an exact value v of the body, when it is a fraction or a power of the base} */
    private Optional<ExactValue> logOf(final ExactValue value) {
        if (value instanceof ExactPower power) {
            final Optional<ExactNumber> exponent = this instanceof NaturalLogFunction ? power.naturalLogarithm()
                    : ExactNumber.recognize(this.base).flatMap(power::logarithm);
            return exponent.map(ExactValue.class::cast);
        }
        if (this instanceof NaturalLogFunction) {
            return ExactLogarithm.ln(value);
        }
        if (!value.isRational() || value.signum() <= 0) {
            return Optional.empty();
        }
        if (value.equals(ExactNumber.ONE)) {
            return Optional.of(ExactNumber.ZERO);
        }
        final Optional<ExactNumber> base = ExactNumber.recognize(this.base);
        final Optional<ExactNumber> exponent = ExactNumber.recognize(evaluateAt(value.doubleValue()));
        if (base.isEmpty() || exponent.isEmpty()
                || !ExactPower.power(base.get(), exponent.get()).equals(value)) {
            return Optional.empty();
        }
        return Optional.of(exponent.get());
    }

    /** {@return log_b(v) for a value v of the body, worked out with doubles} */
    private double evaluateAt(final double bodyValue) {
        return Math.log(bodyValue) / Math.log(this.base);
    }

    @Override
    public double evaluate(final double x) {
        return Math.log(body.evaluate(x)) / Math.log(base);
    }

    @Override
    public UnivariateFunction simplify() {
        if (body instanceof ConstantFunction) {
            return ConstantFunction.builder()
                    .value(Math.log(body.evaluate(0.0)) / Math.log(base))
                    .funcName(this.getFuncName())
                    .build();
        }
        return LogFunction.builder()
                .funcName(this.getFuncName())
                .varName(this.varName)
                .body(body.simplify())
                .base(base)
                .build();
    }

    /**
     * Derivative of log_b(g(x)) by the chain rule: g'(x) / (ln(b) · g(x)).
     * The body g can be any function. For a natural log, ln(b) = 1, so this is g'(x) / g(x).
     * Where g(x) is zero or negative the logarithm is undefined; the derivative still evaluates there
     * (to the formula's value, or ±infinity where g(x) = 0), so check the domain when it matters.
     * The result is a {@link RationalFunction}.
     */
    @Override
    public UnivariateFunction derivative() {
        // The body comes first so the denominator takes its variable name (a ConstantFunction has none),
        // which the quotient rule checks when this derivative is differentiated again.
        final CompositeFunction denominator = new CompositeFunction(
                "denom",
                List.of(
                        this.body.withName(this.funcName + "bodyCopy"),
                        ConstantFunction.builder().value(Math.log(this.base)).build()
                )
        );
        return RationalFunction.builder()
                .numerator(this.body.derivative())
                .denominator(denominator)
                .funcName(this.funcName + "'")
                .varName(this.varName)
                .build();
    }

    /**
     * Antiderivative when the body is linear, u = ax + b (a PolynomialFunction of degree at most 1,
     * or a ConstantFunction). With a ≠ 0, the constant of integration left out:
     * ∫log_base(u) = (u·ln(u) - u) / (a · ln(base)).
     * With a = 0 the function is the constant k = log_base(b), and the antiderivative is k·x.
     * Like the function itself, the result is only defined where u > 0 (NaN elsewhere).
     * Other bodies (such as ln(x² + 1)) throw; their definite integrals still use the numeric fallback.
     * @throws UnsupportedOperationException when the body is not linear
     * @throws ArithmeticException when the base is not positive or is 1
     */
    @Override
    public UnivariateFunction integral() {
        final double slope = PolynomialFunction.linearSlope(this.body).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of a logarithmic function is only implemented for a linear body (ax + b)"));
        if (!(this.base > 0) || this.base == 1) {
            throw new ArithmeticException("The base of a logarithm must be positive and not 1, but is " + this.base);
        }
        final String name = "∫" + this.funcName;
        if (slope == 0) {
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(this.evaluate(0.0), this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName);
        }
        final double scale = 1 / (slope * Math.log(this.base));
        final UnivariateFunction u = this.body;
        final NaturalLogFunction lnU = new NaturalLogFunction("ln", this.varName, this.body);
        return ComplexFunction.builder()
                .funcName(name)
                .varName(this.varName)
                .functions(List.of(
                        new CompositeFunction(name, List.of(PolynomialFunction.constant(scale, name, this.varName), u, lnU)),
                        new CompositeFunction(name, List.of(PolynomialFunction.constant(-scale, name, this.varName),
                                this.body))))
                .build();
    }

    @Override
    public double limit(double value) {
        return Math.log(body.limit(value)) / Math.log(base);
    }

    @Override
    public String formula() {
        return "log_" + StringUtils.number(this.base) + "(" + body.formula() + ")";
    }

    @Override
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return LogFunction.builder()
                .body(body)
                .base(base)
                .varName(varName)
                .funcName(newFuncName)
                .build();
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof LogFunction that
                && this.base == that.base && this.body.equals(that.body);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.base + 0.0, this.body);
    }

    /**
     * {@return the largest value over the whole domain: the top of {@link #getRange()}, so log base 1/2 of
     * (x² + 1) gives 0 and ln x gives +∞}
     * @throws UnsupportedOperationException when the base is not positive or is 1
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
     * {@return the smallest value over the whole domain: the bottom of {@link #getRange()}, so log base 1/2
     * of (x² + 1) gives -∞ and ln(x² + 1) gives 0}
     * @throws UnsupportedOperationException when the base is not positive or is 1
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

    LogFunction(final String funcName, final String varName, final UnivariateFunction body, final double base) {
        this.funcName = funcName;
        this.varName = varName;
        this.body = body;
        this.base = base;
    }

    /**
     * Builds a {@link LogFunction} one value at a time; see {@link LogFunction#builder()}.
     */
    public static class LogFunctionBuilder {
        private String funcName;
        private String varName;
        private UnivariateFunction body;
        private double base;

        LogFunctionBuilder() {
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public LogFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public LogFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * Sets the body.
         * @param body the body
         * @return this builder
         */
        public LogFunctionBuilder body(final UnivariateFunction body) {
            this.body = body;
            return this;
        }

        /**
         * Sets the base.
         * @param base the base
         * @return this builder
         */
        public LogFunctionBuilder base(final double base) {
            this.base = base;
            return this;
        }

        /**
         * {@return a new {@link LogFunction} with the values set on this builder}
         */
        public LogFunction build() {
            return new LogFunction(this.funcName, this.varName, this.body, this.base);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static LogFunctionBuilder builder() {
        return new LogFunctionBuilder();
    }

    /**
     * {@return the body}
     */
    public UnivariateFunction getBody() {
        return this.body;
    }

    /**
     * {@return the base}
     */
    public double getBase() {
        return this.base;
    }
}
