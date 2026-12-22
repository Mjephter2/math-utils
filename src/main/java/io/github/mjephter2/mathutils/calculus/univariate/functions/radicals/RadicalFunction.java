package io.github.mjephter2.mathutils.calculus.univariate.functions.radicals;

import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.core.ExactValue;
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
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Class implementing a Radical function: the real nth root of a body, ⁿ√(body).
 * The rootIndex is n, so rootIndex 2 is a square root and rootIndex 3 is a cube root.
 * An odd root is defined for every real body (∛(-8) = -2); an even root only where the body is
 * non-negative, and evaluates to NaN elsewhere.
 */
public class RadicalFunction implements UnivariateFunction {
    private static final Logger logger = Logger.getLogger(RadicalFunction.class.getName());

    private final String funcName;
    private final String varName;
    private final double rootIndex;
    private final UnivariateFunction body;

    /**
     * @param rootIndex the n of the nth root: a whole number, at least 2
     * @throws IllegalArgumentException when rootIndex is not a whole number of at least 2
     */
    RadicalFunction(final String funcName, final String varName, final double rootIndex, final UnivariateFunction body) {
        validateRootIndex(rootIndex);
        this.funcName = funcName;
        this.varName = varName;
        this.rootIndex = rootIndex;
        this.body = body;
    }

    private static void validateRootIndex(final double rootIndex) {
        if (!(rootIndex >= 2) || Double.isInfinite(rootIndex) || rootIndex != Math.rint(rootIndex)) {
            throw new IllegalArgumentException(
                    "The root index of a radical must be a whole number of at least 2 (2 is a square root, 3 a cube root); got "
                            + rootIndex);
        }
    }

    /**
     * The real nth root of a value. An odd root keeps the sign of the value (∛(-8) = -2); an even
     * root of a negative value is NaN. Perfect powers give exact results (∜16 = 2).
     * @param value the radicand
     * @param n the root index: a whole number, at least 2
     * @return the real nth root of value, or NaN when n is even and value is negative
     * @throws IllegalArgumentException when n is not a whole number of at least 2
     */
    public static double nthRoot(final double value, final double n) {
        validateRootIndex(n);
        if (Double.isNaN(value)) {
            return Double.NaN;
        }
        final boolean odd = n % 2 == 1;
        if (value < 0 && !odd) {
            return Double.NaN;
        }
        if (value == 0 || Double.isInfinite(value)) {
            return value;
        }
        final double magnitude;
        if (n == 2) {
            magnitude = Math.sqrt(Math.abs(value));
        } else if (n == 3) {
            magnitude = Math.cbrt(Math.abs(value));
        } else {
            final double estimate = Math.pow(Math.abs(value), 1 / n);
            final double rounded = Math.rint(estimate);
            magnitude = Math.pow(rounded, n) == Math.abs(value) ? rounded : estimate;
        }
        return value < 0 ? -magnitude : magnitude;
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.RADICAL;
    }

