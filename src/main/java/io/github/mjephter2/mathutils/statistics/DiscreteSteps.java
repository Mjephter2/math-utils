package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.Combinatorics;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.internal.StringUtils;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Shows the work behind the probabilities of a {@link DiscreteDistribution}, the way it is done by hand. */
final class DiscreteSteps {

    /** The most values whose probabilities are shown one by one; more are written as one sum. */
    private static final int MOST_VALUES = 10;

    private DiscreteSteps() {
    }

    /** {@return P(X = value) with its steps} */
    static Solution<ExactValue> exactly(final DiscreteDistribution distribution, final long value) {
        return solve(distribution, "X = " + value, value, value, distribution.probability(value));
    }

    /** {@return P(low ≤ X ≤ high) with its steps} */
    static Solution<ExactValue> between(final DiscreteDistribution distribution, final long low, final long high) {
        return solve(distribution, low + " \\le X \\le " + high, low, high,
                distribution.probabilityBetween(low, high));
    }

    /** {@return P(X ≤ value) with its steps} */
    static Solution<ExactValue> atMost(final DiscreteDistribution distribution, final long value) {
        return solve(distribution, "X \\le " + value, Long.MIN_VALUE, value, distribution.probabilityAtMost(value));
    }

    /** {@return P(X ≥ value) with its steps} */
    static Solution<ExactValue> atLeast(final DiscreteDistribution distribution, final long value) {
        return solve(distribution, "X \\ge " + value, value, Long.MAX_VALUE, distribution.probabilityAtLeast(value));
    }

    private static Solution<ExactValue> solve(final DiscreteDistribution distribution, final String event,
                                              final long low, final long high, final ExactValue result) {
        final long smallest = distribution instanceof GeometricDistribution ? 1 : 0;
        final long largest = distribution instanceof BinomialDistribution binomial ? binomial.trials()
                : Long.MAX_VALUE;
        final long first = Math.max(low, smallest);
        final long last = Math.min(high, largest);
        if (first > last) {
            return Solution.of(result, impossible(event));
        }
        if (first == smallest && last == largest) {
            return Solution.of(result, certain(event));
        }
        if (distribution.variance().signum() == 0) {
            return Solution.of(result, Step.of("probability.fixed", "X = " + distribution.mean().toLatex(),
                    Map.of("value", distribution.mean().toString())),
                    result.signum() == 0 ? impossible(event) : certain(event));
        }
        if (distribution instanceof GeometricDistribution geometric) {
            return new Solution<>(result, geometric(geometric, event, first, last, result));
        }
        // On one side of a value, the values on the other side can be fewer
        if (last == largest && first <= largest - first) {
            return complement(distribution, event, atMostEvent(first - 1), 0, first - 1, result);
        }
        if (first == 0 && largest - last <= last) {
            return complement(distribution, event, last + 1 == largest ? "X = " + largest : "X \\ge " + (last + 1),
                    last + 1, largest, result);
        }
        return new Solution<>(result, count(distribution, event, first, last, result));
    }

    private static Step impossible(final String event) {
        return Step.of("probability.impossible", probability(event) + " = 0");
    }

    private static Step certain(final String event) {
        return Step.of("probability.certain", probability(event) + " = 1");
    }

    private static String atMostEvent(final long value) {
        return value == 0 ? "X = 0" : "X \\le " + value;
    }

    /** {@return the probability of an event as 1 minus that of the other values, from first to last} */
    private static Solution<ExactValue> complement(final DiscreteDistribution distribution, final String event,
                                                   final String others, final long first, final long last,
                                                   final ExactValue result) {
        final ExactValue rest = distribution.probabilityBetween(first, last);
        return Solution.of(result,
                Step.of("probability.complement", probability(event) + " = 1 - " + probability(others)),
                new Step("probability.others", probability(others) + equal(rest), Map.of(),
                        count(distribution, others, first, last, rest)),
                Step.of("probability.subtract", probability(event) + equal(result)));
    }

    /** {@return the steps that add up the probabilities of the values from first to last} */
    private static List<Step> count(final DiscreteDistribution distribution, final String event, final long first,
                                    final long last, final ExactValue result) {
        if (first == last) {
            return distribution instanceof BinomialDistribution binomial ? binomial(binomial, (int) first, result)
                    : poisson((PoissonDistribution) distribution, first, result);
        }
        final Map<String, String> values = Map.of("count", Long.toString(last - first + 1));
        if (last - first >= MOST_VALUES) {
            return List.of(Step.of("probability.formula", probability(event) + " = \\sum_{k=" + first + "}^{" + last
                    + "} " + term(distribution, "k") + equal(result), values));
        }
        final List<Step> each = new ArrayList<>();
        final List<String> events = new ArrayList<>();
        for (long value = first; value <= last; value++) {
            final String one = "X = " + value;
            final ExactValue probability = distribution.probability(value);
            events.add(probability(one));
            each.add(new Step("probability.value", probability(one) + equal(probability),
                    Map.of("value", Long.toString(value)), count(distribution, one, value, value, probability)));
        }
        final String sum = probability(event) + " = " + StringUtils.join(events, " + ", "", "");
        return List.of(new Step("probability.values", sum, values, each),
                Step.of("probability.add", probability(event) + equal(result)));
    }

