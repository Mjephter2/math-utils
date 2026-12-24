package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.PartialFractions.Factor;
import io.github.mjephter2.mathutils.differential.RationalReader.Fraction;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Finds the function whose Laplace transform is a given fraction of polynomials, by splitting it into partial
 * fractions, and shows the work.
 */
final class InverseLaplace {

    /** The most unknown numbers of a sum of partial fractions that are written out as letters. */
    private static final int MAX_UNKNOWNS = 6;

    /** Stands between two things on the same line of a step. */
    private static final String GAP = ", \\quad ";

    private final Fraction fraction;
    /** The name of the variable of the transform. */
    private final String variable;
    /** The name of the variable of the function. */
    private final String result;
    private final PartialFractions parts;
    private final List<ExponentialPolynomial> functions;

    /** A fraction with unknown numbers above the line: the letters, and what is below it. */
    private record Guess(Factor factor, int power, String numerator) {
    }

    private InverseLaplace(final Fraction fraction, final String variable, final String result,
                           final PartialFractions parts) {
        this.fraction = fraction;
        this.variable = variable;
        this.result = result;
        this.parts = parts;
        this.functions = parts.terms().stream().map(PartialFractions::function).toList();
    }

    /**
     * {@return the solver for a fraction, or nothing when its denominator has no exact factors}
     * @param fraction the transform, with a lower degree above the line than below it
     * @param variable the name of its variable
     * @param result the name of the variable of the function
     */
    static Optional<InverseLaplace> of(final Fraction fraction, final String variable, final String result) {
        try {
            return PartialFractions.of(fraction).map(parts -> new InverseLaplace(fraction, variable, result, parts));
        } catch (ArithmeticException e) {
            // two different square roots meet
            return Optional.empty();
        }
    }

    /** {@return the solver for a transform written as text} */
    static InverseLaplace read(final String text) {
        final Expression expression = ExpressionParser.parse(Objects.requireNonNull(text, "transform"));
        final String variable = SingleVariable.of(expression, text).orElse("s");
        final Fraction fraction;
        try {
            fraction = RationalReader.read(expression);
        } catch (ArithmeticException e) {
            throw new UnsupportedOperationException("Only fractions of polynomials up to degree " + RationalReader.MAX_DEGREE
                    + ", such as 1/(s^2 + 1), can be turned back into a function here, with fractions or a square root "
                    + "as numbers: " + text, e);
        }
        if (fraction.top().degree() >= fraction.bottom().degree()) {
            throw new UnsupportedOperationException("This is not the transform of a function: the degree above the line has "
                    + "to be below the degree under it: " + text);
        }
        return of(fraction, variable, variable.equals("t") ? "x" : "t").orElseThrow(() -> new UnsupportedOperationException(
                "No factors of the denominator with fractions or square roots as numbers were found: " + text));
    }

    /** {@return the function} */
    ExponentialPolynomial function() {
        return this.functions.stream().reduce(ExponentialPolynomial.ZERO, ExponentialPolynomial::plus);
    }

    /** {@return the text of the function} */
    String text() {
        return SolutionText.sum(SolutionText.terms(function(), this.result));
    }

    /**
     * {@return the steps that lead to the function}
     * @param written the transform as LaTeX, the way it was written
     */
    List<Step> steps(final String written) {
        final List<Step> steps = new ArrayList<>();
        final List<RationalTerm> terms = this.parts.terms();
        if (terms.isEmpty()) {
            return List.of(Step.of("laplace.inverseZero", inverseOf(written) + " = 0"));
        }
        final String split = LaplaceTransform.latex(RationalTerm.sum(terms, this.variable));
        final String factored = LaplaceTransform.latex(factored());
        if (!split.equals(written)) {
            final int unknowns = this.fraction.bottom().degree();
            final boolean isSingle = terms.size() == 1;
            if (!isSingle && !factored.equals(written)) {
                steps.add(Step.of("laplace.factor", written + " = " + factored));
            }
            if (isSingle) {
                steps.add(Step.of("laplace.rewrite", written + " = " + split));
            } else if (unknowns > MAX_UNKNOWNS) {
                steps.add(Step.of("laplace.splitLong", factored + " = " + split,
                        Map.of("count", String.valueOf(unknowns))));
            } else {
                addSplitting(steps, factored);
                steps.add(Step.of("laplace.split", written + " = " + split));
            }
        }
        for (int i = 0; i < terms.size(); i++) {
            steps.add(lookUp(terms.get(i), this.functions.get(i)));
        }
        if (terms.size() > 1) {
            steps.add(Step.of("laplace.inverseAdd", inverseOf(written) + " = " + LaplaceTransform.latex(text())));
        }
        return steps;
    }

    static String inverseOf(final String latex) {
        return "\\mathcal{L}^{-1}\\left\\{" + latex + "\\right\\}";
    }

