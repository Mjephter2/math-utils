package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.ExponentialPolynomial.Key;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.ParseException;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * The Laplace transform, which turns a function f(t) into F(s) = ∫₀^∞ f(t)·e^(-st) dt. It turns derivatives
 * into products with s, and so differential equations into equations without derivatives.
 *
 * <p>It covers sums and products of powers of t, exponentials, sines and cosines, such as t²·e^(-t) or
 * sin²(3t), with fractions or square roots as numbers. Their transforms are fractions of polynomials.
 *
 * @since 2.0.0
 */
public final class LaplaceTransform {

    private LaplaceTransform() {
    }

    /**
     * {@return the Laplace transform of a function, exactly} The transform of sin(2t) is 2/(s^2 + 4). It
     * holds for every s that is larger than the rate of each exponential in the function. An {@link Expression}
     * holds its numbers as doubles, so a whole number of more than 15 digits, such as 25!, may be rounded.
     * @param function the text of the function, such as {@code 3t^2*e^(-t)}, as {@link ExpressionParser}
     * reads it, with at most one variable. The transform is written in s, or in p for a function of s.
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not an expression or has more than one variable
     * @throws UnsupportedOperationException when the function is not of the kind described for this class
     */
    public static Expression of(final String function) {
        return Function.read(function).transform();
    }

    /**
     * Finds the transform as {@link #of(String)} does and records each step, written as LaTeX. The steps
     * multiply the function out, transform each term with a rule from the table, and add the results.
     * @param function the text of the function
     * @return the transform and its steps
     * @throws NullPointerException when {@link #of(String)} does
     * @throws ParseException when {@link #of(String)} does
     * @throws UnsupportedOperationException when {@link #of(String)} does
     */
    public static Solution<Expression> ofWithSteps(final String function) {
        final Function read = Function.read(function);
        return new Solution<>(read.transform(), read.steps());
    }

    /**
     * {@return the function whose Laplace transform is given, exactly} For 1/(s^2 + 3s + 2) that is e^(-t) - e^(-2t).
     * It is found by splitting the transform into partial fractions.
     * @param transform the text of the transform, a fraction of polynomials up to degree 40 in at most one
     * variable, whose degree above the line is below that under it. The function is written in t, or in x
     * for a transform in t.
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not an expression or has more than one variable
     * @throws UnsupportedOperationException when it is not such a fraction, or no factors of its denominator with
     * fractions or square roots as numbers are found
     */
    public static Expression inverse(final String transform) {
        return ExpressionParser.parse(InverseLaplace.read(transform).text());
    }

    /**
     * Finds the function as {@link #inverse(String)} does and records each step, written as LaTeX. The steps factor
     * the denominator, split the transform into partial fractions and look each of them up in the table.
     * @param transform the text of the transform
     * @return the function and its steps
     * @throws NullPointerException when {@link #inverse(String)} does
     * @throws ParseException when {@link #inverse(String)} does
     * @throws UnsupportedOperationException when {@link #inverse(String)} does
     */
    public static Solution<Expression> inverseWithSteps(final String transform) {
        final InverseLaplace read = InverseLaplace.read(transform);
        return new Solution<>(ExpressionParser.parse(read.text()), read.steps(latex(transform)));
    }

    /**
     * {@return the transforms of the terms of a function, one fraction for each kind of term}
     * @throws ArithmeticException when a term holds two different square roots
     */
    static List<RationalTerm> terms(final ExponentialPolynomial function) {
        return function.terms().entrySet().stream().map(term -> term(term.getKey(), term.getValue())).toList();
    }

    /**
     * {@return the transform of the real part of c·tⁿ·e^((a + bi)t)} The transform of tⁿ·e^(rt) is n!/(s - r)ⁿ⁺¹,
     * and taking the real part for a real s gives n!·Re(c·(s - a + bi)ⁿ⁺¹)/((s - a)² + b²)ⁿ⁺¹.
     */
    private static RationalTerm term(final Key key, final ExactComplex coefficient) {
        ExactComplex factor = coefficient;
        for (int i = 2; i <= key.power(); i++) {
            factor = factor.multiply(ExactComplex.real(ExactNumber.of(i)));
        }
        final int power = key.power() + 1;
        if (key.frequency().signum() == 0) {
            return new RationalTerm(List.of(factor.re()), key.rate(), ExactNumber.ZERO, power);
        }
        final ExactComplex shift = new ExactComplex(key.rate().negate(), key.frequency());
        List<ExactComplex> product = List.of(factor);
        for (int i = 0; i < power; i++) {
            final List<ExactComplex> last = product;
            product = IntStream.rangeClosed(0, last.size()).mapToObj(j -> (j == 0 ? ExactComplex.ZERO : last.get(j - 1))
                    .add(j == last.size() ? ExactComplex.ZERO : last.get(j).multiply(shift))).toList();
        }
        List<ExactNumber> numerator = product.stream().map(ExactComplex::re).toList();
        while (numerator.get(numerator.size() - 1).signum() == 0) {
            numerator = numerator.subList(0, numerator.size() - 1);
        }
        return new RationalTerm(numerator, key.rate(), key.frequency().multiply(key.frequency()), power);
    }

