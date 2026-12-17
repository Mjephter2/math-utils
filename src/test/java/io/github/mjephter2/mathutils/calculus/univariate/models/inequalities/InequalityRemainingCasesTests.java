package io.github.mjephter2.mathutils.calculus.univariate.models.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for the parts of the inequality classes not covered elsewhere. */
public class InequalityRemainingCasesTests {

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    @Test
    void linearInequalityRejectsAQuadraticLeftSide() {
        assertThrows(IllegalArgumentException.class,
                () -> new LinearInequality(InequalityType.LESS_THAN, polynomial(1, 0, 0), polynomial(1, 0)));
    }

    @Test
    void linearInequalityRejectsAQuadraticRightSide() {
        assertThrows(IllegalArgumentException.class,
                () -> new LinearInequality(InequalityType.LESS_THAN, polynomial(1, 0), polynomial(1, 0, 0)));
    }

    @Test
    void polynomialInequalityWhoseSidesDifferByALinearTermIsSolvedAsLinear() {
        // x² + x > x² + 2 reduces to x - 2 > 0
        final PolynomialInequality inequality = new PolynomialInequality(InequalityType.GREATER_THAN,
                polynomial(1, 1, 0), polynomial(1, 0, 2));
        inequality.solve();
        assertEquals(List.of(Range.greaterThan(2.0)), inequality.getSolution());
    }

    @Test
    void generalInequalityWithAPolynomialLeftAndAnotherRightThrows() {
        final GeneralInequality inequality = GeneralInequality.builder()
                .type(InequalityType.LESS_THAN)
                .leftSide(polynomial(1, 0))
                .rightSide(new SquareRootFunction("r", "x", polynomial(1, 0)))
                .build();
        assertThrows(UnsupportedOperationException.class, inequality::solve);
    }
}
