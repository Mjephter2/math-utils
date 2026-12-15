package io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

import lombok.Builder;
import lombok.Getter;

/**
 * Class implementing an Absolute Value function
 */
@Getter
@Builder
public final class AbsoluteValueFunction implements Function {

    private final String varName;
    private final String funcName;
    private final Function innerFunction;
    private final boolean isIndefiniteIntegral;

    public static Function defaultFunction() {
        return AbsoluteValueFunction.builder()
                .funcName("DefaultAbsoluteValueFunction")
                .varName("x")
                .innerFunction(PolynomialFunction.defaultFunc())
                .build();
    }

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.ABSOLUTE_VALUE;
    }

    @Override
    public List<Range> getDomain() {
        return this.innerFunction.getDomain();
    }

    @Override
    public List<Range> getRange() {
        return this.innerFunction.getRange().stream().map(Range::abs).collect(Collectors.toList());
    }

    @Override
    public double evaluate(Double... values) {
        return Math.abs(this.innerFunction.evaluate(values));
    }

    @Override
    /**
     * |c| for a constant inner function c, as a ConstantFunction; otherwise the absolute value of
     * the simplified inner function.
     */
    public Function simplify() {
        final Function inner = this.innerFunction.simplify();
        if (inner instanceof ConstantFunction) {
            return ConstantFunction.builder()
                    .funcName(this.funcName)
                    .value(Math.abs(inner.evaluate()))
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
    public Function derivative() {
        if (this.innerFunction instanceof ConstantFunction) {
            return PolynomialFunction.constant(0, this.funcName + "'", this.varName);
        }
        final Function innerDerivative = this.innerFunction.derivative();
        final RationalFunction signOfInner = RationalFunction.builder()
                .funcName("sign")
                .varName(this.varName)
                .numerator(this.innerFunction.deepCopy(this.innerFunction.getFuncName()))
                .denominator(this.deepCopy(this.funcName))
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
    public Function integral() {
        final double slope = PolynomialFunction.linearSlope(this.innerFunction).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of an absolute value is only implemented for a linear inner function (ax + b)"));
        final String name = "∫" + this.funcName;
        if (slope == 0) {
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(this.evaluate(0.0), this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName, true);
        }
        return new CompositeFunction(name, List.of(
                PolynomialFunction.constant(1 / (2 * slope), name, this.varName),
                this.innerFunction.deepCopy(this.innerFunction.getFuncName()),
                this.deepCopy(this.funcName)));
    }



    @Override
    public String printBody() {
        return "| " + this.innerFunction.printBody() + " |";
    }

    @Override
    public Function deepCopy(final String newFuncName) {
        return AbsoluteValueFunction.builder()
                .funcName(newFuncName)
                .varName(this.varName)
                .innerFunction(this.innerFunction.deepCopy(this.innerFunction.getFuncName()))
                .build();
    }

    @Override
    public boolean equals(final Object other) {
        if (this.hashCode() == other.hashCode()) {
            return true;
        }
        if (other instanceof AbsoluteValueFunction) {
            return this.varName.equals(((AbsoluteValueFunction) other).varName) &&
                    this.innerFunction.equals(((AbsoluteValueFunction) other).innerFunction);
        }
        return false;
    }

    @Override
    public double getMaxValue() {
        return Math.max(
                Math.abs(this.getInnerFunction().getMaxValue()),
                Math.abs(this.getInnerFunction().getMinValue())
        );
    }

    @Override
    public double getMaxValue(Range range) {
        final Range overlap = range.intersection(this.getDomain().get(0));
        double maxValue = Double.MIN_VALUE;
        for (double i = overlap.getLowerBound(); i <= overlap.getUpperBound(); i += 0.01) {
            if (this.evaluate(i) > maxValue) {
                maxValue = this.evaluate(i);
            }
        }
        return maxValue;
    }

    @Override
    public double getMinValue() {
        return Math.min(
                Math.abs(this.getInnerFunction().getMaxValue()),
                Math.abs(this.getInnerFunction().getMinValue())
        );
    }

    @Override
    public double getMinValue(Range range) {
        final Range overlap = range.intersection(this.getDomain().get(0));
        double minValue = Double.MAX_VALUE;
        for (double i = overlap.getLowerBound(); i <= overlap.getUpperBound(); i += 0.01) {
            if (this.evaluate(i) < minValue) {
                minValue = this.evaluate(i);
            }
        }
        return minValue;
    }
}
