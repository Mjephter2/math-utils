package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.ParseException;
import io.github.mjephter2.mathutils.parser.Relation;
import io.github.mjephter2.mathutils.steps.Solution;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A system of differential equations of order 1: as many equations as unknown functions, which all depend on the same
 * variable, such as x' = x + 2y, y' = 3x + 2y. {@link #parse(String)} reads one, and {@link #solve()} finds all functions
 * that solve it.
 *
 * <p>So far, linear systems with constant coefficients can be solved. Terms without one of the functions may be made of
 * powers of the variable, exponentials, sines and cosines, as in x' = y + 1, y' = x - sin(t).
 *
 * @since 2.0.0
 */
public final class DifferentialSystem {

    /** The most functions of a system. */
    static final int MAX_SIZE = 10;

    private final String text;
    private final List<Relation> equations;
    private final List<String> functions;
    private final String variable;

    /**
     * @param text the text the system was read from
     * @param equations the equations, with a Greek letter in place of each derivative
     * @param functions the names of the unknown functions, as many as there are equations
     * @param variable the name of the variable
     */
    DifferentialSystem(final String text, final List<Relation> equations, final List<String> functions,
                       final String variable) {
        this.text = text;
        this.equations = List.copyOf(equations);
        this.functions = List.copyOf(functions);
        this.variable = variable;
    }

    /**
     * {@return the system written in the given text} The equations are separated by commas, semicolons or line breaks.
     * A derivative is written as {@code x'} or {@code dx/dt}. The letters that are differentiated are the unknown
     * functions, at most 10, and the only other letter allowed is the variable they depend on. When there is none, the
     * variable is t. The functions may be written with their variable, as in {@code x'(t) = y(t)}. Everything
     * else is written as {@link ExpressionParser} reads it.
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when a part is not two expressions joined by =, when there are more or fewer equations than
     * functions with a derivative, or when there is a second variable or a derivative of a higher order
     */
    public static DifferentialSystem parse(final String text) {
        return SystemReader.read(Objects.requireNonNull(text, "text"));
    }

    /** {@return the names of the unknown functions, in the order in which their derivatives appear} */
    public List<String> functionNames() {
        return this.functions;
    }

    /** {@return the name of the variable the functions depend on, such as t} */
    public String variableName() {
        return this.variable;
    }

    /**
     * {@return the general solution: a formula for each function, with as many constants as functions, that give every
     * solution as the constants run through the real numbers}
     *
     * <p>In matrix form the system is x' = A·x. An eigenvalue λ of A with the eigenvector v gives the solution v·e^(λt), and
     * a pair of complex eigenvalues a ± bi gives two solutions with cos(bt) and sin(bt). When a repeated eigenvalue has
     * too few eigenvectors, generalized ones give solutions with powers of t.
     *
     * <p>When there are terms without a function, one solution of the full system is added, found by the method of
     * undetermined coefficients.
     * @throws UnsupportedOperationException when the system is of another kind, when it cannot be solved for the
     * derivatives, or when an eigenvalue has no exact form with fractions and one square root
     */
    public DifferentialSystemSolution solve() {
        return solved(LinearSystemSolver::general);
    }

    /**
     * {@return the one solution that has the given starting values, with no constants left in it} For x' = -y, y' = x with
     * x(0) = 1 and y(0) = 0 that is x = cos(t), y = sin(t).
     * @param conditions the values of all the functions at one point; see {@link SystemConditions#parse(String)}
     * @throws NullPointerException when the conditions are null
     * @throws IllegalArgumentException when they are not for exactly the functions of this system
     * @throws UnsupportedOperationException when {@link #solve()} does
     */
    public DifferentialSystemSolution solve(final SystemConditions conditions) {
        final List<ExactNumber> values = values(conditions);
        return solved(solver -> solver.starting(conditions.point(), values));
    }

    /**
     * Solves the system as {@link #solve()} does and records each step, written as LaTeX. The steps write the system with
     * a matrix, find its eigenvalues and eigenvectors, and add up the solutions these give.
     * @return the solution and its steps
     * @throws UnsupportedOperationException when {@link #solve()} does
     */
    public Solution<DifferentialSystemSolution> solveWithSteps() {
        return solved(solver -> new Solution<>(solver.general(), solver.steps()));
    }

    /**
     * Solves the system as {@link #solve(SystemConditions)} does and records each step: those of
     * {@link #solveWithSteps()}, then the equations that the starting values give for the constants.
     * @param conditions the values of all the functions at one point
     * @return the solution and its steps
     * @throws NullPointerException when {@link #solve(SystemConditions)} does
     * @throws IllegalArgumentException when {@link #solve(SystemConditions)} does
     * @throws UnsupportedOperationException when {@link #solve(SystemConditions)} does
     */
    public Solution<DifferentialSystemSolution> solveWithSteps(final SystemConditions conditions) {
        final List<ExactNumber> values = values(conditions);
        return solved(solver -> new Solution<>(solver.starting(conditions.point(), values),
                solver.steps(conditions.point(), values)));
    }

    /** {@return the starting value of each function, in their order} */
    private List<ExactNumber> values(final SystemConditions conditions) {
        final Set<String> names = conditions.values().keySet();
        if (!names.equals(Set.copyOf(this.functions))) {
            throw new IllegalArgumentException("The system needs starting values for " + String.join(", ", this.functions)
                    + ", not for " + String.join(", ", names));
        }
        return this.functions.stream().map(conditions.values()::get).toList();
    }

    private <T> T solved(final Function<LinearSystemSolver, T> use) {
        try {
            return use.apply(solver());
        } catch (ArithmeticException e) {
            throw new UnsupportedOperationException("Different square roots meet in the solution of this system: " + this.text,
                    e);
        }
    }

    /** {@return the solver for the system, brought to the form x' = A·x + f} */
    private LinearSystemSolver solver() {
        final int size = this.functions.size();
        // each equation as M·x' = N·x + r, with M, N and the numbers 1 that keep track of the r beside each other
        final ExactComplex[][] rows = new ExactComplex[size][3 * size];
        final List<ExponentialPolynomial> rests = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            final LinearForm form = LinearForm.of(this.equations.get(i).left(), this.equations.get(i).right(), places())
                    .orElseThrow(() -> new UnsupportedOperationException("This system is not linear: " + this.text));
            for (int j = 0; j < size; j++) {
                rows[i][j] = ExactComplex.real(number(form.coefficients().get(j)));
                rows[i][size + j] = ExactComplex.real(number(form.coefficients().get(size + j)).negate());
                rows[i][2 * size + j] = i == j ? ExactComplex.ONE : ExactComplex.ZERO;
            }
            rests.add(form.rightSide().orElseThrow(() -> new UnsupportedOperationException("The terms without "
                    + String.join(", ", this.functions) + " can only be sums and products of powers of " + this.variable
                    + ", e^(k" + this.variable + "), sin(k" + this.variable + ") and cos(k" + this.variable
                    + "), with fractions or a square root as numbers: " + this.text)));
        }
        if (ExactElimination.reduce(rows, size).size() < size) {
            throw new UnsupportedOperationException("This system cannot be solved for " + this.functions.stream()
                    .map(name -> name + "'").collect(Collectors.joining(", ")) + ": " + this.text);
        }
        final ExactComplex[][] matrix = Stream.of(rows).map(row -> Arrays.copyOfRange(row, size, 2 * size))
                .toArray(ExactComplex[][]::new);
        final List<ExponentialPolynomial> right = Stream.of(rows).map(row -> IntStream.range(0, size)
                .mapToObj(j -> rests.get(j).times(ExponentialPolynomial.constant(row[2 * size + j].re())))
                .reduce(ExponentialPolynomial.ZERO, ExponentialPolynomial::plus)).toList();
        final List<EigenChains> chains = EigenChains.of(matrix).orElseThrow(() -> new UnsupportedOperationException(
                "An eigenvalue of this system has no form with fractions and square roots: " + this.text));
        return new LinearSystemSolver(this.functions, this.variable, matrix, right, chains);
    }

    /** {@return a coefficient, which is null when it is 0} */
    private ExactNumber number(final Expression coefficient) {
        return coefficient == null ? ExactNumber.ZERO : ExactConstants.of(coefficient).orElseThrow(() ->
                new UnsupportedOperationException("The coefficients of the system can only be fractions or square roots: "
                        + this.text));
    }

    /** {@return the place of each name in an equation: the derivatives first, and then the functions} */
    private Map<String, Integer> places() {
        final Map<String, Integer> places = new HashMap<>();
        for (int i = 0; i < this.functions.size(); i++) {
            places.put(EquationReader.mark(i + 1), i);
            places.put(this.functions.get(i), this.functions.size() + i);
        }
        return places;
    }

    /** {@return the system as it was written} */
    @Override
    public String toString() {
        return this.text;
    }

    /** {@return the system as LaTeX, with the equations below each other and primes for the derivatives} */
    public String toLatex() {
        return DifferentialSystemSolution.system(this.equations.stream().map(equation -> {
            String latex = LatexPrinter.print(equation);
            for (int i = 0; i < this.functions.size(); i++) {
                latex = latex.replace(Latex.variable(EquationReader.mark(i + 1)), this.functions.get(i) + "'");
            }
            return latex;
        }).toList());
    }
}
