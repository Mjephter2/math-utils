package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.AbstractMultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariateConstant;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that multivariate terms and functions never change once built: every operation,
 * simplify included, returns a new object.
 */
class MultivariateImmutabilityTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final double DELTA = 1e-9;

    private static MultivariatePolynomialTerm term(final double coefficient, final Map<Variable, Double> exponents) {
        return new MultivariatePolynomialTerm(exponents, coefficient);
    }

    private static MultivariatePolynomial poly(final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial("P", List.of(X, Y), false, List.of(terms));
    }

    private static void assertAllInstanceFieldsFinal(final Class<?> type) {
        for (final Field field : type.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                assertTrue(Modifier.isFinal(field.getModifiers()), type.getSimpleName() + "." + field.getName() + " is not final");
            }
        }
    }

    @Nested
    class Classes {

        @Test
        void concreteClassesAreFinal() {
            assertTrue(Modifier.isFinal(MultivariatePolynomialTerm.class.getModifiers()));
            assertTrue(Modifier.isFinal(MultivariatePolynomial.class.getModifiers()));
            assertTrue(Modifier.isFinal(MultivariateConstant.class.getModifiers()));
        }

        @Test
        void everyInstanceFieldIsFinal() {
            assertAllInstanceFieldsFinal(MultivariatePolynomialTerm.class);
            assertAllInstanceFieldsFinal(MultivariatePolynomial.class);
            assertAllInstanceFieldsFinal(MultivariateConstant.class);
            assertAllInstanceFieldsFinal(AbstractMultivariateFunction.class);
        }
    }

    @Nested
    class Terms {

        @Test
        void exponentsCannotBeChanged() {
            final Map<Variable, Double> exponents = term(2, Map.of(X, 1.0)).getVariableToExponentMap();
            assertThrows(UnsupportedOperationException.class, () -> exponents.put(Y, 1.0));
            assertThrows(UnsupportedOperationException.class, exponents::clear);
        }

        @Test
        void laterChangesToTheGivenMapDoNotChangeTheTerm() {
            final Map<Variable, Double> given = new HashMap<>(Map.of(X, 1.0));
            final MultivariatePolynomialTerm term = term(2, given);
            given.put(Y, 3.0);
            assertEquals(Map.of(X, 1.0), term.getVariableToExponentMap());
        }

        @Test
        void exponentsAreSortedByVariableName() {
            final MultivariatePolynomialTerm term = term(1, Map.of(Y, 2.0, X, 1.0));
            assertEquals(List.of(X, Y), new ArrayList<>(term.getVariableToExponentMap().keySet()));
        }

        @Test
        void operationsReturnNewTermsAndLeaveTheOriginal() {
            final MultivariatePolynomialTerm original = term(3, Map.of(X, 2.0, Y, 0.0));
            original.simplify();
            original.negate();
            original.partialDerivative(X);
            original.partialEvaluate(Map.of(X, 2.0));
            original.multiply(term(2, Map.of(Y, 1.0)));
            original.add(term(1, Map.of(X, 2.0, Y, 0.0)));

            assertEquals(term(3, Map.of(X, 2.0, Y, 0.0)), original);
        }

        @Test
        void simplifyReturnsANewTermWithoutZeroExponents() {
            final MultivariatePolynomialTerm original = term(3, Map.of(X, 2.0, Y, 0.0));
            final MultivariatePolynomialTerm simplified = original.simplify();
            assertNotSame(original, simplified);
            assertEquals(term(3, Map.of(X, 2.0)), simplified);
        }
    }

    @Nested
    class TermEquality {

        @Test
        void termsWithTheSameCoefficientAndExponentsAreEqual() {
            final MultivariatePolynomialTerm first = term(2, Map.of(X, 1.0, Y, 2.0));
            final MultivariatePolynomialTerm second = term(2, new HashMap<>(Map.of(Y, 2.0, X, 1.0)));
            assertEquals(first, second);
            assertEquals(first.hashCode(), second.hashCode());
        }

        @Test
        void negativeZeroCoefficientEqualsZero() {
            final MultivariatePolynomialTerm negativeZero = term(-0.0, Map.of(X, 1.0));
            final MultivariatePolynomialTerm zero = term(0.0, Map.of(X, 1.0));
            assertEquals(zero, negativeZero);
            assertEquals(zero.hashCode(), negativeZero.hashCode());
        }

        @Test
        void differentCoefficientsOrExponentsAreNotEqual() {
            assertNotEquals(term(2, Map.of(X, 1.0)), term(3, Map.of(X, 1.0)));
            assertNotEquals(term(2, Map.of(X, 1.0)), term(2, Map.of(X, 2.0)));
            assertNotEquals(term(2, Map.of(X, 1.0)), term(2, Map.of(Y, 1.0)));
        }

        @Test
        void aZeroExponentCountsUntilSimplified() {
            assertNotEquals(term(2, Map.of(X, 0.0, Y, 1.0)), term(2, Map.of(Y, 1.0)));
            assertEquals(term(2, Map.of(Y, 1.0)), term(2, Map.of(X, 0.0, Y, 1.0)).simplify());
        }

        @Test
        void isNotEqualToOtherTypes() {
            assertNotEquals(term(2, Map.of()), 2.0);
            assertNotEquals(null, term(2, Map.of()));
        }
    }

    @Nested
    class Polynomials {

        @Test
        void termsCannotBeChanged() {
            final Set<MultivariatePolynomialTerm> terms = poly(term(1, Map.of(X, 1.0))).getTerms();
            assertThrows(UnsupportedOperationException.class, () -> terms.add(term(1, Map.of(Y, 1.0))));
            assertThrows(UnsupportedOperationException.class, terms::clear);
        }

        @Test
        void variablesCannotBeChanged() {
            final Set<Variable> variables = poly(term(1, Map.of(X, 1.0))).getVariables();
            assertThrows(UnsupportedOperationException.class, () -> variables.add(new Variable("z")));
        }

        @Test
        void laterChangesToTheGivenListsDoNotChangeThePolynomial() {
            final List<MultivariatePolynomialTerm> terms = new ArrayList<>(List.of(term(1, Map.of(X, 1.0))));
            final List<Variable> variables = new ArrayList<>(List.of(X));
            final MultivariatePolynomial p = new MultivariatePolynomial("P", variables, false, terms);
            terms.add(term(5, Map.of()));
            variables.add(Y);
            assertEquals(Set.of(term(1, Map.of(X, 1.0))), p.getTerms());
            assertEquals(Set.of(X), p.getVariables());
        }

        @Test
        void likeTermsAreCombinedWhenBuilt() {
            // x·y + 2x·y + 3 + x^0·4 = 3x·y + 7
            final MultivariatePolynomial p = poly(term(1, Map.of(X, 1.0, Y, 1.0)), term(2, Map.of(X, 1.0, Y, 1.0)),
                    term(3, Map.of()), term(4, Map.of(X, 0.0)));
            assertEquals(List.of(term(3, Map.of(X, 1.0, Y, 1.0)), term(7, Map.of())), new ArrayList<>(p.getTerms()));
        }

        @Test
        void termsKeepTheOrderFirstGiven() {
            final MultivariatePolynomial p = poly(term(1, Map.of(Y, 1.0)), term(2, Map.of(X, 1.0)), term(3, Map.of()));
            assertEquals(List.of(term(1, Map.of(Y, 1.0)), term(2, Map.of(X, 1.0)), term(3, Map.of())),
                    new ArrayList<>(p.getTerms()));
        }

        @Test
        void simplifyReturnsANewPolynomialWithoutZeroTerms() {
            final MultivariatePolynomial original = poly(term(1, Map.of(X, 1.0, Y, 1.0)), term(0, Map.of(X, 1.0)), term(0, Map.of()));
            final MultivariatePolynomial simplified = original.simplify();

            assertNotSame(original, simplified);
            assertEquals(Set.of(term(1, Map.of(X, 1.0, Y, 1.0))), simplified.getTerms());
            assertEquals(3, original.getTerms().size());
            assertEquals(original.getFuncName(), simplified.getFuncName());
            assertEquals(original.getVariables(), simplified.getVariables());
        }

        @Test
        void simplifyKeepsTheValues() {
            final MultivariatePolynomial original = poly(term(2, Map.of(X, 2.0)), term(0, Map.of(Y, 1.0)));
            assertEquals(original.evaluate(Map.of(X, 3.0, Y, 4.0)),
                    original.simplify().evaluate(Map.of(X, 3.0, Y, 4.0)), DELTA);
        }

        @Test
        void simplifyKeepsIndefiniteIntegral() {
            final MultivariatePolynomial p = new MultivariatePolynomial("P", List.of(X), true, List.of(term(1, Map.of(X, 1.0))));
            assertTrue(p.simplify().isIndefiniteIntegral());
        }

        @Test
        void cancellingTermsLeaveAZeroTermUntilSimplified() {
            final MultivariatePolynomial p = poly(term(1, Map.of(X, 1.0)));
            final MultivariatePolynomial difference = (MultivariatePolynomial) p.subtract(p);
            assertEquals(Set.of(term(0, Map.of(X, 1.0))), difference.getTerms());
            assertTrue(difference.simplify().getTerms().isEmpty());
        }

        @Test
        void operationsLeaveBothOperandsUnchanged() {
            final MultivariatePolynomial p = poly(term(2, Map.of(X, 1.0)), term(1, Map.of(Y, 1.0)));
            final MultivariatePolynomial q = poly(term(3, Map.of(X, 1.0)));
            p.add(q);
            p.subtract(q);
            p.multiply(q);
            p.divide(q);
            p.partialDerivative(X);
            p.partialEvaluate(Map.of(X, 1.0));
            p.simplify();

            assertEquals(List.of(term(2, Map.of(X, 1.0)), term(1, Map.of(Y, 1.0))), new ArrayList<>(p.getTerms()));
            assertEquals(Set.of(term(3, Map.of(X, 1.0))), q.getTerms());
        }

        @Test
        void productCombinesLikeTerms() {
            // (x + y)² = x² + 2xy + y²
            final MultivariatePolynomial sum = poly(term(1, Map.of(X, 1.0)), term(1, Map.of(Y, 1.0)));
            final MultivariatePolynomial square = (MultivariatePolynomial) sum.multiply(sum);
            assertEquals(Set.of(term(1, Map.of(X, 2.0)), term(2, Map.of(X, 1.0, Y, 1.0)), term(1, Map.of(Y, 2.0))),
                    square.getTerms());
        }
    }
}
