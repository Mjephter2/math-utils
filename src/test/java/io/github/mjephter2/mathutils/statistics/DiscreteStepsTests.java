package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DiscreteStepsTests {

    /** The sixes in ten rolls of a die. */
    private static final BinomialDistribution SIXES = new BinomialDistribution(10, ExactNumber.fraction(1, 6));
    /** The rolls until the first six. */
    private static final GeometricDistribution ROLLS = new GeometricDistribution(ExactNumber.fraction(1, 6));
    private static final PoissonDistribution CALLS = new PoissonDistribution(4);

    private static List<String> rules(final Solution<?> solution) {
        return solution.steps().stream().map(Step::rule).toList();
    }

    private static List<String> latex(final Solution<?> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    @Test
    void everyAnswerIsTheOneWithoutSteps() {
        for (final DiscreteDistribution distribution : List.of(SIXES, ROLLS, CALLS, new BinomialDistribution(3, 1),
                new BinomialDistribution(3, 0), new GeometricDistribution(1))) {
            for (int low = -1; low <= 12; low++) {
                assertEquals(distribution.probability(low), distribution.probabilityWithSteps(low).result());
                assertEquals(distribution.probabilityAtMost(low),
                        distribution.probabilityAtMostWithSteps(low).result());
                assertEquals(distribution.probabilityAtLeast(low),
                        distribution.probabilityAtLeastWithSteps(low).result());
                for (int high = low - 1; high <= 12; high++) {
                    assertEquals(distribution.probabilityBetween(low, high),
                            distribution.probabilityBetweenWithSteps(low, high).result());
                }
            }
        }
    }

    @Nested
    class Binomial {

        @Test
        void oneValue() {
            final Solution<ExactValue> solution = SIXES.probabilityWithSteps(3);
            assertEquals(List.of("binomial.formula", "binomial.ways", "probability.multiply"), rules(solution));
            assertEquals(List.of(
                    "P(X = 3) = \\binom{10}{3} \\cdot \\left(\\frac{1}{6}\\right)^{3} \\cdot \\left(\\frac{5}{6}\\right)^{7}",
                    "\\binom{10}{3} = \\frac{10!}{3! \\cdot 7!} = 120",
                    "P(X = 3) = \\frac{390625}{2519424} \\approx 0.155"), latex(solution));
        }

        @Test
        void aFewValuesAreAddedUpOneByOne() {
            final Solution<ExactValue> solution = SIXES.probabilityBetweenWithSteps(1, 2);
            assertEquals(List.of("probability.values", "probability.add"), rules(solution));
            assertEquals("P(1 \\le X \\le 2) = P(X = 1) + P(X = 2)", latex(solution).get(0));
            final List<Step> values = solution.steps().get(0).substeps();
            assertEquals(2, values.size());
            assertEquals("2", values.get(1).values().get("value"));
            assertEquals(3, values.get(1).substeps().size());
        }

        @Test
        void manyValuesAreOneSum() {
            assertEquals(10, new BinomialDistribution(100, 0.5).probabilityBetweenWithSteps(41, 50).steps().get(0)
                    .substeps().size());
            final Solution<ExactValue> solution = new BinomialDistribution(100, 0.5).probabilityBetweenWithSteps(40, 50);
            assertEquals(List.of("probability.formula"), rules(solution));
            assertEquals("P(40 \\le X \\le 50) = \\sum_{k=40}^{50} \\binom{100}{k} \\cdot \\left(\\frac{1}{2}\\right)^{k} "
                    + "\\cdot \\left(\\frac{1}{2}\\right)^{100 - k} \\approx 0.5222", latex(solution).get(0));
        }

        @Test
        void theSmallerSideIsWorkedOut() {
            final Solution<ExactValue> most = SIXES.probabilityAtLeastWithSteps(1);
            assertEquals(List.of("probability.complement", "probability.others", "probability.subtract"), rules(most));
            assertEquals("P(X \\ge 1) = 1 - P(X = 0)", latex(most).get(0));
            assertEquals("P(X \\ge 3) = 1 - P(X \\le 2)", latex(SIXES.probabilityAtLeastWithSteps(3)).get(0));
            assertEquals("P(X \\le 8) = 1 - P(X \\ge 9)", latex(SIXES.probabilityAtMostWithSteps(8)).get(0));
            assertEquals("P(X \\le 9) = 1 - P(X = 10)", latex(SIXES.probabilityAtMostWithSteps(9)).get(0));
            assertEquals("probability.values", rules(SIXES.probabilityAtMostWithSteps(4)).get(0));
            assertEquals("probability.values", rules(SIXES.probabilityAtLeastWithSteps(6)).get(0));
        }

        @Test
        void aRangeThatNeverOrAlwaysHolds() {
            assertEquals(List.of("P(X = 11) = 0"), latex(SIXES.probabilityWithSteps(11)));
            assertEquals(List.of("P(X \\ge 0) = 1"), latex(SIXES.probabilityAtLeastWithSteps(0)));
        }

        @Test
        void trialsThatAllHaveTheSameResult() {
            final BinomialDistribution certain = new BinomialDistribution(3, 1);
            assertEquals(List.of("probability.fixed", "probability.impossible"),
                    rules(certain.probabilityAtMostWithSteps(2)));
            assertEquals(List.of("X = 3", "P(X = 3) = 1"), latex(certain.probabilityWithSteps(3)));
        }
    }

    @Nested
    class Geometric {

        @Test
        void oneValue() {
            assertEquals(List.of("P(X = 3) = \\left(\\frac{5}{6}\\right)^{2} \\cdot \\frac{1}{6}",
                    "P(X = 3) = \\frac{25}{216} \\approx 0.1157"), latex(ROLLS.probabilityWithSteps(3)));
            assertEquals(List.of("P(X = 1) = \\frac{1}{6} \\approx 0.1667"), latex(ROLLS.probabilityWithSteps(1)));
        }

        @Test
        void ranges() {
            assertEquals(List.of("P(X \\le 4) = 1 - \\left(\\frac{5}{6}\\right)^{4}",
                    "P(X \\le 4) = \\frac{671}{1296} \\approx 0.5177"), latex(ROLLS.probabilityAtMostWithSteps(4)));
            assertEquals(List.of("P(X \\ge 4) = \\left(\\frac{5}{6}\\right)^{3}",
                    "P(X \\ge 4) = \\frac{125}{216} \\approx 0.5787"), latex(ROLLS.probabilityAtLeastWithSteps(4)));
            assertEquals(List.of("P(2 \\le X \\le 4) = P(X \\ge 2) - P(X \\ge 5)",
                    "P(2 \\le X \\le 4) = \\left(\\frac{5}{6}\\right)^{1} - \\left(\\frac{5}{6}\\right)^{4}",
                    "P(2 \\le X \\le 4) = \\frac{455}{1296} \\approx 0.3511"),
                    latex(ROLLS.probabilityBetweenWithSteps(2, 4)));
        }
    }

    @Nested
    class Poisson {

        @Test
        void oneValue() {
            assertEquals(List.of("P(X = 2) = \\frac{4^{2}}{2!} \\cdot e^{-4}", "P(X = 2) = 8e^{-4} \\approx 0.1465"),
                    latex(CALLS.probabilityWithSteps(2)));
        }

        @Test
        void atLeastIsWorkedOutFromTheValuesBelow() {
            final Solution<ExactValue> solution = CALLS.probabilityAtLeastWithSteps(2);
            assertEquals(List.of("P(X \\ge 2) = 1 - P(X \\le 1)", "P(X \\le 1) = 5e^{-4} \\approx 0.09158",
                    "P(X \\ge 2) = 1 - 5e^{-4} \\approx 0.9084"), latex(solution));
        }
    }

    @Nested
    class Answers {

        @Test
        void aShortDecimalIsEqual() {
            assertEquals(" = \\frac{1}{4} = 0.25", ProbabilityLatex.equal(ExactNumber.fraction(1, 4)));
            assertEquals(" = \\frac{1}{3} \\approx 0.3333", ProbabilityLatex.equal(ExactNumber.fraction(1, 3)));
        }

        @Test
        void aProbabilityTooSmallForADoubleIsNotZero() {
            assertEquals(" = e^{-3000} < 10^{-300}", ProbabilityLatex.equal(ExactPower.exp(ExactNumber.of(-3000))));
            assertEquals("P(X \\ge 300) < 10^{-300}",
                    latex(new PoissonDistribution(0.5).probabilityAtLeastWithSteps(300)).get(2));
        }

        @Test
        void smallAndLargeNumbersHaveAPowerOfTen() {
            assertEquals(" = \\frac{1}{30000} \\approx 3.333 \\cdot 10^{-5}",
                    ProbabilityLatex.equal(ExactNumber.fraction(1, 30_000)));
            assertEquals(List.of("\\binom{1000}{500} = \\frac{1000!}{500! \\cdot 500!} \\approx 2.703 \\cdot 10^{299}"),
                    latex(new BinomialDistribution(1000, 0.5).probabilityWithSteps(500)).subList(1, 2));
        }

        @Test
        void aNumberJustBelowOneDoesNotLookLikeOne() {
            assertEquals(" = \\frac{9999999}{10000000} = 0.9999999",
                    ProbabilityLatex.equal(ExactNumber.fraction(9_999_999, 10_000_000)));
            assertEquals("P(X \\ge 1) = 1 - e^{-100} \\approx 1",
                    latex(new PoissonDistribution(100).probabilityAtLeastWithSteps(1)).get(2));
        }
    }

    @Test
    @Timeout(10)
    void manyTrials() {
        assertEquals(1, new BinomialDistribution(5000, 0.5).probabilityBetweenWithSteps(100, 4900).totalSteps());
        assertEquals(2, ROLLS.probabilityAtLeastWithSteps(20_000).totalSteps());
        assertThrows(ArithmeticException.class, () -> ROLLS.probabilityWithSteps(Long.MAX_VALUE));
    }
}
