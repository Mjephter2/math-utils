package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.function.DoubleUnaryOperator;

/**
 * A function of x for tests, given by a Java expression, a domain and a derivative, for behaviour
 * no function from the library shows, such as throwing when it is worked out.
 */
public class StubFunction implements UnivariateFunction {

    private final DoubleUnaryOperator values;
    private final RealSet domain;
    private final UnivariateFunction derivative;

    /**
     * @param values     f(x)
     * @param domain     where f is defined
     * @param derivative f', or null when no test takes it
     */
    public StubFunction(final DoubleUnaryOperator values, final RealSet domain, final UnivariateFunction derivative) {
        this.values = values;
        this.domain = domain;
        this.derivative = derivative;
    }

    @Override public String getFuncName() { return "f"; }
    @Override public String getVarName() { return "x"; }
    @Override public FunctionType getFuncType() { return null; }
    @Override public RealSet getDomain() { return domain; }
    @Override public RealSet getRange() { return RealSet.all(); }
    @Override public double evaluate(final double x) { return values.applyAsDouble(x); }
    @Override public UnivariateFunction simplify() { return this; }
    @Override public UnivariateFunction derivative() { return derivative; }
    @Override public UnivariateFunction integral() { return this; }
    @Override public String formula() { return "f(x)"; }
    @Override public UnivariateFunction withName(final String newFuncName) { return this; }
    @Override public double getMaxValue() { return 0; }
    @Override public double getMaxValue(final Range range) { return 0; }
    @Override public double getMinValue() { return 0; }
    @Override public double getMinValue(final Range range) { return 0; }
}
