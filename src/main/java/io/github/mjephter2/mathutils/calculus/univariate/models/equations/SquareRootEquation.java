package io.github.mjephter2.mathutils.calculus.univariate.models.equations;

import lombok.Builder;
import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * An equation √p = q, solved by squaring both sides. Squaring can add false solutions (where
 * √p = -q), so every candidate is checked in the original equation and kept only when both sides
 * are defined there and equal: √(x + 2) = x gives 2 but not -1.
 * <p>
 * The body p and the right side q can each be a polynomial, a constant, or a product of
 * polynomials and constants. The right side can also be the square root of one of those, when
 * the equation becomes p = q.
 * </p>
 * <p>
 * The solutions map each root, as a single-point range, to its multiplicity in the squared
 * equation. When the squared equation holds for every x (as for √(x²) = x), the solutions are the
 * ranges where the original equation holds, each mapped to -1, as in {@link GeneralEquation}.
 * </p>
 */
@Builder
@Getter
public class SquareRootEquation implements Equation {

    private static final double TOLERANCE = 1e-9;

    private final SquareRootFunction leftSide;
    private final Function rightSide;
    private HashMap<Range, Integer> solutions;

    /**
     * @throws UnsupportedOperationException when the body or the right side is not one of the
     * supported kinds
     */
    @Override
    public void solve() {
        final String varName = this.leftSide.getVarName();
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);

        final PolynomialFunction squaredLeft;
        final PolynomialFunction squaredRight;
        // Where the original equation holds when the squared one holds for every x
        final PolynomialFunction mustBeNonNegative;
        if (this.rightSide instanceof SquareRootFunction rightRoot) {
            // √p = √q  ⇔  p = q with p ≥ 0
            squaredLeft = body;
            squaredRight = asPolynomial(rightRoot.getBody(), varName);
            mustBeNonNegative = body;
        } else {
            // √p = q  ⇔  p = q² with q ≥ 0
            final PolynomialFunction right = asPolynomial(this.rightSide, varName);
            squaredLeft = body;
            squaredRight = right.power(2);
            mustBeNonNegative = right;
        }

        this.solutions = new HashMap<>();
        final boolean squaredHoldsEverywhere = squaredLeft.subtract(squaredRight).getTerms().stream()
                .allMatch(term -> term.getCoefficient() == 0);
        if (squaredHoldsEverywhere) {
            final PolynomialInequality holds = new PolynomialInequality(InequalityType.GREATER_THAN_OR_EQUAL_TO,
                    mustBeNonNegative, PolynomialFunction.constant(0, "zero", varName));
            holds.solve();
            holds.getSolution().forEach(range -> this.solutions.put(range, -1));
            return;
        }

        final PolynomialEquation squared = new PolynomialEquation(squaredLeft, squaredRight);
        squared.solve();
        for (final Map.Entry<Range, Integer> solution : squared.getSolutions().entrySet()) {
            if (this.holdsAt(solution.getKey().getLowerBound())) {
                this.solutions.put(solution.getKey(), solution.getValue());
            }
        }
    }

    /** Whether both sides are defined and equal at x. */
    private boolean holdsAt(final double x) {
        final double left = this.leftSide.evaluate(x);
        final double right = this.rightSide.evaluate(x);
        if (Double.isNaN(left) || Double.isNaN(right)) {
            return false;
        }
        return Math.abs(left - right) <= TOLERANCE * Math.max(1, Math.abs(right));
    }

    /** The function as a polynomial: a polynomial, a constant, or a product of those. */
    private static PolynomialFunction asPolynomial(final Function function, final String varName) {
        if (function instanceof PolynomialFunction polynomial) {
            return polynomial;
        } else if (function instanceof ConstantFunction constant) {
            return PolynomialFunction.constant(constant.getValue(), constant.getFuncName(), varName);
        } else if (function instanceof CompositeFunction product) {
            final Optional<PolynomialFunction> polynomial = product.asPolynomial();
            if (polynomial.isPresent()) {
                return polynomial.get();
            }
        }
        throw new UnsupportedOperationException("Square root equations are only solved for polynomials, constants and"
                + " their products and square roots, not " + function.getClass().getSimpleName());
    }
}