    /**
     * {@return where the root is defined} An odd root is defined wherever the body is. An even root needs
     * the body to be 0 or more:
     * <ul>
     *   <li>a linear or polynomial body, or a product of polynomials and constants: solved exactly,
     *   so √(x² - 4) and √((x - 2)(x + 2)) give (-∞, -2] ∪ [2, ∞);</li>
     *   <li>any other body whose values ({@link UnivariateFunction#getRange()}) are all 0 or more: the
     *   body's domain, so √(2^x) gives (-∞, ∞) and √(ln(x² + 1)) gives (-∞, ∞);</li>
     *   <li>any other body whose values are all below 0: nowhere, so √(-2^x) gives nothing.</li>
     * </ul>
     * @throws UnsupportedOperationException for an even root of a non-polynomial body that is
     * negative in some places and not in others, such as √(sin x), or whose range is not known
     */
    @Override
    public RealSet getDomain() {
        if (rootIndex % 2 == 0) {
            // Even root: defined where the body is non-negative
            final OptionalDouble slope = PolynomialFunction.linearSlope(body);
            if (slope.isPresent()) {
                return linearBodyDomain(slope.getAsDouble(), body.evaluate(0.0));
            }
            final Optional<PolynomialFunction> polynomialBody = body instanceof PolynomialFunction polynomial
                    ? Optional.of(polynomial)
                    : body instanceof CompositeFunction product ? product.asPolynomial() : Optional.empty();
            if (polynomialBody.isPresent()) {
                final PolynomialFunction polyBody = polynomialBody.get();
                final PolynomialInequality equation = new PolynomialInequality(InequalityType.GREATER_THAN_OR_EQUAL_TO, polyBody, new PolynomialFunction(
                        new LinkedList<>(), "tempEquation", this.varName));
                return equation.solve();
            } else {
                return nonPolynomialBodyDomain();
            }
        } else {
            // Odd root: defined wherever the body is
            return body.getDomain();
        }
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
     * {@return the domain of an even root of a body that is not a polynomial, from the body's range: all of
     * the body's domain when the body is never negative, nothing when it is always negative}
     */
    private RealSet nonPolynomialBodyDomain() {
        final RealSet bodyRange;
        try {
            bodyRange = this.body.getRange();
        } catch (final UnsupportedOperationException e) {
            throw new UnsupportedOperationException("The domain of " + this.toString() + " needs the values of its body,"
                    + " which are not known exactly", e);
        }
        final boolean neverNegative = bodyRange.infimum() >= 0;
        if (neverNegative) {
            return this.body.getDomain();
        }
        final boolean alwaysNegative = bodyRange.intersection(RealSet.of(Range.atLeast(0))).isEmpty();
        if (alwaysNegative) {
            return RealSet.empty();
        }
        throw new UnsupportedOperationException("The domain of " + this.toString() + " is only implemented when its body"
                + " is a polynomial, never negative, or always negative");
    }

    /**
     * {@return where a linear body ax + b is non-negative: x ≥ -b/a for a > 0, x ≤ -b/a for a < 0,
     * and everywhere or nowhere for a constant body}
     */
    private static RealSet linearBodyDomain(final double slope, final double intercept) {
        if (slope == 0) {
            return intercept >= 0 ? RealSet.all() : RealSet.empty();
        }
        final double root = -intercept / slope + 0.0;
        return RealSet.of(slope > 0 ? Range.atLeast(root) : Range.atMost(root));
    }

    /**
     * {@return the body's range mapped through the nth root, which is increasing, so each range of the
     * body maps to one range with its bounds kept} An even root only sees the part of the
     * body's range that is 0 or more: √(x² + 4) gives [2, ∞), and √(-x² - 1) gives nothing.
     */
    @Override
    public RealSet getRange() {
        RealSet bodyRange = this.body.getRange();
        if (rootIndex % 2 == 0) {
            bodyRange = bodyRange.intersection(RealSet.of(Range.atLeast(0)));
        }
        final List<Range> mapped = new ArrayList<>();
        for (final Range range : bodyRange.getIntervals()) {
            final double low = nthRoot(range.getLowerBound(), rootIndex);
            final double high = nthRoot(range.getUpperBound(), rootIndex);
            // an included bound is finite, so its root is finite too
            mapped.add(new Range(low, high, range.isIncludeLowerBound(), range.isIncludeUpperBound()));
        }
        return RealSet.of(mapped);
    }

    /**
     * {@inheritDoc} The roots of a polynomial body are given exactly, so √(x² - 2) has the domain
     * (-∞, -√2] ∪ [√2, ∞).
     */
    @Override
    public Map<Double, ExactNumber> exactDomainValues() {
        final List<ExactNumber> known = new ArrayList<>(ExactBounds.rootsOf(this.body));
        known.addAll(this.body.exactDomainValues().values());
        return ExactBounds.of(getDomain(), known);
    }

    /**
     * {@inheritDoc} The roots of the body's exact bounds are given exactly, so √(2 - x²) has the
     * range [0, √2] and ∛(x² - 2) has the range [-2^(1/3), ∞).
     */
    @Override
    public Map<Double, ExactValue> exactRangeValues() {
        final RealSet range = getRange();
        final List<ExactValue> known = new ArrayList<>();
        this.body.exactRangeValues().values()
                .forEach(value -> ExactArithmetic.root(value, (int) this.rootIndex).ifPresent(known::add));
        return ExactBounds.valuesOf(range, known);
    }

    /**
     * {@return the root of the body's exact value, when the root is a fraction, a square root or a power such as 2^(1/3) (see
     * {@link ExactArithmetic#root(ExactValue, int)})}
     */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        ExactArithmetic.checked(x);
        return this.body.exactValueAt(x).flatMap(value -> ExactArithmetic.root(value, (int) this.rootIndex));
    }

    /**
     * {@return the root of the body's exact value at x, as {@link #exactValueAt(ExactNumber)}
     * gives it, also for a power such as √x at e^(-2), which is e^(-1)}
     */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        if (x instanceof ExactNumber number) {
            return exactValueAt(number);
        }
        ExactArithmetic.checked(x);
        return this.body.exactValueAt(x).flatMap(value -> ExactArithmetic.root(value, (int) this.rootIndex));
    }

