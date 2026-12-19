package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;

/**
 * Interface representing an equation.
 */
public interface Equation {

    /**
     * @return the left side of the equation.
     */
    UnivariateFunction getLeftSide();

    /**
     * @return the right side of the equation.
     */
    UnivariateFunction getRightSide();

    /**
     * Solves the equation.
     */
    void solve();

    default String print() {
        return this.getLeftSide().printBody() + " = " + this.getRightSide().printBody();
    }
}
