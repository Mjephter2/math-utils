package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariateConstant;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the domain and range of multivariate polynomials (exact where simple, otherwise
 * UnsupportedOperationException) and of multivariate constants.
 */
public class MultivariatePolynomialDomainRangeTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");

    private static MultivariatePolynomialTerm term(final double coefficient, final Map<Variable, Double> exponents) {
        return new MultivariatePolynomialTerm(exponents, coefficient);
    }

    private static MultivariatePolynomialTerm constantTerm(final double coefficient) {
        return new MultivariatePolynomialTerm(Map.of(), coefficient);
    }

    private static MultivariatePolynomial poly(final List<Variable> variables, final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial("P", variables, false, List.of(terms));
    }

    @Nested
    class Domain {

        @Test
        void wholeExponentsGiveEveryNumber() {
            // x²y + 3z
            final MultivariatePolynomial p = poly(List.of(X, Y, Z),
                    term(1, Map.of(X, 2.0, Y, 1.0)), term(3, Map.of(Z, 1.0)));
            assertEquals(Map.of(X, RealSet.all(), Y, RealSet.all(), Z, RealSet.all()), p.getDomain());
        }

        @Test
        void declaredVariableNotInAnyTermIsUnrestricted() {
            // P(x, y) = x
            assertEquals(Map.of(X, RealSet.all(), Y, RealSet.all()), poly(List.of(X, Y), term(1, Map.of(X, 1.0))).getDomain());
        }

        @Test
        void positiveFractionalExponentNeedsNonNegative() {
            // x^0.5 + y
            final MultivariatePolynomial p = poly(List.of(X, Y), term(1, Map.of(X, 0.5)), term(1, Map.of(Y, 1.0)));
            assertEquals(Map.of(X, RealSet.of(Range.atLeast(0)), Y, RealSet.all()), p.getDomain());
        }

        @Test
        void negativeFractionalExponentNeedsPositive() {
            // x^-0.5 · y²
            final MultivariatePolynomial p = poly(List.of(X, Y), term(1, Map.of(X, -0.5, Y, 2.0)));
            assertEquals(Map.of(X, RealSet.of(Range.greaterThan(0)), Y, RealSet.all()), p.getDomain());
        }

        @Test
        void negativeWholeAndPositiveFractionNeedPositive() {
            // x^-1 + x^0.5: x ≠ 0 and x ≥ 0
            final MultivariatePolynomial p = poly(List.of(X), term(1, Map.of(X, -1.0)), term(1, Map.of(X, 0.5)));
            assertEquals(Map.of(X, RealSet.of(Range.greaterThan(0))), p.getDomain());
        }

        @Test
        void zeroExponentIsIgnored() {
            // x^0 · y = y
            assertEquals(Map.of(X, RealSet.all(), Y, RealSet.all()), poly(List.of(X, Y), term(1, Map.of(X, 0.0, Y, 1.0))).getDomain());
        }

        @Test
        void zeroCoefficientTermIsIgnored() {
            // 0 · x^0.5 + y: the x^0.5 term is not there
            final MultivariatePolynomial p = poly(List.of(X, Y), term(0, Map.of(X, 0.5)), term(1, Map.of(Y, 1.0)));
            assertEquals(Map.of(X, RealSet.all(), Y, RealSet.all()), p.getDomain());
        }

        @Test
        void negativeWholeExponentAloneExcludesZero() {
            // 1/x + y: every x but 0
            final MultivariatePolynomial p = poly(List.of(X, Y), term(1, Map.of(X, -1.0)), term(1, Map.of(Y, 1.0)));
            assertEquals(Map.of(X, RealSet.of(Range.lessThan(0), Range.greaterThan(0)), Y, RealSet.all()), p.getDomain());
        }

        @Test
        void domainCannotBeChanged() {
            final Map<Variable, RealSet> domain = poly(List.of(X), term(1, Map.of(X, 1.0))).getDomain();
            assertThrows(UnsupportedOperationException.class, () -> domain.put(Y, RealSet.all()));
        }
    }

    @Nested
    class Ranges {

        @Test
        void constantPolynomial() {
            // 2 + 3 = 5
            assertEquals(RealSet.of(Range.singleton(5.0)), poly(List.of(X), constantTerm(2), constantTerm(3)).getRange());
        }

        @Test
        void noTermsIsZero() {
            assertEquals(RealSet.of(Range.singleton(0.0)), poly(List.of(X, Y)).getRange());
        }

        @Test
        void oneVariableUsesTheExactRange() {
            // x² + 1: [1, ∞)
            final MultivariatePolynomial p = poly(List.of(X, Y), term(1, Map.of(X, 2.0)), constantTerm(1));
            assertEquals(RealSet.of(Range.atLeast(1)), p.getRange());
        }

        @Test
        void oneVariableDownwardParabola() {
            // -y² + 4y: (-∞, 4]
            final MultivariatePolynomial p = poly(List.of(Y), term(-1, Map.of(Y, 2.0)), term(4, Map.of(Y, 1.0)));
            assertEquals(RealSet.of(Range.atMost(4)), p.getRange());
        }

        @Test
        void oneVariableCubicTakesEveryValue() {
            // x³ - x
            final MultivariatePolynomial p = poly(List.of(X), term(1, Map.of(X, 3.0)), term(-1, Map.of(X, 1.0)));
            assertEquals(RealSet.of(Range.all()), p.getRange());
        }

        @Test
        void linearInSeveralVariables() {
            // 2x - y + 3
            final MultivariatePolynomial p = poly(List.of(X, Y),
                    term(2, Map.of(X, 1.0)), term(-1, Map.of(Y, 1.0)), constantTerm(3));
            assertEquals(RealSet.of(Range.all()), p.getRange());
        }

        @Test
        void productOfVariablesThrows() {
            // xy
            assertThrows(UnsupportedOperationException.class, () -> poly(List.of(X, Y), term(1, Map.of(X, 1.0, Y, 1.0))).getRange());
        }

        @Test
        void sumOfSquaresThrows() {
            // x² + y²
            final MultivariatePolynomial p = poly(List.of(X, Y), term(1, Map.of(X, 2.0)), term(1, Map.of(Y, 2.0)));
            assertThrows(UnsupportedOperationException.class, p::getRange);
        }

        @Test
        void fractionalExponentThrows() {
            // x^0.5
            assertThrows(UnsupportedOperationException.class, () -> poly(List.of(X), term(1, Map.of(X, 0.5))).getRange());
        }
    }

    @Nested
    class Constants {

        @Test
        void constantRangeIsItsValue() {
            assertEquals(RealSet.of(Range.singleton(7.0)), new MultivariateConstant(7.0, "C", false).getRange());
        }

        @Test
        void constantHasNoVariablesSoItsDomainIsEmpty() {
            assertEquals(Map.of(), new MultivariateConstant(7.0, "C", false).getDomain());
        }
    }
}
