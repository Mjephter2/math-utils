package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.statistics.HypothesisTest.Alternative;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.Map;

/** The test about a correlation, with the work behind it, the way it is done by hand. */
final class CorrelationHypotheses {

    private CorrelationHypotheses() {
    }

    /** {@return the t-test of {@link HypothesisTest#ofCorrelationWithSteps(PairedData, Alternative)}} */
    static Solution<HypothesisTest> correlation(final PairedData data, final Alternative alternative) {
        if (data == null || alternative == null) {
            throw new IllegalArgumentException("A test needs pairs of numbers and an alternative");
        }
        if (data.size() < 3) {
            throw new IllegalArgumentException("Testing a correlation needs at least three pairs");
        }
        final Solution<ExactNumber> correlation = data.correlationWithSteps();
        final ExactNumber r = correlation.result();
        final ExactNumber rest = ExactNumber.ONE.subtract(data.determination());
        if (rest.signum() == 0) {
            throw new IllegalArgumentException("The points lie exactly on a line, so there is no chance to test for");
        }
        final int degrees = data.size() - 2;
        final HypothesisTest test = new HypothesisTest(
                Fractions.quotientByRoot(r, rest.divide(ExactNumber.of(degrees))),
                new StudentTDistribution(degrees), alternative);
        return Solution.of(test,
                HypothesisSteps.claim("test.claimCorrelation", "\\rho", ExactNumber.ZERO, alternative),
                new Step("test.correlation", "r" + ProbabilityLatex.equal(r), Map.of(), correlation.steps()),
                Step.of("test.tCorrelation", "t = r \\cdot \\sqrt{\\frac{n - 2}{1 - r^2}} = " + r.toLatex()
                        + " \\cdot \\sqrt{\\frac{" + degrees + "}{" + rest.toLatex() + "}}"
                        + ProbabilityLatex.equal(test.statistic())),
                Step.of("test.degreesCorrelation", data.size() + " - 2 = " + degrees,
                        Map.of("degrees", Integer.toString(degrees))),
                HypothesisSteps.pValue(test, "T"));
    }
}
