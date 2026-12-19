package io.github.mjephter2.mathutils.calculus.univariate.functions.radicals;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.internal.SuperscriptUtil;
import lombok.Getter;

/**
 * Class implementing a Square Root function.
 */
@Getter
public class SquareRootFunction extends RadicalFunction {

    private static final String SQUARE_ROOT = "√";

    public SquareRootFunction(final String funcName, final String varName, final UnivariateFunction body) {
        super(funcName, varName, 2, body, body.isIndefiniteIntegral());
    }

    @Override
    public String printBody() {
        return SuperscriptUtil.convertToSuperscript(2) + SQUARE_ROOT + "(" + this.getBody().printBody() + ")";
    }
}
