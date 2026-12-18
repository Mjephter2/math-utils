package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FiniteSetTests {

    /**
     * The set {0, 1, ..., n - 1}.
     */
    private static FiniteSet<Integer> range(final int n) {
        final List<Integer> elements = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            elements.add(i);
        }
        return FiniteSet.of(elements);
    }

    private static List<Integer> elementsOf(final FiniteSet<Integer> set) {
        final List<Integer> list = new ArrayList<>();
        set.forEach(list::add);
        return list;
    }

    @Nested
    class Building {

        @Test
        void emptyHasNoElements() {
            assertTrue(FiniteSet.empty().isEmpty());
            assertEquals(0, FiniteSet.empty().cardinality());
            assertEquals(Set.of(), FiniteSet.empty().toSet());
        }

        @Test
        void noElementsGiveTheEmptySet() {
            assertSame(FiniteSet.empty(), FiniteSet.of());
            assertSame(FiniteSet.empty(), FiniteSet.of(List.of()));
        }

        @Test
        void elementsKeepTheOrderTheyWereFirstGiven() {
            assertEquals(List.of(3, 1, 2), elementsOf(FiniteSet.of(3, 1, 2)));
            assertEquals(List.of(3, 1, 2), elementsOf(FiniteSet.of(List.of(3, 1, 2))));
        }

        @Test
        void repeatedElementsAreKeptOnce() {
            final FiniteSet<Integer> set = FiniteSet.of(1, 2, 1, 3, 2);
            assertEquals(3, set.cardinality());
            assertEquals(List.of(1, 2, 3), elementsOf(set));
        }

        @Test
        void aCollectionOfASubtypeGivesASetOfTheSupertype() {
            final List<Integer> integers = List.of(1, 2);
            final FiniteSet<Number> numbers = FiniteSet.of(integers);
            assertEquals(2, numbers.cardinality());
            assertTrue(numbers.contains(1));
        }

        @Test
        void nullElementsThrow() {
            assertThrows(IllegalArgumentException.class, () -> FiniteSet.of(1, null, 2));
            assertThrows(IllegalArgumentException.class, () -> FiniteSet.of(Arrays.asList(1, null)));
        }

        @Test
        void aNullArrayOrCollectionThrows() {
            assertThrows(NullPointerException.class, () -> FiniteSet.of((Integer[]) null));
            assertThrows(NullPointerException.class, () -> FiniteSet.of((Collection<Integer>) null));
        }

        @Test
        void changingTheSourceCollectionDoesNotChangeTheSet() {
            final List<Integer> source = new ArrayList<>(List.of(1, 2));
            final FiniteSet<Integer> set = FiniteSet.of(source);
            source.add(3);
            assertEquals(FiniteSet.of(1, 2), set);
        }

        @Test
        void changingTheSourceArrayDoesNotChangeTheSet() {
            final Integer[] source = {1, 2};
            final FiniteSet<Integer> set = FiniteSet.of(source);
            source[0] = 5;
            assertEquals(FiniteSet.of(1, 2), set);
        }
    }

    @Nested
    class Membership {

        @Test
        void containsItsElements() {
            final FiniteSet<String> set = FiniteSet.of("a", "b");
            assertTrue(set.contains("a"));
            assertTrue(set.contains("b"));
            assertFalse(set.contains("c"));
        }

        @Test
        void neverContainsNull() {
            assertFalse(FiniteSet.of(1).contains(null));
            assertFalse(FiniteSet.empty().contains(null));
        }

        @Test
        void containsUsesEquality() {
            assertTrue(FiniteSet.of(new String("a")).contains("a"));
            assertFalse(FiniteSet.of(1).contains(1L));
        }
    }

    @Nested
    class Operations {

        private final FiniteSet<Integer> a = FiniteSet.of(1, 2, 3);
        private final FiniteSet<Integer> b = FiniteSet.of(3, 4, 2, 5);

        @Test
        void union() {
            final FiniteSet<Integer> union = a.union(b);
            assertEquals(FiniteSet.of(1, 2, 3, 4, 5), union);
            assertEquals(List.of(1, 2, 3, 4, 5), elementsOf(union));
        }

        @Test
        void unionWithTheEmptySetIsTheSameSet() {
            assertEquals(a, a.union(FiniteSet.empty()));
            assertEquals(a, FiniteSet.<Integer>empty().union(a));
            assertSame(FiniteSet.empty(), FiniteSet.<Integer>empty().union(FiniteSet.empty()));
        }

        @Test
        void unionWithASetOfASubtype() {
            final FiniteSet<Number> numbers = FiniteSet.of(1.5);
            assertEquals(FiniteSet.of(1.5, 1, 2, 3), numbers.union(a));
        }

        @Test
        void intersection() {
            final FiniteSet<Integer> intersection = a.intersection(b);
            assertEquals(FiniteSet.of(2, 3), intersection);
            assertEquals(List.of(2, 3), elementsOf(intersection));
        }

        @Test
        void intersectionOfDisjointSetsIsEmpty() {
            assertSame(FiniteSet.empty(), a.intersection(FiniteSet.of(7, 8)));
            assertSame(FiniteSet.empty(), a.intersection(FiniteSet.empty()));
        }

        @Test
        void intersectionWithASetOfAnotherType() {
            assertSame(FiniteSet.empty(), a.intersection(FiniteSet.of("1", "2")));
        }

        @Test
        void difference() {
            assertEquals(FiniteSet.of(1), a.difference(b));
            assertEquals(FiniteSet.of(4, 5), b.difference(a));
            assertEquals(List.of(4, 5), elementsOf(b.difference(a)));
        }

        @Test
        void differenceWithTheEmptySetIsTheSameSet() {
            assertEquals(a, a.difference(FiniteSet.empty()));
            assertSame(FiniteSet.empty(), FiniteSet.<Integer>empty().difference(a));
        }

        @Test
        void differenceFromASupersetIsEmpty() {
            assertSame(FiniteSet.empty(), FiniteSet.of(1, 2).difference(a));
            assertSame(FiniteSet.empty(), a.difference(a));
        }

        @Test
        void symmetricDifference() {
            final FiniteSet<Integer> result = a.symmetricDifference(b);
            assertEquals(FiniteSet.of(1, 4, 5), result);
            assertEquals(List.of(1, 4, 5), elementsOf(result));
        }

        @Test
        void symmetricDifferenceIsTheUnionOfBothDifferences() {
            assertEquals(a.difference(b).union(b.difference(a)), a.symmetricDifference(b));
            assertEquals(a.symmetricDifference(b), b.symmetricDifference(a));
        }

        @Test
        void symmetricDifferenceWithItselfIsEmpty() {
            assertSame(FiniteSet.empty(), a.symmetricDifference(a));
        }

        @Test
        void symmetricDifferenceWithTheEmptySetIsTheSameSet() {
            assertEquals(a, a.symmetricDifference(FiniteSet.empty()));
            assertEquals(a, FiniteSet.<Integer>empty().symmetricDifference(a));
        }

        @Test
        void symmetricDifferenceOfDisjointSetsIsTheirUnion() {
            assertEquals(FiniteSet.of(1, 2, 3, 7), a.symmetricDifference(FiniteSet.of(7)));
        }

        @Test
        void operationsDoNotChangeEitherSet() {
            a.union(b);
            a.intersection(b);
            a.difference(b);
            a.symmetricDifference(b);
            assertEquals(FiniteSet.of(1, 2, 3), a);
            assertEquals(FiniteSet.of(2, 3, 4, 5), b);
        }
    }

    @Nested
    class SetBuilderAndComplement {

        private final FiniteSet<Integer> digits = FiniteSet.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9);

        @Test
        void filterKeepsTheElementsThatPass() {
            final FiniteSet<Integer> even = digits.filter(x -> x % 2 == 0);
            assertEquals(FiniteSet.of(0, 2, 4, 6, 8), even);
            assertEquals(List.of(0, 2, 4, 6, 8), elementsOf(even));
        }

        @Test
        void filterWithNoMatchIsEmpty() {
            assertSame(FiniteSet.empty(), digits.filter(x -> x > 100));
            assertSame(FiniteSet.empty(), FiniteSet.<Integer>empty().filter(x -> true));
        }

        @Test
        void filterWithEveryMatchIsTheSameSet() {
            assertEquals(digits, digits.filter(x -> true));
        }

        @Test
        void filterTakesAConditionOnASupertype() {
            final Predicate<Number> aboveSeven = x -> x.doubleValue() > 7;
            assertEquals(FiniteSet.of(8, 9), digits.filter(aboveSeven));
        }

        @Test
        void filterWithANullConditionThrows() {
            assertThrows(NullPointerException.class, () -> digits.filter(null));
        }

        @Test
        void complementInAUniverse() {
            final FiniteSet<Integer> complement = FiniteSet.of(7, 1, 3).complementIn(FiniteSet.of(1, 2, 3, 4, 5, 6, 7));
            assertEquals(FiniteSet.of(2, 4, 5, 6), complement);
            assertEquals(List.of(2, 4, 5, 6), elementsOf(complement));
        }

        @Test
        void complementOfTheEmptySetIsTheUniverse() {
            assertEquals(digits, FiniteSet.<Integer>empty().complementIn(digits));
        }

        @Test
        void complementOfTheUniverseIsEmpty() {
            assertSame(FiniteSet.empty(), digits.complementIn(digits));
            assertSame(FiniteSet.empty(), FiniteSet.<Integer>empty().complementIn(FiniteSet.empty()));
        }

        @Test
        void complementTwiceIsTheSameSet() {
            final FiniteSet<Integer> a = FiniteSet.of(1, 2);
            assertEquals(a, a.complementIn(digits).complementIn(digits));
        }

        @Test
        void complementAndFilterAgree() {
            final FiniteSet<Integer> odd = digits.filter(x -> x % 2 == 1);
            assertEquals(digits.filter(x -> x % 2 == 0), odd.complementIn(digits));
        }

        @Test
        void complementOutsideTheUniverseThrows() {
            final IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> FiniteSet.of(1, 10).complementIn(digits));
            assertEquals("{1, 10} is not a subset of the universe {0, 1, 2, 3, 4, 5, 6, 7, 8, 9}", error.getMessage());
        }
    }

    @Nested
    class Subsets {

        private final FiniteSet<String> abc = FiniteSet.of("a", "b", "c");

        @Test
        void subsetsOfSizeTwo() {
            final FiniteSet<FiniteSet<String>> pairs = abc.subsetsOfSize(2);
            assertEquals(FiniteSet.of(FiniteSet.of("a", "b"), FiniteSet.of("a", "c"), FiniteSet.of("b", "c")), pairs);
            assertEquals("{{a, b}, {a, c}, {b, c}}", pairs.toString());
        }

        @Test
        void subsetsOfSizeOne() {
            assertEquals("{{a}, {b}, {c}}", abc.subsetsOfSize(1).toString());
        }

        @Test
        void theOnlySubsetOfSizeZeroIsTheEmptySet() {
            assertEquals(FiniteSet.of(FiniteSet.empty()), abc.subsetsOfSize(0));
            assertEquals(FiniteSet.of(FiniteSet.empty()), FiniteSet.empty().subsetsOfSize(0));
        }

        @Test
        void theOnlySubsetOfFullSizeIsTheSetItself() {
            assertEquals(FiniteSet.of(abc), abc.subsetsOfSize(3));
        }

        @Test
        void noSubsetsAreLargerThanTheSet() {
            assertSame(FiniteSet.empty(), abc.subsetsOfSize(4));
            assertSame(FiniteSet.empty(), FiniteSet.empty().subsetsOfSize(1));
        }

        @Test
        void aNegativeSizeThrows() {
            assertThrows(IllegalArgumentException.class, () -> abc.subsetsOfSize(-1));
        }

        @Test
        void numberOfSubsetsOfEachSizeIsNChooseK() {
            final FiniteSet<Integer> six = FiniteSet.of(1, 2, 3, 4, 5, 6);
            final int[] binomials = {1, 6, 15, 20, 15, 6, 1};
            for (int k = 0; k <= 6; k++) {
                final FiniteSet<FiniteSet<Integer>> subsets = six.subsetsOfSize(k);
                assertEquals(binomials[k], subsets.cardinality());
                for (final FiniteSet<Integer> subset : subsets) {
                    assertEquals(k, subset.cardinality());
                    assertTrue(subset.isSubsetOf(six));
                }
            }
        }

        @Test
        void powerSetIsInOrderOfSize() {
            assertEquals("{∅, {a}, {b}, {c}, {a, b}, {a, c}, {b, c}, {a, b, c}}", abc.powerSet().toString());
        }

        @Test
        void powerSetOfTheEmptySetHoldsOnlyTheEmptySet() {
            assertEquals(FiniteSet.of(FiniteSet.empty()), FiniteSet.empty().powerSet());
            assertEquals("{∅}", FiniteSet.empty().powerSet().toString());
        }

        @Test
        void powerSetOfASingleElement() {
            assertEquals(FiniteSet.of(FiniteSet.empty(), FiniteSet.of(1)), FiniteSet.of(1).powerSet());
        }

        @Test
        void powerSetHasTwoToTheNElements() {
            for (int n = 0; n <= 10; n++) {
                final List<Integer> elements = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    elements.add(i);
                }
                assertEquals(1 << n, FiniteSet.of(elements).powerSet().cardinality());
            }
        }

        @Test
        void powerSetHoldsEverySubsetOnce() {
            final FiniteSet<FiniteSet<String>> power = abc.powerSet();
            for (final FiniteSet<String> subset : power) {
                assertTrue(subset.isSubsetOf(abc));
            }
            assertTrue(power.contains(abc));
            assertTrue(power.contains(FiniteSet.of("c", "a")));
        }

        @Test
        void powerSetOfASetOverTheLimitThrows() {
            final IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> range(FiniteSet.MAX_POWER_SET_SOURCE_SIZE + 1).powerSet());
            assertEquals("The power set of a set of 31 elements has more than 2147483647 elements;"
                    + " use subsets() to go through them one at a time", error.getMessage());
        }

        @Test
        void subsetsOfSizeOverAnIntThrows() {
            final IllegalStateException error = assertThrows(IllegalStateException.class, () -> range(100).subsetsOfSize(50));
            assertEquals("A set of 100 elements has more than 2147483647 subsets of size 50;"
                    + " use subsets(int) to go through them one at a time", error.getMessage());
        }

        @Test
        void subsetsOfSizeJustWithinAnInt() {
            // C(34, 17) = 2333606220 is more than Integer.MAX_VALUE; C(34, 33) and C(34, 34) are small.
            assertThrows(IllegalStateException.class, () -> range(34).subsetsOfSize(17));
            assertEquals(FiniteSet.of(range(34)), range(34).subsetsOfSize(34));
            assertEquals(34, range(34).subsetsOfSize(33).cardinality());
        }

        @Test
        void streamOfAllSubsetsMatchesThePowerSet() {
            assertEquals(abc.powerSet().stream().toList(), abc.subsets().toList());
            assertEquals(List.of(FiniteSet.empty()), FiniteSet.empty().subsets().toList());
        }

        @Test
        void streamOfSubsetsOfASizeMatchesSubsetsOfSize() {
            for (int k = 0; k <= 4; k++) {
                assertEquals(abc.subsetsOfSize(k).stream().toList(), abc.subsets(k).toList());
            }
        }

        @Test
        void streamOfSubsetsLargerThanTheSetIsEmpty() {
            assertEquals(0, abc.subsets(4).count());
        }

        @Test
        void streamOfSubsetsOfANegativeSizeThrows() {
            assertThrows(IllegalArgumentException.class, () -> abc.subsets(-1));
        }

        @Test
        void streamIteratorEndsAfterTheLastSubset() {
            final Iterator<FiniteSet<String>> iterator = abc.subsets(3).iterator();
            assertEquals(abc, iterator.next());
            assertFalse(iterator.hasNext());
            assertThrows(NoSuchElementException.class, iterator::next);
        }

        @Test
        void powerSetSize() {
            assertEquals(BigInteger.ONE, FiniteSet.empty().powerSetSize());
            assertEquals(BigInteger.valueOf(8), abc.powerSetSize());
            assertEquals(BigInteger.TWO.pow(100), range(100).powerSetSize());
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeSets {

        private final FiniteSet<Integer> million = range(1_000_000);
        private final FiniteSet<Integer> evens = million.filter(x -> x % 2 == 0);

        @Test
        void operationsOnAMillionElements() {
            final FiniteSet<Integer> shifted = FiniteSet.of(million.stream().map(x -> x + 500_000).toList());
            assertEquals(1_500_000, million.union(shifted).cardinality());
            assertEquals(500_000, million.intersection(shifted).cardinality());
            assertEquals(500_000, million.difference(shifted).cardinality());
            assertEquals(1_000_000, million.symmetricDifference(shifted).cardinality());
        }

        @Test
        void comparisonsOnAMillionElements() {
            assertTrue(evens.isProperSubsetOf(million));
            assertTrue(million.isSupersetOf(evens));
            assertTrue(evens.isDisjointFrom(million.difference(evens)));
            assertEquals(million, FiniteSet.of(million.stream().sorted((a, b) -> b - a).toList()));
        }

        @Test
        void filterAndComplementOnAMillionElements() {
            assertEquals(500_000, evens.cardinality());
            assertEquals(million.filter(x -> x % 2 == 1), evens.complementIn(million));
        }

        @Test
        void powerSetOfTwentyElements() {
            final FiniteSet<FiniteSet<Integer>> power = range(20).powerSet();
            assertEquals(1 << 20, power.cardinality());
            assertTrue(power.contains(FiniteSet.of(19, 3, 7, 0)));
            assertTrue(power.contains(range(20)));
        }

        @Test
        void subsetsOfAHundredElementsAreMadeOnlyAsRead() {
            final FiniteSet<Integer> hundred = range(100);
            assertEquals(1_000_000, hundred.subsets().limit(1_000_000).count());
            assertEquals(FiniteSet.of(98, 99), hundred.subsets(2).filter(s -> s.contains(98) && s.contains(99)).findFirst().orElseThrow());
            assertEquals(hundred, hundred.subsets(100).findFirst().orElseThrow());
        }

        @Test
        void everyTripleOfThreeHundredElementsOneAtATime() {
            // C(300, 3) = 4455100 subsets, counted without holding them.
            assertEquals(4_455_100, range(300).subsets(3).count());
        }

        @Test
        void pairsOfTwoThousandElements() {
            final FiniteSet<FiniteSet<Integer>> pairs = range(2000).subsetsOfSize(2);
            assertEquals(1_999_000, pairs.cardinality());
            assertTrue(pairs.contains(FiniteSet.of(1999, 0)));
        }

        @Test
        void subsetsMissingOneOfTwoThousandElements() {
            final FiniteSet<Integer> set = range(2000);
            final FiniteSet<FiniteSet<Integer>> subsets = set.subsetsOfSize(1999);
            assertEquals(2000, subsets.cardinality());
            assertTrue(subsets.contains(set.difference(FiniteSet.of(1234))));
        }

        @Test
        void productOfAThousandByAThousandElements() {
            final FiniteSet<OrderedPair<Integer, Integer>> product = range(1000).cartesianProduct(range(1000));
            assertEquals(1_000_000, product.cardinality());
            assertTrue(product.contains(new OrderedPair<>(999, 0)));
        }

        @Test
        void cartesianPowerOfTenElementsToTheSixth() {
            final FiniteSet<Tuple<Integer>> tuples = range(10).cartesianPower(6);
            assertEquals(1_000_000, tuples.cardinality());
            assertTrue(tuples.contains(Tuple.of(9, 0, 9, 0, 9, 0)));
        }
    }

    @Nested
    class CartesianProducts {

        private final FiniteSet<Integer> numbers = FiniteSet.of(1, 2);
        private final FiniteSet<String> letters = FiniteSet.of("x", "y", "z");

        @Test
        void productOfTwoSets() {
            final FiniteSet<OrderedPair<Integer, String>> product = numbers.cartesianProduct(letters);
            assertEquals("{(1, x), (1, y), (1, z), (2, x), (2, y), (2, z)}", product.toString());
            assertEquals(6, product.cardinality());
            assertTrue(product.contains(new OrderedPair<>(2, "y")));
            assertFalse(product.contains(new OrderedPair<>("y", 2)));
        }

        @Test
        void productIsNotCommutative() {
            assertEquals("{(x, 1), (x, 2), (y, 1), (y, 2), (z, 1), (z, 2)}", letters.cartesianProduct(numbers).toString());
        }

        @Test
        void productOfASetWithItself() {
            assertEquals("{(1, 1), (1, 2), (2, 1), (2, 2)}", numbers.cartesianProduct(numbers).toString());
        }

        @Test
        void productWithTheEmptySetIsEmpty() {
            assertSame(FiniteSet.empty(), numbers.cartesianProduct(FiniteSet.empty()));
            assertSame(FiniteSet.empty(), FiniteSet.empty().cartesianProduct(letters));
        }

        @Test
        void productOfManySets() {
            final FiniteSet<Tuple<Object>> product = FiniteSet.cartesianProduct(
                    List.of(numbers, letters, FiniteSet.of(true)));
            assertEquals(6, product.cardinality());
            assertEquals("{(1, x, true), (1, y, true), (1, z, true), (2, x, true), (2, y, true), (2, z, true)}",
                    product.toString());
            assertTrue(product.contains(Tuple.of(2, "z", true)));
        }

        @Test
        void productOfOneSetIsItsElementsAsOneValueTuples() {
            assertEquals(FiniteSet.of(Tuple.of(1), Tuple.of(2)), FiniteSet.cartesianProduct(List.of(numbers)));
        }

        @Test
        void productOfNoSetsHoldsOnlyTheEmptyTuple() {
            assertEquals(FiniteSet.of(Tuple.of()), FiniteSet.cartesianProduct(List.of()));
        }

        @Test
        void productOfManySetsWithAnEmptySetIsEmpty() {
            assertSame(FiniteSet.empty(), FiniteSet.cartesianProduct(List.of(numbers, FiniteSet.empty(), letters)));
        }

        @Test
        void cartesianPower() {
            assertEquals("{(1, 1), (1, 2), (2, 1), (2, 2)}", numbers.cartesianPower(2).toString());
            assertEquals(8, numbers.cartesianPower(3).cardinality());
            assertEquals(27, letters.cartesianPower(3).cardinality());
        }

        @Test
        void cartesianPowerOfOne() {
            assertEquals(FiniteSet.of(Tuple.of(1), Tuple.of(2)), numbers.cartesianPower(1));
        }

        @Test
        void cartesianPowerOfZeroHoldsOnlyTheEmptyTuple() {
            assertEquals(FiniteSet.of(Tuple.of()), numbers.cartesianPower(0));
            assertEquals(FiniteSet.of(Tuple.of()), FiniteSet.empty().cartesianPower(0));
        }

        @Test
        void cartesianPowerOfTheEmptySetIsEmpty() {
            assertSame(FiniteSet.empty(), FiniteSet.empty().cartesianPower(2));
        }

        @Test
        void negativeCartesianPowerThrows() {
            assertThrows(IllegalArgumentException.class, () -> numbers.cartesianPower(-1));
        }

        @Test
        void productLargerThanAnIntThrows() {
            final IllegalStateException error = assertThrows(IllegalStateException.class, () -> numbers.cartesianPower(31));
            assertEquals("The Cartesian product is too large: it has more than 2147483647 elements", error.getMessage());
        }

        @Test
        void productOfTwoLargeSetsThrows() {
            final FiniteSet<Integer> large = range(50_000);
            assertThrows(IllegalStateException.class, () -> large.cartesianProduct(large));
        }
    }

    @Nested
    class Comparisons {

        private final FiniteSet<Integer> small = FiniteSet.of(1, 2);
        private final FiniteSet<Integer> big = FiniteSet.of(2, 3, 1);

        @Test
        void subset() {
            assertTrue(small.isSubsetOf(big));
            assertFalse(big.isSubsetOf(small));
            assertFalse(FiniteSet.of(1, 4).isSubsetOf(big));
        }

        @Test
        void everySetIsASubsetOfItself() {
            assertTrue(big.isSubsetOf(big));
            assertTrue(big.isSubsetOf(FiniteSet.of(1, 2, 3)));
        }

        @Test
        void theEmptySetIsASubsetOfEverySet() {
            assertTrue(FiniteSet.empty().isSubsetOf(big));
            assertTrue(FiniteSet.empty().isSubsetOf(FiniteSet.empty()));
            assertFalse(big.isSubsetOf(FiniteSet.empty()));
        }

        @Test
        void properSubset() {
            assertTrue(small.isProperSubsetOf(big));
            assertFalse(big.isProperSubsetOf(big));
            assertFalse(big.isProperSubsetOf(small));
            assertTrue(FiniteSet.empty().isProperSubsetOf(small));
            assertFalse(FiniteSet.empty().isProperSubsetOf(FiniteSet.empty()));
        }

        @Test
        void properSubsetNeedsEveryElement() {
            assertFalse(FiniteSet.of(1, 4).isProperSubsetOf(big));
        }

        @Test
        void superset() {
            assertTrue(big.isSupersetOf(small));
            assertTrue(big.isSupersetOf(big));
            assertFalse(small.isSupersetOf(big));
            assertTrue(small.isSupersetOf(FiniteSet.empty()));
        }

        @Test
        void properSuperset() {
            assertTrue(big.isProperSupersetOf(small));
            assertFalse(big.isProperSupersetOf(big));
            assertFalse(small.isProperSupersetOf(big));
        }

        @Test
        void disjoint() {
            assertTrue(small.isDisjointFrom(FiniteSet.of(5, 6)));
            assertFalse(small.isDisjointFrom(big));
            assertTrue(small.isDisjointFrom(FiniteSet.empty()));
            assertTrue(FiniteSet.empty().isDisjointFrom(FiniteSet.empty()));
        }

        @Test
        void comparisonsWithASetOfAnotherType() {
            final FiniteSet<String> strings = FiniteSet.of("1", "2");
            assertFalse(small.isSubsetOf(strings));
            assertTrue(small.isDisjointFrom(strings));
        }
    }

    @Nested
    class Views {

        @Test
        void toSetCannotBeChanged() {
            final Set<Integer> view = FiniteSet.of(1, 2).toSet();
            assertEquals(Set.of(1, 2), view);
            assertThrows(UnsupportedOperationException.class, () -> view.add(3));
            assertThrows(UnsupportedOperationException.class, () -> view.remove(1));
        }

        @Test
        void iteratorCannotRemove() {
            final Iterator<Integer> iterator = FiniteSet.of(1, 2).iterator();
            iterator.next();
            assertThrows(UnsupportedOperationException.class, iterator::remove);
        }

        @Test
        void streamGivesTheElementsInOrder() {
            assertEquals(List.of(2, 1), FiniteSet.of(2, 1).stream().toList());
        }
    }

    @Nested
    class EqualityAndText {

        @Test
        void setsWithTheSameElementsAreEqualInAnyOrder() {
            assertEquals(FiniteSet.of(1, 2, 3), FiniteSet.of(3, 2, 1));
            assertEquals(FiniteSet.of(1, 2, 3).hashCode(), FiniteSet.of(3, 2, 1).hashCode());
        }

        @Test
        void setsWithDifferentElementsAreNotEqual() {
            assertNotEquals(FiniteSet.of(1, 2), FiniteSet.of(1, 3));
            assertNotEquals(FiniteSet.of(1, 2), FiniteSet.of(1));
        }

        @Test
        void aSetIsNotEqualToOtherTypes() {
            assertNotEquals(FiniteSet.of(1, 2), Set.of(1, 2));
            assertNotEquals(FiniteSet.of(1), null);
        }

        @Test
        void emptySetsAreEqual() {
            assertEquals(FiniteSet.<Integer>empty(), FiniteSet.<String>of(List.of()));
        }

        @Test
        void hashCodesOfDifferentSetsAreSpread() {
            final Set<Integer> hashCodes = new HashSet<>();
            for (final FiniteSet<Integer> subset : range(16).powerSet()) {
                hashCodes.add(subset.hashCode());
            }
            assertTrue(hashCodes.size() > 0.99 * (1 << 16), "only " + hashCodes.size() + " distinct hash codes");
        }

        @Test
        void textListsTheElementsInOrder() {
            assertEquals("{3, 1, 2}", FiniteSet.of(3, 1, 2).toString());
            assertEquals("{a}", FiniteSet.of("a").toString());
        }

        @Test
        void textOfTheEmptySetIsTheEmptySetSign() {
            assertEquals("∅", FiniteSet.empty().toString());
        }

        @Test
        void textOfNestedSets() {
            assertEquals("{∅, {1, 2}}", FiniteSet.of(FiniteSet.<Integer>empty(), FiniteSet.of(1, 2)).toString());
        }
    }
}
