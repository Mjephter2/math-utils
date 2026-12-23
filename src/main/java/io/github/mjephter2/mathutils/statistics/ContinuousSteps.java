package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Shows the work behind the probabilities and quantiles of a {@link ContinuousDistribution}, the way it
 * is done by hand.
 */
final class ContinuousSteps {

    private ContinuousSteps() {
    }

    /** {@return P(low ≤ X ≤ high) with its steps; an infinite end stands for a range with no end on that side} */
    static Solution<Double> between(final ContinuousDistribution distribution, final double low, final double high) {
        final double result = distribution.probabilityBetween(low, high);
        if (low > high) {
            return Solution.of(result, Step.of("continuous.swapped", "P(" + range(end(low), end(high)) + ") = 0"));
        }
        if (low == high) {
            return Solution.of(result, Step.of("continuous.point", "P(X = " + end(low) + ") = 0"));
        }
        final List<Step> steps;
        if (distribution instanceof UniformDistribution uniform) {
            steps = uniform(uniform, low, high);
        } else if (distribution instanceof ExponentialDistribution exponential) {
            steps = exponential(exponential, low, high);
        } else if (distribution instanceof StudentTDistribution student) {
            steps = List.of(studentT(student, low, high, result));
        } else if (distribution instanceof ChiSquaredDistribution chiSquared) {
            steps = List.of(chiSquared(chiSquared, low, high, result));
        } else {
            steps = normal((NormalDistribution) distribution, low, high, result);
        }
        return new Solution<>(result, steps);
    }

    /** {@return the quantile of a probability with its steps} */
    static Solution<Double> quantile(final ContinuousDistribution distribution, final double probability) {
        final double result = distribution.quantile(probability);
        if (Double.isInfinite(result)) {
            return Solution.of(result, Step.of("quantile.infinite", "x = " + end(result)));
        }
        final ExactNumber exact = ExactNumber.of(probability);
        final List<Step> steps;
        if (distribution instanceof UniformDistribution uniform) {
            steps = List.of(Step.of("uniform.quantile", "x = " + uniform.low().toLatex() + " + " + exact.toLatex()
                    + " \\cdot " + difference(uniform.high(), uniform.low(), true)
                    + equal(uniform.exactQuantile(exact), result),
                    Map.of("probability", exact.toString(), "low", uniform.low().toString())));
        } else if (distribution instanceof ExponentialDistribution exponential) {
            steps = exponentialQuantile(exponential, exact, result);
        } else if (distribution instanceof StudentTDistribution student) {
            steps = List.of(Step.of("studentT.quantile", "x" + student.exactQuantile(exact).map(ProbabilityLatex::equal)
                    .orElse(" \\approx " + ProbabilityLatex.decimal(result)),
                    Map.of("probability", exact.toString(), "degrees", student.degreesOfFreedom().toString())));
        } else if (distribution instanceof ChiSquaredDistribution chiSquared) {
            steps = List.of(Step.of("chiSquared.quantile", "x" + equal(chiSquared.exactQuantile(exact), result),
                    Map.of("probability", exact.toString(), "degrees", Long.toString(chiSquared.degreesOfFreedom()))));
        } else {
            steps = normalQuantile((NormalDistribution) distribution, probability, result);
        }
        return new Solution<>(result, steps);
    }

    private static List<Step> uniform(final UniformDistribution distribution, final double low, final double high) {
        final String event = probability(low, high);
        final ExactNumber from = low == Double.NEGATIVE_INFINITY ? distribution.low()
                : larger(ExactNumber.of(low), distribution.low());
        final ExactNumber to = high == Double.POSITIVE_INFINITY ? distribution.high()
                : larger(ExactNumber.of(high).negate(), distribution.high().negate()).negate();
        if (to.subtract(from).signum() <= 0) {
            return List.of(impossible(event));
        }
        if (from.equals(distribution.low()) && to.equals(distribution.high())) {
            return List.of(certain(event));
        }
        final List<Step> steps = new ArrayList<>();
        final String inside = "P(" + range(from.toLatex(), to.toLatex()) + ")";
        if (!inside.equals(event)) {
            steps.add(Step.of("uniform.inside", event + " = " + inside, Map.of("low", distribution.low().toString(),
                    "high", distribution.high().toString())));
        }
        steps.add(Step.of("uniform.divide", event + " = \\frac{" + difference(to, from, false) + "}{"
                + difference(distribution.high(), distribution.low(), false) + "}"
                + ProbabilityLatex.equal(distribution.exactProbabilityBetween(from, to).orElseThrow())));
        return steps;
    }

