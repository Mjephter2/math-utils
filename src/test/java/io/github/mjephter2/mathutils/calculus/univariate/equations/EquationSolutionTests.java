package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquationSolutionTests {

    @Nested
    class Creation {

        @Test
        void noneHasNoRootsAndNoIntervals() {
            final EquationSolution none = EquationSolution.none();
            assertTrue(none.roots().isEmpty());
            assertEquals(RealSet.empty(), none.intervals());
            assertTrue(none.isEmpty());
            assertSame(none, EquationSolution.none());
        }

        @Test
        void rootsAreSortedWithTheirMultiplicities() {
            final EquationSolution solution = EquationSolution.ofRoots(Map.of(3.0, 1, -2.0, 2, 0.5, 1));
            assertEquals(List.of(-2.0, 0.5, 3.0), List.copyOf(solution.roots().keySet()));
            assertEquals(List.of(2, 1, 1), List.copyOf(solution.roots().values()));
            assertEquals(RealSet.empty(), solution.intervals());
            assertFalse(solution.isEmpty());
        }

        @Test
        void noRootsIsTheEmptySolution() {
            assertEquals(EquationSolution.none(), EquationSolution.ofRoots(Map.of()));
            assertTrue(EquationSolution.ofRoots(Map.of()).isEmpty());
        }

        @Test
        void negativeZeroIsStoredAsZero() {
            final EquationSolution solution = EquationSolution.ofRoots(Map.of(-0.0, 1));
            assertEquals(0, Double.compare(0.0, solution.roots().keySet().iterator().next()));
            assertEquals(EquationSolution.ofRoots(Map.of(0.0, 1)), solution);
        }

        @Test
        void zeroAndNegativeZeroAddTheirMultiplicities() {
            final Map<Double, Integer> roots = new HashMap<>();
            roots.put(0.0, 1);
            roots.put(-0.0, 2);
            assertEquals(Map.of(0.0, 3), EquationSolution.ofRoots(roots).roots());
        }

        @Test
        void everywhereOnKeepsTheIntervals() {
            final RealSet intervals = RealSet.of(Range.atLeast(1));
            final EquationSolution solution = EquationSolution.everywhereOn(intervals);
            assertTrue(solution.roots().isEmpty());
            assertEquals(intervals, solution.intervals());
            assertFalse(solution.isEmpty());
        }

        @Test
        void everywhereOnTheEmptySetIsTheEmptySolution() {
            assertEquals(EquationSolution.none(), EquationSolution.everywhereOn(RealSet.empty()));
        }

        @Test
        void changingTheMapPassedInDoesNotChangeTheSolution() {
            final Map<Double, Integer> roots = new HashMap<>(Map.of(1.0, 1));
            final EquationSolution solution = EquationSolution.ofRoots(roots);
            roots.put(2.0, 1);
            assertEquals(Map.of(1.0, 1), solution.roots());
        }

        @Test
        void rootsCannotBeChanged() {
            final Map<Double, Integer> roots = EquationSolution.ofRoots(Map.of(1.0, 1)).roots();
            assertThrows(UnsupportedOperationException.class, () -> roots.put(2.0, 1));
            assertThrows(UnsupportedOperationException.class, roots::clear);
        }
    }

    @Nested
    class InvalidInput {

        @Test
        void nullRootsAreRejected() {
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofRoots(null));
        }

        @Test
        void nullRootIsRejected() {
            final Map<Double, Integer> roots = new HashMap<>();
            roots.put(null, 1);
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofRoots(roots));
        }

        @Test
        void rootsThatAreNotFiniteAreRejected() {
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofRoots(Map.of(Double.NaN, 1)));
            assertThrows(IllegalArgumentException.class,
                    () -> EquationSolution.ofRoots(Map.of(Double.POSITIVE_INFINITY, 1)));
            assertThrows(IllegalArgumentException.class,
                    () -> EquationSolution.ofRoots(Map.of(Double.NEGATIVE_INFINITY, 1)));
        }

        @Test
        void nullMultiplicityIsRejected() {
            final Map<Double, Integer> roots = new HashMap<>();
            roots.put(1.0, null);
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofRoots(roots));
        }

        @Test
        void multiplicityBelowOneIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofRoots(Map.of(1.0, 0)));
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofRoots(Map.of(1.0, -1)));
        }

        @Test
        void nullIntervalsAreRejected() {
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.everywhereOn(null));
        }
    }

    @Nested
    class SolutionSet {

        @Test
        void rootsBecomeSinglePoints() {
            assertEquals(RealSet.ofValues(-2, 2), EquationSolution.ofRoots(Map.of(2.0, 1, -2.0, 1)).solutionSet());
        }

        @Test
        void intervalsAreKept() {
            assertEquals(RealSet.of(Range.greaterThan(0)),
                    EquationSolution.everywhereOn(RealSet.of(Range.greaterThan(0))).solutionSet());
        }

        @Test
        void noSolutionIsTheEmptySet() {
            assertEquals(RealSet.empty(), EquationSolution.none().solutionSet());
        }
    }

    @Nested
    class EqualityAndPrinting {

        @Test
        void equalWhenRootsAndIntervalsMatch() {
            final EquationSolution a = EquationSolution.ofRoots(Map.of(1.0, 1, 2.0, 2));
            final EquationSolution b = EquationSolution.ofRoots(new HashMap<>(Map.of(2.0, 2, 1.0, 1)));
            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
            assertEquals(a, a);
        }

        @Test
        void differentMultiplicitiesAreNotEqual() {
            assertNotEquals(EquationSolution.ofRoots(Map.of(1.0, 1)), EquationSolution.ofRoots(Map.of(1.0, 2)));
        }

        @Test
        void differentIntervalsAreNotEqual() {
            assertNotEquals(EquationSolution.everywhereOn(RealSet.all()),
                    EquationSolution.everywhereOn(RealSet.of(Range.atLeast(0))));
        }

        @Test
        void notEqualToOtherTypes() {
            assertNotEquals(EquationSolution.none(), RealSet.empty());
            assertNotEquals(null, EquationSolution.none());
        }

        @Test
        void printsNothingAsTheEmptySet() {
            assertEquals("∅", EquationSolution.none().toString());
        }

        @Test
        void printsRootsWithMultiplicitiesAboveOne() {
            assertEquals("{-2.0, 0.0 (×2)}", EquationSolution.ofRoots(Map.of(-2.0, 1, 0.0, 2)).toString());
        }

        @Test
        void printsIntervals() {
            assertEquals(RealSet.all().toString(), EquationSolution.everywhereOn(RealSet.all()).toString());
        }
    }

    @Nested
    class ExactRoots {

        private final ExactNumber root2 = ExactNumber.of(2L).sqrt().orElseThrow();

        @Test
        void powersAreKeptAsExactValuesButNotAsExactRoots() {
            final ExactValue e2 = ExactPower.exp(ExactNumber.of(2));
            final Map<ExactValue, Integer> roots = new HashMap<>();
            roots.put(e2, 1);
            roots.put(root2, 1);
            final EquationSolution solution = EquationSolution.ofExactValues(roots);
            assertEquals(Map.of(Math.sqrt(2), 1, Math.exp(2), 1), solution.roots());
            assertEquals(Map.of(Math.sqrt(2), root2, Math.exp(2), e2), solution.exactValues());
            assertEquals(Map.of(Math.sqrt(2), root2), solution.exactRoots());
            assertEquals("{√2, e^2}", solution.toString());
            assertThrows(UnsupportedOperationException.class, () -> solution.exactValues().clear());
        }

        @Test
        void exactValuesNeedValidRootsAndMultiplicities() {
            final ExactValue e2 = ExactPower.exp(ExactNumber.of(2));
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactValues(null));
            final Map<ExactValue, Integer> nullRoot = new HashMap<>();
            nullRoot.put(null, 1);
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactValues(nullRoot));
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactValues(Map.of(e2, 0)));
            final Map<ExactValue, Integer> nullMultiplicity = new HashMap<>();
            nullMultiplicity.put(e2, null);
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactValues(nullMultiplicity));
            final ExactValue tooLarge = ExactPower.exp(ExactNumber.of(1000));
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactValues(Map.of(tooLarge, 1)));
        }

        @Test
        void manyPowerRootsAreKeptInOrder() {
            final Map<ExactValue, Integer> roots = new HashMap<>();
            for (int k = 1; k <= 100_000; k++) {
                roots.put(ExactPower.exp(ExactNumber.fraction(k, 100_000)), 1);
            }
            final EquationSolution solution = EquationSolution.ofExactValues(roots);
            assertEquals(100_000, solution.exactValues().size());
            assertTrue(solution.exactRoots().isEmpty());
            assertEquals(Math.exp(1e-5), solution.roots().keySet().iterator().next(), 1e-15);
        }

        @Test
        void eachRootIsKeptAsTheNearestDoubleAndExactly() {
            final EquationSolution solution = EquationSolution.ofExactRoots(Map.of(root2, 1, ExactNumber.fraction(1, 3), 2));
            assertEquals(Map.of(1.0 / 3, 2, Math.sqrt(2), 1), solution.roots());
            assertEquals(Map.of(1.0 / 3, ExactNumber.fraction(1, 3), Math.sqrt(2), root2), solution.exactRoots());
            assertEquals(List.of(1.0 / 3, Math.sqrt(2)), List.copyOf(solution.exactRoots().keySet()));
            assertTrue(solution.intervals().isEmpty());
        }

        @Test
        void noExactRootsIsTheEmptySolution() {
            final EquationSolution solution = EquationSolution.ofExactRoots(Map.of());
            assertTrue(solution.isEmpty());
            assertEquals(EquationSolution.none(), solution);
        }

        @Test
        void solutionsFromDoublesHaveNoExactRoots() {
            assertTrue(EquationSolution.ofRoots(Map.of(1.0, 1)).exactRoots().isEmpty());
            assertTrue(EquationSolution.none().exactRoots().isEmpty());
            assertTrue(EquationSolution.everywhereOn(RealSet.all()).exactRoots().isEmpty());
        }

        @Test
        void exactRootsWithTheSameNearestDoubleAreOneRoot() {
            final ExactNumber third = ExactNumber.fraction(1, 3);
            final ExactNumber closeToAThird = ExactNumber.of(new BigDecimal("0.33333333333333333333"));
            final Map<ExactNumber, Integer> roots = new LinkedHashMap<>();
            roots.put(third, 1);
            roots.put(closeToAThird, 2);
            final EquationSolution solution = EquationSolution.ofExactRoots(roots);
            assertEquals(Map.of(1.0 / 3, 3), solution.roots());
            assertEquals(Map.of(1.0 / 3, third), solution.exactRoots());
        }

        @Test
        void exactZeroIsStoredAsZero() {
            final EquationSolution solution = EquationSolution.ofExactRoots(Map.of(ExactNumber.ZERO, 1));
            assertEquals(0.0, solution.roots().keySet().iterator().next());
            assertEquals(Double.doubleToLongBits(0.0),
                    Double.doubleToLongBits(solution.exactRoots().keySet().iterator().next()));
        }

        @Test
        void exactRootsCannotBeChanged() {
            final Map<Double, ExactNumber> exact = EquationSolution.ofExactRoots(Map.of(root2, 1)).exactRoots();
            assertThrows(UnsupportedOperationException.class, () -> exact.put(1.0, ExactNumber.ONE));
        }

        @Test
        void badExactRootsAreRejected() {
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactRoots(null));
            final Map<ExactNumber, Integer> nullRoot = new HashMap<>();
            nullRoot.put(null, 1);
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactRoots(nullRoot));
            final Map<ExactNumber, Integer> nullMultiplicity = new HashMap<>();
            nullMultiplicity.put(root2, null);
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactRoots(nullMultiplicity));
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactRoots(Map.of(root2, 0)));
            final ExactNumber huge = ExactNumber.of(new BigDecimal("1e400"));
            assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofExactRoots(Map.of(huge, 1)));
        }

        @Test
        void exactValuesDoNotCountForEquality() {
            final EquationSolution exact = EquationSolution.ofExactRoots(Map.of(root2, 1));
            final EquationSolution approximate = EquationSolution.ofRoots(Map.of(Math.sqrt(2), 1));
            assertEquals(approximate, exact);
            assertEquals(approximate.hashCode(), exact.hashCode());
        }

        @Test
        void printsExactRootsExactlyAndOthersAsDoubles() {
            assertEquals("{-√2, 1/3 (×2), √2}", EquationSolution.ofExactRoots(
                    Map.of(root2, 1, root2.negate(), 1, ExactNumber.fraction(1, 3), 2)).toString());
            assertEquals("{1.0}", EquationSolution.ofRoots(Map.of(1.0, 1)).toString());
        }

        @Test
        void manyExactRootsAreQuickToBuild() {
            final Map<ExactNumber, Integer> roots = new HashMap<>();
            for (int i = 1; i <= 50_000; i++) {
                roots.put(ExactNumber.fraction(i, 7), 1);
            }
            final EquationSolution solution = EquationSolution.ofExactRoots(roots);
            assertEquals(50_000, solution.roots().size());
            assertEquals(ExactNumber.fraction(1, 7), solution.exactRoots().get(1.0 / 7));
        }
    }

    @Nested
    class Solving {

        @Test
        void solvingTwiceGivesEqualAnswersAndLeavesTheEquationUnchanged() {
            final PolynomialFunction p = new PolynomialFunction(
                    new LinkedList<>(List.of(new PolynomialTerm(1, "x", 2), new PolynomialTerm(-4, "x", 0))), "p", "x");
            final PolynomialEquation equation = new PolynomialEquation(p, PolynomialFunction.constant(0, "z", "x"));
            final PolynomialFunction left = equation.getLeftSide();
            final EquationSolution first = equation.solve();
            assertEquals(first, equation.solve());
            assertEquals(left, equation.getLeftSide());
            assertEquals(EquationSolution.ofRoots(Map.of(-2.0, 1, 2.0, 1)), first);
        }

        @Test
        void manyRootsStaySortedAndQuickToBuild() {
            final Map<Double, Integer> roots = new HashMap<>();
            for (int i = 0; i < 200_000; i++) {
                roots.put((double) (i * 7919 % 200_000), 1 + i % 3);
            }
            final EquationSolution solution = EquationSolution.ofRoots(roots);
            assertEquals(200_000, solution.roots().size());
            assertEquals(0.0, solution.roots().keySet().iterator().next());
            assertEquals(200_000, solution.solutionSet().getIntervals().size());
        }
    }
}
