package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.List;

/**
 * Test helper: the function x named g, reporting a narrower range than all real numbers, so a
 * test of a trigonometric function can pick the angles its inner function takes.
 */
final class AngleFunction implements UnivariateFunction {

    private final PolynomialFunction x =
            new PolynomialFunction(List.of(new PolynomialTerm(1, "x", 1)), "g", "x");
    private final RealSet range;

    AngleFunction(final Range... ranges) {
        this.range = RealSet.of(ranges);
    }

    @Override
    public RealSet getRange() {
        return this.range;
    }

    @Override
    public String getFuncName() {
        return this.x.getFuncName();
    }

    @Override
    public String getVarName() {
        return this.x.getVarName();
    }

    @Override
    public FunctionType getFuncType() {
        return this.x.getFuncType();
    }

    @Override
    public RealSet getDomain() {
        return this.x.getDomain();
    }

    @Override
    public double evaluate(final double value) {
        return this.x.evaluate(value);
    }

    @Override
    public UnivariateFunction simplify() {
        return this;
    }

    @Override
    public UnivariateFunction derivative() {
        return this.x.derivative();
    }

    @Override
    public UnivariateFunction integral() {
        return this.x.integral();
    }

    @Override
    public String formula() {
        return this.x.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return this.x.withName(newFuncName);
    }

    @Override
    public double getMaxValue() {
        return this.x.getMaxValue();
    }

    @Override
    public double getMaxValue(final Range range) {
        return this.x.getMaxValue(range);
    }

    @Override
    public double getMinValue() {
        return this.x.getMinValue();
    }

    @Override
    public double getMinValue(final Range range) {
        return this.x.getMinValue(range);
    }
}