    @Override
    public double evaluate(final double x) {
        return nthRoot(body.evaluate(x), rootIndex);
    }

    @Override
    public UnivariateFunction simplify() {
        if (this.body instanceof ConstantFunction) {
            return ConstantFunction.builder()
                    .funcName(this.funcName)
                    .value(nthRoot(this.body.evaluate(0.0), rootIndex))
                    .build();
        } else {
            return RadicalFunction.builder()
                    .rootIndex(this.rootIndex)
                    .body(this.body.simplify())
                    .funcName(this.funcName)
                    .varName(this.varName)
                    .build();
        }
    }

    /**
     * Chain rule: (ⁿ√g)' = g' / (n · (ⁿ√g)ⁿ⁻¹), written as (ⁿ√g · g' · 1/n) / g, since
     * ⁿ√g / g = (ⁿ√g)¹⁻ⁿ. Where g = 0 the result is NaN; the tangent there is vertical.
     * A constant body gives 0.
     */
    @Override
    public UnivariateFunction derivative() {
        final String name = this.funcName + "'";
        if (this.body instanceof ConstantFunction) {
            return PolynomialFunction.constant(0, name, this.varName);
        }
        final CompositeFunction numerator = new CompositeFunction(name + "numerator", List.of(
                this,
                this.body.derivative(),
                ConstantFunction.builder()
                        .funcName(name + "const")
                        .value(1 / rootIndex)
                        .build()));
        return RationalFunction.builder()
                .funcName(name)
                .varName(this.varName)
                .numerator(numerator)
                .denominator(this.body)
                .build();
    }

