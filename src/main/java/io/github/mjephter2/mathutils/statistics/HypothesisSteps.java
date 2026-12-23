package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.statistics.HypothesisTest.Alternative;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.Map;

/** The steps that every {@link HypothesisTest} has: the claim at the start, and the p-value at the end. */
final class HypothesisSteps {

    private HypothesisSteps() {
    }

    /**
     * {@return the step that writes down the claim and the alternative}
     * @param rule what the claim is about
     * @param symbol the LaTeX of the true value
     * @param claimed the claimed value
     * @param alternative what the test looks for
     */
    static Step claim(final String rule, final String symbol, final ExactNumber claimed,
                      final Alternative alternative) {
        return Step.of(rule, claim(symbol, claimed.toLatex(), alternative), Map.of("claimed", claimed.toString()));
    }

    /** {@return the LaTeX of the claim that two values are equal, and of the alternative} */
    static String claim(final String left, final String right, final Alternative alternative) {
        final String sign = switch (alternative) {
            case DIFFERENT -> " \\ne ";
            case LESS -> " < ";
            case GREATER -> " > ";
        };
        return "H_0: " + left + " = " + right + ", \\quad H_1: " + left + sign + right;
    }

    /**
     * {@return the step that finds the p-value}
     * @param test the test
     * @param letter the letter of the random value that has the distribution of the statistic
     */
    static Step pValue(final HypothesisTest test, final String letter) {
        final double pValue = test.pValue();
        final ExactNumber statistic = test.statistic();
        // half of the values of a symmetric distribution lie on each side of 0
        final String answer = statistic.signum() == 0 ? " = " + ProbabilityLatex.decimal(pValue)
                : ProbabilityLatex.about(pValue);
        return switch (test.alternative()) {
            case DIFFERENT -> Step.of("test.pValueDifferent", "p = 2 \\cdot P(" + letter + " \\ge "
                    + ProbabilityLatex.decimal(statistic.signum() < 0 ? statistic.negate() : statistic) + ")" + answer);
            case LESS -> Step.of("test.pValueLess", "p = P(" + letter + " \\le "
                    + ProbabilityLatex.decimal(statistic) + ")" + answer);
            case GREATER -> Step.of("test.pValueGreater", "p = P(" + letter + " \\ge "
                    + ProbabilityLatex.decimal(statistic) + ")" + answer);
        };
    }
}
