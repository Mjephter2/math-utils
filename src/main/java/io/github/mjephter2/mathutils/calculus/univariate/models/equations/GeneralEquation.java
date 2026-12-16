package io.github.mjephter2.mathutils.calculus.univariate.models.equations;

import lombok.Builder;
import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.log_equations.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.HashMap;
import java.util.Optional;

/**
 * An equation between any two functions, solved by handing it to the solver for its kind:
 * <ul>
 *   <li>both sides equal: every x in the domain of the sides, each range mapped to -1;</li>
 *   <li>both sides polynomials, constants or products of those: {@link PolynomialEquation};</li>
 *   <li>a logarithm on either side: {@link LogEquation}, which solves log = constant and
 *   log = log of the same base;</li>
 *   <li>a square root on either side: {@link SquareRootEquation}.</li>
 * </ul>
 * Solutions map each root, as a single-point range, to its multiplicity, and a range where every
 * x is a solution to -1.
 */
@Getter
@Builder
public class GeneralEquation implements Equation {

    private final Function leftSide;
    final Function rightSide;
    private HashMap<Range, Integer> solutions;

    @Override
    public Function getLeftSide() {
        return this.leftSide;
    }

    @Override
    public Function getRightSide() {
        return this.rightSide;
    }

    /**
     * @throws UnsupportedOperationException for any other pair of sides, or when the chosen solver
     * does not support them
     */
    @Override
    public void solve() {
        // Both sides equal: any value where they are defined is a solution
        if (this.leftSide.equals(this.rightSide)) {
            final HashMap<Range, Integer> everywhere = new HashMap<>();
            this.leftSide.getDomain().forEach(range -> everywhere.put(range, -1));
            this.solutions = everywhere;
            return;
        }

        // A constant has no variable, so it takes the other side's (or x)
        final String varName = this.leftSide.getVarName() != null ? this.leftSide.getVarName()
                : this.rightSide.getVarName() != null ? this.rightSide.getVarName() : "x";
        final Optional<PolynomialFunction> left = asPolynomial(this.leftSide, varName);
        final Optional<PolynomialFunction> right = asPolynomial(this.rightSide, varName);
        if (left.isPresent() && right.isPresent()) {
            final PolynomialEquation equation = new PolynomialEquation(left.get(), right.get());
            equation.solve();
            this.solutions = equation.getSolutions();
        } else if (this.leftSide instanceof LogFunction log) {
            this.solutions = solveLog(log, this.rightSide);
        } else if (this.rightSide instanceof LogFunction log) {
            this.solutions = solveLog(log, this.leftSide);
        } else if (this.leftSide instanceof SquareRootFunction root) {
            this.solutions = solveSquareRoot(root, this.rightSide);
        } else if (this.rightSide instanceof SquareRootFunction root) {
            this.solutions = solveSquareRoot(root, this.leftSide);
        } else {
            throw new UnsupportedOperationException("GeneralEquation does not support this type of equation: "
                    + this.leftSide.getClass().getSimpleName() + " = " + this.rightSide.getClass().getSimpleName());
        }
    }

    private static HashMap<Range, Integer> solveLog(final LogFunction log, final Function other) {
        final LogEquation equation = LogEquation.builder().leftSide(log).rightSide(other).build();
        equation.solve();
        return equation.getSolutions();
    }

    private static HashMap<Range, Integer> solveSquareRoot(final SquareRootFunction root, final Function other) {
        final SquareRootEquation equation = SquareRootEquation.builder().leftSide(root).rightSide(other).build();
        equation.solve();
        return equation.getSolutions();
    }

    /** The function as a polynomial when it is a polynomial, a constant, or a product of those. */
    private static Optional<PolynomialFunction> asPolynomial(final Function function, final String varName) {
        if (function instanceof PolynomialFunction polynomial) {
            return Optional.of(polynomial);
        } else if (function instanceof ConstantFunction constant) {
            return Optional.of(PolynomialFunction.constant(constant.getValue(), constant.getFuncName(), varName));
        } else if (function instanceof CompositeFunction product) {
            return product.asPolynomial();
        }
        return Optional.empty();
    }

    @Override
    public String print() {
        return Equation.super.print();
    }
}
