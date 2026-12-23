package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the properties of a relation on one set, such as reflexive and transitive. */
class RelationPropertiesTests {

    private static final FiniteSet<Integer> THREE = FiniteSet.of(1, 2, 3);
    private static final FiniteSet<Integer> TWELVE = range(12);

    /** The set {1, 2, ..., n}. */
    private static FiniteSet<Integer> range(final int n) {
        return FiniteSet.of(IntStream.rangeClosed(1, n).boxed().toList());
    }

    /** The relation on {1, 2, 3} with these pairs, each written as two digits. */
    private static FiniteRelation<Integer, Integer> relation(final int... pairs) {
        return FiniteRelation.of(THREE, THREE, FiniteSet.of(
                IntStream.of(pairs).mapToObj(digits -> new OrderedPair<>(digits / 10, digits % 10)).toList()));
    }

    @Nested
    class Building {

        @Test
        void onRelatesTheElementsOfOneSet() {
            final FiniteRelation<Integer, Integer> less = FiniteRelation.on(THREE, (a, b) -> a < b);
            assertEquals(relation(12, 13, 23), less);
            assertTrue(less.isOnOneSet());
        }

        @Test
        void identityRelatesEachElementToItself() {
            assertEquals(relation(11, 22, 33), FiniteRelation.identity(THREE));
            assertTrue(FiniteRelation.identity(FiniteSet.empty()).isEmpty());
        }

        @Test
        void identityHoldsForElementsThatAreSets() {
            final FiniteSet<FiniteSet<Integer>> sets = FiniteSet.of(FiniteSet.of(1), FiniteSet.of(1, 2));
            assertEquals(2, FiniteRelation.identity(sets).cardinality());
            assertTrue(FiniteRelation.identity(sets).relates(FiniteSet.of(1, 2), FiniteSet.of(2, 1)));
        }
    }

    @Nested
    class Properties {

        @Test
        void reflexiveNeedsEveryElement() {
            assertTrue(relation(11, 22, 33, 12).isReflexive());
            assertFalse(relation(11, 22).isReflexive());
        }

        @Test
        void irreflexiveAllowsNoElement() {
            assertTrue(relation(12, 21).isIrreflexive());
            assertFalse(relation(11, 12).isIrreflexive());
        }

        @Test
        void symmetricGoesBothWays() {
            assertTrue(relation(12, 21, 33).isSymmetric());
            assertFalse(relation(12, 21, 13).isSymmetric());
        }

        @Test
        void antisymmetricNeverGoesBothWaysBetweenTwoElements() {
            assertTrue(relation(11, 12, 23).isAntisymmetric());
            assertFalse(relation(12, 21).isAntisymmetric());
        }

        @Test
        void asymmetricNeverGoesBothWaysAtAll() {
            assertTrue(relation(12, 23).isAsymmetric());
            assertFalse(relation(11, 12).isAsymmetric());
            assertFalse(relation(12, 21).isAsymmetric());
        }

        @Test
        void transitiveCarriesOn() {
            assertTrue(relation(12, 23, 13).isTransitive());
            assertTrue(relation(12, 13).isTransitive());
            assertFalse(relation(12, 23).isTransitive());
            assertFalse(relation(12, 21, 11).isTransitive());
        }

        @Test
        void connectedRelatesAnyTwoElements() {
            assertTrue(relation(12, 23, 31).isConnected());
            assertTrue(relation(11, 12, 21, 23, 31).isConnected());
            assertFalse(relation(11, 12, 21, 23).isConnected());
        }

        @Test
        void theEmptyRelation() {
            final FiniteRelation<Integer, Integer> none = relation();
            assertFalse(none.isReflexive());
            assertTrue(none.isIrreflexive());
            assertTrue(none.isSymmetric());
            assertTrue(none.isAntisymmetric());
            assertTrue(none.isAsymmetric());
            assertTrue(none.isTransitive());
            assertFalse(none.isConnected());
        }

        @Test
        void onTheEmptySetEveryPropertyHolds() {
            final FiniteRelation<Integer, Integer> none = FiniteRelation.identity(FiniteSet.empty());
            assertTrue(none.isEquivalence());
            assertTrue(none.isTotalOrder());
            assertTrue(none.isStrictPartialOrder());
        }