    /**
     * Antiderivative when the body is linear, g = ax + b (a PolynomialFunction of degree at most 1,
     * or a ConstantFunction). With a ≠ 0, the constant of integration left out:
     * ∫ⁿ√g = n / ((n + 1)a) · g · ⁿ√g, which is g^((n + 1)/n) scaled. For an odd root this also
     * holds where g is negative, since g · ⁿ√g = |g|^((n + 1)/n).
     * With a = 0 the function is the constant ⁿ√b, and the antiderivative is ⁿ√b · x.
     * Other bodies (such as √(x² + 1)) throw; their definite integrals still use the numeric fallback.
     * @throws UnsupportedOperationException when the body is not linear
     * @throws ArithmeticException when the root is even and the body is a negative constant,
     * so the function is defined nowhere
     */
    @Override
    public UnivariateFunction integral() {
        final String name = "∫" + this.funcName;
        if (this.body instanceof PolynomialFunction power && power.getTerms().size() == 1
                && power.getTerms().get(0).getExponent() > 1) {
            // ∫ ⁿ√(c·x^m) dx = n/(m + n) · x · ⁿ√(c·x^m), as x·x^(m/n) has the slope (1 + m/n)·x^(m/n)
            final int m = power.getTerms().get(0).getExponent();
            return new CompositeFunction(name, List.of(
                    PolynomialFunction.constant(rootIndex / (m + rootIndex), name, this.varName),
                    new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, this.varName, 1))), name,
                            this.varName),
                    this));
        }
        final double slope = PolynomialFunction.linearSlope(this.body).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of a radical is only implemented for a linear body (ax + b) or a power c·x^m"));
        if (slope == 0) {
            final double value = this.evaluate(0.0);
            if (Double.isNaN(value)) {
                throw new ArithmeticException("An even root of a negative constant is undefined everywhere: " + this.toString());
            }
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(value, this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName);
        }
        return new CompositeFunction(name, List.of(
                PolynomialFunction.constant(rootIndex / ((rootIndex + 1) * slope), name, this.varName),
                this.body,
                this));
    }

    @Override
    public double limit(double value) {
        if (this.getDomain().contains(value)) {
            return this.evaluate(value);
        } else {
            final String message = String.format("Limit for function %s at value %f is undefined", this, value);
            logger.log(Level.INFO, message);
            return Double.NaN;
        }
    }

    @Override
    public String formula() {
        return "[" + StringUtils.number(rootIndex) + "]"+ "√(" + body.formula() + ")";
    }

    @Override
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return RadicalFunction.builder()
                .rootIndex(this.rootIndex)
                .body(this.body)
                .funcName(newFuncName)
                .varName(this.varName)
                .build();
    }

    /**
     * {@return the largest value over the whole domain} See {@link #getMaxValue(Range)}.
     */
    @Override
    public double getMaxValue() {
        return getMaxValue(Range.all());
    }

    /**
     * {@return the largest value over a range} The nth root is increasing, so this is the nth root of the
     * body's largest value there: max of ∛(x³) on [-2, -1] is ∛(-1) = -1.
     * @throws ArithmeticException when the root is even and the body is negative everywhere on the
     * range, so the function is not defined there
     */
    @Override
    public double getMaxValue(final Range range) {
        final double bodyMax = body.getMaxValue(range);
        if (rootIndex % 2 == 0 && !(bodyMax >= 0)) {
            throw new ArithmeticException("An even root is undefined where its body is negative, so "
                    + this.toString() + " has no value on " + range);
        }
        return nthRoot(bodyMax, rootIndex);
    }

    /**
     * {@return the smallest value over the whole domain} See {@link #getMinValue(Range)}.
     */
    @Override
    public double getMinValue() {
        return getMinValue(Range.all());
    }

    /**
     * {@return the smallest value over a range} The nth root is increasing, so this is the nth root of the
     * body's smallest value there: min of ∛(x³) on [-2, -1] is -2. For an even root, only the part
     * of the range where the body is 0 or more counts: when the body dips below 0 on the range but
     * is also 0 or more somewhere, a polynomial body (which is continuous) passes through 0, so the
     * minimum is 0, as for √(x² - 1) on [0, 2].
     * @throws ArithmeticException when the root is even and the body is negative everywhere on the
     * range, so the function is not defined there
     * @throws UnsupportedOperationException when the root is even, the body is not a polynomial
     * and it is negative somewhere on the range, since the body may skip over 0
     */
    @Override
    public double getMinValue(final Range range) {
        final double bodyMin = body.getMinValue(range);
        if (rootIndex % 2 == 1 || bodyMin >= 0) {
            return nthRoot(bodyMin, rootIndex);
        }
        // Throws when the body is negative everywhere on the range
        getMaxValue(range);
        if (body instanceof PolynomialFunction) {
            return 0;
        }
        throw new UnsupportedOperationException("Minimum of an even root is only implemented for a polynomial body "
                + "when the body is negative somewhere on the range: " + this.toString());
    }

    /**
     * Builds a {@link RadicalFunction} one value at a time; see {@link RadicalFunction#builder()}.
     */
    public static class RadicalFunctionBuilder {
        private String funcName;
        private String varName;
        private double rootIndex;
        private UnivariateFunction body;

        RadicalFunctionBuilder() {
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public RadicalFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public RadicalFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * Sets the root index, the n of the nth root.
         * @param rootIndex the root index, the n of the nth root
         * @return this builder
         */
        public RadicalFunctionBuilder rootIndex(final double rootIndex) {
            this.rootIndex = rootIndex;
            return this;
        }

        /**
         * Sets the body.
         * @param body the body
         * @return this builder
         */
        public RadicalFunctionBuilder body(final UnivariateFunction body) {
            this.body = body;
            return this;
        }

        /**
         * {@return a new {@link RadicalFunction} with the values set on this builder}
         */
        public RadicalFunction build() {
            return new RadicalFunction(this.funcName, this.varName, this.rootIndex, this.body);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static RadicalFunctionBuilder builder() {
        return new RadicalFunctionBuilder();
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
     * {@return the root index, the n of the nth root}
     */
    public double getRootIndex() {
        return this.rootIndex;
    }

    /**
     * {@return the body}
     */
    public UnivariateFunction getBody() {
        return this.body;
    }
}
