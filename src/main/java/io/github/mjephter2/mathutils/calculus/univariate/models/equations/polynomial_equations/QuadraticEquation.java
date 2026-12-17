package io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.HashMap;

/**
 * Class representing a quadratic equation.
 */
public class QuadraticEquation extends PolynomialEquation {

    public QuadraticEquation(final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        super(leftSide, rightSide);

        if (this.getDegree() > 2) {
            throw new IllegalArgumentException("Invalid degree(s) passed.");
        }
    }

    /**
     * Solves a·x² + b·x + c = 0, the equation with every term moved to the left. Without an x²
     * term it is solved as a {@link LinearEquation}. Two distinct real roots each map to 1, a
     * double root maps to 2, and no real root leaves the solutions empty.
     */
    @Override
    public void solve() {
        final double a = coefficient(this.getLeftSide(), 2);
        if (a == 0) {
            final LinearEquation linearEquation = new LinearEquation(this.getLeftSide(), this.getRightSide());
            linearEquation.solve();
            this.solutions = linearEquation.getSolutions();
            return;
        }
        final double b = coefficient(this.getLeftSide(), 1);
        final double c = coefficient(this.getLeftSide(), 0);

        final double discriminant = Math.pow(b, 2) - 4 * a * c;

        this.solutions = new HashMap<>();
        if (discriminant > 0) {
            this.solutions.put(Range.singleton((-b + Math.sqrt(discriminant)) / (2 * a)), 1);
            this.solutions.put(Range.singleton((-b - Math.sqrt(discriminant)) / (2 * a)), 1);
        } else if (discriminant == 0) {
            this.solutions.put(Range.singleton(-b / (2 * a)), 2);
        }
    }

    public String toString() {
        return this.getLeftSide().printBody() + " = " + this.getRightSide().printBody();
    }
}