    /** {@return the fraction with its denominator factored, and whole numbers above the line} */
    String factored() {
        if (this.fraction.top().isZero()) {
            return "0";
        }
        BigInteger common = BigInteger.ONE;
        for (final ExactNumber coefficient : this.fraction.top().coefficients()) {
            common = common.multiply(coefficient.denominator().divide(common.gcd(coefficient.denominator())));
        }
        final String top = RationalTerm.polynomial(this.fraction.top().times(ExactNumber.of(new BigDecimal(common)))
                .coefficients(), this.variable);
        final String bottom = Stream.concat(Stream.of(common).filter(number -> !number.equals(BigInteger.ONE))
                .map(BigInteger::toString), this.parts.factors().stream().map(factor -> factor.text(factor.multiplicity(),
                this.variable))).collect(Collectors.joining("*"));
        final boolean isTerm = this.fraction.top().coefficients().stream().filter(value -> value.signum() != 0).count() == 1;
        // -s/(s + 1) and not (-s)/(s + 1)
        return isTerm && top.startsWith("-") ? "-(" + over(top.substring(1), "(" + bottom + ")") + ")"
                : over(top, "(" + bottom + ")");
    }

    private static String over(final String top, final String bottom) {
        return "(" + top + ")/" + bottom;
    }

    /** {@return a fraction with unknown numbers for each power of each factor, as the letters come} */
    private List<Guess> guesses() {
        final List<String> letters = Stream.of("A", "B", "C", "D", "F", "G", "H", "J", "K")
                .filter(letter -> !letter.equals(this.variable) && !letter.equals(this.result)).toList();
        final List<Guess> guesses = new ArrayList<>();
        int used = 0;
        for (final Factor factor : this.parts.factors()) {
            for (int power = factor.multiplicity(); power > 0; power--) {
                final String first = letters.get(used++);
                guesses.add(new Guess(factor, power, factor.distance().signum() == 0 ? first
                        : first + "*" + this.variable + " + " + letters.get(used++)));
            }
        }
        return guesses;
    }

    /** Adds the steps that write the fraction with unknown numbers and find them. */
    private void addSplitting(final List<Step> steps, final String factored) {
        final List<Guess> guesses = guesses();
        final String sum = guesses.stream().map(guess -> over(guess.numerator(), guess.factor().text(guess.power(),
                this.variable))).collect(Collectors.joining(" + "));
        steps.add(Step.of("laplace.guess", factored + " = " + LaplaceTransform.latex(sum)));
        final String product = guesses.stream().map(guess -> {
            final String others = this.parts.factors().stream().map(factor -> factor.text(factor.multiplicity()
                    - (factor.equals(guess.factor()) ? guess.power() : 0), this.variable))
                    .filter(text -> !text.isEmpty()).collect(Collectors.joining("*"));
            return others.isEmpty() ? guess.numerator() : "(" + guess.numerator() + ")*" + others;
        }).collect(Collectors.joining(" + "));
        steps.add(Step.of("laplace.compare", LaplaceTransform.latex(RationalTerm.polynomial(
                this.fraction.top().coefficients(), this.variable)) + " = " + LaplaceTransform.latex(product),
                Map.of("s", this.variable)));
        steps.add(Step.of("laplace.unknowns", guesses.stream().flatMap(this::values).collect(Collectors.joining(GAP))));
    }

    /** {@return the numbers for the letters of one fraction, as LaTeX} */
    private Stream<String> values(final Guess guess) {
        final List<ExactNumber> numerator = this.parts.terms().stream().filter(term -> term.power() == guess.power()
                && term.center().equals(guess.factor().center()) && term.distance().equals(guess.factor().distance()))
                .findFirst().map(RationalTerm::numerator).orElse(List.of());
        final String[] letters = guess.numerator().replace("*" + this.variable, "").split(" \\+ ");
        return IntStream.range(0, letters.length).mapToObj(i -> {
            final int power = letters.length - 1 - i;
            return letters[i] + " = " + LaplaceTransform.latex(SolutionText.number(power < numerator.size()
                    ? numerator.get(power) : ExactNumber.ZERO));
        });
    }

    /** {@return the step that finds the function for one fraction} */
    private Step lookUp(final RationalTerm term, final ExponentialPolynomial function) {
        final String rule;
        if (term.distance().signum() == 0) {
            rule = term.center().signum() == 0 ? "inversePower" : "inverseShiftedPower";
        } else if (term.distance().signum() < 0) {
            rule = "inverseRealPair";
        } else if (term.power() > 1) {
            rule = "inverseRepeatedWave";
        } else {
            rule = term.center().signum() == 0 ? "inverseWave" : "inverseShiftedWave";
        }
        return Step.of("laplace." + rule, inverseOf(LaplaceTransform.latex(RationalTerm.sum(List.of(term), this.variable)))
                + " = " + LaplaceTransform.latex(SolutionText.sum(SolutionText.terms(function, this.result))),
                Map.of("s", this.variable, "t", this.result));
    }
}
