package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import lombok.Builder;
import lombok.Getter;


@Getter
@Builder
public class GeneralInequality implements Inequality {

    private final UnivariateFunction leftSide;
    private final UnivariateFunction rightSide;
    private final InequalityType type;

    @Override
    public RealSet solve() {
        // If both sides are polynomials, solve as a polynomial inequality
        if (leftSide instanceof PolynomialFunction left && rightSide instanceof PolynomialFunction right) {
            return new PolynomialInequality(type, left, right).solve();
        }
        throw new UnsupportedOperationException("Unimplemented solver for provided inputs: " + this.printInequality());
    }
}
