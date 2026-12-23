package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FiniteRelationTests {

    private static final FiniteSet<Integer> NUMBERS = FiniteSet.of(1, 2, 3);
    private static final FiniteSet<String> LETTERS = FiniteSet.of("a", "b", "c", "d");

    /** 1 is related to a and b, 3 to b; 2, c and d are in no pair. */
    private static final FiniteRelation<Integer, String> R =
            FiniteRelation.of(NUMBERS, LETTERS, pair(3, "b"), pair(1, "a"), pair(1, "b"));
    private static final FiniteRelation<Integer, String> S =
            FiniteRelation.of(NUMBERS, LETTERS, pair(1, "b"), pair(2, "d"));
    private static final FiniteRelation<Integer, String> NONE = FiniteRelation.of(NUMBERS, LETTERS);

    private static <A, B> OrderedPair<A, B> pair(final A first, final B second) {
        return new OrderedPair<>(first, second);
    }

    /** The set {0, 1, ..., n - 1}. */
    private static FiniteSet<Integer> range(final int n) {
        return FiniteSet.of(IntStream.range(0, n).boxed().toList());
    }

    private static <T> List<T> listOf(final FiniteSet<T> set) {
        return new ArrayList<>(set.toSet());
    }

    @Nested
    class Building {

        @Test
        void keepsItsSetsAndPairs() {
            assertEquals(NUMBERS, R.source());
            assertEquals(LETTERS, R.target());
            assertEquals(FiniteSet.of(pair(1, "a"), pair(1, "b"), pair(3, "b")), R.pairs());
            assertEquals(3, R.cardinality());
            assertFalse(R.isEmpty());
        }

        @Test
        void pairsFollowTheOrderOfTheSource() {
            assertEquals(List.of(pair(1, "a"), pair(1, "b"), pair(3, "b")), listOf(R.pairs()));
        }

        @Test
        void repeatedPairsCountOnce() {
            assertEquals(1, FiniteRelation.of(NUMBERS, LETTERS, pair(1, "a"), pair(1, "a")).cardinality());
        }

        @Test
        void noPairsGiveTheEmptyRelation() {
            assertTrue(NONE.isEmpty());
            assertEquals(0, NONE.cardinality());
            assertEquals(FiniteSet.empty(), NONE.pairs());
        }

        @Test
        void aSetOfPairsGivesTheSameRelation() {
            assertEquals(R, FiniteRelation.of(NUMBERS, LETTERS, R.pairs()));
            assertEquals(NUMBERS.cartesianProduct(LETTERS),
                    FiniteRelation.of(NUMBERS, LETTERS, NUMBERS.cartesianProduct(LETTERS)).pairs());
        }

        @Test
        void aConditionPicksThePairs() {
            final FiniteRelation<Integer, Integer> less =
                    FiniteRelation.where(NUMBERS, FiniteSet.of(2, 3), (a, b) -> a < b);
            assertEquals(FiniteSet.of(pair(1, 2), pair(1, 3), pair(2, 3)), less.pairs());
            assertTrue(FiniteRelation.where(NUMBERS, LETTERS, (a, b) -> false).isEmpty());
        }

        @Test
        void emptySetsHaveOnlyTheEmptyRelation() {
            assertTrue(FiniteRelation.where(FiniteSet.empty(), LETTERS, (a, b) -> true).isEmpty());
            assertTrue(FiniteRelation.where(NUMBERS, FiniteSet.empty(), (a, b) -> true).isEmpty());
        }

        @Test
        void valuesOutsideTheSetsThrow() {
            assertEquals("4 in the pair (4, a) is not in {1, 2, 3}", assertThrows(IllegalArgumentException.class,
                    () -> FiniteRelation.of(NUMBERS, LETTERS, pair(4, "a"))).getMessage());
            assertEquals("z in the pair (1, z) is not in {a, b, c, d}", assertThrows(IllegalArgumentException.class,
                    () -> FiniteRelation.of(NUMBERS, LETTERS, FiniteSet.of(pair(1, "z")))).getMessage());
        }

        @Test
        void aNullPairThrows() {
            assertThrows(IllegalArgumentException.class,
                    () -> FiniteRelation.of(NUMBERS, LETTERS, pair(1, "a"), null));
        }
    }

    @Nested
    class Reading {

        @Test
        void relatesTellsWhetherAPairIsIn() {
            assertTrue(R.relates(1, "a"));
            assertFalse(R.relates(1, "c"));
            assertFalse(R.relates(2, "a"));
            assertFalse(R.relates(9, "a"));
            assertFalse(R.relates(1, "z"));
            assertFalse(R.relates(null, "a"));
            assertFalse(R.relates(1, null));
        }

        @Test
        void containsTakesAPair() {
            assertTrue(R.contains(pair(3, "b")));
            assertFalse(R.contains(pair(3, "a")));
            assertFalse(R.contains(null));
        }

        @Test
        void domainAndRangeLeaveOutUnrelatedElements() {
            assertEquals(FiniteSet.of(1, 3), R.domain());
            assertEquals(FiniteSet.of("a", "b"), R.range());
            assertEquals(FiniteSet.empty(), NONE.domain());
            assertEquals(FiniteSet.empty(), NONE.range());
        }

        @Test
        void rangeFollowsTheOrderOfTheTarget() {
            assertEquals(List.of("a", "d"),
                    listOf(FiniteRelation.of(NUMBERS, LETTERS, pair(1, "d"), pair(2, "a")).range()));
        }

        @Test
        void imageOfOneElement() {
            assertEquals(FiniteSet.of("a", "b"), R.imageOf(1));
            assertEquals(FiniteSet.empty(), R.imageOf(2));
            assertEquals(FiniteSet.empty(), R.imageOf(9));
        }

        @Test
        void imageAndPreimageOfASet() {
            assertEquals(FiniteSet.of("b"), R.image(FiniteSet.of(2, 3, 9)));
            assertEquals(FiniteSet.empty(), R.image(FiniteSet.empty()));
            assertEquals(FiniteSet.of(1, 3), R.preimage(FiniteSet.of("b", "z")));
            assertEquals(FiniteSet.of(1), R.preimage(FiniteSet.of("a")));
            assertEquals(FiniteSet.empty(), R.preimage(FiniteSet.of("c")));
        }
    }

    @Nested
    class NewRelations {

        @Test
        void inverseTurnsEveryPairAround() {
            final FiniteRelation<String, Integer> inverse = R.inverse();
            assertEquals(LETTERS, inverse.source());
            assertEquals(NUMBERS, inverse.target());
            assertEquals(FiniteSet.of(pair("a", 1), pair("b", 1), pair("b", 3)), inverse.pairs());
            assertEquals(R, inverse.inverse());
            assertTrue(NONE.inverse().isEmpty());
        }

        @Test
        void andThenFollowsBothRelations() {
            final FiniteSet<Boolean> booleans = FiniteSet.of(true, false);
            final FiniteRelation<String, Boolean> next =
                    FiniteRelation.of(LETTERS, booleans, pair("a", true), pair("d", false));
            final FiniteRelation<Integer, Boolean> composition = R.andThen(next);
            assertEquals(FiniteRelation.of(NUMBERS, booleans, pair(1, true)), composition);
            assertTrue(NONE.andThen(next).isEmpty());
            assertTrue(R.andThen(FiniteRelation.of(LETTERS, booleans)).isEmpty());
        }

        @Test
        void aChildOfAChildIsAGrandchild() {
            final FiniteSet<String> people = FiniteSet.of("Ann", "Bob", "Cid", "Dee");
            final FiniteRelation<String, String> childOf = FiniteRelation.of(people, people,
                    pair("Dee", "Cid"), pair("Cid", "Ann"), pair("Cid", "Bob"));
            assertEquals(FiniteSet.of(pair("Dee", "Ann"), pair("Dee", "Bob")), childOf.andThen(childOf).pairs());
        }

        @Test
        void andThenNeedsTheSecondRelationToStartAtTheTarget() {
            assertEquals("The second relation must start at the set {a, b, c, d}, not at {a}",
                    assertThrows(IllegalArgumentException.class, () -> R.andThen(
                            FiniteRelation.where(FiniteSet.of("a"), NUMBERS, (a, b) -> true))).getMessage());
        }

        /** Relations with few and with many pairs, checked against the definition for every pair. */
        @Test
        void andThenMatchesItsDefinition() {
            final Random random = new Random(7);
            final FiniteSet<Integer> a = range(20);
            final FiniteSet<Integer> b = range(90);
            final FiniteSet<Integer> c = range(200);
            for (final double density : new double[]{0.001, 0.005, 0.02, 0.1, 0.6}) {
                final FiniteRelation<Integer, Integer> first =
                        FiniteRelation.where(a, b, (x, y) -> random.nextDouble() < 0.1);
                final FiniteRelation<Integer, Integer> second =
                        FiniteRelation.where(b, c, (x, y) -> random.nextDouble() < density);
                assertEquals(FiniteRelation.where(a, c, (x, z) -> b.stream()
                        .anyMatch(y -> first.relates(x, y) && second.relates(y, z))), first.andThen(second));
            }
        }

        @Test
        void restrictToKeepsThePairsOfAPartOfTheSource() {
            assertEquals(FiniteRelation.of(FiniteSet.of(2, 3), LETTERS, pair(3, "b")),
                    R.restrictTo(FiniteSet.of(2, 3)));
            assertEquals(R, R.restrictTo(NUMBERS));
            assertEquals("{3, 4} is not a subset of the source {1, 2, 3}", assertThrows(IllegalArgumentException.class,
                    () -> R.restrictTo(FiniteSet.of(3, 4))).getMessage());
        }

        @Test
        void complementHoldsEveryOtherPair() {
            assertEquals(NUMBERS.cartesianProduct(LETTERS).difference(R.pairs()), R.complement().pairs());
            assertEquals(R, R.complement().complement());
            assertEquals(12, NONE.complement().cardinality());
        }
    }

    @Nested
    class SetOperations {

        private final FiniteRelation<Integer, String> both = FiniteRelation.of(NUMBERS, LETTERS, pair(1, "b"));

        @Test
        void combineThePairs() {
            assertEquals(R.pairs().union(S.pairs()), R.union(S).pairs());
            assertEquals(both, R.intersection(S));
            assertEquals(R.pairs().difference(S.pairs()), R.difference(S).pairs());
            assertEquals(R.pairs().symmetricDifference(S.pairs()), R.symmetricDifference(S).pairs());
        }

        @Test
        void complementInALargerRelation() {
            assertEquals(S.difference(both), both.complementIn(S));
            assertThrows(IllegalArgumentException.class, () -> R.complementIn(S));
        }

        @Test
        void compareThePairs() {
            assertTrue(both.isSubsetOf(R));
            assertTrue(R.isSubsetOf(R));
            assertFalse(R.isSubsetOf(S));
            assertTrue(both.isProperSubsetOf(R));
            assertFalse(R.isProperSubsetOf(R));
            assertFalse(R.isProperSubsetOf(S));
            assertTrue(R.isSupersetOf(both));
            assertFalse(both.isSupersetOf(R));
            assertTrue(R.isProperSupersetOf(both));
            assertFalse(R.isProperSupersetOf(R));
            assertTrue(NONE.isSubsetOf(R));
        }

        @Test
        void disjointRelationsShareNoPair() {
            assertFalse(R.isDisjointFrom(S));
            assertTrue(R.difference(S).isDisjointFrom(S));
            assertTrue(NONE.isDisjointFrom(NONE));
        }

        @Test
        void needRelationsBetweenTheSameSets() {
            final FiniteRelation<Integer, String> otherSource = FiniteRelation.of(FiniteSet.of(1), LETTERS);
            final FiniteRelation<Integer, String> otherTarget = FiniteRelation.of(NUMBERS, FiniteSet.of("a"));
            assertEquals("The relations are between different sets: from {1, 2, 3} to {a, b, c, d}, and from {1} to {a, b, c, d}",
                    assertThrows(IllegalArgumentException.class, () -> R.union(otherSource)).getMessage());
            assertThrows(IllegalArgumentException.class, () -> R.intersection(otherTarget));
            assertThrows(IllegalArgumentException.class, () -> R.difference(otherTarget));
            assertThrows(IllegalArgumentException.class, () -> R.symmetricDifference(otherTarget));
            assertThrows(IllegalArgumentException.class, () -> R.isSubsetOf(otherTarget));
            assertThrows(IllegalArgumentException.class, () -> R.isDisjointFrom(otherTarget));
        }
    }

    @Nested
    class Functions {

        private final FiniteSet<Integer> four = FiniteSet.of(1, 2, 3, 4);

        /** The relation from {1, 2, 3} to {1, 2, 3, 4} with these pairs, each written as two digits. */
        private FiniteRelation<Integer, Integer> relation(final int... pairs) {
            return FiniteRelation.of(NUMBERS, four, FiniteSet.of(
                    IntStream.of(pairs).mapToObj(digits -> pair(digits / 10, digits % 10)).toList()));
        }

        @Test
        void aFunctionGivesEveryElementOneValue() {
            assertTrue(relation(11, 21, 34).isFunction());
            assertFalse(relation(11, 34).isFunction());
            assertFalse(relation(11, 12, 21, 34).isFunction());
        }

        @Test
        void aTotalRelationLeavesNoElementOut() {
            assertTrue(relation(11, 12, 21, 34).isTotal());
            assertFalse(relation(11, 12, 13).isTotal());
        }

        @Test
        void aPartialFunctionMayLeaveElementsOut() {
            assertTrue(relation(11, 34).isPartialFunction());
            assertTrue(relation().isPartialFunction());
            assertFalse(relation(11, 12).isPartialFunction());
        }

        @Test
        void anInjectiveRelationReachesNoElementTwice() {
            assertTrue(relation(11, 22, 34).isInjective());
            assertTrue(relation(11, 12, 33).isInjective());
            assertFalse(relation(11, 21, 34).isInjective());
        }

        @Test
        void aSurjectiveRelationReachesEveryElement() {
            assertTrue(relation(11, 12, 23, 34).isSurjective());
            assertFalse(relation(11, 22, 33).isSurjective());
        }

        @Test
        void aBijectionPairsUpTheElements() {
            final FiniteRelation<Integer, Integer> shift = FiniteRelation.where(NUMBERS, NUMBERS, (a, b) -> b == a % 3 + 1);
            assertTrue(shift.isBijection());
            assertTrue(shift.inverse().isFunction());
            assertFalse(relation(11, 22, 33).isBijection());
            assertFalse(relation(11, 12, 23, 34).isBijection());
            assertFalse(FiniteRelation.where(NUMBERS, FiniteSet.of(0, 1), (a, b) -> b == a % 2).isBijection());
        }

        @Test
        void theEmptyRelationFromTheEmptySet() {
            final FiniteRelation<Integer, Integer> none = FiniteRelation.of(FiniteSet.empty(), four);
            assertTrue(none.isFunction());
            assertTrue(none.isInjective());
            assertFalse(none.isSurjective());
            assertTrue(FiniteRelation.of(FiniteSet.empty(), FiniteSet.empty()).isBijection());
        }

        @Test
        void valueAtGivesTheOneValue() {
            assertEquals(4, relation(11, 12, 34).valueAt(3));
            assertEquals("1 is related to 2 elements, so it has no single value", assertThrows(
                    IllegalArgumentException.class, () -> relation(11, 12, 34).valueAt(1)).getMessage());
            assertEquals("2 is related to 0 elements, so it has no single value", assertThrows(
                    IllegalArgumentException.class, () -> relation(11, 12, 34).valueAt(2)).getMessage());
        }

        /** There are 4³ functions from 3 to 4 elements, 4·3·2 of them one-to-one, and 3! bijections of 3 elements. */
        @Test
        void countingTheFunctionsAmongAllRelations() {
            assertEquals(64, all(four).filter(FiniteRelation::isFunction).count());
            assertEquals(24, all(four).filter(FiniteRelation::isFunction).filter(FiniteRelation::isInjective).count());
            assertEquals(6, all(NUMBERS).filter(FiniteRelation::isBijection).count());
            assertEquals(6, all(NUMBERS).filter(FiniteRelation::isFunction).filter(FiniteRelation::isSurjective).count());
        }

        private Stream<FiniteRelation<Integer, Integer>> all(final FiniteSet<Integer> target) {
            return NUMBERS.cartesianProduct(target).subsets().map(pairs -> FiniteRelation.of(NUMBERS, target, pairs));
        }
    }

    @Nested
    class EqualityAndText {

        @Test
        void sameSetsAndPairsAreEqualInAnyOrder() {
            final FiniteRelation<Integer, String> same = FiniteRelation.of(FiniteSet.of(3, 2, 1),
                    FiniteSet.of("d", "c", "b", "a"), pair(1, "b"), pair(3, "b"), pair(1, "a"));
            assertEquals(R, same);
            assertEquals(R.hashCode(), same.hashCode());
        }

        @Test
        void otherSetsOrPairsAreNotEqual() {
            assertNotEquals(R, S);
            assertNotEquals(NONE, FiniteRelation.of(FiniteSet.of(1), LETTERS));
            assertNotEquals(NONE, FiniteRelation.of(NUMBERS, FiniteSet.of("a")));
            assertNotEquals(R, (Object) R.pairs());
        }

        @Test
        void textListsThePairs() {
            assertEquals("{(1, a), (1, b), (3, b)}", R.toString());
            assertEquals("∅", NONE.toString());
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeRelations {

        @Test
        void everyOperationOnAMillionPairs() {
            final FiniteSet<Integer> set = range(1_500);
            final FiniteRelation<Integer, Integer> less = FiniteRelation.where(set, set, (a, b) -> a < b);
            final FiniteRelation<Integer, Integer> more = less.inverse();
            assertEquals(1_124_250, less.cardinality());
            assertEquals(less.cardinality(), more.cardinality());
            assertTrue(less.isDisjointFrom(more));
            assertEquals(1_500, less.union(more).complement().cardinality());
            assertEquals(1_499, less.range().cardinality());
            assertEquals(1_499, less.preimage(FiniteSet.of(1_499)).cardinality());
        }

        @Test
        void composingRelationsWithAMillionPairs() {
            final FiniteSet<Integer> set = range(1_500);
            final FiniteRelation<Integer, Integer> less = FiniteRelation.where(set, set, (a, b) -> a < b);
            assertEquals(FiniteRelation.where(set, set, (a, b) -> a + 1 < b), less.andThen(less));
        }

        @Test
        void sparseRelationsOnAHundredThousandElements() {
            final int size = 100_000;
            final FiniteSet<Integer> set = range(size);
            final FiniteRelation<Integer, Integer> next = FiniteRelation.of(set, set,
                    FiniteSet.of(IntStream.range(0, size - 1).mapToObj(i -> pair(i, i + 1)).toList()));
            final FiniteRelation<Integer, Integer> afterNext = next.andThen(next);
            assertEquals(size - 2, afterNext.cardinality());
            assertTrue(afterNext.relates(5, 7));
            assertEquals(next, next.inverse().inverse());
        }

        @Test
        void aBijectionOfAHundredThousandElements() {
            final int size = 100_000;
            final FiniteSet<Integer> set = range(size);
            final FiniteRelation<Integer, Integer> reversed = FiniteRelation.of(set, set,
                    FiniteSet.of(IntStream.range(0, size).mapToObj(i -> pair(i, size - 1 - i)).toList()));
            assertTrue(reversed.isBijection());
            assertEquals(size - 1, reversed.valueAt(0));
        }

        @Test
        void aSetOfAMillionPairs() {
            final FiniteSet<Integer> set = range(1_000);
            final FiniteSet<OrderedPair<Integer, Integer>> pairs = set.cartesianProduct(set);
            assertEquals(pairs, FiniteRelation.of(set, set, pairs).pairs());
        }
    }
}
