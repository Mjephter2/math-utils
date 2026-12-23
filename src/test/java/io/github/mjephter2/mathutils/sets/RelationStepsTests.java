package io.github.mjephter2.mathutils.sets;

import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the steps that show why a relation has a property, and how relations and classes are found. */
class RelationStepsTests {

    private static final FiniteSet<Integer> THREE = FiniteSet.of(1, 2, 3);
    private static final FiniteSet<String> LETTERS = FiniteSet.of("a", "b", "c");

    /** The set {1, 2, ..., n}. */
    private static FiniteSet<Integer> range(final int n) {
        return FiniteSet.of(IntStream.rangeClosed(1, n).boxed().toList());
    }

    /** The relation on {1, 2, 3} with these pairs, each written as two digits. */
    private static FiniteRelation<Integer, Integer> relation(final int... pairs) {
        return FiniteRelation.of(THREE, THREE, FiniteSet.of(
                IntStream.of(pairs).mapToObj(digits -> new OrderedPair<>(digits / 10, digits % 10)).toList()));
    }

    /** The relation from {1, 2, 3} to {a, b, c} with these pairs, such as "1a". */
    private static FiniteRelation<Integer, String> letters(final String... pairs) {
        return FiniteRelation.of(THREE, LETTERS, FiniteSet.of(List.of(pairs).stream()
                .map(pair -> new OrderedPair<>(pair.charAt(0) - '0', pair.substring(1))).toList()));
    }

    /** Checks an answer that has one step: its rule, its LaTeX and its explanation. */
    private static void check(final boolean result, final String rule, final String latex, final String explanation,
                              final Solution<Boolean> solution) {
        assertEquals(result, solution.result());
        assertEquals(1, solution.steps().size());
        final Step step = solution.steps().get(0);
        assertEquals(rule, step.rule());
        assertEquals(latex, step.latex());
        assertEquals(explanation, Explanations.of(step));
    }

    private static List<String> rules(final Solution<?> solution) {
        return solution.steps().stream().map(Step::rule).toList();
    }

