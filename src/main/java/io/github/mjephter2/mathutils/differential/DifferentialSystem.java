package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.ParseException;
import io.github.mjephter2.mathutils.parser.Relation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A system of differential equations of order 1: as many equations as unknown functions, which all depend on the same
 * variable, such as x' = x + 2y, y' = 3x + 2y. {@link #parse(String)} reads one, and {@link #solve()} finds all functions
 * that solve it.
 *
 * <p>So far, linear systems with constant coefficients can be solved, when every term holds one of the functions.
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
     * @throws UnsupportedOperationException when the system is of another kind, when it cannot be solved for the
     * derivatives, or when an eigenvalue has no exact form with fractions and one square root
     */
    public DifferentialSystemSolution solve() {
        try {
            final List<EigenChains> chains = EigenChains.of(matrix()).orElseThrow(() -> new UnsupportedOperationException(
                    "An eigenvalue of this system has no form with fractions and square roots: " + this.text));
            return general(chains.stream().flatMap(chain -> chain.solutions().stream()).toList());
        } catch (ArithmeticException e) {
            throw new UnsupportedOperationException("Different square roots meet in the solution of this system: " + this.text,
                    e);
        }
    }

    /** {@return the solution C_1·φ_1 + C_2·φ_2 + …} */
    private DifferentialSystemSolution general(final List<List<ExponentialPolynomial>> solutions) {
        final String letter = Stream.of("C", "K", "A", "B").filter(name -> !this.functions.contains(name)
                && !name.equals(this.variable)).findFirst().orElse("D");
        final List<Variable> constants = IntStream.rangeClosed(1, this.functions.size())
                .mapToObj(i -> new Variable(letter + "_" + i)).toList();
        return new DifferentialSystemSolution(IntStream.range(0, this.functions.size()).mapToObj(i -> {
            // what each product such as e^t*cos(2*t) is multiplied by
            final Map<String, List<WrittenTerm>> products = new LinkedHashMap<>();
            for (int j = 0; j < solutions.size(); j++) {
                for (final WrittenTerm term : SolutionText.terms(solutions.get(j).get(i), this.variable)) {
                    products.computeIfAbsent(term.product(), product -> new ArrayList<>())
                            .add(new WrittenTerm(term.coefficient(), constants.get(j).getName()));
                }
            }
            return ExpressionParser.parseRelation(this.functions.get(i) + " = "
                    + SolutionText.sum(products.entrySet().stream()
                    .flatMap(entry -> SolutionText.multiplied(entry.getValue(), entry.getKey()).stream()).toList()));
        }).toList(), constants);
    }

    /** {@return A, when the system is x' = A·x} */
    private ExactComplex[][] matrix() {
        final int size = this.functions.size();
        // each equation as M·x' = N·x, beside each other
        final ExactComplex[][] rows = new ExactComplex[size][2 * size];
        for (int i = 0; i < size; i++) {
            final LinearForm form = LinearForm.of(this.equations.get(i).left(), this.equations.get(i).right(), places())
                    .orElseThrow(() -> new UnsupportedOperationException("This system is not linear: " + this.text));
            if (form.rest().isPresent()) {
                throw new UnsupportedOperationException("Every term of the system has to hold one of the functions "
                        + String.join(", ", this.functions) + ": " + this.text);
            }
            for (int j = 0; j < 2 * size; j++) {
                final ExactNumber number = number(Optional.ofNullable(form.coefficients().get(j)));
                rows[i][j] = ExactComplex.real(j < size ? number : number.negate());
            }
        }
        if (ExactElimination.reduce(rows, size).size() < size) {
            throw new UnsupportedOperationException("This system cannot be solved for " + this.functions.stream()
                    .map(name -> name + "'").collect(Collectors.joining(", ")) + ": " + this.text);
        }
        return Stream.of(rows).map(row -> Arrays.copyOfRange(row, size, 2 * size)).toArray(ExactComplex[][]::new);
    }

    private ExactNumber number(final Optional<Expression> coefficient) {
        return coefficient.map(expression -> ExactConstants.of(expression).orElseThrow(() -> new UnsupportedOperationException(
                "The coefficients of the system can only be fractions or square roots: " + this.text))).orElse(ExactNumber.ZERO);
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
