package io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric;

import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import java.util.Optional;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;

/**
 * The inverse tangent of an inner function, arctan(g(x)): the angle in (-π/2, π/2) whose tangent
 * is g(x). It is defined wherever g is, and increasing in g, so its values run from -π/2 to π/2
 * without reaching either. Instances never change once built.
 */
public final class ArcTangentFunction implements UnivariateFunction {

    private final String funcName;
    private final String varName;
    private final UnivariateFunction innerFunction;

    /**
     * arctan(g(x)), for the given inner function g.
     * @param funcName the function's name
     * @param varName the variable's name
     * @param innerFunction g in arctan(g(x))
     */
    public ArcTangentFunction(final String funcName, final String varName, final UnivariateFunction innerFunction) {
        Objects.requireNonNull(innerFunction, "innerFunction");
        this.funcName = funcName;
        this.varName = varName;
        this.innerFunction = innerFunction;
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.INVERSE_TRIGONOMETRIC;
    }

    /** {@return the inner function's domain, since arctan is defined for every real number} */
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

    /**
     * {@return the inner function's range mapped through arctan, which is increasing, so each range keeps
     * its bounds and whether they are included} An infinite bound maps to ±π/2, which arctan
     * never reaches, so it is left out: arctan x gives (-π/2, π/2), and arctan(x²) gives [0, π/2).
     */
    @Override
    public RealSet getRange() {
        final List<Range> values = new ArrayList<>();
        for (final Range range : this.innerFunction.getRange().getIntervals()) {
            values.add(map(range));
        }
        return RealSet.of(values);
    }

    /** arctan is increasing, so it maps a range bound to bound; ±∞ bounds are never included. */
    private static Range map(final Range range) {
        return new Range(Math.atan(range.getLowerBound()), Math.atan(range.getUpperBound()),
                range.isIncludeLowerBound(), range.isIncludeUpperBound());
    }

