package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegressionLineTests {

    private static final PairedData STUDY = PairedData.of(new double[] {1, 2, 3, 4, 5}, new double[] {2, 4, 5, 4, 5});

    private static double[] numbers(final double... values) {
        return values;
    }

    private static RegressionLine line(final double slope, final double intercept) {
        return new RegressionLine(ExactNumber.of(slope), ExactNumber.of(intercept));
    }

    private static List<String> latex(final Solution<?> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    /** {@return the sum of the squares of the vertical distances from a line} */
    private static double misfit(final PairedData data, final RegressionLine line) {
        double sum = 0;
        for (int i = 0; i < data.size(); i++) {
            final double distance = data.y().values().get(i).subtract(line.predict(data.x().values().get(i)))
                    .doubleValue();
            sum += distance * distance;
        }
        return sum;
    }

    @Nested
    class Fitting {

        @Test
        void isExact() {
            assertEquals("y = (3/5)x + 11/5", STUDY.regressionLine().toString());
            assertEquals("y = (1/2)x + 1",
                    PairedData.of(numbers(1, 2, 3), numbers(1, 3, 2)).regressionLine().toString());
        }

        @Test
        void findsTheLineThatAllPointsAreOn() {
            final PairedData data = PairedData.of(numbers(1, 2, 4), numbers(0.3, 0.5, 0.9));
            assertEquals(line(0.2, 0.1), data.regressionLine());
            assertEquals(List.of(ExactNumber.ZERO, ExactNumber.ZERO, ExactNumber.ZERO), data.residuals());
        }

        @Test
        void noLineCloseByFitsBetter() {
            final RegressionLine best = STUDY.regressionLine();
            final double least = misfit(STUDY, best);
            for (final double[] change : new double[][] {{0.01, 0}, {-0.01, 0}, {0, 0.01}, {0, -0.01}, {0.01, -0.03}}) {
                assertTrue(misfit(STUDY, new RegressionLine(best.slope().add(ExactNumber.of(change[0])),
                        best.intercept().add(ExactNumber.of(change[1])))) > least);
            }
        }

        @Test
        void isFlatWhenAllYValuesAreTheSame() {
            assertEquals(line(0, 7), PairedData.of(numbers(1, 2, 3), numbers(7, 7, 7)).regressionLine());
        }

        @Test
        void needsDifferentXValues() {
            final PairedData upright = PairedData.of(numbers(2, 2), numbers(1, 5));
            assertThrows(IllegalStateException.class, upright::regressionLine);
            assertThrows(IllegalStateException.class, upright::regressionLineWithSteps);
            assertThrows(IllegalStateException.class, upright::residuals);
            assertThrows(IllegalStateException.class, upright::determination);
            assertThrows(IllegalStateException.class, PairedData.of(numbers(2), numbers(1))::regressionLine);
        }
    }

    @Nested
    class Fit {

        @Test
        void residualsAreMeasuredFromTheLine() {
            assertEquals("[-4/5, 3/5, 1, -3/5, -1/5]", STUDY.residuals().toString());
        }

        @Test
        void determinationIsTheShareOfTheVarianceThatIsExplained() {
            assertEquals("3/5", STUDY.determination().toString());
            final ExactNumber left = DataSet.of(STUDY.residuals()).populationVariance()
                    .divide(STUDY.y().populationVariance());
            assertEquals(ExactNumber.ONE.subtract(left), STUDY.determination());
        }

        @Test
        void determinationOfALineAndOfNoLine() {
            assertEquals(ExactNumber.ONE, PairedData.of(numbers(1, 2, 4), numbers(7, 5, 1)).determination());
            assertEquals(ExactNumber.ZERO, PairedData.of(numbers(-1, 0, 1), numbers(1, 0, 1)).determination());
        }
    }

    @Nested
    class Predicting {

        @Test
        void putsXIntoTheEquation() {
            final Solution<ExactNumber> solution = STUDY.regressionLine().predictWithSteps(ExactNumber.of(6));
            assertEquals("29/5", solution.result().toString());
            assertEquals(List.of("y = \\frac{3}{5} \\cdot 6 + \\frac{11}{5} = \\frac{29}{5} = 5.8"), latex(solution));
        }

        @Test
        void negativeNumbersAreInParentheses() {
            assertEquals(List.of("y = 2 \\cdot \\left(-3\\right) + \\left(-1\\right) = -7"),
                    latex(line(2, -1).predictWithSteps(ExactNumber.of(-3))));
        }

        @Test
        void needsFractions() {
            final ExactNumber root = ExactNumber.of(2).sqrt().orElseThrow();
            assertThrows(IllegalArgumentException.class, () -> line(1, 1).predict(root));
            assertThrows(IllegalArgumentException.class, () -> line(1, 1).predictWithSteps(null));
            assertThrows(IllegalArgumentException.class, () -> new RegressionLine(root, ExactNumber.ONE));
            assertThrows(IllegalArgumentException.class, () -> new RegressionLine(ExactNumber.ONE, null));
        }
    }

    @Nested
    class Writing {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
            "2    | 3    | y = 2x + 3       | y = 2x + 3",
            "1    | -0.5 | y = x - 1/2      | y = x - \\frac{1}{2}",
            "-1   | 0    | y = -x           | y = -x",
            "-0.5 | 1    | y = (-1/2)x + 1  | y = -\\frac{1}{2}x + 1",
            "0    | -4   | y = -4           | y = -4",
            "0    | 0    | y = 0            | y = 0"})
        void leavesOutWhatIsNotNeeded(final double slope, final double intercept, final String text,
                                      final String latex) {
            assertEquals(text, line(slope, intercept).toString());
            assertEquals(latex, line(slope, intercept).toLatex());
        }

        @Test
        void fractionsComeWithDecimals() {
            assertEquals("y = 2x + 3", line(2, 3).toLatexWithDecimals());
            assertEquals("y = \\frac{3}{5}x + \\frac{11}{5} = 0.6x + 2.2",
                    STUDY.regressionLine().toLatexWithDecimals());
            assertEquals("y = 2x - \\frac{1}{3} \\approx 2x - 0.3333",
                    new RegressionLine(ExactNumber.of(2), ExactNumber.fraction(-1, 3)).toLatexWithDecimals());
            assertEquals("y = \\frac{2}{3}x + 1 \\approx 0.6667x + 1",
                    new RegressionLine(ExactNumber.fraction(2, 3), ExactNumber.ONE).toLatexWithDecimals());
        }

        @Test
        void longFractionsAreGivenAsDecimalsAlone() {
            final ExactNumber third = ExactNumber.fraction(1_000_000_000_000_000_000L, 3_000_000_000_000_000_001L);
            assertEquals("y \\approx 0.3333x + 0.3333", new RegressionLine(third, third).toLatexWithDecimals());
            final ExactNumber large = ExactNumber.of(new BigDecimal("12e80"));
            assertEquals("y = 1.2 \\cdot 10^{81}x + 1", new RegressionLine(large, ExactNumber.ONE).toLatexWithDecimals());
        }
    }

    @Nested
    class Steps {

        @Test
        void findTheSlopeThenTheIntercept() {
            final Solution<RegressionLine> solution = STUDY.regressionLineWithSteps();
            assertEquals(STUDY.regressionLine(), solution.result());
            assertEquals(List.of("correlation.meanX", "correlation.meanY", "correlation.squaresX",
                    "correlation.products", "regression.slope", "regression.intercept", "regression.line"),
                    solution.steps().stream().map(Step::rule).toList());
            assertEquals(List.of("b = \\frac{6}{10} = \\frac{3}{5} = 0.6",
                    "a = 4 - \\frac{3}{5} \\cdot 3 = \\frac{11}{5} = 2.2",
                    "y = \\frac{3}{5}x + \\frac{11}{5} = 0.6x + 2.2"), latex(solution).subList(4, 7));
        }

        @Test
        void aFallingLine() {
            final Solution<RegressionLine> solution =
                    PairedData.of(numbers(-1, -2, -3), numbers(1, 3, 5)).regressionLineWithSteps();
            assertEquals(List.of("b = \\frac{-4}{2} = -2", "a = 3 - \\left(-2\\right) \\cdot \\left(-2\\right) = -1",
                    "y = -2x - 1"), latex(solution).subList(4, 7));
        }
    }

    @Test
    @Timeout(20)
    void aMillionPairs() {
        final List<ExactNumber> x = LongStream.rangeClosed(1, 1_000_000).mapToObj(ExactNumber::of).toList();
        final PairedData data = new PairedData(DataSet.of(x),
                DataSet.of(x.stream().map(line(-3, 0.5)::predict).toList()));
        assertEquals(line(-3, 0.5), data.regressionLine());
        assertTrue(data.residuals().stream().allMatch(ExactNumber.ZERO::equals));
    }
}