    private static List<Step> exponential(final ExponentialDistribution distribution, final double low,
                                          final double high) {
        final String event = probability(low, high);
        if (high <= 0) {
            return List.of(impossible(event));
        }
        final boolean isEndless = high == Double.POSITIVE_INFINITY;
        if (low <= 0 && isEndless) {
            return List.of(certain(event));
        }
        final Map<String, String> values = Map.of("rate", distribution.rate().toString());
        if (isEndless) {
            return List.of(Step.of("exponential.atLeast", event + " = " + power(distribution, low), values),
                    Step.of("continuous.workOut", event + ProbabilityLatex.equal(
                            distribution.exactProbabilityAtLeast(ExactNumber.of(low)).orElseThrow())));
        }
        if (low <= 0) {
            final List<Step> steps = new ArrayList<>();
            if (low != Double.NEGATIVE_INFINITY) {
                steps.add(Step.of("exponential.inside", event + " = " + probability(Double.NEGATIVE_INFINITY, high)));
            }
            steps.add(Step.of("exponential.atMost", event + " = 1 - " + power(distribution, high), values));
            steps.add(Step.of("continuous.workOut", event + ProbabilityLatex.equal(
                    distribution.exactProbabilityAtMost(ExactNumber.of(high)).orElseThrow())));
            return steps;
        }
        return List.of(Step.of("exponential.between", event + " = " + power(distribution, low) + " - "
                + power(distribution, high), values), Step.of("continuous.workOut", event
                + ProbabilityLatex.about(distribution.probabilityBetween(low, high))));
    }

    /** {@return e^(−λ·value), written with both numbers} */
    private static String power(final ExponentialDistribution distribution, final double value) {
        return "e^{-" + distribution.rate().toLatex() + " \\cdot " + end(value) + "}";
    }

    private static List<Step> exponentialQuantile(final ExponentialDistribution distribution,
                                                  final ExactNumber probability, final double result) {
        final String rate = distribution.rate().toLatex();
        final String power = "e^{-" + (distribution.rate().equals(ExactNumber.ONE) ? "" : rate + " ") + "x}";
        final String rest = ExactNumber.ONE.subtract(probability).toLatex();
        return List.of(
                Step.of("exponential.quantile", "1 - " + power + " = " + probability.toLatex(),
                        Map.of("probability", probability.toString())),
                Step.of("exponential.isolate", power + " = " + rest),
                Step.of("exponential.logarithm", "x = -\\frac{\\ln\\left(" + rest + "\\right)}{" + rate + "}"
                        + equal(distribution.exactQuantile(probability), result),
                        Map.of("rate", distribution.rate().toString())));
    }

    private static List<Step> normal(final NormalDistribution distribution, final double low, final double high,
                                     final double result) {
        final String event = probability(low, high);
        final boolean hasLow = low != Double.NEGATIVE_INFINITY;
        final boolean hasHigh = high != Double.POSITIVE_INFINITY;
        if (!hasLow && !hasHigh) {
            return List.of(certain(event));
        }
        if (hasLow && hasHigh) {
            return List.of(score(distribution, "z_1", low), score(distribution, "z_2", high),
                    Step.of("normal.between", event + " = \\Phi(z_2) - \\Phi(z_1)" + ProbabilityLatex.about(result)));
        }
        final double value = hasLow ? low : high;
        final Step score = score(distribution, "z", value);
        // exact at the mean, the same on both sides
        final String answer = equal(distribution.exactProbabilityAtMost(ExactNumber.of(value)), result);
        return List.of(score, hasLow ? Step.of("normal.atLeast", event + " = 1 - \\Phi(z)" + answer)
                : Step.of("normal.atMost", event + " = \\Phi(z)" + answer));
    }

    private static Step score(final NormalDistribution distribution, final String name, final double value) {
        final ExactNumber exact = ExactNumber.of(value);
        return Step.of("normal.score", name + " = \\frac{" + difference(exact, distribution.mean(), false) + "}{"
                + distribution.standardDeviation().toLatex() + "}" + ProbabilityLatex.equal(
                        exact.subtract(distribution.mean()).divide(distribution.standardDeviation())),
                Map.of("value", exact.toString()));
    }

