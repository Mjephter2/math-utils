package io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;

import java.util.HashMap;
import java.util.Map;

/**
 * Class representing a quadratic equation.
 */
public final class QuadraticEquation extends PolynomialEquation {

    /**
     * The equation left = right between two polynomials.
     * @param leftSide the left side
     * @param rightSide the right side
     */
    public QuadraticEquation(final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        super(leftSide, rightSide);

        if (this.getDegree() > 2) {
            throw new IllegalArgumentException("Invalid degree(s) passed.");
        }
    }

    /**
     * Solves a·x² + b·x + c = 0, the equation with every term moved to the left. Without an x²
     * term it is solved as a {@link LinearEquation}. Two distinct real roots each have multiplicity 1, a
     * double root has multiplicity 2, and no real root gives no solution.
     */
    @Override
    public EquationSolution solve() {
        final double a = coefficient(this.getLeftSide(), 2);
        if (a == 0) {
            return new LinearEquation(this.getLeftSide(), this.getRightSide()).solve();
        }
        final double b = coefficient(this.getLeftSide(), 1);
        final double c = coefficient(this.getLeftSide(), 0);

        final double discriminant = Math.pow(b, 2) - 4 * a * c;

        final Map<Double, Integer> roots = new HashMap<>();
        if (discriminant > 0) {
            roots.put((-b + Math.sqrt(discriminant)) / (2 * a), 1);
            roots.put((-b - Math.sqrt(discriminant)) / (2 * a), 1);
        } else if (discriminant == 0) {
            roots.put(-b / (2 * a), 2);
        }
        return EquationSolution.ofRoots(roots);
    }
}
