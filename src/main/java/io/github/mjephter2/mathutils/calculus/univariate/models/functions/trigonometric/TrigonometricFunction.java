package io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric;

import lombok.Builder;
import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;

import java.util.LinkedList;
import java.util.List;

import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COTANGENT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.TANGENT;

/**
 * Represents a trigonometric function
 */
@Builder
@Getter
public class TrigonometricFunction implements Function {

    /** π/2, the spacing of the angles where sin and cos are 0 or ±1. */
    private static final double HALF_PI = Math.PI / 2;

    /** Angles at least this large are never treated as exact multiples of π/2. */
    private static final double LARGEST_SNAPPED_ANGLE = 1e9;

    private final String funcName;
    private final String varName;
    private final TrigonometricFunctionType trigonometricFunctionType;
    private final Function innerFunction;
    private boolean isIndefiniteIntegral;

    @Override
    public FunctionType getFuncType() {
        return FunctionType.TRIGONOMETRIC;
    }

    @Override
    public List<Range> getDomain() {
        return this.innerFunction.getDomain();
    }

    @Override
    public List<Range> getRange() {
        // TODO: Implement getRange for TrigonometricFunction
        throw new UnsupportedOperationException("Unimplemented method 'getRange'");
    }

    @Override
    public double evaluate(Double... values) {
        final double angle = this.innerFunction.evaluate(values);
        final int quarterTurn = quarterTurn(angle);
        if (quarterTurn >= 0) {
            return evaluateAtQuarterTurn(quarterTurn);
        }
        switch (this.trigonometricFunctionType) {
            case COSINE:
                return Math.cos(angle);
            case SINE:
                return Math.sin(angle);
            case TANGENT:
                return Math.tan(angle);
            case SECANT:
                return 1 / Math.cos(angle);
            case COSECANT:
                return 1 / Math.sin(angle);
            case COTANGENT:
                return 1 / Math.tan(angle);
            default:
                throw new IllegalArgumentException("No trigonometric function type with name " + this.trigonometricFunctionType);
        }
    }

    /**
     * Returns which multiple of π/2 the angle is, as 0, 1, 2 or 3 (k mod 4 for kπ/2),
     * or -1 when the angle is not a multiple of π/2.
     * An angle counts as kπ/2 when it is within one unit in the last place (ulp) of it,
     * which covers the rounding in values such as Math.PI / 2 or 3 * Math.PI / 2.
     * Angles of size 1e9 or more are left to Math: there one ulp is no longer small next to π/2.
     */
    private static int quarterTurn(final double angle) {
        if (!(Math.abs(angle) < LARGEST_SNAPPED_ANGLE)) {
            return -1;
        }
        final double turns = Math.rint(angle / HALF_PI);
        if (!(Math.abs(angle - turns * HALF_PI) <= Math.ulp(angle))) {
            return -1;
        }
        return (int) Math.floorMod((long) turns, 4L);
    }

    /**
     * Exact value at kπ/2, where sin and cos are 0 or ±1.
     * Where the function has a vertical asymptote (tan and sec at π/2 + kπ, csc and cot at kπ)
     * the value is the one-sided limit from the right, +∞ or -∞: csc(0) = +∞, csc(π) = -∞,
     * tan(π/2) = -∞. The zeros below carry the sign that sin and cos have just to the right
     * of each angle, so dividing by them gives that infinity.
     */
    private double evaluateAtQuarterTurn(final int quarterTurn) {
        final double[] sines = {0.0, 1, -0.0, -1};
        final double[] cosines = {1, -0.0, -1, 0.0};
        final double sin = sines[quarterTurn];
        final double cos = cosines[quarterTurn];
        final double value;
        switch (this.trigonometricFunctionType) {
            case SINE:
                value = sin;
                break;
            case COSINE:
                value = cos;
                break;
            case TANGENT:
                value = sin / cos;
                break;
            case SECANT:
                value = 1 / cos;
                break;
            case COSECANT:
                value = 1 / sin;
                break;
            case COTANGENT:
                value = cos / sin;
                break;
            default:
                throw new IllegalArgumentException("No trigonometric function type with name " + this.trigonometricFunctionType);
        }
        // Adding 0.0 turns a -0.0 result into 0.0 and leaves every other value unchanged
        return value + 0.0;
    }