    private static List<Step> normalQuantile(final NormalDistribution distribution, final double probability,
                                             final double result) {
        final ExactNumber exact = ExactNumber.of(probability);
        final double z = StandardNormal.quantile(probability);
        final String score = z == 0 ? "0" : ProbabilityLatex.decimal(z);
        return List.of(
                Step.of("normal.findScore", "\\Phi(z) = " + exact.toLatex() + ", \\quad z " + (z == 0 ? "= " : "\\approx ")
                        + score, Map.of("probability", exact.toString())),
                Step.of("normal.fromScore", "x = " + distribution.mean().toLatex() + " + "
                        + (z < 0 ? "\\left(" + score + "\\right)" : score) + " \\cdot "
                        + grouped(distribution.standardDeviation()) + distribution.exactQuantile(exact)
                                .map(ProbabilityLatex::equal).orElse(" \\approx " + ProbabilityLatex.decimal(result))));
    }

    private static Step studentT(final StudentTDistribution distribution, final double low, final double high,
                                 final double result) {
        final String event = probability(low, high);
        if (Double.isInfinite(low) && Double.isInfinite(high)) {
            return certain(event);
        }
        // exact on both sides of 0
        final boolean isHalf = (low == 0 && Double.isInfinite(high)) || (high == 0 && Double.isInfinite(low));
        return Step.of("studentT.lookUp", event + (isHalf ? ProbabilityLatex.equal(ExactNumber.fraction(1, 2))
                : ProbabilityLatex.about(result)), Map.of("degrees", distribution.degreesOfFreedom().toString()));
    }

    private static Step chiSquared(final ChiSquaredDistribution distribution, final double low, final double high,
                                   final double result) {
        final String event = probability(low, high);
        if (high <= 0) {
            return impossible(event);
        }
        if (low <= 0 && Double.isInfinite(high)) {
            return certain(event);
        }
        return Step.of("chiSquared.lookUp", event + ProbabilityLatex.about(result),
                Map.of("degrees", Long.toString(distribution.degreesOfFreedom())));
    }

    private static Step impossible(final String event) {
        return Step.of("continuous.impossible", event + " = 0");
    }

    private static Step certain(final String event) {
        return Step.of("continuous.certain", event + " = 1");
    }

    private static ExactNumber larger(final ExactNumber one, final ExactNumber other) {
        return one.subtract(other).signum() > 0 ? one : other;
    }

    /** {@return the exact answer when there is one, and otherwise the decimal of a probability} */
    private static String equal(final Optional<ExactValue> exact, final double decimal) {
        return exact.map(ProbabilityLatex::equal).orElseGet(() -> ProbabilityLatex.about(decimal));
    }

    /** {@return a − b in LaTeX, with a negative b in parentheses, all in parentheses when it is a factor} */
    private static String difference(final ExactNumber a, final ExactNumber b, final boolean isFactor) {
        final String written = a.toLatex() + " - "
                + (b.signum() < 0 ? "\\left(" + b.toLatex() + "\\right)" : b.toLatex());
        return isFactor ? "\\left(" + written + "\\right)" : written;
    }

    /** {@return a number as a factor: in parentheses when it is a sum, such as 1 + √2} */
    private static String grouped(final ExactNumber number) {
        return number.isRational() || number.wholePart().signum() == 0 ? number.toLatex()
                : "\\left(" + number.toLatex() + "\\right)";
    }

    private static String probability(final double low, final double high) {
        if (low == Double.NEGATIVE_INFINITY && high != Double.POSITIVE_INFINITY) {
            return "P(X \\le " + end(high) + ")";
        }
        return "P(" + (high == Double.POSITIVE_INFINITY && low != Double.NEGATIVE_INFINITY ? "X \\ge " + end(low)
                : range(end(low), end(high))) + ")";
    }

    private static String range(final String low, final String high) {
        return low + " \\le X \\le " + high;
    }

    /** {@return an end of a range in LaTeX, which can be infinite} */
    private static String end(final double value) {
        if (Double.isInfinite(value)) {
            return value < 0 ? "-\\infty" : "\\infty";
        }
        return ExactNumber.of(value).toLatex();
    }
}