    /**
     * {@return the steps that find the transform of a sum of terms}
     * @param variable the name of its variable
     * @param result the name of the variable of the transform
     */
    static List<Step> steps(final ExponentialPolynomial sum, final String variable, final String result) {
        return new Function(ExpressionParser.parse(SolutionText.sum(SolutionText.terms(sum, variable))), sum, variable, result,
                terms(sum)).steps();
    }

    static String latex(final String text) {
        return LatexPrinter.print(ExpressionParser.parse(text));
    }

    /** {@return the transform of a function, written as ℒ{f}} */
    static String transformOf(final String latex) {
        return "\\mathcal{L}\\left\\{" + latex + "\\right\\}";
    }

    /**
     * A function to transform.
     * @param expression the function as it was written
     * @param sum the function as a sum of terms
     * @param variable the name of its variable
     * @param result the name of the variable of the transform
     * @param terms the transform of each term
     */
    private record Function(Expression expression, ExponentialPolynomial sum, String variable, String result,
                            List<RationalTerm> terms) {

        static Function read(final String text) {
            final Expression expression = ExpressionParser.parse(Objects.requireNonNull(text, "function"));
            final String variable = SingleVariable.of(expression, text).orElse("t");
            final ExponentialPolynomial sum = ExponentialPolynomial.of(expression).orElseThrow(() -> unsupported(text));
            try {
                return new Function(expression, sum, variable, variable.equals("s") ? "p" : "s",
                        LaplaceTransform.terms(sum));
            } catch (ArithmeticException e) {
                throw unsupported(text);
            }
        }

        private static UnsupportedOperationException unsupported(final String text) {
            return new UnsupportedOperationException("Only sums and products of powers, exponentials such as e^(2t), sines "
                    + "and cosines have a transform here, with fractions or a square root as numbers: " + text);
        }

        Expression transform() {
            return ExpressionParser.parse(RationalTerm.sum(this.terms, this.result));
        }

        List<Step> steps() {
            final List<Step> steps = new ArrayList<>();
            final String written = LatexPrinter.print(this.expression);
            if (this.sum.terms().isEmpty()) {
                return List.of(Step.of("laplace.zero", transformOf(written) + " = 0"));
            }
            final String expanded = latex(SolutionText.sum(SolutionText.terms(this.sum, this.variable)));
            if (!expanded.equals(written)) {
                steps.add(Step.of("laplace.expand", written + " = " + expanded));
            }
            this.sum.terms().forEach((key, coefficient) -> {
                // a wave is looked up as a cosine and a sine
                if (coefficient.re().signum() != 0) {
                    steps.add(step(key, ExactComplex.real(coefficient.re()), key.frequency().signum() == 0 ? "" : "cos"));
                }
                if (coefficient.im().signum() != 0) {
                    steps.add(step(key, new ExactComplex(ExactNumber.ZERO, coefficient.im()), "sin"));
                }
            });
            if (steps.size() > 1) {
                steps.add(Step.of("laplace.add", transformOf(written) + " = " + LatexPrinter.print(transform())));
            }
            return steps;
        }

        /** {@return the step that transforms one term with the rule for its kind} */
        private Step step(final Key key, final ExactComplex coefficient, final String wave) {
            final ExponentialPolynomial term = new ExponentialPolynomial(Map.of(key, coefficient));
            final boolean isPlain = key.rate().signum() == 0;
            final String rule;
            if (wave.isEmpty()) {
                rule = key.power() == 0 ? isPlain ? "constant" : "exponential" : isPlain ? "power" : "shiftedPower";
            } else {
                rule = key.power() > 0 ? "timesPower" : isPlain ? wave : wave + "Shifted";
            }
            return Step.of("laplace." + rule, transformOf(latex(SolutionText.sum(SolutionText.terms(term, this.variable))))
                    + " = " + latex(RationalTerm.sum(LaplaceTransform.terms(term), this.result)),
                    Map.of("t", this.variable, "s", this.result));
        }
    }
}
