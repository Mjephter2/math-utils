package io.github.mjephter2.mathutils.calculus.univariate.models.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.core.RealSet;


/**
 * Represents an inequality
 */
public interface Inequality {

    Function getLeftSide();

    Function getRightSide();

    InequalityType getType();

    /**
     * The values of the variable that satisfy the inequality, once {@link #solve()} has run
     * (null before).
     */
    RealSet getSolution();

    /**
     * Solves the inequality, so that {@link #getSolution()} returns the values that satisfy it.
     */
    void solve();

    /**
     * Prints the inequality
     * @return the inequality as a string
     */
    default String printInequality() {
        return this.getLeftSide().printBody() + " " + this.getType().getSymbol() + " " + this.getRightSide().printBody();
    }
}
