package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquivalenceRelationTests {

    private static final FiniteSet<Integer> SEVEN = range(7);
    private static final EquivalenceRelation<Integer> SAME_REMAINDER = EquivalenceRelation.by(SEVEN, x -> x % 3);

    /** The set {1, 2, ..., n}. */
    private static FiniteSet<Integer> range(final int n) {
        return FiniteSet.of(IntStream.rangeClosed(1, n).boxed().toList());
    }

    @Test
    void byAPropertyPutsEqualValuesTogether() {
        assertEquals(FiniteSet.of(FiniteSet.of(1, 4, 7), FiniteSet.of(2, 5), FiniteSet.of(3, 6)),
                SAME_REMAINDER.classes());
        assertEquals(SEVEN, SAME_REMAINDER.set());
    }

    @Test
    void ofARelation() {
        assertEquals(SAME_REMAINDER, EquivalenceRelation.of(FiniteRelation.on(SEVEN, (a, b) -> (a - b) % 3 == 0)));
    }

    @Test
    void ofTheClosureOfAnyRelation() {
        final FiniteSet<Integer> set = range(5);
        final FiniteRelation<Integer, Integer> links =
                FiniteRelation.of(set, set, new OrderedPair<>(4, 1), new OrderedPair<>(5, 4));
        assertEquals("{{1, 4, 5}, {2}, {3}}", EquivalenceRelation.of(links.equivalenceClosure()).toString());
    }

    @Test
    void ofARelationThatIsNoEquivalenceThrows() {
        assertEquals("Not an equivalence: it must be on one set, reflexive, symmetric and transitive",
                assertThrows(IllegalArgumentException.class,
                        () -> EquivalenceRelation.of(FiniteRelation.on(SEVEN, (a, b) -> a <= b))).getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> EquivalenceRelation.of(FiniteRelation.where(SEVEN, range(3), (a, b) -> true)));
    }

    @Test
    void ofAPartition() {
        final EquivalenceRelation<Integer> equivalence =
                EquivalenceRelation.ofPartition(FiniteSet.of(FiniteSet.of(4, 1, 7), FiniteSet.of(5, 2), FiniteSet.of(6, 3)));
        assertEquals(SAME_REMAINDER, equivalence);
        assertEquals(SEVEN, equivalence.set());
    }

    @Test
    void ofSetsThatAreNoPartitionThrows() {
        assertEquals("Not a partition: 2 is in both {1, 2} and {2, 3}", assertThrows(IllegalArgumentException.class,
                () -> EquivalenceRelation.ofPartition(FiniteSet.of(FiniteSet.of(1, 2), FiniteSet.of(2, 3)))).getMessage());
        assertEquals("A partition has no empty part", assertThrows(IllegalArgumentException.class,
                () -> EquivalenceRelation.ofPartition(FiniteSet.of(FiniteSet.of(1), FiniteSet.empty()))).getMessage());
    }

    @Test
    void theClassOfAnElement() {
        assertEquals(FiniteSet.of(2, 5), SAME_REMAINDER.classOf(5));
        assertEquals("9 is not in the set",
                assertThrows(IllegalArgumentException.class, () -> SAME_REMAINDER.classOf(9)).getMessage());
    }

    @Test
    void equivalentElementsShareAClass() {
        assertTrue(SAME_REMAINDER.areEquivalent(1, 7));
        assertTrue(SAME_REMAINDER.areEquivalent(3, 3));
        assertFalse(SAME_REMAINDER.areEquivalent(1, 2));
        assertFalse(SAME_REMAINDER.areEquivalent(1, 10));
        assertThrows(IllegalArgumentException.class, () -> SAME_REMAINDER.areEquivalent(10, 1));
    }

    @Test
    void relationHoldsEveryEquivalentPair() {
        assertEquals(FiniteRelation.on(SEVEN, (a, b) -> a % 3 == b % 3), SAME_REMAINDER.relation());
    }

    @Test
    void theEmptySetHasNoClasses() {
        final EquivalenceRelation<Integer> none = EquivalenceRelation.ofPartition(FiniteSet.empty());
        assertTrue(none.classes().isEmpty());
        assertTrue(none.relation().isEmpty());
        assertEquals("∅", none.toString());
        assertEquals(none, EquivalenceRelation.by(FiniteSet.<Integer>empty(), x -> x));
    }

    @Test
    void classesComeInTheOrderOfTheSet() {
        assertEquals("{{1, 4, 7}, {2, 5}, {3, 6}}", SAME_REMAINDER.toString());
    }

    @Test
    void equalityComparesTheClasses() {
        final EquivalenceRelation<Integer> reversed = EquivalenceRelation.by(FiniteSet.of(7, 6, 5, 4, 3, 2, 1), x -> x % 3);
        assertEquals(SAME_REMAINDER, reversed);
        assertEquals(SAME_REMAINDER.hashCode(), reversed.hashCode());
        assertNotEquals(SAME_REMAINDER, EquivalenceRelation.by(SEVEN, x -> x % 2));
        assertNotEquals(SAME_REMAINDER, EquivalenceRelation.by(range(6), x -> x % 3));
        assertNotEquals(SAME_REMAINDER, (Object) SAME_REMAINDER.classes());
    }

    /** Every one of the 15 equivalences on four elements comes back from its classes, and all are different. */
    @Test
    void equivalencesAndPartitionsMatch() {
        final FiniteSet<Integer> set = range(4);
        final List<FiniteSet<FiniteSet<Integer>>> partitions = new ArrayList<>();
        set.cartesianProduct(set).filter(pair -> pair.first() < pair.second()).subsets().forEach(pairs -> {
            final EquivalenceRelation<Integer> equivalence =
                    EquivalenceRelation.of(FiniteRelation.of(set, set, pairs).equivalenceClosure());
            assertEquals(equivalence, EquivalenceRelation.ofPartition(equivalence.classes()));
            partitions.add(equivalence.classes());
        });
        assertEquals(15, FiniteSet.of(partitions).cardinality());
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeSets {

        @Test
        void aMillionElementsInAThousandClasses() {
            final EquivalenceRelation<Integer> equivalence = EquivalenceRelation.by(range(1_000_000), x -> x % 1_000);
            assertEquals(1_000, equivalence.classes().cardinality());
            assertEquals(1_000, equivalence.classOf(5).cardinality());
            assertEquals(1_000_000_000L, equivalence.relation().cardinality());
            assertEquals(equivalence, EquivalenceRelation.ofPartition(equivalence.classes()));
        }

        @Test
        void aRelationWithAMillionPairs() {
            final FiniteRelation<Integer, Integer> same = FiniteRelation.on(range(1_500), (a, b) -> a % 2 == b % 2);
            assertEquals(2, EquivalenceRelation.of(same).classes().cardinality());
        }
    }
}
