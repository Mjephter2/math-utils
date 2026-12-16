package io.github.mjephter2.mathutils.calculus.univariate.models.equations.log_equations;

import lombok.Builder;
import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.Equation;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * An equation log_b(p) = right side, solved by undoing the logarithm:
 * <ul>
 *   <li>log_b(p) = c, for a constant c: p = b^c;</li>
 *   <li>log_b(p) = log_b(q), with the same base: p = q.</li>
 * </ul>
 * Every candidate is checked in the original equation and kept only when both sides are defined
 * there (each logarithm's body is positive) and equal: ln(x²) = ln(2 - x) gives -2 and 1, while
 * ln(x - 5) = ln(2x - 7) gives nothing, since its only candidate 2 makes x - 5 negative.
 * <p>
 * The bodies can be polynomials, constants or products of those. The solutions map each root, as
 * a single-point range, to its multiplicity. When p = q holds for every x, the solutions are the
 * ranges where p &gt; 0, each mapped to -1, as in
 * {@link io.github.mjephter2.mathutils.calculus.univariate.models.equations.GeneralEquation}.
 * </p>
 */
@Getter
@Builder
public class LogEquation implements Equation {

    private static final double TOLERANCE = 1e-9;

    private final LogFunction leftSide;
    private final Function rightSide;
    private HashMap<Range, Integer> solutions;

    /**
     * @throws UnsupportedOperationException for a base that is not positive or is 1, logarithms
     * of different bases, a right side that is neither a constant nor a logarithm, or a body that
     * is not a polynomial, a constant or a product of those
     */
    @Override
    public void solve() {
        final double base = this.leftSide.getBase();
        if (!(base > 0) || base == 1) {
            throw new UnsupportedOperationException("A logarithm needs a positive base other than 1, not " + base);
        }
        final String varName = this.leftSide.getVarName();
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);

        final PolynomialFunction other;
        if (this.rightSide instanceof LogFunction rightLog) {
            if (rightLog.getBase() != base) {
                throw new UnsupportedOperationException("LogEquation only solves logarithms of the same base, not "
                        + base + " and " + rightLog.getBase());
            }
            // log_b(p) = log_b(q)  ⇔  p = q with p > 0
            other = asPolynomial(rightLog.getBody(), varName);
        } else {
            // log_b(p) = c  ⇔  p = b^c
            final PolynomialFunction right = asPolynomial(this.rightSide, varName);
            if (right.getDegree() > 0) {
                throw new UnsupportedOperationException("LogEquation only solves a logarithm equal to a constant or to"
                        + " another logarithm, not to " + this.rightSide.printBody());
            }
            other = PolynomialFunction.constant(Math.pow(base, right.evaluate(0.0)), "b^c", varName);
        }

        this.solutions = new HashMap<>();
        final boolean holdsEverywhere = body.subtract(other).getTerms().stream()
                .allMatch(term -> term.getCoefficient() == 0);
        if (holdsEverywhere) {
            final PolynomialInequality positive = new PolynomialInequality(InequalityType.GREATER_THAN,
                    body, PolynomialFunction.constant(0, "zero", varName));
            positive.solve();
            positive.getSolution().forEach(range -> this.solutions.put(range, -1));
            return;
        }

        final PolynomialEquation equation = new PolynomialEquation(body, other);
        equation.solve();
        for (final Map.Entry<Range, Integer> solution : equation.getSolutions().entrySet()) {
            if (this.holdsAt(solution.getKey().getLowerBound())) {
                this.solutions.put(solution.getKey(), solution.getValue());
            }
        }
    }

    /** Whether both sides are defined and equal at x. */
    private boolean holdsAt(final double x) {
        final double left = this.leftSide.evaluate(x);
        final double right = this.rightSide.evaluate(x);
        if (!Double.isFinite(left) || !Double.isFinite(right)) {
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
        throw new UnsupportedOperationException("LogEquation only solves logarithms of polynomials, constants and their"
                + " products, not of " + function.getClass().getSimpleName());
    }
}
