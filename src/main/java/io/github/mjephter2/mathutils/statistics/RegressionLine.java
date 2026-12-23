package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.Map;
import java.util.function.Function;

/**
 * A line y = slope · x + intercept that fits points, as {@link PairedData#regressionLine()} finds it.
 *
 * @param slope how much y changes when x grows by 1, a fraction
 * @param intercept the y where x is 0, a fraction
 * @since 2.0.0
 */
public record RegressionLine(ExactNumber slope, ExactNumber intercept) {

    /** The longest LaTeX of the exact equation that is shown with its decimals. */
    private static final int LONGEST = 80;

    /**
     * Checks the numbers of the line.
     * @param slope the slope
     * @param intercept the intercept
     * @throws IllegalArgumentException when a number is null or not a fraction
     */
    public RegressionLine {
        Fractions.requireFraction(slope);
        Fractions.requireFraction(intercept);
    }

    /**
     * {@return the y of the line at an x} Far outside the x values that the line was fitted to, the
     * points may no longer follow it.
     * @param x the x, a fraction
     * @throws IllegalArgumentException when x is null or not a fraction
     */
    public ExactNumber predict(final ExactNumber x) {
        Fractions.requireFraction(x);
        return this.slope.multiply(x).add(this.intercept);
    }

    /**
     * {@return the y of the line at an x, as {@link #predict(ExactNumber)} gives it, with the step that
     * finds it, {@code regression.predict}}
     * @param x the x, a fraction
     * @throws IllegalArgumentException when x is null or not a fraction
     */
    public Solution<ExactNumber> predictWithSteps(final ExactNumber x) {
        final ExactNumber y = predict(x);
        return Solution.of(y, Step.of("regression.predict", "y = " + this.slope.toLatex() + " \\cdot "
                + DataSetSteps.term(x) + " + " + DataSetSteps.term(this.intercept) + ProbabilityLatex.equal(y),
                Map.of("x", x.toString())));
    }

    /** {@return the equation as LaTeX, such as {@code y = \frac{3}{5}x + \frac{11}{5}}} */
    public String toLatex() {
        return "y = " + rightSide(ExactNumber::toLatex, ExactNumber::toLatex);
    }

    /** {@return the equation as plain text, such as {@code y = (3/5)x + 11/5}} */
    @Override
    public String toString() {
        return "y = " + rightSide(value -> value.isInteger() ? value.toString() : "(" + value + ")",
                ExactNumber::toString);
    }

    /**
     * {@return the equation as LaTeX, and again with decimals when it has fractions, such as
     * {@code y = \frac{3}{5}x + \frac{11}{5} = 0.6x + 2.2}} An equation that is long to write is given
     * with decimals alone.
     */
    String toLatexWithDecimals() {
        final String exact = toLatex();
        if (exact.length() <= LONGEST && this.slope.isInteger() && this.intercept.isInteger()) {
            return exact;
        }
        final boolean isSame = ProbabilityLatex.isDecimal(this.slope) && ProbabilityLatex.isDecimal(this.intercept);
        return (exact.length() <= LONGEST ? exact : "y") + (isSame ? " = " : " \\approx ")
                + rightSide(ProbabilityLatex::decimal, ProbabilityLatex::decimal);
    }

    private String rightSide(final Function<ExactNumber, String> writeSlope,
                             final Function<ExactNumber, String> writeIntercept) {
        if (this.slope.signum() == 0) {
            return writeIntercept.apply(this.intercept);
        }
        final String x;
        if (this.slope.multiply(this.slope).equals(ExactNumber.ONE)) {
            x = this.slope.signum() < 0 ? "-x" : "x";
        } else {
            x = writeSlope.apply(this.slope) + "x";
        }
        return switch (this.intercept.signum()) {
            case 0 -> x;
            case 1 -> x + " + " + writeIntercept.apply(this.intercept);
            default -> x + " - " + writeIntercept.apply(this.intercept.negate());
        };
    }
}
