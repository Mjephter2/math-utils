package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for a family of roots first + k·period, and for equation solutions made of families.
 */
class RootFamilyTests {

    private static ExactValue piTimes(final long numerator, final long denominator) {
        return ExactPower.pi().times(ExactNumber.fraction(numerator, denominator)).orElseThrow();
    }

    @Test
    void movesTheFirstRootIntoThePeriod() {
        final RootFamily family = RootFamily.of(piTimes(13, 6), piTimes(2, 1));
        assertEquals(Math.PI / 6, family.first(), 1e-12);
        assertEquals(2 * Math.PI, family.period(), 1e-12);
        assertEquals("π/6 + 2kπ", family.toString());
        assertEquals("\\frac{\\pi}{6} + 2k\\pi", family.toLatex());
        assertEquals(Optional.of(piTimes(1, 6)), family.exactFirst());
        assertEquals("5π/6 + 2kπ", RootFamily.of(piTimes(-7, 6), piTimes(2, 1)).toString());
        assertEquals(1, RootFamily.of(-5, 2).first(), 1e-12);
    }

    @Test
    void writesTheMultipleOfThePeriodWithKAfterItsNumerator() {
        assertEquals("kπ", RootFamily.of(ExactNumber.of(0), ExactPower.pi()).toString());
        assertEquals("2kπ/3", RootFamily.of(ExactNumber.of(0), piTimes(2, 3)).toString());
        assertEquals("\\frac{2k\\pi}{3}", RootFamily.of(ExactNumber.of(0), piTimes(2, 3)).toLatex());
        assertEquals("1/3 + 2k", RootFamily.of(ExactNumber.fraction(1, 3), ExactNumber.of(2)).toString());
        assertEquals("k/2", RootFamily.of(ExactNumber.of(0), ExactNumber.fraction(1, 2)).toString());
        assertEquals("\\frac{k}{2}", RootFamily.of(ExactNumber.of(0), ExactNumber.fraction(1, 2)).toLatex());
        final ExactValue root2 = ExactNumber.of(2).sqrt().orElseThrow();
        assertEquals("k·√2", RootFamily.of(ExactNumber.of(0), root2).toString());
        assertEquals("k \\cdot \\sqrt{2}", RootFamily.of(ExactNumber.of(0), root2).toLatex());
    }

    @Test
    void writesAnInexactFirstRootOrPeriodRounded() {
        assertEquals("0.3398… + 2kπ", RootFamily.of(Math.asin(1.0 / 3), piTimes(2, 1)).toString());
        assertEquals("0.3398\\ldots + 2k\\pi", RootFamily.of(Math.asin(1.0 / 3), piTimes(2, 1)).toLatex());
        assertEquals("0.5… + k·1.2346…", RootFamily.of(0.5, 1.2345678).toString());
        assertEquals(Optional.empty(), RootFamily.of(0.5, 1.2345678).exactPeriod());
        assertEquals(Optional.empty(), RootFamily.of(0.5, 1.2345678).exactRoot(3));
    }

    @Test
    void keepsTheFirstRootAsADoubleWhenItCannotBeMovedExactly() {
        final ExactValue ln30 = io.github.mjephter2.mathutils.core.ExactLogarithm.ln(ExactNumber.of(30)).orElseThrow();
        final RootFamily family = RootFamily.of(ln30, ExactPower.pi());
        assertEquals(Math.log(30) - Math.PI, family.first(), 1e-12);
        assertEquals(Optional.empty(), family.exactFirst());
        final ExactValue ln2 = io.github.mjephter2.mathutils.core.ExactLogarithm.ln(ExactNumber.of(2)).orElseThrow();
        final RootFamily byLogs = RootFamily.of(ExactNumber.of(0), ln2);
        assertEquals(Optional.of(ln2), byLogs.exactPeriod());
        assertEquals("k·" + ln2, byLogs.toString());
    }

    @Test
    void givesTheKthRootExactly() {
        final RootFamily family = RootFamily.of(piTimes(1, 6), piTimes(2, 1));
        assertEquals(Optional.of(piTimes(13, 6)), family.exactRoot(1));
        assertEquals(Optional.of(piTimes(-11, 6)), family.exactRoot(-1));
        assertEquals(Optional.of(piTimes(1, 6)), family.exactRoot(0));
    }

