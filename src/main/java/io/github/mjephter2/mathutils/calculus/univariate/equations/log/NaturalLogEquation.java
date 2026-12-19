package io.github.mjephter2.mathutils.calculus.univariate.equations.log;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import lombok.Getter;

/**
 * Represents an equation with a natural log function on the left side and a function on the right side
 */
@Getter
public class NaturalLogEquation extends LogEquation {

    public NaturalLogEquation(final NaturalLogFunction leftSide, final UnivariateFunction rightSide) {
        super(leftSide, rightSide, null);
    }
}
