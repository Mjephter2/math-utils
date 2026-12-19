package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for the parts of the equation classes not covered elsewhere. */
public class EquationRemainingCasesTests {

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

    /** √x times x: a product that is not a polynomial. */
    private static CompositeFunction notAPolynomial() {
        return new CompositeFunction("f", List.of(new SquareRootFunction("r", "x", polynomial(1, 0)), polynomial(1, 0)));
    }

    @Nested
    class Linear {

        @Test
        void sidesWhoseDifferenceIsLinearAreAccepted() {
            // x² + x = x² + 2 reduces to x - 2 = 0
            final LinearEquation equation = new LinearEquation(polynomial(1, 1, 0), polynomial(1, 0, 2));
            assertEquals(EquationSolution.ofRoots(Map.of(2.0, 1)), equation.solve());
        }

        @Test
        void sidesWhoseDifferenceIsQuadraticAreRejected() {
            assertThrows(IllegalArgumentException.class, () -> new LinearEquation(polynomial(1, 0, 0), polynomial(1, 0)));
        }

        @Test
        void zeroIsWrittenWithoutASign() {
            // -2x = 0 has the solution 0, not -0
            final LinearEquation equation = new LinearEquation(polynomial(-2, 0), polynomial(0));
            final double root = equation.solve().roots().keySet().iterator().next();
            assertEquals(0, Double.compare(0.0, root));
        }

        @Test
        void constantThatIsNotZeroHasNoSolution() {
            final LinearEquation equation = new LinearEquation(polynomial(3), polynomial(5));
            assertEquals(EquationSolution.none(), equation.solve());
        }

        @Test
        void toStringPrintsTheReducedEquation() {
            final LinearEquation equation = new LinearEquation(polynomial(2, 1), polynomial(3));
            assertEquals(equation.getLeftSide().formula() + " = " + equation.getRightSide().formula(),
                    equation.toString());
        }
    }

    @Nested
    class Quadratic {

        @Test
        void withoutAnXSquaredTermItIsSolvedAsLinear() {
            // x + 1 = 5
            final QuadraticEquation equation = new QuadraticEquation(polynomial(1, 1), polynomial(5));
            assertEquals(EquationSolution.ofRoots(Map.of(4.0, 1)), equation.solve());
        }

        @Test
        void withoutAnyXTermsAndUnequalSidesThereIsNoSolution() {
            final QuadraticEquation equation = new QuadraticEquation(polynomial(1), polynomial(5));
            assertEquals(EquationSolution.none(), equation.solve());
        }

        @Test
        void toStringPrintsTheReducedEquation() {
            final QuadraticEquation equation = new QuadraticEquation(polynomial(1, 0, 0), polynomial(4));
            assertEquals(equation.getLeftSide().formula() + " = " + equation.getRightSide().formula(),
                    equation.toString());
        }
    }

    @Nested
    class NotPolynomialBodies {

        @Test
        void logOfAProductThatIsNotAPolynomialThrows() {
            final LogEquation equation = LogEquation.builder()
                    .leftSide(new NaturalLogFunction("l", "x", notAPolynomial()))
                    .rightSide(new ConstantFunction("c", 1)).build();
            assertThrows(UnsupportedOperationException.class, equation::solve);
            assertEquals(equation.getLeftSide().formula() + " = 1", equation.toString());
        }

        @Test
        void squareRootOfAProductThatIsNotAPolynomialThrows() {
            final SquareRootEquation equation = SquareRootEquation.builder()
                    .leftSide(new SquareRootFunction("r", "x", notAPolynomial()))
                    .rightSide(new ConstantFunction("c", 1)).build();
            assertThrows(UnsupportedOperationException.class, equation::solve);
            assertEquals(equation.getLeftSide().formula() + " = 1", equation.toString());
        }
    }

    @Nested
    class General {

        @Test
        void keepsBothSidesAndPrintsThem() {
            final UnivariateFunction left = polynomial(1, 0);
            final UnivariateFunction right = polynomial(3);
            final GeneralEquation equation = GeneralEquation.builder().leftSide(left).rightSide(right).build();
            assertSame(left, equation.getLeftSide());
            assertSame(right, equation.getRightSide());
            assertEquals(left.formula() + " = " + right.formula(), equation.toString());
        }
    }
}
