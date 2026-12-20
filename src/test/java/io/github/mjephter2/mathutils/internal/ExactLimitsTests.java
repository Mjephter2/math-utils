package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests the check of an exact limit against the numeric one, and L'Hôpital's rule on exact
 * values.
 */
class ExactLimitsTests {

    @Test
    void aCandidateThatDisagreesWithTheNumericLimitIsDropped() {
        final UnivariateFunction f = Functions.parseUnivariate("x^2");
        final Optional<ExactValue> wrong = Optional.of(ExactNumber.of(5));
        assertEquals(Optional.empty(), ExactLimits.agreeing(f, ExactNumber.of(2), () -> wrong));
        final Optional<ExactValue> right = Optional.of(ExactNumber.of(4));
        assertEquals(right, ExactLimits.agreeing(f, ExactNumber.of(2), () -> right));
    }

    @Test
    void aCandidateThatCannotBeWorkedOutGivesNothing() {
        final UnivariateFunction f = Functions.parseUnivariate("x");
        assertEquals(Optional.empty(), ExactLimits.agreeing(f, ExactNumber.ONE, () -> {
            throw new UnsupportedOperationException("no derivative");
        }));
    }

    @Test
    void aZeroBottomUnderANonZeroTopGivesNothing() {
        assertEquals(Optional.empty(), ExactLimits.quotient(Functions.parseUnivariate("x + 1"),
                Functions.parseUnivariate("x"), ExactNumber.ZERO));
    }

    @Test
    void bothZeroUsesTheDerivatives() {
        assertEquals("3", ExactLimits.quotient(Functions.parseUnivariate("x^3 - 1"),
                Functions.parseUnivariate("x - 1"), ExactNumber.ONE).map(Object::toString).orElse("none"));
    }
}
