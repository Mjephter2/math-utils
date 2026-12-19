package io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;

/**
 * A natural logarithm function.
 */
public final class NaturalLogFunction extends LogFunction {

    /**
     * ln(g(x)) for the given body g.
     * @param funcName the name of the function
     * @param varName the name of the variable
     * @param body the function g inside the logarithm
     */
    public NaturalLogFunction(final String funcName, final String varName, final UnivariateFunction body) {
        super(funcName, varName, body, Math.E);
    }

    /**
     * ln|g|, the natural log of the absolute value of g, as it appears in antiderivatives such as
     * ∫1/x = ln|x|.
     * @param g the function inside the absolute value
     * @param varName the variable name of the result
     * @return ln|g|, named "ln"
     */
    public static NaturalLogFunction lnOfAbs(final UnivariateFunction g, final String varName) {
        return new NaturalLogFunction("ln", varName, AbsoluteValueFunction.builder()
                .funcName("abs")
                .varName(varName)
                .innerFunction(g)
                .build());
    }

    @Override
    public String formula() {
        return "ln" + "(" + this.getBody().formula() + ")";
    }
}
