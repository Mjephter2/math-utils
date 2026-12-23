package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.ParseException;
import io.github.mjephter2.mathutils.parser.Relation;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * An ordinary differential equation: an equation for an unknown function of one variable that holds
 * its derivatives, such as y'' + 3y' + 2y = 0. {@link #parse(String)} reads one and {@link #solve()}
 * finds every function that solves it.
 *
 * <p>So far, the equations that can be solved are the linear ones with constant coefficients:
 * a_n·y⁽ⁿ⁾ + … + a_1·y' + a_0·y = f(x), where f is made of powers of x, exponentials, sines and cosines,
 * such as x·eˣ or cos²(x).
 *
 * @since 2.0.0
 */
public final class DifferentialEquation {

    private final String text;
    private final Relation relation;
    private final String function;
    private final String variable;
    private final int order;
    private final Optional<LinearForm> linear;

    /**
     * @param text the text the equation was read from
     * @param relation the equation, with a Greek letter in place of each derivative
     * @param function the name of the unknown function
     * @param variable the name of the variable
     * @param order the highest order of a derivative in the text
     * @param linear the equation in linear form, when it is linear
     */
    DifferentialEquation(final String text, final Relation relation, final String function, final String variable,
                         final int order, final Optional<LinearForm> linear) {
        this.text = text;
        this.relation = relation;
        this.function = function;
        this.variable = variable;
        // a derivative that cancels out does not count
        this.order = linear.map(form -> form.coefficients().isEmpty() ? 0 : form.coefficients().lastKey())
                .orElse(order);
        this.linear = linear;
    }

    /**
     * {@return the differential equation written in the given text}
     *
     * <p>A derivative is written with primes, as in {@code y'} and {@code y''}, or as {@code dy/dx} and
     * {@code d^2y/dx^2}, up to order 10. The letter that is differentiated is the unknown function, and
     * the only other letter allowed is the variable it depends on: {@code x'' + x = sin(t)} is an equation
     * for x as a function of t. When no other letter appears, the variable is x, or t for a function named
     * x. The function may be written with its variable, as in {@code y'(x) = y(x)}. Everything else is
     * written as {@link ExpressionParser} reads it.
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not two expressions joined by =, holds no derivative or
     * those of two functions, has a second variable, or its derivatives cancel out, as in y' = y' + 1
     */
    public static DifferentialEquation parse(final String text) {
        return EquationReader.read(Objects.requireNonNull(text, "text"));
    }

    /** {@return the order: that of the highest derivative in the equation, such as 2 for y'' + y = 0} */
    public int order() {
        return this.order;
    }

    /** {@return the name of the unknown function, such as y} */
    public String functionName() {
        return this.function;
    }

    /** {@return the name of the variable the unknown function depends on, such as x} */
    public String variableName() {
        return this.variable;
    }

    /**
     * {@return the general solution: a formula with as many constants as the order, that gives every
     * solution of the equation as the constants run through the real numbers}
     *
     * <p>The formula comes from the roots r of the characteristic equation a_n·rⁿ + … + a_1·r + a_0 = 0.
     * They are exact when {@code PolynomialEquation.solveComplex()} finds them exactly, and decimals
     * otherwise. For a right side f(x), one solution of the full equation is added, found by the method of
     * undetermined coefficients, so y'' + y = x gives y = C_1·cos(x) + C_2·sin(x) + x.
     * @throws UnsupportedOperationException when the equation is not linear, a coefficient is not a
     * constant known exactly, such as x or π, or the terms without the unknown function are not sums and
     * products of numbers known exactly, powers of the variable x, and e^(kx), sin(kx) and cos(kx)
     */
    public DifferentialSolution solve() {
        final LinearForm form = this.linear.orElseThrow(() -> new UnsupportedOperationException(
                "Only linear differential equations can be solved, and this one is not linear: " + this.text));
        final List<ExactNumber> coefficients = form.constants().orElseThrow(() -> new UnsupportedOperationException(
                "Only differential equations whose coefficients are fractions or square roots can be solved: "
                        + this.text));
        final ExponentialPolynomial rest = form.rest().map(terms -> ExponentialPolynomial.of(terms)
                .orElseThrow(() -> unsupportedRightSide())).orElse(ExponentialPolynomial.ZERO);
        final List<Variable> constants = constants(this.order);
        final String homogeneous = SolutionText.homogeneous(CharacteristicRoots.of(coefficients), constants, this.variable);
        try {
            return new DifferentialSolution(ExpressionParser.parseRelation(this.function + " = "
                    + SolutionText.plus(homogeneous, ParticularSolution.of(coefficients, rest.negate()), this.variable)),
                    constants);
        } catch (ArithmeticException e) {
            // two different square roots meet, such as √2 and √3
            throw unsupportedRightSide();
        }
    }

    private UnsupportedOperationException unsupportedRightSide() {
        return new UnsupportedOperationException("The terms without " + this.function + " can only be sums and products of "
                + "powers of " + this.variable + ", e^(k" + this.variable + "), sin(k" + this.variable + ") and cos(k"
                + this.variable + "), with fractions or a square root as numbers: " + this.text);
    }

    /** {@return names for the constants of a solution: C for one, C_1, C_2 and so on for more} */
    private List<Variable> constants(final int count) {
        final String letter = Stream.of("C", "K", "A")
                .filter(name -> !name.equals(this.function) && !name.equals(this.variable)).findFirst().orElseThrow();
        return count == 1 ? List.of(new Variable(letter))
                : IntStream.rangeClosed(1, count).mapToObj(i -> new Variable(letter + "_" + i)).toList();
    }

    /** {@return the equation as it was written} */
    @Override
    public String toString() {
        return this.text;
    }

    /** {@return the equation as LaTeX, with primes for derivatives, such as {@code y'' + 3y' + 2y = 0}} */
    public String toLatex() {
        return EquationReader.withDerivatives(LatexPrinter.print(this.relation), this.function);
    }
}