    public static Function defaultFunc() {
        return TrigonometricFunction.builder()
                .funcName("DefaultTrigonometricFunction")
                .varName("x")
                .trigonometricFunctionType(COSINE)
                .innerFunction(PolynomialFunction.defaultFunc())
                .build();
    }

    @Override
    public Function simplify() {
        if (this.innerFunction.getFuncType() == FunctionType.CONSTANT) {
            return ConstantFunction.builder()
                    .funcName(this.funcName)
                    .value(this.evaluate())
                    .build();
        }
        return TrigonometricFunction.builder()
                .funcName(this.funcName)
                .varName(this.varName)
                .trigonometricFunctionType(this.trigonometricFunctionType)
                .innerFunction(this.innerFunction.simplify())
                .build();
    }

    /**
     * Returns the derivative using the chain rule, where u is the inner function:
     * <ul>
     *     <li>sin(u)' = u' · cos(u)</li>
     *     <li>cos(u)' = -1 · u' · sin(u)</li>
     *     <li>tan(u)' = u' · sec(u) · sec(u)</li>
     *     <li>sec(u)' = u' · sec(u) · tan(u)</li>
     *     <li>csc(u)' = -1 · u' · csc(u) · cot(u)</li>
     *     <li>cot(u)' = -1 · u' · csc(u) · csc(u)</li>
     * </ul>
     * The result is a {@link CompositeFunction} (a product of factors).
     */
    @Override
    public Function derivative() {
        final Function innerDerivative = innerFunction.derivative();
        final PolynomialFunction minusOne = PolynomialFunction.constant(-1, this.funcName, this.varName);
        switch (this.trigonometricFunctionType) {
            case SINE:
                return product(innerDerivative, withType(COSINE));
            case COSINE:
                return product(minusOne, innerDerivative, withType(SINE));
            case TANGENT:
                return product(innerDerivative, withType(SECANT), withType(SECANT));
            case SECANT:
                return product(innerDerivative, withType(SECANT), withType(TANGENT));
            case COSECANT:
                return product(minusOne, innerDerivative, withType(COSECANT), withType(COTANGENT));
            case COTANGENT:
                return product(minusOne, innerDerivative, withType(COSECANT), withType(COSECANT));
            default:
                throw new IllegalArgumentException("No trigonometric function type with name " + this.trigonometricFunctionType);
        }
    }

    /** The product of the given factors, named after this function's derivative. */
    private CompositeFunction product(final Function... factors) {
        return new CompositeFunction(this.funcName + "'", List.of(factors));
    }

    /** A trigonometric function of the given type with a copy of this function's inner function. */
    private TrigonometricFunction withType(final TrigonometricFunctionType type) {
        return new TrigonometricFunction(this.funcName, this.varName, type,
                innerFunction.deepCopy(innerFunction.getFuncName()), false);
    }

    /**
     * Antiderivative when the inner function is linear, u = ax + b (a PolynomialFunction of degree
     * at most 1, or a ConstantFunction). With a ≠ 0, the constant of integration left out:
     * <ul>
     *     <li>∫sin(u) = -cos(u) / a</li>
     *     <li>∫cos(u) = sin(u) / a</li>
     *     <li>∫tan(u) = -ln|cos(u)| / a</li>
     *     <li>∫sec(u) = ln|sec(u) + tan(u)| / a</li>
     *     <li>∫csc(u) = -ln|csc(u) + cot(u)| / a</li>
     *     <li>∫cot(u) = ln|sin(u)| / a</li>
     * </ul>
     * With a = 0 the function is the constant k = f(b), and the antiderivative is k·x.
     * Other inner functions (such as sin(x²)) generally have no antiderivative in terms of
     * these functions, so they throw; their definite integrals still work through the
     * numeric fallback of {@link #integral(double, double)}.
     * @throws UnsupportedOperationException when the inner function is not linear
     */
    @Override
    public Function integral() {
        final double slope = linearSlope(this.innerFunction);
        final String name = "∫" + this.funcName;
        if (slope == 0) {
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(this.evaluate(0.0), this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName, true);
        }
        final PolynomialFunction oneOverSlope = PolynomialFunction.constant(1 / slope, name, this.varName);
        final PolynomialFunction minusOneOverSlope = PolynomialFunction.constant(-1 / slope, name, this.varName);
        switch (this.trigonometricFunctionType) {
            case SINE:
                return new CompositeFunction(name, List.of(minusOneOverSlope, withType(COSINE)));
            case COSINE:
                return new CompositeFunction(name, List.of(oneOverSlope, withType(SINE)));
            case TANGENT:
                return new CompositeFunction(name, List.of(minusOneOverSlope, lnOfAbs(withType(COSINE))));
            case SECANT:
                return new CompositeFunction(name, List.of(oneOverSlope, lnOfAbs(sum(withType(SECANT), withType(TANGENT)))));
            case COSECANT:
                return new CompositeFunction(name, List.of(minusOneOverSlope, lnOfAbs(sum(withType(COSECANT), withType(COTANGENT)))));
            case COTANGENT:
                return new CompositeFunction(name, List.of(oneOverSlope, lnOfAbs(withType(SINE))));
            default:
                throw new IllegalArgumentException("No trigonometric function type with name " + this.trigonometricFunctionType);
        }
    }

