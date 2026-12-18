package io.github.mjephter2.mathutils.sets;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FiniteSetTests {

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
        void hashCodeMatchesASetOfTheSameElements() {
            assertEquals(Set.of(1, 2).hashCode(), FiniteSet.of(1, 2).hashCode());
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
