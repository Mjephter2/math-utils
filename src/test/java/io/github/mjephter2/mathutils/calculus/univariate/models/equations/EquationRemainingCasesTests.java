package io.github.mjephter2.mathutils.calculus.univariate.models.equations;

import io.github.mjephter2.mathutils.calculus.univariate.models.equations.log_equations.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial_equations.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
            equation.solve();
            assertEquals(Map.of(Range.singleton(2.0), 1), equation.getSolutions());
        }

        @Test
        void sidesWhoseDifferenceIsQuadraticAreRejected() {
            assertThrows(IllegalArgumentException.class, () -> new LinearEquation(polynomial(1, 0, 0), polynomial(1, 0)));
        }

        @Test
        void zeroIsWrittenWithoutASign() {
            // -2x = 0 has the solution 0, not -0
            final LinearEquation equation = new LinearEquation(polynomial(-2, 0), polynomial(0));
            equation.solve();
            final double root = equation.getSolutions().keySet().iterator().next().getLowerBound();
            assertEquals(0, Double.compare(0.0, root));
        }

        @Test
        void constantThatIsNotZeroHasNoSolution() {
            final LinearEquation equation = new LinearEquation(polynomial(3), polynomial(5));
            equation.solve();
            assertTrue(equation.getSolutions().isEmpty());
        }

        @Test
        void toStringPrintsTheReducedEquation() {
            final LinearEquation equation = new LinearEquation(polynomial(2, 1), polynomial(3));
            assertEquals(equation.getLeftSide().printBody() + " = " + equation.getRightSide().printBody(),
                    equation.toString());
        }
    }

    @Nested
    class Quadratic {

        @Test
        void withoutAnXSquaredTermItIsSolvedAsLinear() {
            // x + 1 = 5
            final QuadraticEquation equation = new QuadraticEquation(polynomial(1, 1), polynomial(5));
            equation.solve();
            assertEquals(Map.of(Range.singleton(4.0), 1), equation.getSolutions());
        }

        @Test
        void withoutAnyXTermsAndUnequalSidesThereIsNoSolution() {
            final QuadraticEquation equation = new QuadraticEquation(polynomial(1), polynomial(5));
            equation.solve();
            assertTrue(equation.getSolutions().isEmpty());
        }

        @Test
        void toStringPrintsTheReducedEquation() {
            final QuadraticEquation equation = new QuadraticEquation(polynomial(1, 0, 0), polynomial(4));
            assertEquals(equation.getLeftSide().printBody() + " = " + equation.getRightSide().printBody(),
                    equation.toString());
        }
    }

    @Nested
    class NotPolynomialBodies {

        @Test
        void logOfAProductThatIsNotAPolynomialThrows() {
            final LogEquation equation = LogEquation.builder()
                    .leftSide(new NaturalLogFunction("l", "x", notAPolynomial()))
                    .rightSide(new ConstantFunction("c", 1, false)).build();
            assertThrows(UnsupportedOperationException.class, equation::solve);
        }

        @Test
        void squareRootOfAProductThatIsNotAPolynomialThrows() {
            final SquareRootEquation equation = SquareRootEquation.builder()
                    .leftSide(new SquareRootFunction("r", "x", notAPolynomial()))
                    .rightSide(new ConstantFunction("c", 1, false)).build();
            assertThrows(UnsupportedOperationException.class, equation::solve);
        }
    }

    @Nested
    class General {

        @Test
        void keepsBothSidesAndPrintsThem() {
            final Function left = polynomial(1, 0);
            final Function right = polynomial(3);
            final GeneralEquation equation = GeneralEquation.builder().leftSide(left).rightSide(right).build();
            assertSame(left, equation.getLeftSide());
            assertSame(right, equation.getRightSide());
            assertEquals(left.printBody() + " = " + right.printBody(), equation.print());
        }
    }
}
