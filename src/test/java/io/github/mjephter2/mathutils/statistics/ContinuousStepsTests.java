package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContinuousStepsTests {

    private static final double INFINITY = Double.POSITIVE_INFINITY;
    private static final UniformDistribution BUS = new UniformDistribution(0, 10);
    private static final ExponentialDistribution CALLS = new ExponentialDistribution(4);
    private static final NormalDistribution SCORES = new NormalDistribution(100, 15);

    private static List<String> rules(final Solution<?> solution) {
        return solution.steps().stream().map(Step::rule).toList();
    }

    private static List<String> latex(final Solution<?> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    @Test
    void everyAnswerIsTheOneWithoutSteps() {
        final double[] values = {-INFINITY, -1, 0, 0.5, 3, 10, 100, 120.5, INFINITY};
        for (final ContinuousDistribution distribution : List.of(BUS, CALLS, SCORES)) {
            for (final double low : values) {
                assertEquals(distribution.probabilityAtMost(low), distribution.probabilityAtMostWithSteps(low).result());
                assertEquals(distribution.probabilityAtLeast(low),
                        distribution.probabilityAtLeastWithSteps(low).result());
                for (final double high : values) {
                    assertEquals(distribution.probabilityBetween(low, high),
                            distribution.probabilityBetweenWithSteps(low, high).result());
                }
            }
            for (int i = 0; i <= 20; i++) {
                assertEquals(distribution.quantile(i / 20.0), distribution.quantileWithSteps(i / 20.0).result());
            }
        }
    }

    @Test
    void rangesWithoutLengthHaveProbabilityZero() {
        for (final ContinuousDistribution distribution : List.of(BUS, CALLS, SCORES)) {
            assertEquals(List.of("P(X = 2) = 0"), latex(distribution.probabilityBetweenWithSteps(2, 2)));
            assertEquals(List.of("P(3 \\le X \\le 2) = 0"), latex(distribution.probabilityBetweenWithSteps(3, 2)));
        }
    }

    @Test
    void rangesWithNoEndsAlwaysHold() {
        for (final ContinuousDistribution distribution : List.of(BUS, CALLS, SCORES)) {
            assertEquals(List.of("P(-\\infty \\le X \\le \\infty) = 1"),
                    latex(distribution.probabilityBetweenWithSteps(-INFINITY, INFINITY)));
        }
    }

    @Test
    void rejectsWhatIsNotANumberOrAProbability() {
        for (final ContinuousDistribution distribution : List.of(BUS, CALLS, SCORES)) {
            assertThrows(IllegalArgumentException.class, () -> distribution.probabilityAtMostWithSteps(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> distribution.probabilityAtLeastWithSteps(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> distribution.quantileWithSteps(1.5));
        }
    }

    @Nested
    class Uniform {

        @Test
        void aRangeInside() {
            assertEquals(List.of("P(2 \\le X \\le \\frac{9}{2}) = \\frac{\\frac{9}{2} - 2}{10 - 0} = \\frac{1}{4} = 0.25"),
                    latex(BUS.probabilityBetweenWithSteps(2, 4.5)));
        }

        @Test
        void onlyThePartInsideCounts() {
            assertEquals(List.of("P(X \\ge 7) = P(7 \\le X \\le 10)",
                    "P(X \\ge 7) = \\frac{10 - 7}{10 - 0} = \\frac{3}{10} = 0.3"), latex(BUS.probabilityAtLeastWithSteps(7)));
            assertEquals("P(-3 \\le X \\le 2) = P(0 \\le X \\le 2)",
                    latex(BUS.probabilityBetweenWithSteps(-3, 2)).get(0));
            assertEquals(List.of("P(X \\ge 12) = 0"), latex(BUS.probabilityAtLeastWithSteps(12)));
            assertEquals(List.of("P(X \\le 12) = 1"), latex(BUS.probabilityAtMostWithSteps(12)));
        }

        @Test
        void quantilesFromANegativeEnd() {
            assertEquals(List.of("x = -2 + \\frac{1}{10} \\cdot \\left(10 - \\left(-2\\right)\\right) = -\\frac{4}{5} = -0.8"),
                    latex(new UniformDistribution(-2, 10).quantileWithSteps(0.1)));
        }
    }

    @Nested
    class Exponential {

        @Test
        void oneSideOfAValue() {
            assertEquals(List.of("P(X \\ge \\frac{1}{2}) = e^{-4 \\cdot \\frac{1}{2}}",
                    "P(X \\ge \\frac{1}{2}) = e^{-2} \\approx 0.1353"), latex(CALLS.probabilityAtLeastWithSteps(0.5)));
            assertEquals(List.of("P(X \\le \\frac{1}{2}) = 1 - e^{-4 \\cdot \\frac{1}{2}}",
                    "P(X \\le \\frac{1}{2}) = 1 - e^{-2} \\approx 0.8647"), latex(CALLS.probabilityAtMostWithSteps(0.5)));
        }

        @Test
        void aRange() {
            assertEquals(List.of("P(1 \\le X \\le 2) = e^{-4 \\cdot 1} - e^{-4 \\cdot 2}",
                    "P(1 \\le X \\le 2) \\approx 0.01798"), latex(CALLS.probabilityBetweenWithSteps(1, 2)));
        }

        @Test
        void nothingLiesBelowZero() {
            assertEquals(List.of("exponential.inside", "exponential.atMost", "continuous.workOut"),
                    rules(CALLS.probabilityBetweenWithSteps(-3, 2)));
            assertEquals(List.of("P(X \\le -1) = 0"), latex(CALLS.probabilityAtMostWithSteps(-1)));
            assertEquals(List.of("P(X \\ge -1) = 1"), latex(CALLS.probabilityAtLeastWithSteps(-1)));
        }

        @Test
        void quantiles() {
            assertEquals(List.of("1 - e^{-4 x} = \\frac{1}{2}", "e^{-4 x} = \\frac{1}{2}",
                    "x = -\\frac{\\ln\\left(\\frac{1}{2}\\right)}{4} = \\frac{\\ln 2}{4} \\approx 0.1733"),
                    latex(CALLS.quantileWithSteps(0.5)));
            assertEquals("e^{-x} = \\frac{1}{2}", latex(new ExponentialDistribution(1).quantileWithSteps(0.5)).get(1));
            assertEquals(List.of("x = \\infty"), latex(CALLS.quantileWithSteps(1)));
        }
    }

    @Nested
    class Normal {

        @Test
        void oneSideOfAValue() {
            assertEquals(List.of("z = \\frac{130 - 100}{15} = 2", "P(X \\le 130) = \\Phi(z) \\approx 0.9772"),
                    latex(SCORES.probabilityAtMostWithSteps(130)));
            assertEquals(List.of("z = \\frac{130 - 100}{15} = 2", "P(X \\ge 130) = 1 - \\Phi(z) \\approx 0.02275"),
                    latex(SCORES.probabilityAtLeastWithSteps(130)));
            assertEquals("P(X \\ge 100) = 1 - \\Phi(z) = \\frac{1}{2} = 0.5",
                    latex(SCORES.probabilityAtLeastWithSteps(100)).get(1));
        }

        @Test
        void aRange() {
            assertEquals(List.of("z_1 = \\frac{85 - 100}{15} = -1", "z_2 = \\frac{130 - 100}{15} = 2",
                    "P(85 \\le X \\le 130) = \\Phi(z_2) - \\Phi(z_1) \\approx 0.8186"),
                    latex(SCORES.probabilityBetweenWithSteps(85, 130)));
        }

        @Test
        void quantiles() {
            assertEquals(List.of("\\Phi(z) = \\frac{9}{10}, \\quad z \\approx 1.282", "x = 100 + 1.282 \\cdot 15 \\approx 119.2"),
                    latex(SCORES.quantileWithSteps(0.9)));
            assertEquals("x = 100 + \\left(-1.282\\right) \\cdot 15 \\approx 80.78",
                    latex(SCORES.quantileWithSteps(0.1)).get(1));
            assertEquals(List.of("\\Phi(z) = \\frac{1}{2}, \\quad z = 0", "x = 100 + 0 \\cdot 15 = 100"),
                    latex(SCORES.quantileWithSteps(0.5)));
            assertEquals(List.of("x = -\\infty"), latex(SCORES.quantileWithSteps(0)));
        }

        @Test
        void aProbabilityTooSmallForADoubleIsNotZero() {
            assertEquals("P(X \\ge 1000) = 1 - \\Phi(z) < 10^{-300}",
                    latex(SCORES.probabilityAtLeastWithSteps(1000)).get(1));
            assertEquals("P(1000 \\le X \\le 1001) = \\Phi(z_2) - \\Phi(z_1) < 10^{-300}",
                    latex(SCORES.probabilityBetweenWithSteps(1000, 1001)).get(2));
        }

        @Test
        void aStandardDeviationWithARoot() {
            final ExactNumber root = ExactNumber.of(2).sqrt().orElseThrow();
            assertEquals(List.of("z = \\frac{1 - 0}{\\sqrt{2}} = \\frac{\\sqrt{2}}{2} \\approx 0.7071",
                    "P(X \\le 1) = \\Phi(z) \\approx 0.7602"),
                    latex(new NormalDistribution(ExactNumber.ZERO, root).probabilityAtMostWithSteps(1)));
        }

        @Test
        void aQuantileThatRoundsToZero() {
            final double z = new NormalDistribution(0, 1).quantile(0.9);
            assertEquals("x = " + ExactNumber.of(-z).toLatex() + " + 1.282 \\cdot 1 \\approx 0",
                    latex(new NormalDistribution(-z, 1).quantileWithSteps(0.9)).get(1));
        }

        @Test
        void aStandardDeviationWithASquareRoot() {
            final ExactNumber root = ExactNumber.of(2).sqrt().orElseThrow();
            assertEquals("x = 0 + 0 \\cdot \\sqrt{2} = 0",
                    latex(new NormalDistribution(ExactNumber.ZERO, root).quantileWithSteps(0.5)).get(1));
            assertEquals("x = 0 + 0 \\cdot \\left(1 + \\sqrt{2}\\right) = 0",
                    latex(new NormalDistribution(ExactNumber.ZERO, root.add(ExactNumber.ONE)).quantileWithSteps(0.5))
                            .get(1));
        }
    }

    @Nested
    class StudentT {

        private static final StudentTDistribution FOUR = new StudentTDistribution(4);

        @Test
        void probabilitiesAreLookedUp() {
            final Solution<Double> solution = FOUR.probabilityAtLeastWithSteps(2);
            assertEquals(List.of("P(X \\ge 2) \\approx 0.05806"), latex(solution));
            assertEquals("The probabilities of Student's t distribution have no simple formula. Look this one up in a "
                    + "table for 4 degrees of freedom, or use a calculator.", Explanations.of(solution.steps().get(0)));
            assertEquals(List.of("P(0 \\le X \\le 2) \\approx 0.4419"), latex(FOUR.probabilityBetweenWithSteps(0, 2)));
            assertEquals(List.of("P(-2 \\le X \\le 0) \\approx 0.4419"), latex(FOUR.probabilityBetweenWithSteps(-2, 0)));
        }

        @Test
        void halfLiesOnEachSideOfZero() {
            assertEquals(List.of("P(X \\ge 0) = \\frac{1}{2} = 0.5"), latex(FOUR.probabilityAtLeastWithSteps(0)));
            assertEquals(List.of("P(X \\le 0) = \\frac{1}{2} = 0.5"), latex(FOUR.probabilityAtMostWithSteps(0)));
        }

        @Test
        void everyValueIsCertain() {
            assertEquals("continuous.certain", FOUR.probabilityBetweenWithSteps(Double.NEGATIVE_INFINITY,
                    Double.POSITIVE_INFINITY).steps().get(0).rule());
        }

        @Test
        void quantiles() {
            assertEquals(List.of("x \\approx 2.776"), latex(FOUR.quantileWithSteps(0.975)));
            assertEquals(List.of("x = 0"), latex(FOUR.quantileWithSteps(0.5)));
        }
    }

    @Nested
    class ChiSquared {

        private static final ChiSquaredDistribution THREE = new ChiSquaredDistribution(3);

        @Test
        void probabilitiesAreLookedUp() {
            final Solution<Double> solution = THREE.probabilityAtLeastWithSteps(7.815);
            assertEquals(List.of("P(X \\ge \\frac{1563}{200}) \\approx 0.04999"), latex(solution));
            assertEquals("Look this probability up in a table of the chi-squared distribution for 3 degrees of freedom, "
                    + "or use a calculator.", Explanations.of(solution.steps().get(0)));
            assertEquals(List.of("P(-1 \\le X \\le 2) \\approx 0.4276"), latex(THREE.probabilityBetweenWithSteps(-1, 2)));
        }

        @Test
        void neverAndAlways() {
            assertEquals(List.of("P(X \\le 0) = 0"), latex(THREE.probabilityAtMostWithSteps(0)));
            assertEquals(List.of("P(X \\ge -1) = 1"), latex(THREE.probabilityAtLeastWithSteps(-1)));
        }

        @Test
        void quantiles() {
            assertEquals(List.of("x \\approx 7.815"), latex(THREE.quantileWithSteps(0.95)));
            assertEquals(List.of("x = 0"), latex(THREE.quantileWithSteps(0)));
        }
    }
}
