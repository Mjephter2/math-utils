package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the closures of a relation on one set. */
class RelationClosuresTests {

    private static final FiniteSet<Integer> THREE = FiniteSet.of(1, 2, 3);

    /** The set {0, 1, ..., n - 1}. */
    private static FiniteSet<Integer> range(final int n) {
        return FiniteSet.of(IntStream.range(0, n).boxed().toList());
    }

    /** The relation on {1, 2, 3} with these pairs, each written as two digits. */
    private static FiniteRelation<Integer, Integer> relation(final int... pairs) {
        return FiniteRelation.of(THREE, THREE, FiniteSet.of(
                IntStream.of(pairs).mapToObj(digits -> new OrderedPair<>(digits / 10, digits % 10)).toList()));
    }

    /** The relation on {0, 1, ..., n - 1} that relates each number to its value. */
    private static FiniteRelation<Integer, Integer> steps(final int size, final UnaryOperator<Integer> step) {
        final FiniteSet<Integer> set = range(size);
        return FiniteRelation.of(set, set, FiniteSet.of(
                set.stream().map(i -> new OrderedPair<>(i, step.apply(i))).toList()));
    }

    @Test
    void reflexiveClosureAddsEveryElementToItself() {
        assertEquals(relation(11, 22, 33, 12), relation(11, 12).reflexiveClosure());
    }

    @Test
    void symmetricClosureTurnsPairsAround() {
        assertEquals(relation(12, 21, 33), relation(12, 33).symmetricClosure());
    }

    @Test
    void transitiveClosureFollowsPairs() {
        assertEquals(relation(12, 23, 13), relation(12, 23).transitiveClosure());
        assertEquals(relation(11, 12, 21, 22), relation(12, 21).transitiveClosure());
        assertEquals(relation(11, 23), relation(11, 23).transitiveClosure());
        assertTrue(relation().transitiveClosure().isEmpty());
    }

    @Test
    void transitiveClosureListsElementsInTheOrderOfTheSet() {
        assertEquals("{(1, 1), (1, 2), (1, 3), (2, 1), (2, 2), (2, 3), (3, 1), (3, 2), (3, 3)}",
                relation(13, 32, 21).transitiveClosure().toString());
    }

    @Test
    void aDescendantIsAChildOfAChild() {
        final FiniteSet<String> people = FiniteSet.of("Ann", "Bob", "Cid", "Dee");
        final FiniteRelation<String, String> childOf = FiniteRelation.of(people, people,
                new OrderedPair<>("Dee", "Cid"), new OrderedPair<>("Cid", "Bob"), new OrderedPair<>("Bob", "Ann"));
        assertEquals(FiniteSet.of("Ann", "Bob", "Cid"), childOf.transitiveClosure().imageOf("Dee"));
    }

    @Test
    void equivalenceClosureJoinsConnectedElements() {
        assertEquals(relation(11, 22, 33, 13, 31), relation(13).equivalenceClosure());
        assertEquals(relation(11, 12, 13, 21, 22, 23, 31, 32, 33), relation(12, 32).equivalenceClosure());
        assertEquals(FiniteRelation.identity(THREE), relation().equivalenceClosure());
    }

    @Test
    void needARelationOnOneSet() {
        final FiniteRelation<Integer, Integer> other = FiniteRelation.where(THREE, range(9), (a, b) -> a < b);
        assertThrows(IllegalStateException.class, other::reflexiveClosure);
        assertThrows(IllegalStateException.class, other::symmetricClosure);
        assertThrows(IllegalStateException.class, other::transitiveClosure);
        assertThrows(IllegalStateException.class, other::equivalenceClosure);
    }

    /**
     * For all 512 relations on three elements, a closure is the intersection of every relation that
     * has the property and holds the relation.
     */
    @Test
    void closuresAreTheSmallestWithTheirProperty() {
        final List<FiniteRelation<Integer, Integer>> all = THREE.cartesianProduct(THREE).subsets()
                .map(pairs -> FiniteRelation.of(THREE, THREE, pairs)).toList();
        checkSmallest(all, FiniteRelation::reflexiveClosure, FiniteRelation::isReflexive);
        checkSmallest(all, FiniteRelation::symmetricClosure, FiniteRelation::isSymmetric);
        checkSmallest(all, FiniteRelation::transitiveClosure, FiniteRelation::isTransitive);
        checkSmallest(all, FiniteRelation::equivalenceClosure, FiniteRelation::isEquivalence);
    }

    private static void checkSmallest(final List<FiniteRelation<Integer, Integer>> all,
                                      final UnaryOperator<FiniteRelation<Integer, Integer>> closure,
                                      final Predicate<FiniteRelation<Integer, Integer>> property) {
        final List<FiniteRelation<Integer, Integer>> having = all.stream().filter(property).toList();
        for (final FiniteRelation<Integer, Integer> relation : all) {
            final FiniteRelation<Integer, Integer> smallest = having.stream().filter(relation::isSubsetOf)
                    .reduce(FiniteRelation::intersection).orElseThrow();
            assertEquals(smallest, closure.apply(relation), relation::toString);
        }
    }

    /** Compares random relations on 40 elements with adding R, R², R³ and so on until nothing changes. */
    @Test
    void transitiveClosureIsTheUnionOfAllPowers() {
        final Random random = new Random(11);
        final FiniteSet<Integer> set = range(40);
        for (int i = 0; i < 200; i++) {
            final double density = 0.005 + 0.0005 * i;
            final FiniteRelation<Integer, Integer> relation =
                    FiniteRelation.on(set, (a, b) -> random.nextDouble() < density);
            FiniteRelation<Integer, Integer> powers = relation;
            FiniteRelation<Integer, Integer> more = powers.union(powers.andThen(relation));
            while (!more.equals(powers)) {
                powers = more;
                more = powers.union(powers.andThen(relation));
            }
            assertEquals(powers, relation.transitiveClosure());
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeRelations {

        @Test
        void aChainGivesAMillionPairs() {
            final int size = 1_500;
            assertEquals(FiniteRelation.on(range(size), (a, b) -> a < b || a == size - 1 && b == size - 1),
                    steps(size, i -> Math.min(i + 1, size - 1)).transitiveClosure());
        }

        @Test
        void aRelationThatIsTransitiveAlready() {
            final FiniteRelation<Integer, Integer> less = FiniteRelation.on(range(1_500), (a, b) -> a < b);
            assertEquals(less, less.transitiveClosure());
        }

        @Test
        void aCircleOfAHundredThousandElements() {
            final long size = 100_000;
            final FiniteRelation<Integer, Integer> closure =
                    steps((int) size, i -> (int) ((i + 1) % size)).transitiveClosure();
            assertEquals(size * size, closure.cardinality());
        }

        @Test
        void aHundredThousandElementsJoinedInTens() {
            final FiniteRelation<Integer, Integer> closure =
                    steps(100_000, i -> i % 10 == 9 ? i : i + 1).equivalenceClosure();
            assertEquals(1_000_000, closure.cardinality());
            assertEquals(range(10), closure.imageOf(4));
        }
    }
}
