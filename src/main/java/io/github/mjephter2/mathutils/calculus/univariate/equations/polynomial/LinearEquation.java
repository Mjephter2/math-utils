package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.Map;

/**
 * Class representing a linear equation.
 */
public final class LinearEquation extends PolynomialEquation {

    /**
     * The equation left = right, where left - right has a degree of at most 1.
     * @param leftSide the left side
     * @param rightSide the right side
     * @throws IllegalArgumentException if a side is null, or if left - right has a degree above 1
     */
    public LinearEquation(final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        super(leftSide, rightSide);

        if (this.getDegree() > 1) {
            throw new IllegalArgumentException("Invalid degree(s) passed.");
        }
    }

    /**
     * Solves a·x + c = 0, the equation with every term moved to the left. One root -c/a when a is
     * not 0; otherwise every x when c is 0, and no solution when it is not.
     */
    @Override
    public EquationSolution solve() {
        final double a = coefficient(this.getLeftSide(), 1);
        final double c = coefficient(this.getLeftSide(), 0);
        if (a != 0) {
            return EquationSolution.ofRoots(Map.of(-c / a, 1));
        }
        return c == 0 ? EquationSolution.everywhereOn(RealSet.all()) : EquationSolution.none();
    }
}