    @Test
    void listsTheRootsInAWindow() {
        final RootFamily family = RootFamily.of(piTimes(1, 2), ExactPower.pi());
        final List<Double> roots = family.rootsIn(Range.closed(-5, 5));
        assertEquals(4, roots.size());
        assertEquals(-3 * Math.PI / 2, roots.get(0), 1e-12);
        assertEquals(3 * Math.PI / 2, roots.get(3), 1e-12);
        assertEquals(List.of(0.0), RootFamily.of(0, 10).rootsIn(Range.closed(0, 1)));
        assertEquals(List.of(), RootFamily.of(0, 10).rootsIn(Range.open(0, 1)));
        assertEquals(List.of(), RootFamily.of(0, 10).rootsIn(Range.closed(1, 2)));
    }

    @Test
    void refusesTooManyRootsOrAnEndlessWindow() {
        final RootFamily family = RootFamily.of(0, 1e-3);
        assertEquals(RootFamily.MAX_LISTED, family.rootsIn(Range.closed(0, 99.9995)).size());
        assertThrows(IllegalArgumentException.class, () -> family.rootsIn(Range.closed(0, 1000)));
        assertThrows(IllegalArgumentException.class, () -> family.rootsIn(Range.atLeast(0)));
        assertThrows(IllegalArgumentException.class, () -> family.rootsIn(null));
    }

    @Test
    void listsOneHundredThousandRootsQuickly() {
        final List<Double> roots = assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> RootFamily.of(0.5, 1).rootsIn(Range.closed(0, 99_999)));
        assertEquals(99_999, roots.size());
    }

    @Test
    void refusesBadFirstRootsAndPeriods() {
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(0, 0));
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(0, -1));
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(Double.POSITIVE_INFINITY, 1));
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(0, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(0, (ExactValue) null));
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(null, ExactPower.pi()));
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(ExactNumber.of(0), null));
        assertThrows(IllegalArgumentException.class, () -> RootFamily.of(ExactNumber.of(0), ExactNumber.of(-1)));
    }

    @Test
    void comparesFamiliesByTheirValues() {
        final RootFamily family = RootFamily.of(piTimes(1, 6), piTimes(2, 1));
        assertEquals(family, RootFamily.of(Math.PI / 6, piTimes(2, 1)));
        assertEquals(family.hashCode(), RootFamily.of(Math.PI / 6, piTimes(2, 1)).hashCode());
        assertNotEquals(family, RootFamily.of(piTimes(1, 6), ExactPower.pi()));
        assertNotEquals(family, RootFamily.of(piTimes(1, 3), piTimes(2, 1)));
        assertNotEquals(family, "π/6 + 2kπ");
        assertEquals(family, family);
    }

    @Test
    void solutionsOfFamiliesAreSortedAndListTheirRoots() {
        final RootFamily second = RootFamily.of(piTimes(5, 6), piTimes(2, 1));
        final RootFamily first = RootFamily.of(piTimes(1, 6), piTimes(2, 1));
        final EquationSolution solution = EquationSolution.ofFamilies(List.of(second, first, second));
        assertEquals(List.of(first, second), solution.families());
        assertEquals("{π/6 + 2kπ, 5π/6 + 2kπ : k ∈ ℤ}", solution.toString());
        assertTrue(!solution.isEmpty());
        assertTrue(EquationSolution.ofFamilies(List.of()).isEmpty());
        assertEquals(solution, EquationSolution.ofFamilies(List.of(first, second)));
        assertEquals(solution.hashCode(), EquationSolution.ofFamilies(List.of(first, second)).hashCode());
        assertNotEquals(solution, EquationSolution.ofFamilies(List.of(first)));
        assertThrows(UnsupportedOperationException.class, solution::solutionSet);
        final RealSet roots = solution.rootsIn(Range.closed(0, 7));
        assertEquals(3, roots.getIntervals().size());
        assertEquals(Math.PI / 6, roots.getIntervals().get(0).getLowerBound(), 1e-12);
        assertEquals(13 * Math.PI / 6, roots.getIntervals().get(2).getLowerBound(), 1e-12);
        assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofFamilies(null));
        assertThrows(IllegalArgumentException.class, () -> EquationSolution.ofFamilies(java.util.Arrays.asList(first, null)));
        assertThrows(IllegalArgumentException.class, () -> solution.rootsIn(null));
    }

    @Test
    void otherSolutionsListTheirRootsInAWindow() {
        final EquationSolution solution = io.github.mjephter2.mathutils.parser.Functions.parseEquation("abs(x - 3) = 2").solve();
        final List<Double> roots = solution.rootsIn(Range.closed(-10, 10)).getIntervals().stream().map(Range::getLowerBound).toList();
        assertEquals(List.of(1.0, 5.0), roots);
        assertTrue(solution.rootsIn(Range.closed(2, 4)).getIntervals().isEmpty());
    }
}
