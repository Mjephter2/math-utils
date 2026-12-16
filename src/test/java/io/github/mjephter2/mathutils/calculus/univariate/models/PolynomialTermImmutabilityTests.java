package io.github.mjephter2.mathutils.calculus.univariate.models;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that a {@link PolynomialTerm} never changes once built, and that operations return new terms.
 */
public class PolynomialTermImmutabilityTests {

    @Test
    void everyInstanceFieldIsFinal() {
        for (final Field field : PolynomialTerm.class.getDeclaredFields()) {
            if (!field.isSynthetic()) {
                assertTrue(Modifier.isFinal(field.getModifiers()), field.getName() + " should be final");
            }
        }
    }

    @Test
    void hasNoSetters() {
        final List<String> setters = Arrays.stream(PolynomialTerm.class.getMethods())
                .map(Method::getName)
                .filter(name -> name.startsWith("set"))
                .toList();
        assertEquals(List.of(), setters);
    }

    @Test
    void multiplyByReturnsANewTermAndLeavesBothAlone() {
        final PolynomialTerm a = new PolynomialTerm(3, "x", 2);
        final PolynomialTerm b = new PolynomialTerm(-2, "x", 1);
        final PolynomialTerm product = a.multiplyBy(b);
        assertEquals(-6, product.getCoefficient());
        assertEquals(3, product.getExponent());
        assertEquals("x", product.getVarName());
        assertEquals(3, a.getCoefficient());
        assertEquals(2, a.getExponent());
        assertEquals(-2, b.getCoefficient());
        assertEquals(1, b.getExponent());
    }

    @Test
    void multiplyByAConstantTerm() {
        final PolynomialTerm product = new PolynomialTerm(4, "x", 3).multiplyBy(new PolynomialTerm(0.5, "x", 0));
        assertEquals(2, product.getCoefficient());
        assertEquals(3, product.getExponent());
    }

    @Test
    void multiplyByADifferentVariableThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> new PolynomialTerm(1, "x", 1).multiplyBy(new PolynomialTerm(1, "y", 1)));
    }

    @Test
    void otherOperationsLeaveTheTermAlone() {
        final PolynomialTerm term = new PolynomialTerm(5, "x", 3);
        term.negate();
        term.derivative();
        term.integral();
        term.deepCopy();
        term.evaluate(2.0);
        term.toString(true);
        assertEquals(5, term.getCoefficient());
        assertEquals(3, term.getExponent());
    }

    @Test
    void builderStillRejectsNegativeExponents() {
        assertThrows(IllegalArgumentException.class,
                () -> PolynomialTerm.builder().coefficient(1).varName("x").exponent(-1).build());
    }

    @Test
    void polynomialHandsOutItsOwnTerms() {
        // terms cannot change, so the polynomial no longer needs to copy them
        final PolynomialFunction p = new PolynomialFunction(
                new LinkedList<>(List.of(new PolynomialTerm(1, "x", 2), new PolynomialTerm(-3, "x", 0))), "p", "x");
        assertSame(p.getTerms(), p.getTerms());
        assertThrows(UnsupportedOperationException.class, () -> p.getTerms().remove(0));
    }

    @Test
    void printingFromManyThreadsAtOnceGivesTheSameText() throws Exception {
        // the coefficient format used to be one shared DecimalFormat, changed on every call
        final PolynomialTerm term = new PolynomialTerm(2.123456, "x", 2);
        final String expected = term.toString(true);
        final ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            final List<Future<Boolean>> results = new LinkedList<>();
            for (int i = 0; i < 8; i++) {
                results.add(pool.submit(() -> {
                    for (int j = 0; j < 2000; j++) {
                        if (!expected.equals(term.toString(true))) {
                            return false;
                        }
                    }
                    return true;
                }));
            }
            for (final Future<Boolean> result : results) {
                assertTrue(result.get(30, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
