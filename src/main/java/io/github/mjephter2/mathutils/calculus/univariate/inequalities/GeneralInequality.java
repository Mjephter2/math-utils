package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import lombok.Builder;
import lombok.Getter;


@Getter
@Builder
public class GeneralInequality implements Inequality {

    private UnivariateFunction leftSide;
    private UnivariateFunction rightSide;
    private InequalityType type;
    private RealSet solution;

    @Override
    public void solve() {
        // If both sides are polynomials, solve as a polynomial inequality
        if (leftSide instanceof PolynomialFunction && rightSide instanceof PolynomialFunction) {
            final PolynomialInequality polynomialInequality = new PolynomialInequality(type, (PolynomialFunction) leftSide, (PolynomialFunction) rightSide);
            polynomialInequality.solve();
            this.solution = polynomialInequality.getSolution();
            return;
        }
        throw new UnsupportedOperationException("Unimplemented solver for provided inputs: " + this.printInequality());
    }
}