        @Test
        void needARelationOnOneSet() {
            final FiniteRelation<Integer, Integer> other = FiniteRelation.where(THREE, TWELVE, (a, b) -> a < b);
            assertFalse(other.isOnOneSet());
            final List<Predicate<FiniteRelation<Integer, Integer>>> properties = List.of(FiniteRelation::isReflexive,
                    FiniteRelation::isIrreflexive, FiniteRelation::isSymmetric, FiniteRelation::isAntisymmetric,
                    FiniteRelation::isAsymmetric, FiniteRelation::isTransitive, FiniteRelation::isConnected,
                    FiniteRelation::isEquivalence, FiniteRelation::isPartialOrder,
                    FiniteRelation::isStrictPartialOrder, FiniteRelation::isTotalOrder);
            for (final Predicate<FiniteRelation<Integer, Integer>> property : properties) {
                assertThrows(IllegalStateException.class, () -> property.test(other));
            }
            assertEquals("Only a relation on one set has this property, and this one goes from {1, 2, 3} to {1}",
                    assertThrows(IllegalStateException.class,
                            () -> FiniteRelation.of(THREE, FiniteSet.of(1)).isReflexive()).getMessage());
        }
    }

    @Nested
    class Kinds {

        @Test
        void theSameRemainderIsAnEquivalence() {
            final FiniteRelation<Integer, Integer> same = FiniteRelation.on(TWELVE, (a, b) -> a % 3 == b % 3);
            assertTrue(same.isEquivalence());
            assertFalse(same.isPartialOrder());
            assertFalse(FiniteRelation.on(TWELVE, (a, b) -> Math.abs(a - b) <= 1).isEquivalence());
            assertFalse(FiniteRelation.on(TWELVE, (a, b) -> a <= b).isEquivalence());
            assertFalse(relation(11, 22).isEquivalence());
        }

        @Test
        void dividesIsAPartialOrderButNotTotal() {
            final FiniteRelation<Integer, Integer> divides = FiniteRelation.on(TWELVE, (a, b) -> b % a == 0);
            assertTrue(divides.isPartialOrder());
            assertFalse(divides.isTotalOrder());
            assertFalse(divides.isStrictPartialOrder());
        }

        @Test
        void atMostIsATotalOrder() {
            assertTrue(FiniteRelation.on(TWELVE, (a, b) -> a <= b).isTotalOrder());
        }

        @Test
        void lessThanIsAStrictPartialOrder() {
            final FiniteRelation<Integer, Integer> less = FiniteRelation.on(TWELVE, (a, b) -> a < b);
            assertTrue(less.isStrictPartialOrder());
            assertFalse(less.isPartialOrder());
            assertFalse(less.isTotalOrder());
            assertFalse(relation(12, 23).isStrictPartialOrder());
        }

        @Test
        void aPartialOrderCannotGoBothWaysOrStop() {
            assertFalse(relation(11, 22, 33, 12, 21).isPartialOrder());
            assertFalse(relation(11, 22, 33, 12, 23).isPartialOrder());
        }

        /**
         * Counts the relations of each kind among all 512 on three elements: 5 equivalences,
         * 19 partial orders of each sort, 6 total orders, 171 transitive ones, 64 reflexive and
         * symmetric ones each, and 216 antisymmetric ones.
         */
        @Test
        void countingEveryKindOnThreeElements() {
            assertEquals(5, count(FiniteRelation::isEquivalence));
            assertEquals(19, count(FiniteRelation::isPartialOrder));
            assertEquals(19, count(FiniteRelation::isStrictPartialOrder));
            assertEquals(6, count(FiniteRelation::isTotalOrder));
            assertEquals(171, count(FiniteRelation::isTransitive));
            assertEquals(64, count(FiniteRelation::isReflexive));
            assertEquals(64, count(FiniteRelation::isIrreflexive));
            assertEquals(64, count(FiniteRelation::isSymmetric));
            assertEquals(216, count(FiniteRelation::isAntisymmetric));
            assertEquals(27, count(FiniteRelation::isAsymmetric));
            assertEquals(216, count(FiniteRelation::isConnected));
        }

        private long count(final Predicate<FiniteRelation<Integer, Integer>> kind) {
            return THREE.cartesianProduct(THREE).subsets()
                    .map(pairs -> FiniteRelation.of(THREE, THREE, pairs)).filter(kind).count();
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeRelations {

        private final FiniteSet<Integer> set = range(1_500);

        @Test
        void aTotalOrderWithAMillionPairs() {
            final FiniteRelation<Integer, Integer> atMost = FiniteRelation.on(set, (a, b) -> a <= b);
            assertEquals(1_125_750, atMost.cardinality());
            assertTrue(atMost.isTotalOrder());
        }

        @Test
        void anEquivalenceWithAMillionPairs() {
            assertTrue(FiniteRelation.on(set, (a, b) -> a % 2 == b % 2).isEquivalence());
            assertTrue(FiniteRelation.on(set, (a, b) -> true).isEquivalence());
        }

        @Test
        void aSparseRelationOnAHundredThousandElements() {
            final FiniteRelation<Integer, Integer> identity = FiniteRelation.identity(range(100_000));
            assertTrue(identity.isEquivalence());
            assertTrue(identity.isPartialOrder());
            assertFalse(identity.isConnected());
        }
    }
}
