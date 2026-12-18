package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RealSetTests {

    private static final double INF = Double.POSITIVE_INFINITY;

    @Nested
    class Building {

        @Test
        void emptyHasNoIntervals() {
            assertTrue(RealSet.empty().isEmpty());
            assertEquals(List.of(), RealSet.empty().getIntervals());
        }

        @Test
        void allIsTheWholeLine() {
            assertEquals(List.of(Range.all()), RealSet.all().getIntervals());
            assertTrue(RealSet.all().isAll());
            assertFalse(RealSet.all().isEmpty());
        }

        @Test
        void noIntervalsGiveTheEmptySet() {
            assertSame(RealSet.empty(), RealSet.of());
            assertSame(RealSet.empty(), RealSet.of(List.of()));
            assertSame(RealSet.empty(), RealSet.ofValues());
        }

        @Test
        void intervalsAreSorted() {
            final RealSet set = RealSet.of(Range.closed(5, 6), Range.closed(0, 1), Range.closed(2, 3));
            assertEquals(List.of(Range.closed(0, 1), Range.closed(2, 3), Range.closed(5, 6)), set.getIntervals());
        }

        @Test
        void overlappingIntervalsAreMerged() {
            assertEquals(List.of(Range.closed(0, 3)), RealSet.of(Range.closed(0, 2), Range.closed(1, 3)).getIntervals());
        }

        @Test
        void intervalsMeetingAtAnIncludedBoundAreMerged() {
            assertEquals(List.of(Range.closed(0, 2)), RealSet.of(Range.closedOpen(0, 1), Range.closed(1, 2)).getIntervals());
            assertEquals(List.of(Range.closed(0, 2)), RealSet.of(Range.closed(0, 1), Range.openClosed(1, 2)).getIntervals());
        }

        @Test
        void intervalsMeetingAtAnExcludedBoundStayApart() {
            assertEquals(List.of(Range.open(0, 1), Range.open(1, 2)), RealSet.of(Range.open(0, 1), Range.open(1, 2)).getIntervals());
        }

        @Test
        void aValueFillingAGapJoinsBothSides() {
            final RealSet set = RealSet.of(Range.open(0, 1), Range.open(1, 2), Range.singleton(1.0));
            assertEquals(List.of(Range.open(0, 2)), set.getIntervals());
        }

        @Test
        void valuesBecomeSingletonsWithRepeatsIgnored() {
            assertEquals(List.of(Range.singleton(1.0), Range.singleton(3.0)), RealSet.ofValues(3, 1, 3).getIntervals());
        }

        @Test
        void infiniteOrNaNValuesThrow() {
            assertThrows(IllegalArgumentException.class, () -> RealSet.ofValues(INF));
            assertThrows(IllegalArgumentException.class, () -> RealSet.ofValues(Double.NaN));
        }

        @Test
        void nullIntervalThrows() {
            final List<Range> withNull = new ArrayList<>();
            withNull.add(null);
            assertThrows(IllegalArgumentException.class, () -> RealSet.of(withNull));
        }

        @Test
        void laterChangesToTheGivenListDoNotChangeTheSet() {
            final List<Range> given = new ArrayList<>(List.of(Range.closed(0, 1)));
            final RealSet set = RealSet.of(given);
            given.add(Range.closed(5, 6));
            assertEquals(List.of(Range.closed(0, 1)), set.getIntervals());
        }
    }

    @Nested
    class Immutability {

        @Test
        void classIsFinalAndFieldsAreFinal() {
            assertTrue(Modifier.isFinal(RealSet.class.getModifiers()));
            for (final Field field : RealSet.class.getDeclaredFields()) {
                assertTrue(Modifier.isFinal(field.getModifiers()), field.getName() + " is not final");
            }
        }

        @Test
        void intervalsCannotBeChanged() {
            final List<Range> intervals = RealSet.of(Range.closed(0, 1)).getIntervals();
            assertThrows(UnsupportedOperationException.class, () -> intervals.add(Range.closed(2, 3)));
            assertThrows(UnsupportedOperationException.class, intervals::clear);
        }

        @Test
        void operationsLeaveBothSetsUnchanged() {
            final RealSet first = RealSet.of(Range.closed(0, 2));
            final RealSet second = RealSet.of(Range.closed(1, 3));
            first.union(second);
            first.intersection(second);
            first.difference(second);
            first.complement();
            assertEquals(List.of(Range.closed(0, 2)), first.getIntervals());
            assertEquals(List.of(Range.closed(1, 3)), second.getIntervals());
        }
    }

    @Nested
    class Contains {

        private final RealSet set = RealSet.of(Range.closedOpen(0, 1), Range.singleton(2.0), Range.greaterThan(5));

        @Test
        void valuesInsideAnInterval() {
            assertTrue(set.contains(0));
            assertTrue(set.contains(0.5));
            assertTrue(set.contains(2));
            assertTrue(set.contains(1e300));
        }

        @Test
        void valuesOutsideEveryInterval() {
            assertFalse(set.contains(-1));
            assertFalse(set.contains(1));
            assertFalse(set.contains(3));
            assertFalse(set.contains(5));
        }

        @Test
        void infiniteAndNaNValuesAreNeverContained() {
            assertFalse(RealSet.all().contains(INF));
            assertFalse(RealSet.all().contains(-INF));
            assertFalse(RealSet.all().contains(Double.NaN));
        }

        @Test
        void negativeZeroIsZero() {
            assertTrue(RealSet.ofValues(0).contains(-0.0));
        }

        @Test
        void emptySetContainsNothing() {
            assertFalse(RealSet.empty().contains(0));
        }

        @Test
        void containsAllOfASubset() {
            assertTrue(set.containsAll(RealSet.of(Range.closed(0.2, 0.4), Range.closed(6, 7))));
            assertTrue(set.containsAll(set));
            assertTrue(set.containsAll(RealSet.empty()));
            assertTrue(RealSet.all().containsAll(set));
        }

        @Test
        void doesNotContainAllOfASetReachingOutside() {
            assertFalse(set.containsAll(RealSet.of(Range.closed(0, 1))));
            assertFalse(set.containsAll(RealSet.ofValues(3)));
            assertFalse(RealSet.empty().containsAll(set));
        }
    }

    @Nested
    class Union {

        @Test
        void joinsOverlappingParts() {
            final RealSet union = RealSet.of(Range.closed(0, 2)).union(RealSet.of(Range.closed(1, 3), Range.closed(5, 6)));
            assertEquals(RealSet.of(Range.closed(0, 3), Range.closed(5, 6)), union);
        }

        @Test
        void withTheEmptySetIsTheSameSet() {
            final RealSet set = RealSet.of(Range.open(0, 1));
            assertEquals(set, set.union(RealSet.empty()));
            assertEquals(set, RealSet.empty().union(set));
        }

        @Test
        void withASetAndItsComplementIsEverything() {
            final RealSet set = RealSet.of(Range.open(0, 1), Range.singleton(3.0));
            assertTrue(set.union(set.complement()).isAll());
        }
    }

    @Nested
    class Intersection {

        @Test
        void keepsTheCommonValues() {
            final RealSet first = RealSet.of(Range.closed(0, 4), Range.closed(6, 8));
            final RealSet second = RealSet.of(Range.open(3, 7));
            assertEquals(RealSet.of(Range.openClosed(3, 4), Range.closedOpen(6, 7)), first.intersection(second));
        }

        @Test
        void ofSetsMeetingAtABoundIsThatBound() {
            assertEquals(RealSet.ofValues(1), RealSet.of(Range.closed(0, 1)).intersection(RealSet.of(Range.closed(1, 2))));
        }

        @Test
        void ofDisjointSetsIsEmpty() {
            assertTrue(RealSet.of(Range.closedOpen(0, 1)).intersection(RealSet.of(Range.closed(1, 2))).isEmpty());
        }

        @Test
        void withEverythingIsTheSameSetAndWithNothingIsEmpty() {
            final RealSet set = RealSet.of(Range.open(0, 1));
            assertEquals(set, set.intersection(RealSet.all()));
            assertTrue(set.intersection(RealSet.empty()).isEmpty());
        }
    }

    @Nested
    class Difference {

        @Test
        void removesTheOtherSetsValues() {
            final RealSet difference = RealSet.of(Range.closed(0, 10)).difference(RealSet.of(Range.open(2, 3), Range.singleton(5.0)));
            assertEquals(RealSet.of(Range.closed(0, 2), Range.closedOpen(3, 5), Range.openClosed(5, 10)), difference);
        }

        @Test
        void removingASingleValueSplitsTheLine() {
            assertEquals(RealSet.of(Range.lessThan(0), Range.greaterThan(0)), RealSet.all().difference(RealSet.ofValues(0)));
        }

        @Test
        void ofASetFromItselfIsEmpty() {
            final RealSet set = RealSet.of(Range.open(0, 1), Range.singleton(4.0));
            assertTrue(set.difference(set).isEmpty());
        }

        @Test
        void removingNothingKeepsTheSet() {
            final RealSet set = RealSet.of(Range.open(0, 1));
            assertEquals(set, set.difference(RealSet.empty()));
        }
    }

    @Nested
    class Complement {

        @Test
        void ofEmptyIsEverythingAndOfEverythingIsEmpty() {
            assertTrue(RealSet.empty().complement().isAll());
            assertTrue(RealSet.all().complement().isEmpty());
        }

        @Test
        void ofABoundedIntervalFlipsItsBounds() {
            assertEquals(RealSet.of(Range.lessThan(0), Range.atLeast(1)), RealSet.of(Range.closedOpen(0, 1)).complement());
            assertEquals(RealSet.of(Range.atMost(0), Range.greaterThan(1)), RealSet.of(Range.openClosed(0, 1)).complement());
        }

        @Test
        void ofHalfLines() {
            assertEquals(RealSet.of(Range.atLeast(0)), RealSet.of(Range.lessThan(0)).complement());
            assertEquals(RealSet.of(Range.lessThan(0)), RealSet.of(Range.atLeast(0)).complement());
        }

        @Test
        void ofASingleValue() {
            assertEquals(RealSet.of(Range.lessThan(2), Range.greaterThan(2)), RealSet.ofValues(2).complement());
        }

        @Test
        void ofIntervalsMeetingAtAnExcludedBoundIsThatBound() {
            final RealSet set = RealSet.of(Range.lessThan(1), Range.greaterThan(1));
            assertEquals(RealSet.ofValues(1), set.complement());
        }

        @Test
        void ofSeveralPiecesFillsEachGap() {
            final RealSet set = RealSet.of(Range.closed(0, 1), Range.open(2, 3), Range.singleton(5.0));
            final RealSet expected = RealSet.of(Range.lessThan(0), Range.openClosed(1, 2), Range.closedOpen(3, 5), Range.greaterThan(5));
            assertEquals(expected, set.complement());
        }

        @Test
        void twiceGivesTheSameSet() {
            final RealSet set = RealSet.of(Range.closedOpen(-3, -1), Range.singleton(0.0), Range.open(1, 1.5), Range.atLeast(4));
            assertEquals(set, set.complement().complement());
        }
    }

    @Nested
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    class LargeSets {

        /**
         * [0, 1] ∪ [2, 3] ∪ ... with n intervals.
         */
        private RealSet closedIntervals(final int n) {
            final List<Range> intervals = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                intervals.add(Range.closed(2 * i, 2 * i + 1));
            }
            return RealSet.of(intervals);
        }

        @Test
        void operationsOnAHundredThousandIntervals() {
            final RealSet set = closedIntervals(100_000);
            final RealSet shifted = RealSet.of(set.getIntervals().stream().map(r -> Range.add(r, 0.5)).toList());
            assertEquals(100_000, set.intersection(shifted).getIntervals().size());
            assertEquals(100_000, set.union(shifted).getIntervals().size());
            assertEquals(100_000, set.difference(shifted).getIntervals().size());
            assertEquals(100_001, set.complement().getIntervals().size());
            assertTrue(set.containsAll(set.intersection(shifted)));
            assertTrue(set.contains(199_998.5));
        }

        @Test
        void aHundredThousandValues() {
            final double[] values = new double[100_000];
            for (int i = 0; i < values.length; i++) {
                values[i] = 3.0 * i;
            }
            final RealSet set = RealSet.ofValues(values);
            assertEquals(100_000, set.getIntervals().size());
            assertEquals(set, set.intersection(closedIntervals(150_000)));
            assertTrue(set.intersection(closedIntervals(150_000).complement()).isEmpty());
        }

        @Test
        void setVocabularyOnAHundredThousandIntervals() {
            final RealSet set = closedIntervals(100_000);
            final RealSet shifted = RealSet.of(set.getIntervals().stream().map(r -> Range.add(r, 0.5)).toList());
            assertEquals(200_000, set.symmetricDifference(shifted).getIntervals().size());
            assertTrue(set.intersection(shifted).isProperSubsetOf(set));
            assertTrue(set.isSupersetOf(set.intersection(shifted)));
            assertFalse(set.isDisjointFrom(shifted));
            assertEquals(set.complement(), set.complementIn(RealSet.all()));
        }
    }

    @Nested
    class SetVocabulary {

        private final RealSet zeroToTwo = RealSet.of(Range.closed(0, 2));
        private final RealSet oneToThree = RealSet.of(Range.closed(1, 3));
        private final RealSet zeroToThree = RealSet.of(Range.closed(0, 3));

        @Test
        void containsABoxedValue() {
            assertTrue(zeroToTwo.contains(Double.valueOf(1.5)));
            assertFalse(zeroToTwo.contains(Double.valueOf(2.5)));
        }

        @Test
        void neverContainsNull() {
            assertFalse(RealSet.all().contains((Double) null));
        }

        @Test
        void symmetricDifference() {
            assertEquals(RealSet.of(Range.closedOpen(0, 1), Range.openClosed(2, 3)), zeroToTwo.symmetricDifference(oneToThree));
            assertEquals(zeroToTwo.symmetricDifference(oneToThree), oneToThree.symmetricDifference(zeroToTwo));
        }

        @Test
        void symmetricDifferenceWithItselfIsEmpty() {
            assertTrue(zeroToTwo.symmetricDifference(zeroToTwo).isEmpty());
        }

        @Test
        void symmetricDifferenceWithTheEmptySetIsTheSameSet() {
            assertEquals(zeroToTwo, zeroToTwo.symmetricDifference(RealSet.empty()));
        }

        @Test
        void symmetricDifferenceOfDisjointSetsIsTheirUnion() {
            final RealSet far = RealSet.ofValues(10);
            assertEquals(zeroToTwo.union(far), zeroToTwo.symmetricDifference(far));
        }

        @Test
        void complementInAUniverse() {
            assertEquals(RealSet.of(Range.openClosed(2, 3)), zeroToTwo.complementIn(zeroToThree));
        }

        @Test
        void complementInTheRealsIsTheComplement() {
            assertEquals(zeroToTwo.complement(), zeroToTwo.complementIn(RealSet.all()));
        }

        @Test
        void complementOfTheUniverseIsEmptyAndOfTheEmptySetIsTheUniverse() {
            assertTrue(zeroToThree.complementIn(zeroToThree).isEmpty());
            assertEquals(zeroToThree, RealSet.empty().complementIn(zeroToThree));
        }

        @Test
        void complementOutsideTheUniverseThrows() {
            final IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> oneToThree.complementIn(zeroToTwo));
            assertEquals("[1.0, 3.0] is not a subset of the universe [0.0, 2.0]", error.getMessage());
        }

        @Test
        void subset() {
            assertTrue(zeroToTwo.isSubsetOf(zeroToThree));
            assertTrue(zeroToTwo.isSubsetOf(zeroToTwo));
            assertTrue(RealSet.empty().isSubsetOf(zeroToTwo));
            assertFalse(zeroToTwo.isSubsetOf(oneToThree));
            assertFalse(zeroToThree.isSubsetOf(zeroToTwo));
        }

        @Test
        void properSubset() {
            assertTrue(zeroToTwo.isProperSubsetOf(zeroToThree));
            assertTrue(RealSet.of(Range.open(0, 2)).isProperSubsetOf(zeroToTwo));
            assertFalse(zeroToTwo.isProperSubsetOf(zeroToTwo));
            assertFalse(zeroToTwo.isProperSubsetOf(oneToThree));
            assertFalse(RealSet.empty().isProperSubsetOf(RealSet.empty()));
        }

        @Test
        void superset() {
            assertTrue(zeroToThree.isSupersetOf(zeroToTwo));
            assertTrue(zeroToTwo.isSupersetOf(zeroToTwo));
            assertTrue(zeroToTwo.isSupersetOf(RealSet.empty()));
            assertFalse(zeroToTwo.isSupersetOf(oneToThree));
        }

        @Test
        void properSuperset() {
            assertTrue(RealSet.all().isProperSupersetOf(zeroToThree));
            assertFalse(zeroToThree.isProperSupersetOf(zeroToThree));
            assertFalse(zeroToTwo.isProperSupersetOf(zeroToThree));
        }

        @Test
        void disjoint() {
            assertTrue(zeroToTwo.isDisjointFrom(RealSet.of(Range.open(2, 3))));
            assertFalse(zeroToTwo.isDisjointFrom(RealSet.of(Range.closed(2, 3))));
            assertFalse(zeroToTwo.isDisjointFrom(oneToThree));
            assertTrue(zeroToTwo.isDisjointFrom(RealSet.empty()));
        }
    }

    @Nested
    class Bounds {

        @Test
        void supremumAndInfimumIgnoreWhetherTheBoundIsIncluded() {
            final RealSet set = RealSet.of(Range.openClosed(-2, 0), Range.closedOpen(3, 4));
            assertEquals(-2, set.infimum());
            assertEquals(4, set.supremum());
        }

        @Test
        void unboundedSetsHaveInfiniteBounds() {
            assertEquals(-INF, RealSet.all().infimum());
            assertEquals(INF, RealSet.all().supremum());
        }

        @Test
        void emptySetHasNoBounds() {
            assertThrows(ArithmeticException.class, () -> RealSet.empty().supremum());
            assertThrows(ArithmeticException.class, () -> RealSet.empty().infimum());
        }
    }

    @Nested
    class Equality {

        @Test
        void setsWithTheSameValuesAreEqualHoweverTheyWereBuilt() {
            final RealSet merged = RealSet.of(Range.closed(0, 2));
            final RealSet pieces = RealSet.of(Range.closedOpen(0, 1), Range.singleton(1.0), Range.openClosed(1, 2));
            assertEquals(merged, pieces);
            assertEquals(merged.hashCode(), pieces.hashCode());
        }

        @Test
        void negativeZeroBoundEqualsZeroBound() {
            final RealSet negativeZero = RealSet.of(new Range(-0.0, 1.0, true, true));
            final RealSet zero = RealSet.of(Range.closed(0, 1));
            assertEquals(zero, negativeZero);
            assertEquals(zero.hashCode(), negativeZero.hashCode());
        }

        @Test
        void setsWithDifferentValuesAreNotEqual() {
            assertNotEquals(RealSet.of(Range.closed(0, 1)), RealSet.of(Range.closedOpen(0, 1)));
            assertNotEquals(RealSet.empty(), RealSet.all());
        }

        @Test
        void isNotEqualToOtherTypes() {
            assertNotEquals(RealSet.of(Range.closed(0, 1)), List.of(Range.closed(0, 1)));
            assertNotEquals(null, RealSet.empty());
        }

        @Test
        void partOfTheLineIsNotAll() {
            assertFalse(RealSet.of(Range.lessThan(0), Range.greaterThan(0)).isAll());
        }
    }

    @Nested
    class Printing {

        @Test
        void emptySet() {
            assertEquals("∅", RealSet.empty().toString());
        }

        @Test
        void wholeLine() {
            assertEquals("(-∞, ∞)", RealSet.all().toString());
        }

        @Test
        void intervalsAndValuesJoinedByUnion() {
            final RealSet set = RealSet.of(Range.lessThan(0), Range.singleton(1.0), Range.closedOpen(2, 3), Range.openClosed(4, 5));
            assertEquals("(-∞, 0.0) ∪ {1.0} ∪ [2.0, 3.0) ∪ (4.0, 5.0]", set.toString());
        }

        @Test
        void negativeZeroPrintsAsZero() {
            assertEquals("{0.0}", RealSet.of(new Range(-0.0, -0.0, true, true)).toString());
        }
    }

    @Test
    void manyRandomSetsObeyDeMorgansLaws() {
        final Random random = new Random(42);
        for (int i = 0; i < 200; i++) {
            final RealSet a = randomSet(random);
            final RealSet b = randomSet(random);
            assertEquals(a.union(b).complement(), a.complement().intersection(b.complement()));
            assertEquals(a.intersection(b).complement(), a.complement().union(b.complement()));
            assertEquals(a.difference(b), a.intersection(b.complement()));
            assertTrue(a.union(b).containsAll(a));
            assertTrue(a.containsAll(a.intersection(b)));
        }
    }

    private static RealSet randomSet(final Random random) {
        final List<Range> ranges = new ArrayList<>();
        final int count = random.nextInt(4);
        for (int i = 0; i < count; i++) {
            final double[] bounds = {random.nextInt(10), random.nextInt(10)};
            Arrays.sort(bounds);
            if (bounds[0] == bounds[1]) {
                ranges.add(Range.singleton(bounds[0]));
            } else {
                final double lower = random.nextInt(8) == 0 ? -INF : bounds[0];
                final double upper = random.nextInt(8) == 0 ? INF : bounds[1];
                ranges.add(new Range(lower, upper, Double.isFinite(lower) && random.nextBoolean(),
                        Double.isFinite(upper) && random.nextBoolean()));
            }
        }
        return RealSet.of(ranges);
    }
}
