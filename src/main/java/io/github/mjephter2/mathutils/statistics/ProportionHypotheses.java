package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.statistics.HypothesisTest.Alternative;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The test about a success rate, with the work behind it, the way it is done by hand. */
final class ProportionHypotheses {

    /** How many successes and failures should be expected, at least, for a normal distribution to fit well. */
    private static final ExactNumber ENOUGH = ExactNumber.of(10);

    private ProportionHypotheses() {
    }

    /** {@return the z-test of {@link HypothesisTest#ofProportionWithSteps(long, long, ExactNumber, Alternative)}} */
    static Solution<HypothesisTest> proportion(final long successes, final long trials, final ExactNumber claimed,
                                               final Alternative alternative) {
        if (trials < 1 || successes < 0 || successes > trials) {
            throw new IllegalArgumentException("A test needs at least one trial, and from 0 to " + trials
                    + " successes, not " + successes);
        }
        Fractions.requireProbability(claimed);
        final ExactNumber failure = ExactNumber.ONE.subtract(claimed);
        if (claimed.signum() == 0 || failure.signum() == 0) {
            throw new IllegalArgumentException("The claimed success rate lies between 0 and 1, not at " + claimed);
        }
        final ExactNumber size = ExactNumber.of(trials);
        final ExactNumber rate = ExactNumber.of(successes).divide(size);
        final HypothesisTest test = new HypothesisTest(Fractions.quotientByRoot(rate.subtract(claimed),
                claimed.multiply(failure).divide(size)), new NormalDistribution(0, 1), alternative);
        final List<Step> steps = new ArrayList<>();
        steps.add(HypothesisSteps.claim("test.claimProportion", "p", claimed, alternative));
        final String quotient = "\\frac{" + successes + "}{" + trials + "}";
        steps.add(Step.of("test.proportion", "\\hat{p} = " + (quotient.equals(rate.toLatex())
                ? ProbabilityLatex.equal(rate).substring(" = ".length()) : quotient + ProbabilityLatex.equal(rate))));
        steps.add(Step.of("test.zProportion", "z = \\frac{" + rate.toLatex() + " - " + claimed.toLatex()
                + "}{\\sqrt{" + claimed.toLatex() + " \\cdot " + failure.toLatex() + " / " + trials + "}}"
                + ProbabilityLatex.equal(test.statistic())));
        steps.add(HypothesisSteps.pValue(test, "Z"));
        final ExactNumber expectedSuccesses = claimed.multiply(size);
        final ExactNumber expectedFailures = failure.multiply(size);
        if (expectedSuccesses.subtract(ENOUGH).signum() < 0 || expectedFailures.subtract(ENOUGH).signum() < 0) {
            steps.add(Step.of("test.fewTrials", "", Map.of("successes", expectedSuccesses.toString(),
                    "failures", expectedFailures.toString())));
        }
        return new Solution<>(test, steps);
    }
}