    /**
     * The slope a of a linear inner function ax + b: 0 for a constant.
     * @throws UnsupportedOperationException for any other inner function
     */
    private static double linearSlope(final Function inner) {
        if (inner instanceof ConstantFunction) {
            return 0;
        }
        if (inner instanceof PolynomialFunction && ((PolynomialFunction) inner).getDegree() <= 1) {
            return ((PolynomialFunction) inner).getTerms().stream()
                    .filter(term -> term.getExponent() == 1)
                    .mapToDouble(term -> term.getCoefficient())
                    .sum();
        }
        throw new UnsupportedOperationException(
                "Indefinite integral of a trigonometric function is only implemented for a linear inner function (ax + b)");
    }

    /** ln|g| for the given function g. */
    private NaturalLogFunction lnOfAbs(final Function g) {
        return new NaturalLogFunction("ln", this.varName, AbsoluteValueFunction.builder()
                .funcName("abs")
                .varName(this.varName)
                .innerFunction(g)
                .build());
    }

    /** f + g for two trigonometric functions. */
    private ComplexFunction sum(final TrigonometricFunction f, final TrigonometricFunction g) {
        return ComplexFunction.builder()
                .funcName("sum")
                .varName(this.varName)
                .functions(List.of(new CompositeFunction("f", List.of(f)), new CompositeFunction("g", List.of(g))))
                .build();
    }



    @Override
    public String printBody() {
        return TrigonometricFunctionType.toShortName(trigonometricFunctionType) + "(" + innerFunction.printBody() + ")";
    }

    @Override
    public Function deepCopy(final String newFuncName) {
        return TrigonometricFunction.builder()
                .funcName(newFuncName)
                .varName(this.varName)
                .trigonometricFunctionType(this.trigonometricFunctionType)
                .innerFunction(this.innerFunction.deepCopy(this.innerFunction.getFuncName()))
                .build();
    }

    @Override
    public boolean equals(final Object other) {
        if (other.hashCode() == this.hashCode()) {
            return true;
        }
        if (other instanceof TrigonometricFunction) {
            final TrigonometricFunction otherTrigonometricFunction = (TrigonometricFunction) other;
            return this.trigonometricFunctionType.equals(otherTrigonometricFunction.trigonometricFunctionType) && this.innerFunction.equals(otherTrigonometricFunction.innerFunction);
        }
        return false;
    }

    @Override
    public double getMaxValue() {
        // TODO: Implement getMaxValue for TrigonometricFunction
        throw new UnsupportedOperationException("Unimplemented method 'getMaxValue'");
    }

    @Override
    public double getMaxValue(Range range) {
        final Range overlap = range.intersection(this.getDomain().get(0));
        double maxValue = Double.NEGATIVE_INFINITY;
        for (double x = overlap.getLowerBound(); x <= overlap.getUpperBound(); x += 0.01) {
            final double y = this.evaluate(x);
            if (y > maxValue) {
                maxValue = y;
            }
        }
        return maxValue;
    }

    @Override
    public double getMinValue() {
        // TODO: Implement getMinValue for TrigonometricFunction
        throw new UnsupportedOperationException("Unimplemented method 'getMinValue'");
    }

    @Override
    public double getMinValue(Range range) {
        final Range overlap = range.intersection(this.getDomain().get(0));
        double minValue = Double.POSITIVE_INFINITY;
        for (double x = overlap.getLowerBound(); x <= overlap.getUpperBound(); x += 0.01) {
            final double y = this.evaluate(x);
            if (y < minValue) {
                minValue = y;
            }
        }
        return minValue;
    }
}
