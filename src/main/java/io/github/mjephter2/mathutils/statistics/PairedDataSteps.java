package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** Shows the work behind the answers of {@link PairedData}, the way it is done by hand. */
final class PairedDataSteps {

    private PairedDataSteps() {
    }

    /** {@return the correlation with its steps (see {@link PairedData#correlationWithSteps()})} */
    static Solution<ExactNumber> correlation(final PairedData data) {
        final ExactNumber correlation = data.correlation();
        final String squaresX = data.x().squaredDeviations().toLatex();
        final String squaresY = data.y().squaredDeviations().toLatex();
        final String products = data.productsOfDeviations().toLatex();
        return Solution.of(correlation,
                mean("correlation.meanX", data.x(), "x"),
                mean("correlation.meanY", data.y(), "y"),
                Step.of("correlation.squaresX", DataSetSteps.squares(data.x()) + " = " + squaresX),
                Step.of("correlation.squaresY", DataSetSteps.squares(data.y()) + " = " + squaresY),
                Step.of("correlation.products", products(data) + " = " + products),
                Step.of("correlation.divide", "r = \\frac{" + products + "}{\\sqrt{" + squaresX + " \\cdot "
                        + squaresY + "}}" + ProbabilityLatex.equal(correlation)));
    }

    /** {@return the best-fit line with its steps (see {@link PairedData#regressionLineWithSteps()})} */
    static Solution<RegressionLine> regressionLine(final PairedData data) {
        final RegressionLine line = data.regressionLine();
        final String squares = data.x().squaredDeviations().toLatex();
        final String products = data.productsOfDeviations().toLatex();
        return Solution.of(line,
                mean("correlation.meanX", data.x(), "x"),
                mean("correlation.meanY", data.y(), "y"),
                Step.of("correlation.squaresX", DataSetSteps.squares(data.x()) + " = " + squares),
                Step.of("correlation.products", products(data) + " = " + products),
                Step.of("regression.slope", "b = \\frac{" + products + "}{" + squares + "}"
                        + ProbabilityLatex.equal(line.slope())),
                Step.of("regression.intercept", "a = " + data.y().mean().toLatex() + " - "
                        + DataSetSteps.term(line.slope()) + " \\cdot " + DataSetSteps.term(data.x().mean())
                        + ProbabilityLatex.equal(line.intercept())),
                Step.of("regression.line", line.toLatexWithDecimals()));
    }

    private static Step mean(final String rule, final DataSet data, final String letter) {
        final Solution<ExactNumber> mean = DataSetSteps.mean(data, letter);
        return new Step(rule, "\\bar{" + letter + "} = " + mean.result().toLatex(), Map.of(), mean.steps());
    }

    /** {@return the products of the distances from the two means, written as a sum} */
    private static String products(final PairedData data) {
        final List<Integer> positions = IntStream.range(0, data.size()).boxed().toList();
        final ExactNumber meanX = data.x().mean();
        final ExactNumber meanY = data.y().mean();
        return DataSetSteps.shortened(positions, i -> DataSetSteps.difference(data.x().values().get(i), meanX)
                + DataSetSteps.difference(data.y().values().get(i), meanY), "\\cdots", " + ");
    }
}
