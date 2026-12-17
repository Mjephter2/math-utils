package io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.HashMap;

/**
 * Class representing a linear equation.
 */
public class LinearEquation extends PolynomialEquation {

    /**
     * @throws IllegalArgumentException if a side is null, or if left - right has a degree above 1
     */
    public LinearEquation(final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        super(leftSide, rightSide);

        if (this.getDegree() > 1) {
            throw new IllegalArgumentException("Invalid degree(s) passed.");
        }
    }

    /**
     * Solves a·x + c = 0, the equation with every term moved to the left. One solution -c/a when
     * a is not 0; otherwise every x when c is 0 ({@link Range#all()} mapped to -1), and none
     * (an empty map) when it is not.
     */
    @Override
    public void solve() {
        final double a = coefficient(this.getLeftSide(), 1);
        final double c = coefficient(this.getLeftSide(), 0);
        this.solutions = new HashMap<>();
        if (a != 0) {
            // Adding 0.0 turns a -0.0 solution into 0.0
            this.solutions.put(Range.singleton(-c / a + 0.0), 1);
        } else if (c == 0) {
            this.solutions.put(Range.all(), -1);
        }
    }

    public String toString() {
        return this.getLeftSide().printBody() + " = " + this.getRightSide().printBody();
    }
}
