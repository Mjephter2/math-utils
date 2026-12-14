package io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric;

import lombok.Builder;
import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;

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
        switch (this.trigonometricFunctionType) {
            case COSINE:
                return Math.cos(this.innerFunction.evaluate(values));
            case SINE:
                return Math.sin(this.innerFunction.evaluate(values));
            case TANGENT:
                return Math.tan(this.innerFunction.evaluate(values));
            case SECANT:
                return 1 / Math.cos(this.innerFunction.evaluate(values));
            case COSECANT:
                return 1 / Math.sin(this.innerFunction.evaluate(values));
            case COTANGENT:
                return 1 / Math.tan(this.innerFunction.evaluate(values));
            default:
                throw new IllegalArgumentException("No trigonometric function type with name " + this.trigonometricFunctionType);
        }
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

    @Override
    public Function integral() {
        // TODO: Implement integral for TrigonometricFunction
        throw new UnsupportedOperationException("Unimplemented method 'integral'");
    }


    @Override
    public double limit(double value) {
        // TODO: Implement limit for TrigonometricFunction
        throw new UnsupportedOperationException("Unimplemented method 'limit'");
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
