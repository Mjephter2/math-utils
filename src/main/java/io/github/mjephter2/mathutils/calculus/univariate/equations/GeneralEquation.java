package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;

import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * An equation between any two functions, solved by handing it to the solver for its kind:
 * <ul>
 *   <li>both sides equal: every x in the domain of the sides;</li>
 *   <li>both sides polynomials, constants or products of those: {@link PolynomialEquation};</li>
 *   <li>a logarithm on either side: {@link LogEquation}, which solves log = constant and
 *   log = log of the same base;</li>
 *   <li>a square root on either side: {@link SquareRootEquation}.</li>
 * </ul>
 * The solution lists each root with its multiplicity, and the intervals where every x is a
 * solution.
 */
public final class GeneralEquation implements Equation {

    private final UnivariateFunction leftSide;
    private final UnivariateFunction rightSide;

    /**
     * @throws UnsupportedOperationException for any other pair of sides, or when the chosen solver
     * does not support them
     */
    @Override
    public EquationSolution solve() {
        // Both sides equal: any value where they are defined is a solution
        if (this.leftSide.equals(this.rightSide)) {
            return EquationSolution.everywhereOn(this.leftSide.getDomain());
        }

        // A constant has no variable, so it takes the other side's (or x)
        final String varName = this.leftSide.getVarName() != null ? this.leftSide.getVarName()
                : this.rightSide.getVarName() != null ? this.rightSide.getVarName() : "x";
        final Optional<PolynomialFunction> left = asPolynomial(this.leftSide, varName);
        final Optional<PolynomialFunction> right = asPolynomial(this.rightSide, varName);
        if (left.isPresent() && right.isPresent()) {
            return new PolynomialEquation(left.get(), right.get()).solve();
        } else if (this.leftSide instanceof LogFunction log) {
            return LogEquation.builder().leftSide(log).rightSide(this.rightSide).build().solve();
        } else if (this.rightSide instanceof LogFunction log) {
            return LogEquation.builder().leftSide(log).rightSide(this.leftSide).build().solve();
        } else if (this.leftSide instanceof SquareRootFunction root) {
            return SquareRootEquation.builder().leftSide(root).rightSide(this.rightSide).build().solve();
        } else if (this.rightSide instanceof SquareRootFunction root) {
            return SquareRootEquation.builder().leftSide(root).rightSide(this.leftSide).build().solve();
        } else {
            throw new UnsupportedOperationException("GeneralEquation does not support this type of equation: "
                    + this.leftSide.getClass().getSimpleName() + " = " + this.rightSide.getClass().getSimpleName());
        }
    }

    /**
     * Solves the equation as {@link #solve()} does and records the steps of the solver it hands the
     * equation to:
     * <ul>
     *   <li>polynomials: {@code equation.expand} first when a side is a product, such as
     *   (x - 1)(x + 3), giving both sides multiplied out; then the steps of
     *   {@link LinearEquation#solveWithSteps()} for degree 0 or 1, or
     *   {@link QuadraticEquation#solveWithSteps()} for degree 2. A higher degree has no further
     *   steps;</li>
     *   <li>a logarithm: the steps of {@link LogEquation#solveWithSteps()};</li>
     *   <li>a square root: the steps of {@link SquareRootEquation#solveWithSteps()};</li>
     *   <li>any other pair of equal sides: no steps.</li>
     * </ul>
     * @return the solution and its steps
     * @throws UnsupportedOperationException when {@link #solve()} does
     */
    public Solution<EquationSolution> solveWithSteps() {
        final EquationSolution answer = solve();
        final String varName = this.leftSide.getVarName() != null ? this.leftSide.getVarName()
                : this.rightSide.getVarName() != null ? this.rightSide.getVarName() : "x";
        final Optional<PolynomialFunction> left = asPolynomial(this.leftSide, varName);
        final Optional<PolynomialFunction> right = asPolynomial(this.rightSide, varName);
        if (left.isPresent() && right.isPresent()) {
            final List<Step> steps = new ArrayList<>();
            if (this.leftSide instanceof CompositeFunction || this.rightSide instanceof CompositeFunction) {
                steps.add(Step.of("equation.expand", left.get().toLatex() + " = " + right.get().toLatex()));
            }
            final int degree = new PolynomialEquation(left.get(), right.get()).getDegree();
            if (degree <= 1) {
                steps.addAll(new LinearEquation(left.get(), right.get()).solveWithSteps().steps());
            } else if (degree == 2) {
                steps.addAll(new QuadraticEquation(left.get(), right.get()).solveWithSteps().steps());
            }
            return new Solution<>(answer, steps);
        } else if (this.leftSide.equals(this.rightSide)) {
            return new Solution<>(answer, List.of());
        } else if (this.leftSide instanceof LogFunction log) {
            return LogEquation.builder().leftSide(log).rightSide(this.rightSide).build().solveWithSteps();
        } else if (this.rightSide instanceof LogFunction log) {
            return LogEquation.builder().leftSide(log).rightSide(this.leftSide).build().solveWithSteps();
        } else if (this.leftSide instanceof SquareRootFunction root) {
            return SquareRootEquation.builder().leftSide(root).rightSide(this.rightSide).build().solveWithSteps();
        }
        // solve() has already turned away every other pair, so a square root is on the right
        final SquareRootFunction root = (SquareRootFunction) this.rightSide;
        return SquareRootEquation.builder().leftSide(root).rightSide(this.leftSide).build().solveWithSteps();
    }

    /** {@return the function as a polynomial when it is a polynomial, a constant, or a product of those} */
    private static Optional<PolynomialFunction> asPolynomial(final UnivariateFunction function, final String varName) {
        if (function instanceof PolynomialFunction polynomial) {
            return Optional.of(polynomial);
        } else if (function instanceof ConstantFunction constant) {
            return Optional.of(PolynomialFunction.constant(constant.getValue(), constant.getFuncName(), varName));
        } else if (function instanceof CompositeFunction product) {
            return product.asPolynomial();
        }
        return Optional.empty();
    }

    GeneralEquation(final UnivariateFunction leftSide, final UnivariateFunction rightSide) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Builds a {@link GeneralEquation} one value at a time; see {@link GeneralEquation#builder()}.
     */
    public static class GeneralEquationBuilder {
        private UnivariateFunction leftSide;
        private UnivariateFunction rightSide;

        GeneralEquationBuilder() {
        }

        /**
         * Sets the left side.
         * @param leftSide the left side
         * @return this builder
         */
        public GeneralEquationBuilder leftSide(final UnivariateFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * Sets the right side.
         * @param rightSide the right side
         * @return this builder
         */
        public GeneralEquationBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * {@return a new {@link GeneralEquation} with the values set on this builder}
         */
        public GeneralEquation build() {
            return new GeneralEquation(this.leftSide, this.rightSide);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static GeneralEquationBuilder builder() {
        return new GeneralEquationBuilder();
    }

    /**
     * {@return the left side}
     */
    public UnivariateFunction getLeftSide() {
        return this.leftSide;
    }

    /**
     * {@return the right side}
     */
    public UnivariateFunction getRightSide() {
        return this.rightSide;
    }

    @Override
    public String toString() {
        return this.getLeftSide().formula() + " = " + this.getRightSide().formula();
    }
}
