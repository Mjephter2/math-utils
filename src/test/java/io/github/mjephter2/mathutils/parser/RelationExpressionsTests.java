package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.sets.FiniteRelation;
import io.github.mjephter2.mathutils.sets.FiniteSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.concurrent.TimeUnit;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RelationExpressionsTests {

    private static FiniteSet<Object> set(final String text) {
        return SetExpressions.evaluate(text);
    }

    /** The relation on a set that a text describes, as text. */
    private static String on(final String set, final String text) {
        return RelationExpressions.parse(set(set), set(set), text).toString();
    }

    private static ParseException error(final String set, final String text) {
        return assertThrows(ParseException.class, () -> on(set, text));
    }

    /** Checks what is wrong with a text and where. */
    private static void checkError(final String problem, final int index, final String set, final String text) {
        final ParseException error = error(set, text);
        assertEquals(problem + " at index " + index + " in \"" + text + "\"", error.getMessage());
    }

    @Nested
    class Pairs {

        @Test
        void areReadAsASet() {
            assertEquals("{(1, 2), (2, 3)}", on("{1, 2, 3}", "{(1, 2), (2, 3)}"));
            assertEquals("{(1, a)}", RelationExpressions.parse(set("{1, 2}"), set("{a, b}"), " {(1, a)}").toString());
        }

        @Test
        void noPairs() {
            assertEquals("∅", on("{1}", "{}"));
            assertEquals("∅", on("{1}", "∅"));
        }

        @Test
        void elementsThatAreNoPairsThrow() {
            checkError("A relation holds pairs such as (1, 2), and 1 is not a pair", 0, "{1}", "{1}");
        }

        @Test
        void pairsOutsideTheSetsThrow() {
            checkError("4 in the pair (4, 1) is not in {1, 2}", 0, "{1, 2}", "{(4, 1)}");
        }

        @Test
        void textThatCannotBeReadThrows() {
            assertEquals(7, error("{1}", "{(1, 1)").getIndex());
        }
    }

    @Nested
    class Rules {

        /** Every way to write a sign, with the pairs it gives on {1, 2, 3}. */
        @ParameterizedTest
        @CsvSource(delimiter = ';', value = {
            "x < y; {(1, 2), (1, 3), (2, 3)}",
            "x <= y; {(1, 1), (1, 2), (1, 3), (2, 2), (2, 3), (3, 3)}",
            "x ≤ y; {(1, 1), (1, 2), (1, 3), (2, 2), (2, 3), (3, 3)}",
            "x > y; {(2, 1), (3, 1), (3, 2)}",
            "x >= y; {(1, 1), (2, 1), (2, 2), (3, 1), (3, 2), (3, 3)}",
            "x ≥ y; {(1, 1), (2, 1), (2, 2), (3, 1), (3, 2), (3, 3)}",
            "x = y; {(1, 1), (2, 2), (3, 3)}",
            "x == y; {(1, 1), (2, 2), (3, 3)}",
            "x ≠ y; {(1, 2), (1, 3), (2, 1), (2, 3), (3, 1), (3, 2)}",
            "x != y; {(1, 2), (1, 3), (2, 1), (2, 3), (3, 1), (3, 2)}",
            "x divides y; {(1, 1), (1, 2), (1, 3), (2, 2), (3, 3)}",
            "x | y; {(1, 1), (1, 2), (1, 3), (2, 2), (3, 3)}",
            "x ∣ y; {(1, 1), (1, 2), (1, 3), (2, 2), (3, 3)}",
            "x ≡ y (mod 2); {(1, 1), (1, 3), (2, 2), (3, 1), (3, 3)}",
            "x = y mod 2; {(1, 1), (1, 3), (2, 2), (3, 1), (3, 3)}",
            "a < b; {(1, 2), (1, 3), (2, 3)}",
            "b < a; {(2, 1), (3, 1), (3, 2)}",
            "x + y ≠ 4; {(1, 1), (1, 2), (2, 1), (2, 3), (3, 2), (3, 3)}",
            "x + y = 4; {(1, 3), (2, 2), (3, 1)}",
            "abs(x - y) = 2; {(1, 3), (3, 1)}",
            "-x*2 = y - 5; {(1, 3), (2, 1)}"})
        void everySign(final String rule, final String pairs) {
            assertEquals(pairs, on("{1, 2, 3}", rule));
        }

        @Test
        void aRuleBetweenTwoSets() {
            assertEquals("{(-2, 4), (0, 0), (1, 1), (2, 4)}",
                    RelationExpressions.parse(set("{-2, 0, 1, 2}"), set("{0, 1, 2, 3, 4}"), "y = x^2").toString());
        }

        @Test
        void numbersAreExact() {
            assertEquals("{(1/3, 1)}",
                    RelationExpressions.parse(set("{1/3, 0.3333333333}"), set("{1}"), "3x = y").toString());
            assertEquals("{(1/10, 3/10)}",
                    RelationExpressions.parse(set("{0.1}"), set("{0.3}"), "x + 0.2 = y").toString());
        }

        @Test
        void pairsWithoutAValueAreLeftOut() {
            assertEquals("{(1, 1), (2, 1/2)}",
                    RelationExpressions.parse(set("{0, 1, 2}"), set("{0, 1/2, 1}"), "y = 1/x").toString());
            assertEquals("∅", RelationExpressions.parse(set("{0}"), set("{0, 1}"), "1/x + y <= y").toString());
            assertEquals("∅", RelationExpressions.parse(set("{0}"), set("{0, 1}"), "y ≠ y - -abs(1/x)").toString());
            assertEquals("∅", RelationExpressions.parse(set("{0}"), set("{0, 1}"), "y ≥ x^-1").toString());
        }

        @Test
        void powersWithEveryWholeExponent() {
            assertEquals("{(-1, 2), (0, 1), (2, 1/4)}",
                    RelationExpressions.parse(set("{-1, 0, 2}"), set("{1/4, 1, 2}"), "y = (1/2)^x").toString());
            assertEquals("{(1/2, 8)}", RelationExpressions.parse(set("{1/2}"), set("{8}"), "x^-3 = y").toString());
            assertEquals("{(0, 1)}", RelationExpressions.parse(set("{0}"), set("{0, 1}"), "x^0 = y").toString());
        }

        @Test
        void dividesIsForWholeNumbersAndZero() {
            assertEquals("{(0, 0), (2, 0), (2, 2)}",
                    on("{0, 2, 1/2}", "x divides y"));
            assertEquals("{(-3, -3), (-3, 6), (6, 6)}", on("{-3, 6}", "x divides y"));
        }

        @Test
        void remaindersOfNegativeNumbers() {
            assertEquals("{(-1, -1), (-1, 2), (2, -1), (2, 2)}", on("{-1, 2}", "x ≡ y (mod 3)"));
        }

        @Test
        void equalityOfEveryKindOfElement() {
            assertEquals("{(1, 1), (apple, apple)}", on("{apple, 1}", "x = y"));
            assertEquals("{(1, apple), (apple, 1)}", on("{apple, 1}", "x ≠ y"));
        }

        @Test
        void subsets() {
            assertEquals("{(∅, ∅), (∅, {1}), ({1}, {1})}", on("{∅, {1}}", "x ⊆ y"));
            assertEquals("{(∅, ∅), ({1}, ∅), ({1}, {1})}", on("{∅, {1}}", "y subset x"));
            assertTrue(RelationExpressions.parse(set("P({a, b, c})"), set("P({a, b, c})"), "x ⊆ y").isPartialOrder());
        }
    }

    @Nested
    class Errors {

        @Test
        void missingText() {
            checkError("Write a rule such as x < y, or pairs such as {(1, 2), (2, 3)}", 0, "{1}", " ");
            assertThrows(IllegalArgumentException.class, () -> on("{1}", null));
        }

        @Test
        void signs() {
            checkError("A rule needs a sign such as =, <, ≤ or divides, as in x < y", 5, "{1}", "x + y");
            checkError("A rule has only one sign", 6, "{1}", "1 < x < y");
            checkError("A rule has only one sign", 12, "{1}", "x divides y < 2");
            checkError("Write abs(x - y) for |x - y|", 6, "{1}", "|x - y| < 2");
        }

        @Test
        void remainders() {
            checkError("Add the number to divide by at the end, as in x ≡ y (mod 3)", 5, "{1}", "x ≡ y");
            checkError("The number after mod must be at least 1", 6, "{1}", "x ≡ y (mod 0)");
            checkError("Only ≡ or = goes with mod, as in x ≡ y (mod 3)", 2, "{1}", "x < y mod 3");
        }

        @Test
        void sidesThatCannotBeRead() {
            assertEquals(6, error("{1}", "x < (y").getIndex());
            assertEquals("x < (y", error("{1}", "x < (y").getInput());
            assertThrows(ParseException.class, () -> on("{1}", "x < "));
            assertThrows(ParseException.class, () -> on("{1}", "< y"));
        }

        @Test
        void otherNames() {
            checkError("A rule is about x and y only, not z", 4, "{1}", "x < z");
            checkError("A rule is about x and y only, not z", 4, "{1}", "x = z");
            checkError("A rule can use numbers, x, y, + - * / ^ and abs", 4, "{1}", "x < sin(y)");
            checkError("A rule can use numbers, x, y, + - * / ^ and abs", 4, "{1}", "x < pi");
        }

        @Test
        void elementsOfAnotherKind() {
            checkError("This rule is for numbers, and apple is not a number", 0, "{apple}", "x < y");
            checkError("⊆ compares sets, and 1 is not a set", 0, "{1}", "x ⊆ y");
            checkError("Only x and y can stand beside ⊆", 0, "{1}", "x + 1 ⊆ y");
        }

        @Test
        void powers() {
            checkError("Only whole numbers can be exponents here, not 1/2", 6, "{4}", "x = y^(1/2)");
            checkError("This power is too large to work out: 9^20000", 4, "{9}", "x < y^20000");
            assertThrows(ParseException.class, () -> on("{9}", "x < 9^9^9^9"));
        }

        @Test
        void tooManyPairs() {
            final FiniteSet<Object> numbers = FiniteSet.of(
                    IntStream.range(0, 101).<Object>mapToObj(ExactNumber::of).toList());
            assertEquals("The sets have more than 10000 pairs between them, too many to test",
                    assertThrows(IllegalArgumentException.class,
                            () -> RelationExpressions.parse(numbers, numbers, "x < y")).getMessage());
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeSets {

        private final FiniteSet<Object> hundred = FiniteSet.of(
                IntStream.rangeClosed(1, 100).<Object>mapToObj(ExactNumber::of).toList());

        @Test
        void aHundredNumbers() {
            check("x divides y", (x, y) -> y % x);
            check("x^2 - y^2 = 0", (x, y) -> x - y);
            check("(x + y)^20 ≡ 0 (mod 7)", (x, y) -> (x + y) % 7);
        }

        /** Checks a rule against a function that gives 0 for the pairs in the relation. */
        private void check(final String rule, final IntBinaryOperator zero) {
            final FiniteRelation<Object, Object> expected = FiniteRelation.on(hundred, (x, y) -> zero.applyAsInt(
                    ((ExactNumber) x).wholePart().intValue(), ((ExactNumber) y).wholePart().intValue()) == 0);
            assertEquals(expected, RelationExpressions.parse(hundred, hundred, rule));
        }
    }
}
