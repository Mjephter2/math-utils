package io.github.mjephter2.mathutils.calculus.univariate.functions.radicals;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.internal.SuperscriptUtil;

/**
 * Class implementing a Square Root function.
 */
public final class SquareRootFunction extends RadicalFunction {

    private static final String SQUARE_ROOT = "√";

    /**
     * √(g(x)) for the given body g.
     * @param funcName the name of the function
     * @param varName the name of the variable
     * @param body the function g under the root
     */
    public SquareRootFunction(final String funcName, final String varName, final UnivariateFunction body) {
        super(funcName, varName, 2, body);
    }

    @Override
    public String formula() {
        return SuperscriptUtil.convertToSuperscript(2) + SQUARE_ROOT + "(" + this.getBody().formula() + ")";
    }
}
