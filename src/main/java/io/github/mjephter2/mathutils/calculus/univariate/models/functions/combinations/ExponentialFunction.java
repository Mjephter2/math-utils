package io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumberUtils;

import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import lombok.Builder;
import lombok.Getter;

/**
 * Represents an exponential function
 */
@Builder
@Getter
public class ExponentialFunction implements Function {

    private final double base;
    private final String funcName;
    private final String varName;
    private final Function exponent;
    private boolean isIndefiniteIntegral;

    public static Function defaultFunc() {
        return ExponentialFunction.builder()
                .funcName("DefaultExponentialFunction")
                .base(Math.E)
                .exponent(PolynomialFunction.defaultFunc())
                .build();
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.EXPONENTIAL;
    }

    @Override
    public List<Range> getDomain() {
        return List.of(Range.atLeast(0.0));
    }

    @Override
    public List<Range> getRange() {
        // TODO: Implement range for ExponentialFunction
        throw new UnsupportedOperationException("Unimplemented method 'getRange'");
    }

    @Override
    public double evaluate(Double... values) {
        return Math.pow(base, exponent.evaluate(values));
    }

    @Override
    public Function simplify() {
        if (this.exponent instanceof ConstantFunction) {
            return ConstantFunction.builder()
                    .funcName(this.funcName)
                    .value(Math.pow(base, exponent.evaluate()))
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
    public Function derivative() {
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
                        this.deepCopy(this.funcName)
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
    public Function integral() {
        final double slope = PolynomialFunction.linearSlope(this.exponent).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of an exponential function is only implemented for a linear exponent (ax + b)"));
        if (!(this.base > 0)) {
            throw new ArithmeticException("The base of an exponential function must be positive, but is " + this.base);
        }
        final String name = "∫" + this.funcName;
        if (slope == 0 || this.base == 1) {
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(this.evaluate(0.0), this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName, true);
        }
        return new CompositeFunction(name, List.of(
                PolynomialFunction.constant(1 / (slope * Math.log(this.base)), name, this.varName),
                this.deepCopy(this.funcName)));
    }


    @Override
    public double limit(double value) {
        // TODO: Handle special limit cases for ExponentialFunction
        return Math.pow(base, exponent.limit(value));
    }

    @Override
    public String printBody() {
        return String.format("%s^(%s)", NumberUtils.round(base, 2), exponent.printBody());
    }

    @Override
    public Function deepCopy(final String newFuncName) {
        return ExponentialFunction.builder()
                .funcName(newFuncName)
                .varName(this.varName)
                .base(this.base)
                .exponent(this.exponent.deepCopy(this.exponent.getFuncName()))
                .build();
    }

    @Override
    public boolean equals(final Object other) {
        if (other.hashCode() == this.hashCode()) {
            return true;
        }
        if (other instanceof ExponentialFunction) {
            final ExponentialFunction otherExp = (ExponentialFunction) other;
            return this.base == otherExp.base && this.exponent.printBody().equals(otherExp.exponent.printBody());
        }
        return false;
    }

    @Override
    public double getMaxValue() {
        return Math.pow(this.base, this.exponent.getMaxValue());
    }

    @Override
    public double getMaxValue(Range range) {
        final Range overlap = range.intersection(this.exponent.getDomain().get(0));
        double maxValue = Double.MIN_VALUE;
        for (double i = overlap.getLowerBound(); i <= overlap.getUpperBound(); i += 0.01) {
            final double value = this.evaluate(i);
            if (value > maxValue) {
                maxValue = value;
            }
        }
        return maxValue;
    }

    @Override
    public double getMinValue() {
        return Math.pow(this.base, this.exponent.getMinValue());
    }

    @Override
    public double getMinValue(Range range) {
        final Range overlap = range.intersection(this.exponent.getDomain().get(0));
        double minValue = Double.MAX_VALUE;
        for (double i = overlap.getLowerBound(); i <= overlap.getUpperBound(); i += 0.01) {
            final double value = this.evaluate(i);
            if (value < minValue) {
                minValue = value;
            }
        }
        return minValue;
    }
}
