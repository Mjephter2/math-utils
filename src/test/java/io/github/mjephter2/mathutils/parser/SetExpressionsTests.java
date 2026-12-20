package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.sets.FiniteSet;
import io.github.mjephter2.mathutils.sets.OrderedPair;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SetExpressionsTests {

    private static String text(final String expression) {
        return SetExpressions.evaluate(expression).toString();
    }

    private static ParseException error(final String expression) {
        return assertThrows(ParseException.class, () -> SetExpressions.evaluate(expression));
    }

    @Nested
    class Operations {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "A = {1, 2, 3}; B = {3, 4}; A ∪ B | {1, 2, 3, 4}",
                "A = {1, 2, 3}; B = {3, 4}; A union B | {1, 2, 3, 4}",
                "A = {1, 2, 3}; B = {3, 4}; A cup B | {1, 2, 3, 4}",
                "A = {1, 2, 3}; B = {3, 4}; A ∩ B | {3}",
                "A = {1, 2, 3}; B = {3, 4}; A intersect B | {3}",
                "A = {1, 2, 3}; B = {3, 4}; A cap B | {3}",
                "A = {1, 2, 3}; B = {3, 4}; A & B | {3}",
                "A = {1, 2, 3}; B = {3, 4}; A ∖ B | {1, 2}",
                "A = {1, 2, 3}; B = {3, 4}; A \\ B | {1, 2}",
                "A = {1, 2, 3}; B = {3, 4}; A - B | {1, 2}",
                "A = {1, 2, 3}; B = {3, 4}; A − B | {1, 2}",
                "A = {1, 2, 3}; B = {3, 4}; A minus B | {1, 2}",
                "A = {1, 2, 3}; B = {3, 4}; A Δ B | {1, 2, 4}",
                "A = {1, 2, 3}; B = {3, 4}; A △ B | {1, 2, 4}",
                "A = {1, 2, 3}; B = {3, 4}; A xor B | {1, 2, 4}",
                "A = {1, 2}; B = {a}; A × B | {(1, a), (2, a)}",
                "A = {1, 2}; B = {a}; A * B | {(1, a), (2, a)}",
                "A = {1, 2}; B = {a}; A times B | {(1, a), (2, a)}",
                "U = {1, 2, 3, 4}; A = {1, 2}; A' | {3, 4}",
                "U = {1, 2, 3, 4}; A = {1, 2}; A′ | {3, 4}",
                "U = {1, 2, 3, 4}; A = {1, 2}; Aᶜ | {3, 4}",
                "U = {1, 2, 3, 4}; A = {1, 2}; A^c | {3, 4}",
                "U = {1, 2, 3, 4}; A = {1, 2}; A'' | {1, 2}",
                "A = {1, 2}; P(A) | {∅, {1}, {2}, {1, 2}}",
                "A = {1, 2}; 𝒫(A) | {∅, {1}, {2}, {1, 2}}",
                "{1, 2} ∪ {2, 3} | {1, 2, 3}",
                "∅ ∪ {2} | {2}",
                "{} ∩ {2} | ∅",
        })
        void eachOperationHasItsSymbolsAndWords(final String expression, final String expected) {
            assertEquals(expected, text(expression));
        }

        @Test
        void intersectionBindsTighterThanUnionAndDifference() {
            assertEquals("{1, 3}", text("A = {1}; B = {2, 3}; C = {3}; A ∪ B ∩ C"));
            assertEquals("{1}", text("A = {1, 3}; B = {2, 3}; C = {3}; A - B ∩ C"));
            assertEquals("{2, 3}", text("A = {1}; B = {2, 3}; C = {3}; (A ∪ B) ∩ B"));
        }

        @Test
        void unionsAndDifferencesGoLeftToRight() {
            assertEquals("{3}", text("{1, 2, 3} - {1} - {2}"));
            assertEquals("{1, 3}", text("{1, 2} - {2} ∪ {3}"));
        }

        @Test
        void aProductBindsTighterThanAnIntersection() {
            assertEquals("{(1, 2)}", text("{1} × {2, 3} ∩ {(1, 2)}"));
        }

        @Test
        void aComplementBindsTighterThanAProduct() {
            assertEquals("{(2, 1)}", text("U = {1, 2}; A = {1}; A' × A"));
        }

        @Test
        void complementsOfAGroupAreBracketed() {
            final Solution<FiniteSet<Object>> solution = SetExpressions.evaluateWithSteps(
                    "U = {1, 2, 3}; A = {1}; B = {2}; (A ∪ B)'");
            assertEquals("{3}", solution.result().toString());
            assertEquals(Map.of("set", "(A ∪ B)", "result", "{3}"), solution.steps().get(1).values());
            assertEquals("\\left(A \\cup B\\right)^{c} = \\{3\\}", solution.steps().get(1).latex());
        }

        @Test
        void thePowerSetOfAnExpression() {
            assertEquals("{∅, {1}, {2}, {1, 2}}", text("P({1} ∪ {2})"));
            assertEquals("{∅}", text("P(∅)"));
        }

        @Test
        void aSetNamedPIsASetWhenNoBracketFollows() {
            assertEquals("{1, 2}", text("P = {1}; P ∪ {2}"));
            assertEquals("{1}", text("P = {1}; P"));
        }

        @Test
        void namesCanBeLongerThanOneLetter() {
            assertEquals("{1}", text("Evens = {2, 4}; Odds_1 = {1, 3}; Odds_1 - {3}"));
        }

        @Test
        void aNameAlone() {
            final Solution<FiniteSet<Object>> solution = SetExpressions.evaluateWithSteps("A = {2, 1}\nA");
            assertEquals("{1, 2}", solution.result().toString());
            assertEquals(1, solution.steps().size());
            assertEquals("sets.given", solution.steps().get(0).rule());
            assertEquals("A = \\{1, 2\\}", solution.steps().get(0).latex());
            assertEquals(Map.of("set", "A", "result", "{1, 2}"), solution.steps().get(0).values());
        }

        @Test
        void blankLinesAndSpacesAreSkipped() {
            assertEquals("{1, 2}", text("\n  A = { 1 ,2 }  \n\n ; A  \n"));
        }

        @Test
        void aNameCanBeDefinedFromOthersAndRedefined() {
            assertEquals("{1, 2, 3}", text("A = {1}\nB = A ∪ {2}\nA = B ∪ {3}\nA"));
        }
    }

    @Nested
    class Elements {

        @Test
        void numbersAreReadExactly() {
            assertEquals("{1/2}", text("{0.5, 1/2, 2/4}"));
            assertEquals("{-3, -1, 2}", text("{2, −3, -1, +2, 2.0}"));
            assertEquals(FiniteSet.of(ExactNumber.fraction(1, 3)), SetExpressions.evaluate("{1/3}"));
        }

        @Test
        void hugeNumbersStayExact() {
            assertEquals("{123456789012345678901234567890}", text("{123456789012345678901234567890}"));
        }

        @Test
        void wordsAreElements() {
            assertEquals("{apple, kiwi, pear}", text("{pear, apple, kiwi}"));
            assertEquals(FiniteSet.of("a"), SetExpressions.evaluate("{a} ∪ {a}"));
        }

        @Test
        void pairsAndSetsAreElements() {
            final FiniteSet<Object> set = SetExpressions.evaluate("{{2, 1}, (1, a), ∅, {}, 3, b, {(1, 2)}}");
            assertEquals("{3, b, (1, a), ∅, {(1, 2)}, {1, 2}}", set.toString());
            assertTrue(set.contains(new OrderedPair<>(ExactNumber.of(1), "a")));
        }

        @Test
        void elementsAreOrderedNumbersWordsPairsThenSets() {
            assertEquals("{-1, 2, a, z, (1, a), (1, b), (2, a), ({1}, a), ({1}, b), ∅, {3}, {a}, {1, 2}, {1, 3}}",
                    text("{{1, 3}, {1, 2}, {a}, {3}, ∅, ({1}, b), ({1}, a), (2, a), (1, b), (1, a), z, a, 2, -1}"));
        }
    }

    @Nested
    class Steps {

        @Test
        void oneStepPerOperationInTheOrderItIsWorkedOut() {
            final Solution<FiniteSet<Object>> solution = SetExpressions.evaluateWithSteps(
                    "A = {1, 2, 3}\nB = {3, 4}\nC = {4, 5}\nA ∩ (B ∪ C)");
            assertEquals("{3}", solution.result().toString());
            final List<Step> steps = solution.steps();
            assertEquals(List.of("sets.union", "sets.intersection"), steps.stream().map(Step::rule).toList());
            assertEquals("B \\cup C = \\{3, 4, 5\\}", steps.get(0).latex());
            assertEquals(Map.of("left", "B", "right", "C", "result", "{3, 4, 5}"), steps.get(0).values());
            // A worked-out operand is shown by its value in LaTeX and by its expression in the values
            assertEquals("A \\cap \\{3, 4, 5\\} = \\{3\\}", steps.get(1).latex());
            assertEquals(Map.of("left", "A", "right", "(B ∪ C)", "result", "{3}"), steps.get(1).values());
            assertEquals("The intersection of A and (B ∪ C) holds the elements that are in both: {3}.",
                    Explanations.of(steps.get(1)));
        }

        @Test
        void aSetWrittenOutIsShownAsWritten() {
            final Step step = SetExpressions.evaluateWithSteps("{1, 1/2} - {a}").steps().get(0);
            assertEquals("sets.difference", step.rule());
            assertEquals("\\{\\frac{1}{2}, 1\\} \\setminus \\{\\text{a}\\} = \\{\\frac{1}{2}, 1\\}", step.latex());
            assertEquals(Map.of("left", "{1/2, 1}", "right", "{a}", "result", "{1/2, 1}"), step.values());
        }

        @Test
        void symmetricDifferenceStep() {
            final Step step = SetExpressions.evaluateWithSteps("A = {1, 2}; B = {2}; A Δ B").steps().get(0);
            assertEquals("A \\triangle B = \\{1\\}", step.latex());
            assertEquals("sets.symmetricDifference", step.rule());
        }

        @Test
        void complementStep() {
            final Step step = SetExpressions.evaluateWithSteps("U = {1, 2}; A = {1}; A'").steps().get(0);
            assertEquals("sets.complement", step.rule());
            assertEquals("A^{c} = \\{2\\}", step.latex());
            assertEquals(Map.of("set", "A", "result", "{2}"), step.values());
        }

        @Test
        void powerSetStep() {
            final Step step = SetExpressions.evaluateWithSteps("A = {a, b}; P(A)").steps().get(0);
            assertEquals("sets.powerSet", step.rule());
            assertEquals("\\mathcal{P}\\left(A\\right) = \\{\\varnothing, \\{\\text{a}\\}, \\{\\text{b}\\}, "
                    + "\\{\\text{a}, \\text{b}\\}\\}", step.latex());
            assertEquals(Map.of("set", "A", "size", "2", "count", "4", "result", "{∅, {a}, {b}, {a, b}}"), step.values());
            assertEquals("A has 2 elements, so its power set holds all 2^2 = 4 of its subsets: {∅, {a}, {b}, {a, b}}.",
                    Explanations.of(step));
        }

        @Test
        void productStep() {
            final List<Step> steps = SetExpressions.evaluateWithSteps("A = {1, 2}; (A ∪ {3}) × {x}").steps();
            final Step step = steps.get(1);
            assertEquals("sets.product", step.rule());
            assertEquals("\\{1, 2, 3\\} \\times \\{\\text{x}\\} = \\{(1, \\text{x}), (2, \\text{x}), (3, \\text{x})\\}",
                    step.latex());
            assertEquals(Map.of("left", "(A ∪ {3})", "right", "{x}", "count", "3", "result", "{(1, x), (2, x), (3, x)}"),
                    step.values());
        }

        @Test
        void nestedOperationsAreBracketedInLaterValues() {
            final List<Step> steps = SetExpressions.evaluateWithSteps(
                    "U = {1, 2, 3}; A = {1}; B = {2}; (A ∪ B) × (A ∩ B)' ∪ P(A) ∩ {∅}").steps();
            assertEquals(List.of("sets.union", "sets.intersection", "sets.complement", "sets.product", "sets.powerSet",
                    "sets.intersection", "sets.union"), steps.stream().map(Step::rule).toList());
            assertEquals("((A ∪ B) × (A ∩ B)ᶜ)", steps.get(6).values().get("left"));
            assertEquals("(P(A) ∩ {∅})", steps.get(6).values().get("right"));
        }

        @Test
        void everyStepCanBeExplainedInPlainText() {
            for (final Step step : SetExpressions.evaluateWithSteps(
                    "U = {1, 2, 3}; A = {1}; B = {2}; (A Δ B - {3}) × (A ∩ B)' ∪ P(A) ∩ {∅}").steps()) {
                final String explanation = Explanations.of(step);
                assertFalse(explanation.contains("{" + "left") || explanation.contains("\\"), explanation);
            }
        }
    }

    @Nested
    class Latex {

        @Test
        void writesEachKindOfElement() {
            assertEquals("\\varnothing", SetExpressions.latex(FiniteSet.empty()));
            assertEquals("-\\frac{1}{2}", SetExpressions.latex(ExactNumber.fraction(-1, 2)));
            assertEquals("\\text{apple}", SetExpressions.latex("apple"));
            assertEquals("(1, \\text{a})", SetExpressions.latex(new OrderedPair<>(ExactNumber.of(1), "a")));
            assertEquals("\\{\\varnothing, \\{1\\}\\}", SetExpressions.latex(SetExpressions.evaluate("{∅, {1}}")));
        }
    }

    @Nested
    class Errors {

        @Test
        void textIsNeeded() {
            assertThrows(IllegalArgumentException.class, () -> SetExpressions.evaluate(null));
            assertTrue(error(" \n ; ").getMessage().contains("Write a set expression, such as {1, 2} ∪ {2, 3}"));
        }

        @Test
        void saysWhereTheProblemIs() {
            final ParseException e = error("A = {1}; A ∪ B");
            assertTrue(e.getMessage().contains("The set B is not named yet: add a line such as B = {1, 2}"), e.getMessage());
            assertEquals(13, e.getIndex());
            assertEquals("A = {1}; A ∪ B", e.getInput());
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "{1}\\nA | Only the last line can be the expression to work out",
                "union = {1}\\n{2} | \"union\" is an operation and cannot name a set",
                "A = {1} | The last line should be the expression to work out",
                "{1} {2} | Unexpected \"{\"",
                "A unionB | The set A is not named yet",
                "A = {1}; A unionB | Unexpected \"u\"",
                "A = {1}; A union | The expression ends too early",
                "A = {1}; A ∪ ) | Expected a set here",
                "A = {1}; A' | A complement is taken in the universal set",
                "U = {1}; {2}' | {2} has elements outside the universal set U",
                "({1} | Close the bracket with )",
                "P({1} | Close the bracket with )",
                "𝒫{1} | Write the power set as P(A)",
                "{1, 2 | Close the set with }",
                "{1, | The set ends too early",
                "{1, ?} | Expected an element here",
                "{(1 2)} | Write an ordered pair as (a, b)",
                "{(1, 2} | Close the ordered pair with )",
                "{1/0} | A fraction cannot have 0 below the line",
                "A == B | The set A is not named yet",
        })
        void explainsWhatIsWrong(final String expression, final String problem) {
            final String message = error(expression.replace("\\n", "\n")).getMessage();
            assertTrue(message.contains(problem), message);
        }

        @Test
        void aNamedSetsLineCanFail() {
            assertTrue(error("A = {1\nA").getMessage().contains("Close the set with }"));
        }
    }

    @Nested
    class LargeSets {

        private String numbers(final int from, final int to) {
            return IntStream.rangeClosed(from, to).mapToObj(Integer::toString).collect(Collectors.joining(", ", "{", "}"));
        }

        @Test
        @Timeout(10)
        void operationsOnSetsOfTenThousandElements() {
            final FiniteSet<Object> union = SetExpressions.evaluate("A = " + numbers(1, 6000) + "; B = "
                    + numbers(4001, 10000) + "; A ∪ B");
            assertEquals(10_000, union.cardinality());
            assertEquals(2000, SetExpressions.evaluate("A = " + numbers(1, 6000) + "; B = " + numbers(4001, 10000)
                    + "; A ∩ B").cardinality());
            assertEquals(8000, SetExpressions.evaluate("A = " + numbers(1, 6000) + "; B = " + numbers(4001, 10000)
                    + "; A Δ B").cardinality());
        }

        @Test
        void aSetWrittenWithTooManyElementsIsRefused() {
            assertTrue(error(numbers(1, 10_001)).getMessage().contains("more than 10000 elements"));
        }

        @Test
        void aProductWithTooManyPairsIsRefused() {
            assertTrue(error("A = " + numbers(1, 101) + "; A × A").getMessage().contains("more than 10000 elements"));
            assertEquals(10_000, SetExpressions.evaluate("A = " + numbers(1, 100) + "; A × A").cardinality());
        }

        @Test
        void aPowerSetWithTooManySubsetsIsRefused() {
            assertEquals(8192, SetExpressions.evaluate("P(" + numbers(1, 13) + ")").cardinality());
            assertTrue(error("P(" + numbers(1, 14) + ")").getMessage().contains("more than 10000 elements"));
            assertTrue(error("P(" + numbers(1, 40) + ")").getMessage().contains("more than 10000 elements"));
        }
    }
}
