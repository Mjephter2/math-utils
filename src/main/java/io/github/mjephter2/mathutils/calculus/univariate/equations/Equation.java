package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;

/**
 * Interface representing an equation.
 */
public interface Equation {

    /**
     * {@return the left side of the equation}
     */
    UnivariateFunction getLeftSide();

    /**
     * {@return the right side of the equation}
     */
    UnivariateFunction getRightSide();

    /**
     * Solves the equation. The equation is not changed, so each call gives the same answer.
     * @return the roots and the intervals where every x solves the equation
     */
    EquationSolution solve();

    /**
     * {@return the equation as text: each side's formula on either side of "=", such as "x² - 1 = 0.0"}
     */
    @Override
    String toString();
}