    private static List<String> latex(final Solution<?> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    @Nested
    class OneSetProperties {

        @Test
        void reflexive() {
            check(true, "relation.reflexive", "(1, 1), (2, 2), (3, 3) \\in R",
                    "Every element is related to itself, so the relation is reflexive.",
                    relation(11, 12, 22, 33).isReflexiveWithSteps());
            check(false, "relation.notReflexive", "(2, 2) \\notin R",
                    "2 is not related to itself, so the relation is not reflexive.",
                    relation(11, 12, 33).isReflexiveWithSteps());
        }

        @Test
        void reflexiveOnTheEmptySet() {
            assertEquals(List.of(""), latex(FiniteRelation.identity(FiniteSet.empty()).isReflexiveWithSteps()));
        }

        @Test
        void irreflexive() {
            check(true, "relation.irreflexive", "", "No element is related to itself, so the relation is irreflexive.",
                    relation(12).isIrreflexiveWithSteps());
            check(false, "relation.notIrreflexive", "(3, 3) \\in R",
                    "3 is related to itself, so the relation is not irreflexive.",
                    relation(12, 33).isIrreflexiveWithSteps());
        }

        @Test
        void symmetric() {
            check(true, "relation.symmetric", "",
                    "Every pair is there turned around as well, so the relation is symmetric.",
                    relation(12, 21).isSymmetricWithSteps());
            check(false, "relation.notSymmetric", "(2, 3) \\in R, \\quad (3, 2) \\notin R",
                    "2 is related to 3, but 3 is not related to 2, so the relation is not symmetric.",
                    relation(12, 21, 23).isSymmetricWithSteps());
        }

        @Test
        void antisymmetric() {
            check(true, "relation.antisymmetric", "",
                    "No two different elements are related in both directions, so the relation is antisymmetric.",
                    relation(11, 12).isAntisymmetricWithSteps());
            check(false, "relation.notAntisymmetric", "(1, 2) \\in R, \\quad (2, 1) \\in R",
                    "1 and 2 are different, and each is related to the other, so the relation is not antisymmetric.",
                    relation(11, 12, 21).isAntisymmetricWithSteps());
        }

        @Test
        void transitive() {
            check(true, "relation.transitive", "", "Whenever a first element is related to a second and the second to "
                    + "a third, the first is related to the third as well, so the relation is transitive.",
                    relation(12, 23, 13).isTransitiveWithSteps());
            check(false, "relation.notTransitive", "(1, 2) \\in R, \\quad (2, 3) \\in R, \\quad (1, 3) \\notin R",
                    "1 is related to 2, and 2 to 3, but 1 is not related to 3, so the relation is not transitive.",
                    relation(11, 12, 23).isTransitiveWithSteps());
        }

        @Test
        void connected() {
            check(true, "relation.connected", "", "Any two different elements are related in at least one direction, "
                    + "so all elements can be compared.", relation(12, 23, 31).isConnectedWithSteps());
            check(false, "relation.notConnected", "(1, 3) \\notin R, \\quad (3, 1) \\notin R",
                    "1 and 3 are not related in either direction, so not all elements can be compared.",
                    relation(12, 23).isConnectedWithSteps());
        }

        @Test
        void kindsShowEveryPropertyUpToTheFirstThatFails() {
            assertEquals(List.of("relation.reflexive", "relation.symmetric", "relation.transitive"),
                    rules(relation(11, 22, 33).isEquivalenceWithSteps()));
            assertEquals(List.of("relation.reflexive", "relation.notSymmetric"),
                    rules(relation(11, 22, 33, 12).isEquivalenceWithSteps()));
            assertEquals(List.of("relation.reflexive", "relation.antisymmetric", "relation.transitive"),
                    rules(relation(11, 22, 33, 12).isPartialOrderWithSteps()));
            assertEquals(List.of("relation.irreflexive", "relation.transitive"),
                    rules(relation(12).isStrictPartialOrderWithSteps()));
            assertEquals(List.of("relation.reflexive", "relation.antisymmetric", "relation.transitive",
                    "relation.notConnected"), rules(relation(11, 22, 33, 12).isTotalOrderWithSteps()));
        }

        @Test
        void needARelationOnOneSet() {
            assertThrows(IllegalStateException.class, () -> letters().isReflexiveWithSteps());
            assertThrows(IllegalStateException.class, () -> letters().isEquivalenceWithSteps());
            assertThrows(IllegalStateException.class, () -> letters().transitiveClosureWithSteps());
        }

        /** For all 512 relations on three elements, the steps give the answer that the plain method gives. */
        @Test
        void stepsAgreeWithTheAnswers() {
            THREE.cartesianProduct(THREE).subsets().map(pairs -> FiniteRelation.of(THREE, THREE, pairs)).forEach(relation -> {
                agree(relation, FiniteRelation::isReflexive, FiniteRelation::isReflexiveWithSteps);
                agree(relation, FiniteRelation::isIrreflexive, FiniteRelation::isIrreflexiveWithSteps);
                agree(relation, FiniteRelation::isSymmetric, FiniteRelation::isSymmetricWithSteps);
                agree(relation, FiniteRelation::isAntisymmetric, FiniteRelation::isAntisymmetricWithSteps);
                agree(relation, FiniteRelation::isTransitive, FiniteRelation::isTransitiveWithSteps);
                agree(relation, FiniteRelation::isConnected, FiniteRelation::isConnectedWithSteps);
                agree(relation, FiniteRelation::isEquivalence, FiniteRelation::isEquivalenceWithSteps);
                agree(relation, FiniteRelation::isPartialOrder, FiniteRelation::isPartialOrderWithSteps);
                agree(relation, FiniteRelation::isStrictPartialOrder, FiniteRelation::isStrictPartialOrderWithSteps);
                agree(relation, FiniteRelation::isTotalOrder, FiniteRelation::isTotalOrderWithSteps);
                agree(relation, FiniteRelation::isFunction, FiniteRelation::isFunctionWithSteps);
                agree(relation, FiniteRelation::isInjective, FiniteRelation::isInjectiveWithSteps);
                agree(relation, FiniteRelation::isSurjective, FiniteRelation::isSurjectiveWithSteps);
                agree(relation, FiniteRelation::isBijection, FiniteRelation::isBijectionWithSteps);
                assertEquals(relation.transitiveClosure(), relation.transitiveClosureWithSteps().result());
            });
        }

        private void agree(final FiniteRelation<Integer, Integer> relation,
                           final Predicate<FiniteRelation<Integer, Integer>> plain,
                           final Function<FiniteRelation<Integer, Integer>, Solution<Boolean>> withSteps) {
            final Solution<Boolean> solution = withSteps.apply(relation);
            assertEquals(plain.test(relation), solution.result(), relation::toString);
            solution.steps().forEach(step -> assertFalse(Explanations.of(step).isEmpty()));
        }
    }

    @Nested
    class FunctionProperties {

        @Test
        void aFunctionShowsBothHalves() {
            final Solution<Boolean> solution = letters("1a", "2a", "3b").isFunctionWithSteps();
            assertTrue(solution.result());
            assertEquals(List.of("relation.total", "relation.partialFunction"), rules(solution));
        }

        @Test
        void anElementWithoutAValue() {
            check(false, "relation.notTotal", "", "2 is related to nothing, so the relation is not a function.",
                    letters("1a", "3b").isFunctionWithSteps());
        }

        @Test
        void anElementWithTwoValues() {
            final Step step = letters("1a", "2a", "2c", "3b").isFunctionWithSteps().steps().get(1);
            assertEquals("(2, \\text{a}) \\in R, \\quad (2, \\text{c}) \\in R", step.latex());
            assertEquals("2 is related to both a and c, so the relation is not a function.", Explanations.of(step));
        }

        @Test
        void oneToOne() {
            check(true, "relation.injective", "",
                    "No two elements are related to the same element, so the relation is one-to-one.",
                    letters("1a", "2b").isInjectiveWithSteps());
            check(false, "relation.notInjective", "(1, \\text{b}) \\in R, \\quad (3, \\text{b}) \\in R",
                    "1 and 3 are both related to b, so the relation is not one-to-one.",
                    letters("1b", "2a", "3b").isInjectiveWithSteps());
        }

        @Test
        void onto() {
            check(true, "relation.surjective", "",
                    "Something is related to every element at the end, so the relation is onto.",
                    letters("1a", "2b", "3c").isSurjectiveWithSteps());
            check(false, "relation.notSurjective", "", "Nothing is related to c, so the relation is not onto.",
                    letters("1a", "2b").isSurjectiveWithSteps());
        }

        @Test
        void aBijectionShowsEveryProperty() {
            assertEquals(List.of("relation.total", "relation.partialFunction", "relation.injective",
                    "relation.surjective"), rules(letters("1a", "2b", "3c").isBijectionWithSteps()));
        }
    }

    @Nested
    class NewRelations {

        @Test
        void aCompositionFollowsEachElement() {
            final FiniteRelation<String, Integer> next = FiniteRelation.of(LETTERS, THREE,
                    new OrderedPair<>("a", 3), new OrderedPair<>("b", 1), new OrderedPair<>("b", 2));
            final FiniteRelation<Integer, String> first = letters("1a", "1b", "2c");
            final Solution<FiniteRelation<Integer, Integer>> solution = first.andThenWithSteps(next);
            assertEquals(first.andThen(next), solution.result());
            assertEquals(List.of("1 \\to \\{\\text{a}, \\text{b}\\} \\to \\{1, 2, 3\\}",
                    "2 \\to \\{\\text{c}\\} \\to \\varnothing", "S \\circ R = \\{(1, 1), (1, 2), (1, 3)\\}"),
                    latex(solution));
            assertEquals("Start at 1: follow the first relation, and then the second one from every element reached.",
                    Explanations.of(solution.steps().get(0)));
        }

        @Test
        void aClosureAddsPairsInRounds() {
            final FiniteSet<Integer> five = range(5);
            final Solution<FiniteRelation<Integer, Integer>> solution =
                    FiniteRelation.on(five, (a, b) -> b == a + 1).transitiveClosureWithSteps();
            assertEquals(FiniteRelation.on(five, (a, b) -> a < b), solution.result());
            assertEquals(List.of("(1, 3), (2, 4), (3, 5)", "(1, 4), (1, 5), (2, 5)",
                    "R^{+} = \\{(1, 2), (1, 3), (1, 4), (1, 5), (2, 3), (2, 4), (2, 5), (3, 4), (3, 5), (4, 5)\\}"),
                    latex(solution));
            assertEquals("Whenever a first element is related to a second and the second to a third, relate the first "
                    + "to the third. Pairs added: 3.", Explanations.of(solution.steps().get(0)));
            assertEquals("relation.closed", solution.steps().get(2).rule());
        }

        @Test
        void aTransitiveRelationIsItsOwnClosure() {
            assertEquals(List.of("relation.closedAlready"), rules(relation(12).transitiveClosureWithSteps()));
        }

        @Test
        void classesAreFoundOneAfterAnother() {
            final EquivalenceRelation<Integer> equivalence = EquivalenceRelation.by(range(5), x -> x % 2);
            final Solution<FiniteSet<FiniteSet<Integer>>> solution = equivalence.classesWithSteps();
            assertEquals(equivalence.classes(), solution.result());
            assertEquals(List.of("\\left[1\\right] = \\{1, 3, 5\\}", "\\left[2\\right] = \\{2, 4\\}",
                    "\\{\\{1, 3, 5\\}, \\{2, 4\\}\\}"), latex(solution));
            assertEquals("Every element is in exactly one class now. Number of classes: 2.",
                    Explanations.of(solution.steps().get(2)));
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeRelations {

        private final FiniteSet<Integer> set = range(1_000);

        @Test
        void longListsAreShortened() {
            assertEquals(List.of("(1, 1), (2, 2), (3, 3), (4, 4), (5, 5), (6, 6), (7, 7), (8, 8), (9, 9), (10, 10), "
                    + "\\ldots, (1000, 1000) \\in R"), latex(FiniteRelation.identity(set).isReflexiveWithSteps()));
            final Solution<?> classes = EquivalenceRelation.by(set, x -> x).classesWithSteps();
            assertEquals(21, classes.steps().size());
            assertEquals("Every element is in exactly one class now. Number of classes: 1000.",
                    Explanations.of(classes.steps().get(20)));
        }

        @Test
        void propertiesOfHalfAMillionPairs() {
            final FiniteRelation<Integer, Integer> atMost = FiniteRelation.on(set, (a, b) -> a <= b);
            assertTrue(atMost.isTotalOrderWithSteps().result());
            assertFalse(atMost.isEquivalenceWithSteps().result());
            assertEquals(21, atMost.andThenWithSteps(atMost).steps().size());
        }

        @Test
        void theClosureOfALongChainTakesFewRounds() {
            final Solution<FiniteRelation<Integer, Integer>> solution =
                    FiniteRelation.on(set, (a, b) -> b == a + 1).transitiveClosureWithSteps();
            assertEquals(499_500, solution.result().cardinality());
            assertEquals(11, solution.steps().size());
        }
    }
}
