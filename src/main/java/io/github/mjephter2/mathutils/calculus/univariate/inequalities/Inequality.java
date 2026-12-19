package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;


/**
 * An inequality between two univariate functions, such as x² - 1 {@code <} 3x. It never changes
 * once built.
 */
public interface Inequality {

    /** {@return the left side of the inequality} */
    UnivariateFunction getLeftSide();

    /** {@return the right side of the inequality} */
    UnivariateFunction getRightSide();

    /** {@return the comparison between the two sides} */
    InequalityType getType();

    /**
     * Solves the inequality. The inequality is not changed, so each call gives the same answer.
     * @return the values of the variable that satisfy the inequality
     */
    RealSet solve();

    /**
     * {@return the inequality as text: each side's formula on either side of its symbol, such as
     * {@code 6x + 2 < x + 12}}
     */
    @Override
    String toString();
}
