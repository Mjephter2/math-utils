package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartialOrderTests {

    /** "Divides" on the divisors of 12, which has a least and a greatest element. */
    private static final PartialOrder<Integer> DIVISORS = divides(FiniteSet.of(12, 6, 4, 3, 2, 1));
    /** "Divides" on {2, ..., 12}, which has neither. */
    private static final PartialOrder<Integer> DIVIDES = divides(range(12).difference(FiniteSet.of(1)));

    /** The set {1, 2, ..., n}. */
    private static FiniteSet<Integer> range(final int n) {
        return FiniteSet.of(IntStream.rangeClosed(1, n).boxed().toList());
    }

    private static PartialOrder<Integer> divides(final FiniteSet<Integer> set) {
        return PartialOrder.of(FiniteRelation.on(set, (a, b) -> b % a == 0));
    }

    private static PartialOrder<Integer> atMost(final int size) {
        return PartialOrder.of(FiniteRelation.on(range(size), (a, b) -> a <= b));
    }

    @Nested
    class Building {

        @Test
        void keepsItsSetAndRelation() {
            assertEquals(range(3), atMost(3).set());
            assertEquals(FiniteRelation.on(range(3), (a, b) -> a <= b), atMost(3).relation());
        }

        @Test
        void aStrictOrderNeedsItsReflexiveClosure() {
            final FiniteRelation<Integer, Integer> less = FiniteRelation.on(range(3), (a, b) -> a < b);
            assertEquals("Not a partial order: it must be on one set, reflexive, antisymmetric and transitive",
                    assertThrows(IllegalArgumentException.class, () -> PartialOrder.of(less)).getMessage());
            assertEquals(atMost(3), PartialOrder.of(less.reflexiveClosure()));
        }

        @Test
        void aRelationBetweenTwoSetsThrows() {
            assertThrows(IllegalArgumentException.class,
                    () -> PartialOrder.of(FiniteRelation.where(range(2), range(3), (a, b) -> a <= b)));
        }
    }

    @Nested
    class Comparing {

        @Test
        void isAtMostFollowsTheRelation() {
            assertTrue(DIVIDES.isAtMost(3, 12));
            assertTrue(DIVIDES.isAtMost(5, 5));
            assertFalse(DIVIDES.isAtMost(12, 3));
            assertFalse(DIVIDES.isAtMost(1, 3));
        }

        @Test
        void comparableInEitherDirection() {
            assertTrue(DIVIDES.areComparable(3, 12));
            assertTrue(DIVIDES.areComparable(12, 3));
            assertFalse(DIVIDES.areComparable(5, 12));
        }

        @Test
        void totalWhenAnyTwoAreComparable() {
            assertTrue(atMost(5).isTotal());
            assertFalse(DIVIDES.isTotal());
        }

        @Test
        void reversedTurnsTheOrderUpsideDown() {
            assertTrue(DIVIDES.reversed().isAtMost(12, 3));
            assertEquals(DIVISORS.greatest(), DIVISORS.reversed().least());
            assertEquals(DIVIDES, DIVIDES.reversed().reversed());
        }
    }

    @Nested
    class Extremes {

        @Test
        void minimalAndMaximalElements() {
            assertEquals(FiniteSet.of(2, 3, 5, 7, 11), DIVIDES.minimalElements());
            assertEquals(FiniteSet.of(7, 8, 9, 10, 11, 12), DIVIDES.maximalElements());
        }

        @Test
        void leastAndGreatestWhenThereAreAny() {
            assertEquals(Optional.of(1), DIVISORS.least());
            assertEquals(Optional.of(12), DIVISORS.greatest());
            assertEquals(Optional.empty(), DIVIDES.least());
            assertEquals(Optional.empty(), DIVIDES.greatest());
        }

        @Test
        void theEmptyOrderHasNoElements() {
            final PartialOrder<Integer> none = PartialOrder.of(FiniteRelation.identity(FiniteSet.empty()));
            assertTrue(none.minimalElements().isEmpty());
            assertEquals(Optional.empty(), none.least());
            assertEquals(List.of(), none.sorted());
            assertTrue(none.isTotal());
        }
    }

    @Nested
    class Bounds {

        @Test
        void commonMultiplesAndDivisors() {
            assertEquals(FiniteSet.of(6, 12), DIVISORS.upperBounds(FiniteSet.of(2, 3)));
            assertEquals(FiniteSet.of(1, 2), DIVISORS.lowerBounds(FiniteSet.of(4, 6)));
            assertEquals(Optional.of(6), DIVISORS.leastUpperBound(FiniteSet.of(2, 3)));
            assertEquals(Optional.of(2), DIVISORS.greatestLowerBound(FiniteSet.of(4, 6)));
        }

        @Test
        void aBoundCanBeInThePart() {
            assertEquals(Optional.of(4), DIVISORS.leastUpperBound(FiniteSet.of(2, 4)));
            assertEquals(Optional.of(2), DIVISORS.greatestLowerBound(FiniteSet.of(2, 4)));
        }

        @Test
        void noBounds() {
            assertEquals(FiniteSet.empty(), DIVIDES.upperBounds(FiniteSet.of(5, 7)));
            assertEquals(Optional.empty(), DIVIDES.leastUpperBound(FiniteSet.of(5, 7)));
            assertEquals(Optional.empty(), DIVIDES.greatestLowerBound(FiniteSet.of(5, 7)));
        }

        /** 2 and 3 have the common multiples 12 and 18 here, and neither divides the other. */
        @Test
        void upperBoundsWithoutALeastOne() {
            final PartialOrder<Integer> order = divides(FiniteSet.of(2, 3, 12, 18));
            assertEquals(FiniteSet.of(12, 18), order.upperBounds(FiniteSet.of(2, 3)));
            assertEquals(Optional.empty(), order.leastUpperBound(FiniteSet.of(2, 3)));
            assertEquals(Optional.empty(), order.greatestLowerBound(FiniteSet.of(12, 18)));
        }

        @Test
        void everythingBoundsTheEmptySet() {
            assertEquals(DIVISORS.set(), DIVISORS.upperBounds(FiniteSet.empty()));
            assertEquals(Optional.of(1), DIVISORS.leastUpperBound(FiniteSet.empty()));
            assertEquals(Optional.of(12), DIVISORS.greatestLowerBound(FiniteSet.empty()));
        }

        @Test
        void elementsOutsideTheSetThrow() {
            assertEquals("{5} is not a subset of {12, 6, 4, 3, 2, 1}", assertThrows(IllegalArgumentException.class,
                    () -> DIVISORS.upperBounds(FiniteSet.of(5))).getMessage());
            assertThrows(IllegalArgumentException.class, () -> DIVISORS.greatestLowerBound(FiniteSet.of(5)));
        }

        /** For subsets ordered by ⊆, the bounds are the union and the intersection. */
        @Test
        void unionAndIntersectionOfSubsets() {
            final FiniteSet<FiniteSet<Integer>> subsets = range(4).powerSet();
            final PartialOrder<FiniteSet<Integer>> order =
                    PartialOrder.of(FiniteRelation.on(subsets, FiniteSet::isSubsetOf));
            for (final FiniteSet<Integer> a : subsets) {
                for (final FiniteSet<Integer> b : subsets) {
                    assertEquals(Optional.of(a.union(b)), order.leastUpperBound(FiniteSet.of(List.of(a, b))));
                    assertEquals(Optional.of(a.intersection(b)), order.greatestLowerBound(FiniteSet.of(List.of(a, b))));
                }
            }
        }
    }

    @Nested
    class DiagramAndLine {

        @Test
        void coveringRelationLeavesOutWhatFollows() {
            assertEquals("{(6, 12), (4, 12), (3, 6), (2, 6), (2, 4), (1, 3), (1, 2)}",
                    DIVISORS.coveringRelation().toString());
        }

        @Test
        void theOrderComesBackFromItsCoveringRelation() {
            for (final PartialOrder<Integer> order : List.of(DIVISORS, DIVIDES, atMost(9))) {
                assertEquals(order.relation(), order.coveringRelation().transitiveClosure().reflexiveClosure());
            }
        }

        @Test
        void sortedPutsEveryElementAfterThoseBelowIt() {
            assertEquals(List.of(1, 3, 2, 4, 6, 12), DIVISORS.sorted());
            final List<Integer> line = DIVIDES.sorted();
            assertEquals(DIVIDES.set(), FiniteSet.of(line));
            DIVIDES.coveringRelation().pairs().forEach(pair ->
                    assertTrue(line.indexOf(pair.first()) < line.indexOf(pair.second())));
        }

        @Test
        void tasksInAnOrderToDoThem() {
            final FiniteSet<String> tasks = FiniteSet.of("shoes", "socks", "shirt", "tie");
            final FiniteRelation<String, String> before = FiniteRelation.of(tasks, tasks,
                    new OrderedPair<>("socks", "shoes"), new OrderedPair<>("shirt", "tie"));
            assertEquals(List.of("socks", "shirt", "shoes", "tie"),
                    PartialOrder.of(before.transitiveClosure().reflexiveClosure()).sorted());
        }
    }

    @Nested
    class EqualityAndText {

        @Test
        void equalityComparesTheRelations() {
            final PartialOrder<Integer> same = divides(FiniteSet.of(1, 2, 3, 4, 6, 12));
            assertEquals(DIVISORS, same);
            assertEquals(DIVISORS.hashCode(), same.hashCode());
            assertNotEquals(DIVISORS, DIVIDES);
            assertNotEquals(DIVISORS, (Object) DIVISORS.relation());
        }

        @Test
        void textListsThePairs() {
            assertEquals("{(1, 1), (1, 2), (2, 2)}", atMost(2).toString());
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeOrders {

        @Test
        void aTotalOrderWithAMillionPairs() {
            final PartialOrder<Integer> order = atMost(1_500);
            assertEquals(1_499, order.coveringRelation().cardinality());
            assertEquals(1_500, order.sorted().get(1_499));
            assertEquals(Optional.of(1), order.least());
            assertEquals(Optional.of(1_500), order.leastUpperBound(order.set()));
        }

        @Test
        void divisibilityUpToTwoThousand() {
            final PartialOrder<Integer> order = divides(range(2_000));
            assertEquals(1_000, order.maximalElements().cardinality());
            assertEquals(Optional.of(1_800), order.leastUpperBound(FiniteSet.of(8, 9, 25)));
            // b covers a when b/a is a prime number
            assertTrue(order.coveringRelation().relates(6, 42));
            assertFalse(order.coveringRelation().relates(6, 36));
        }
    }
}