    /**
     * {@return arctan of the inner function's exact value, where it is a known angle: 0 at 0, π/6
     * at √3/3, π/4 at 1 and π/3 at √3, and their negatives; nothing elsewhere, as arctan of any
     * other number has no exact form here}
     */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        ExactArithmetic.checked(x);
        return this.innerFunction.exactValueAt(x).flatMap(ArcTangentFunction::angle);
    }

    /**
     * {@inheritDoc} The bounds ±π/2 and arctan of the inner function's exact bounds, where they are
     * known angles, are given exactly, so arctan x has the range (-π/2, π/2) and arctan(x² + 1)
     * the range [π/4, π/2).
     */
    @Override
    public Map<Double, ExactValue> exactRangeValues() {
        final List<ExactValue> known = new ArrayList<>();
        final ExactPower halfPi = ExactPower.pi().divide(ExactNumber.of(2));
        known.add(halfPi);
        known.add(ExactArithmetic.negate(halfPi));
        this.innerFunction.exactRangeValues().values().forEach(bound -> angle(bound).ifPresent(known::add));
        return ExactBounds.valuesOf(getRange(), known);
    }

    /** {@return the angle whose tangent is the value, when it is 0 or ±π/6, ±π/4 or ±π/3} */
    private static Optional<ExactValue> angle(final ExactValue tangent) {
        if (tangent.signum() == 0) {
            return Optional.of(ExactNumber.ZERO);
        }
        if (tangent.signum() < 0) {
            return angle(ExactArithmetic.negate(tangent)).map(ExactArithmetic::negate);
        }
        final ExactNumber root3 = ExactNumber.of(3).sqrt().orElseThrow();
        final int sixths;
        if (tangent.equals(root3.divide(ExactNumber.of(3)))) {
            sixths = 1;
        } else if (tangent.equals(ExactNumber.ONE)) {
            return Optional.of(ExactPower.pi().divide(ExactNumber.of(4)));
        } else if (tangent.equals(root3)) {
            sixths = 2;
        } else {
            return Optional.empty();
        }
        return Optional.of(ExactPower.pi().multiply(ExactNumber.fraction(sixths, 6)));
    }

    @Override
    public double evaluate(final double x) {
        return Math.atan(this.innerFunction.evaluate(x));
    }

    /** arctan of a constant becomes that constant; otherwise the inner function is simplified. */
    @Override
    public UnivariateFunction simplify() {
        final UnivariateFunction inner = this.innerFunction.simplify();
        if (inner instanceof ConstantFunction) {
            return ConstantFunction.builder().funcName(this.funcName).value(Math.atan(inner.evaluate(0.0))).build();
        }
        return new ArcTangentFunction(this.funcName, this.varName, inner);
    }

    /**
     * Chain rule: (arctan g)' = g' / (1 + g²). With a polynomial g, 1 + g² is built as one
     * polynomial. A constant g gives 0.
     */
    @Override
    public UnivariateFunction derivative() {
        final String name = this.funcName + "'";
        if (PolynomialFunction.linearSlope(this.innerFunction).orElse(Double.NaN) == 0) {
            return PolynomialFunction.constant(0, name, this.varName);
        }
        final UnivariateFunction denominator;
        if (this.innerFunction instanceof PolynomialFunction polynomial) {
            denominator = PolynomialFunction.constant(1, name, this.varName).add(polynomial.multiplyBy(polynomial));
        } else {
            denominator = ComplexFunction.builder()
                    .funcName(name + "denominator")
                    .varName(this.varName)
                    .functions(List.of(
                            new CompositeFunction("one", List.of(PolynomialFunction.constant(1, "one", this.varName))),
                            new CompositeFunction("square", List.of(this.innerFunction, this.innerFunction))))
                    .build();
        }
        return RationalFunction.builder()
                .funcName(name)
                .varName(this.varName)
                .numerator(this.innerFunction.derivative())
                .denominator(denominator)
                .build();
    }

    /**
     * Antiderivative when the inner function is linear, u = ax + b (a PolynomialFunction of degree
     * at most 1, or a ConstantFunction), the constant of integration left out. With a ≠ 0, by
     * parts: ∫arctan(u) = (u·arctan(u) - ½·ln(1 + u²)) / a. With a = 0 the function is the
     * constant arctan(b), and the antiderivative is arctan(b)·x.
     * Other inner functions throw; their definite integrals still use the numeric fallback.
     * @throws UnsupportedOperationException when the inner function is not linear
     */
    @Override
    public UnivariateFunction integral() {
        final OptionalDouble linearSlope = PolynomialFunction.linearSlope(this.innerFunction);
        if (linearSlope.isEmpty()) {
            throw new UnsupportedOperationException(
                    "Indefinite integral of arctan is only implemented for a linear inner function (ax + b)");
        }
        final double slope = linearSlope.getAsDouble();
        final String name = "∫" + this.funcName;
        if (slope == 0) {
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(this.evaluate(0.0), this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName);
        }
        final double intercept = this.innerFunction.evaluate(0.0);
        // 1 + u² = a²x² + 2abx + (1 + b²)
        final List<PolynomialTerm> onePlusUSquared = new LinkedList<>();
        onePlusUSquared.add(new PolynomialTerm(slope * slope, this.varName, 2));
        onePlusUSquared.add(new PolynomialTerm(2 * slope * intercept, this.varName, 1));
        onePlusUSquared.add(new PolynomialTerm(1 + intercept * intercept, this.varName, 0));
        return ComplexFunction.builder()
                .funcName(name)
                .varName(this.varName)
                .functions(List.of(
                        new CompositeFunction(name, List.of(
                                PolynomialFunction.constant(1 / slope, name, this.varName),
                                this.innerFunction,
                                this)),
                        new CompositeFunction(name, List.of(
                                PolynomialFunction.constant(-0.5 / slope, name, this.varName),
                                new NaturalLogFunction("ln", this.varName,
                                        new PolynomialFunction(onePlusUSquared, "u", this.varName))))))
                .build();
    }

    /** arctan of the inner function's limit; ±π/2 when that limit is ±∞. */
    @Override
    public double limit(final double value) {
        return Math.atan(this.innerFunction.limit(value));
    }

    @Override
    public String formula() {
        return "arctan(" + this.innerFunction.formula() + ")";
    }

    @Override
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return new ArcTangentFunction(newFuncName, this.varName, this.innerFunction);
    }

    /** Equal when the inner functions are equal; names are ignored. */
    @Override
    public boolean equals(final Object other) {
        return other instanceof ArcTangentFunction otherArcTangent
                && this.innerFunction.equals(otherArcTangent.innerFunction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(FunctionType.INVERSE_TRIGONOMETRIC, this.innerFunction);
    }

    /**
     * {@return the largest value over the whole domain: arctan of the inner function's largest value,
     * since arctan is increasing; π/2 (never reached) when that value is +∞}
     */
    @Override
    public double getMaxValue() {
        return Math.atan(this.innerFunction.getMaxValue());
    }

    /** arctan of the inner function's largest value over the range. */
    @Override
    public double getMaxValue(final Range range) {
        return Math.atan(this.innerFunction.getMaxValue(range));
    }

    /**
     * {@return the smallest value over the whole domain: arctan of the inner function's smallest value;
     * -π/2 (never reached) when that value is -∞}
     */
    @Override
    public double getMinValue() {
        return Math.atan(this.innerFunction.getMinValue());
    }

    /** arctan of the inner function's smallest value over the range. */
    @Override
    public double getMinValue(final Range range) {
        return Math.atan(this.innerFunction.getMinValue(range));
    }

    /**
     * Builds a {@link ArcTangentFunction} one value at a time; see {@link ArcTangentFunction#builder()}.
     */
    public static class ArcTangentFunctionBuilder {
        private String funcName;
        private String varName;
        private UnivariateFunction innerFunction;

        ArcTangentFunctionBuilder() {
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public ArcTangentFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public ArcTangentFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * Sets the inner function.
         * @param innerFunction the inner function
         * @return this builder
         */
        public ArcTangentFunctionBuilder innerFunction(final UnivariateFunction innerFunction) {
            Objects.requireNonNull(innerFunction, "innerFunction");
            this.innerFunction = innerFunction;
            return this;
        }

        /**
         * {@return a new {@link ArcTangentFunction} with the values set on this builder}
         */
        public ArcTangentFunction build() {
            return new ArcTangentFunction(this.funcName, this.varName, this.innerFunction);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static ArcTangentFunctionBuilder builder() {
        return new ArcTangentFunctionBuilder();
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
     * {@return the inner function}
     */
    public UnivariateFunction getInnerFunction() {
        return this.innerFunction;
    }
}
