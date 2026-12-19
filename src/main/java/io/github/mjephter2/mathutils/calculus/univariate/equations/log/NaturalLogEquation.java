package io.github.mjephter2.mathutils.calculus.univariate.equations.log;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;

/**
 * Represents an equation with a natural log function on the left side and a function on the right side
 */
public final class NaturalLogEquation extends LogEquation {

    /**
     * The equation ln(g(x)) = right.
     * @param leftSide the natural logarithm on the left
     * @param rightSide the right side
     */
    public NaturalLogEquation(final NaturalLogFunction leftSide, final UnivariateFunction rightSide) {
        super(leftSide, rightSide);
    }
}
