package io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric;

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
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

/**
 * The inverse tangent of an inner function, arctan(g(x)): the angle in (-π/2, π/2) whose tangent
 * is g(x). It is defined wherever g is, and increasing in g, so its values run from -π/2 to π/2
 * without reaching either. Instances never change once built.
 */
@Getter
public class ArcTangentFunction implements UnivariateFunction {

    private final String funcName;
    private final String varName;
    private final UnivariateFunction innerFunction;
    private final boolean isIndefiniteIntegral;

    /**
     * @param funcName the function's name
     * @param varName the variable's name
     * @param innerFunction g in arctan(g(x))
     * @param isIndefiniteIntegral whether the function is the result of an indefinite integral
     */
    @Builder
    public ArcTangentFunction(final String funcName, final String varName, final @NonNull UnivariateFunction innerFunction,
                              final boolean isIndefiniteIntegral) {
        this.funcName = funcName;
        this.varName = varName;
        this.innerFunction = innerFunction;
        this.isIndefiniteIntegral = isIndefiniteIntegral;
    }

    /** arctan x, named "arctan", in the variable x. */
    public static UnivariateFunction defaultFunc() {
        return ArcTangentFunction.builder()
                .funcName("arctan")
                .varName("x")
                .innerFunction(new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "x", "x"))
                .build();
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.INVERSE_TRIGONOMETRIC;
    }

    @Override
    public boolean isIndefiniteIntegral() {
        return this.isIndefiniteIntegral;
    }

    /** The inner function's domain, since arctan is defined for every real number. */
    @Override
    public RealSet getDomain() {
        return this.innerFunction.getDomain();
    }

    /**
     * The inner function's range mapped through arctan, which is increasing, so each range keeps
     * its bounds and whether they are included. An infinite bound maps to ±π/2, which arctan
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

    @Override
    public double evaluate(final Double... values) {
        return Math.atan(this.innerFunction.evaluate(values));
    }

    /** arctan of a constant becomes that constant; otherwise the inner function is simplified. */
    @Override
    public UnivariateFunction simplify() {
        final UnivariateFunction inner = this.innerFunction.simplify();
        if (inner instanceof ConstantFunction) {
            return ConstantFunction.builder().funcName(this.funcName).value(Math.atan(inner.evaluate())).build();
        }
        return new ArcTangentFunction(this.funcName, this.varName, inner, this.isIndefiniteIntegral);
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
                            new CompositeFunction("square", List.of(this.copyOfInner(), this.copyOfInner()))))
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
            return new PolynomialFunction(terms, name, this.varName, true);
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
                .isIndefiniteIntegral(true)
                .functions(List.of(
                        new CompositeFunction(name, List.of(
                                PolynomialFunction.constant(1 / slope, name, this.varName),
                                this.copyOfInner(),
                                this.deepCopy(this.funcName))),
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
    public String printBody() {
        return "arctan(" + this.innerFunction.printBody() + ")";
    }

    @Override
    public String toString() {
        return this.printFunc();
    }

    @Override
    public UnivariateFunction deepCopy(final String newFuncName) {
        return new ArcTangentFunction(newFuncName, this.varName, this.copyOfInner(), this.isIndefiniteIntegral);
    }

    private UnivariateFunction copyOfInner() {
        return this.innerFunction.deepCopy(this.innerFunction.getFuncName());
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
     * The largest value over the whole domain: arctan of the inner function's largest value,
     * since arctan is increasing; π/2 (never reached) when that value is +∞.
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
     * The smallest value over the whole domain: arctan of the inner function's smallest value;
     * -π/2 (never reached) when that value is -∞.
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
}
