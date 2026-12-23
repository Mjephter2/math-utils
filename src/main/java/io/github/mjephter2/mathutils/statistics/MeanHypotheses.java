package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.statistics.HypothesisTest.Alternative;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Tests about averages, with the work behind them, the way it is done by hand. */
final class MeanHypotheses {

    private MeanHypotheses() {
    }

    /** {@return the t-test of {@link HypothesisTest#ofMeanWithSteps(DataSet, ExactNumber, Alternative)}} */
    static Solution<HypothesisTest> oneMean(final DataSet sample, final ExactNumber claimed,
                                            final Alternative alternative) {
        requireArguments(sample, claimed, alternative);
        return student(sample, "x", claimed, alternative,
                List.of(HypothesisSteps.claim("test.claimMean", "\\mu", claimed, alternative)));
    }

    /** {@return the paired t-test of {@link HypothesisTest#ofChangeWithSteps(PairedData, Alternative)}} */
    static Solution<HypothesisTest> change(final PairedData data, final Alternative alternative) {
        if (data == null) {
            throw new IllegalArgumentException("A test needs pairs of numbers");
        }
        requireArguments(data.x(), ExactNumber.ZERO, alternative);
        final DataSet changes = data.changes();
        return student(changes, "d", ExactNumber.ZERO, alternative, List.of(
                HypothesisSteps.claim("test.claimChange", "\\mu_d", ExactNumber.ZERO, alternative),
                Step.of("test.changes", "d = y - x: \\quad " + DataSetSteps.list(changes.values()))));
    }

    private static Solution<HypothesisTest> student(final DataSet sample, final String letter,
                                                    final ExactNumber claimed, final Alternative alternative,
                                                    final List<Step> firstSteps) {
        if (sample.squaredDeviations().signum() == 0) {
            throw new IllegalArgumentException("The test needs at least two different numbers, to tell how much they"
                    + " vary");
        }
        final int degrees = sample.size() - 1;
        final Solution<ExactNumber> deviation = DataSetSteps.standardDeviation(sample, true, letter);
        final HypothesisTest test = new HypothesisTest(statistic(sample, claimed, sample.sampleVariance()),
                new StudentTDistribution(degrees), alternative);
        final List<Step> steps = new ArrayList<>(firstSteps);
        steps.add(mean(sample, letter));
        steps.add(new Step("test.deviation", "s = " + deviation.result().toLatex(), Map.of(), deviation.steps()));
        steps.add(Step.of("test.t", "t = " + score(sample, claimed, deviation.result(), test)));
        steps.add(Step.of("test.degrees", sample.size() + " - 1 = " + degrees,
                Map.of("degrees", Integer.toString(degrees))));
        steps.add(HypothesisSteps.pValue(test, "T"));
        return new Solution<>(test, steps);
    }

    /** {@return the z-test of {@link HypothesisTest#ofMeanWithSteps(DataSet, ExactNumber, ExactNumber, Alternative)}} */
    static Solution<HypothesisTest> oneMean(final DataSet sample, final ExactNumber claimed,
                                            final ExactNumber standardDeviation, final Alternative alternative) {
        requireArguments(sample, claimed, alternative);
        Fractions.requireFraction(standardDeviation);
        if (standardDeviation.signum() <= 0) {
            throw new IllegalArgumentException("A standard deviation is above 0, not " + standardDeviation);
        }
        final HypothesisTest test = new HypothesisTest(
                statistic(sample, claimed, standardDeviation.multiply(standardDeviation)),
                new NormalDistribution(0, 1), alternative);
        return Solution.of(test,
                HypothesisSteps.claim("test.claimMean", "\\mu", claimed, alternative),
                mean(sample, "x"),
                Step.of("test.z", "z = " + score(sample, claimed, standardDeviation, test)),
                HypothesisSteps.pValue(test, "Z"));
    }

    private static void requireArguments(final DataSet sample, final ExactNumber claimed,
                                         final Alternative alternative) {
        if (sample == null || alternative == null) {
            throw new IllegalArgumentException("A test needs numbers and an alternative");
        }
        Fractions.requireFraction(claimed);
    }

    /** {@return (mean − claimed)/√(variance/n)} */
    private static ExactNumber statistic(final DataSet sample, final ExactNumber claimed, final ExactNumber variance) {
        final ExactNumber distance = sample.mean().subtract(claimed);
        return Fractions.quotientByRoot(distance, variance.divide(ExactNumber.of(sample.size())));
    }

    private static Step mean(final DataSet sample, final String letter) {
        final Solution<ExactNumber> mean = DataSetSteps.mean(sample, letter);
        return new Step("test.mean", "\\bar{" + letter + "} = " + mean.result().toLatex(), Map.of(), mean.steps());
    }

    /** {@return the statistic written as (mean − claimed)/(deviation/√n), with its value} */
    private static String score(final DataSet sample, final ExactNumber claimed, final ExactNumber deviation,
                                final HypothesisTest test) {
        return "\\frac{" + sample.mean().toLatex() + " - " + DataSetSteps.term(claimed) + "}{" + deviation.toLatex()
                + " / \\sqrt{" + sample.size() + "}}" + ProbabilityLatex.equal(test.statistic());
    }
}
