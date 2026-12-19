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
     * Prints the inequality
     * @return the inequality as a string
     */
    default String printInequality() {
        return this.getLeftSide().printBody() + " " + this.getType().getSymbol() + " " + this.getRightSide().printBody();
    }
}