    private static List<Step> binomial(final BinomialDistribution distribution, final int value,
                                       final ExactValue result) {
        final int trials = distribution.trials();
        final Map<String, String> values = Map.of("trials", Integer.toString(trials),
                "value", Integer.toString(value), "success", distribution.success().toString(),
                "failure", distribution.failure().toString());
        final String event = probability("X = " + value);
        final ExactNumber ways = ExactNumber.of(new BigDecimal(Combinatorics.binomial(trials, value)));
        return List.of(
                Step.of("binomial.formula", event + " = " + term(distribution, Integer.toString(value)), values),
                Step.of("binomial.ways", "\\binom{" + trials + "}{" + value + "} = \\frac{" + trials + "!}{" + value
                        + "! \\cdot " + (trials - value) + "!}" + equal(ways), values),
                Step.of("probability.multiply", event + equal(result)));
    }

    private static List<Step> poisson(final PoissonDistribution distribution, final long value,
                                      final ExactValue result) {
        final String event = probability("X = " + value);
        return List.of(
                Step.of("poisson.formula", event + " = " + term(distribution, Long.toString(value)),
                        Map.of("rate", distribution.rate().toString(), "value", Long.toString(value))),
                Step.of("probability.multiply", event + equal(result)));
    }

    /** {@return the formula for the probability of a value, a number or a letter} */
    private static String term(final DiscreteDistribution distribution, final String value) {
        if (distribution instanceof BinomialDistribution binomial) {
            final String failures = "k".equals(value) ? binomial.trials() + " - k"
                    : Integer.toString(binomial.trials() - Integer.parseInt(value));
            return "\\binom{" + binomial.trials() + "}{" + value + "} \\cdot " + power(binomial.success(), value)
                    + " \\cdot " + power(binomial.failure(), failures);
        }
        final ExactNumber rate = ((PoissonDistribution) distribution).rate();
        return "\\frac{" + power(rate, value) + "}{" + value + "!} \\cdot " + ExactPower.exp(rate.negate()).toLatex();
    }

    private static List<Step> geometric(final GeometricDistribution distribution, final String event,
                                        final long first, final long last, final ExactValue result) {
        final String start = probability(event) + " = ";
        final String success = distribution.success().toLatex();
        final Map<String, String> values = Map.of("value", Long.toString(last == Long.MAX_VALUE ? first : last),
                "success", distribution.success().toString(), "failure", distribution.failure().toString());
        if (last == 1) {
            return List.of(Step.of("geometric.immediately", probability(event) + equal(result), values));
        }
        if (first == last) {
            return List.of(Step.of("geometric.first", start + power(distribution.failure(), Long.toString(first - 1))
                    + " \\cdot " + success, values), Step.of("probability.multiply", probability(event) + equal(result)));
        }
        if (last == Long.MAX_VALUE) {
            return List.of(Step.of("geometric.atLeast", start
                    + power(distribution.failure(), Long.toString(first - 1)), values),
                    Step.of("probability.multiply", probability(event) + equal(result)));
        }
        if (first == 1) {
            return List.of(Step.of("geometric.atMost", start + "1 - "
                    + power(distribution.failure(), Long.toString(last)), values),
                    Step.of("probability.subtract", probability(event) + equal(result)));
        }
        return List.of(
                Step.of("geometric.between", start + probability("X \\ge " + first) + " - "
                        + probability("X \\ge " + (last + 1)),
                        Map.of("low", Long.toString(first), "after", Long.toString(last + 1))),
                Step.of("geometric.failures", start + power(distribution.failure(), Long.toString(first - 1)) + " - "
                        + power(distribution.failure(), Long.toString(last)), values),
                Step.of("geometric.difference", probability(event) + equal(result)));
    }

    /** {@return a number to a power in LaTeX, with a fraction in parentheses} */
    private static String power(final ExactNumber base, final String exponent) {
        final String written = base.toLatex();
        return (base.isInteger() ? written : "\\left(" + written + "\\right)") + "^{" + exponent + "}";
    }

    private static String probability(final String event) {
        return "P(" + event + ")";
    }

    private static String equal(final ExactValue value) {
        return ProbabilityLatex.equal(value);
    }
}
