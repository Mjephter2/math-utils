package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;


/**
 * Represents an inequality
 */
public interface Inequality {

    UnivariateFunction getLeftSide();

    UnivariateFunction getRightSide();

    InequalityType getType();

    /**
     * Solves the inequality. The inequality is not changed, so each call gives the same answer.
     * @return the values of the variable that satisfy the inequality
     */
    RealSet solve();

    /**
     * The inequality as text: each side's formula on either side of its symbol, such as
     * "6x + 2 < x + 12".
     */
    @Override
    String toString();
}
