package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import io.github.mjephter2.mathutils.differential.ExponentialPolynomial.Key;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.Relation;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Solves a linear system x' = A·x + f(t) with constant coefficients, where f is made of powers of t, exponentials,
 * sines and cosines.
 */
final class LinearSystemSolver {

    /** Stands between two things on the same line of a step. */
    private static final String GAP = ", \\quad ";

    private static final String LAMBDA = "\\lambda";

    private final List<String> functions;
    private final String variable;
    /** A. */
    private final ExactComplex[][] matrix;
    /** f. */
    private final List<ExponentialPolynomial> rightSide;
    private final List<EigenChains> chains;
    /** The names of the constants in the general solution. */
    private final List<Variable> constants;
    /** Solutions of x' = A·x that all others are sums of, each as its parts. */
    private final List<List<ExponentialPolynomial>> solutions;
    /** One solution of the full system. */
    private final List<ExponentialPolynomial> particular;
    /** What the unknown vectors in the form of that solution are multiplied by, such as t*e^t; empty for 1. */
    private final List<String> guess = new ArrayList<>();

    /** The rate a and the frequency b that some terms of f share. */
    private record Exponent(ExactNumber rate, ExactNumber frequency) {
    }

    /**
     * @param functions the names of the functions
     * @param variable the name of the variable
     * @param matrix A
     * @param rightSide f
     * @param chains the eigenvalues of A
     * @throws ArithmeticException when two different square roots meet
     */
    LinearSystemSolver(final List<String> functions, final String variable, final ExactComplex[][] matrix,
                       final List<ExponentialPolynomial> rightSide, final List<EigenChains> chains) {
        this.functions = functions;
        this.variable = variable;
        this.matrix = matrix;
        this.rightSide = rightSide;
        this.chains = chains;
        final String letter = Stream.of("C", "K", "A", "B").filter(name -> !functions.contains(name)
                && !name.equals(variable)).findFirst().orElse("D");
        this.constants = IntStream.rangeClosed(1, functions.size()).mapToObj(i -> new Variable(letter + "_" + i)).toList();
        this.solutions = chains.stream().flatMap(chain -> chain.solutions().stream()).toList();
        this.particular = particular();
    }

    /**
     * The constants for some starting values, and the equations that give them.
     * @param shifted the text of t - t₀, or of t when t₀ is 0
     * @param rows the values of the φ at 0, a row for each function
     * @param right the starting values without the part of p in them
     * @param constants c_1, c_2, …
     */
    private record Found(String shifted, ExactNumber[][] rows, List<ExponentialPolynomial> right,
                         List<ExponentialPolynomial> constants) {
    }

    /** {@return the solution C_1·φ_1 + C_2·φ_2 + … + p with free constants} */
    DifferentialSystemSolution general() {
        return general(this.variable, this.particular);
    }

    /** {@return C_1·φ_1 + C_2·φ_2 + … at the given variable, plus the added functions} */
    private DifferentialSystemSolution general(final String at, final List<ExponentialPolynomial> added) {
        return solution(i -> {
            // what each product such as e^t*cos(2*t) is multiplied by
            final Map<String, List<WrittenTerm>> products = new LinkedHashMap<>();
            for (int j = 0; j < this.solutions.size(); j++) {
                for (final WrittenTerm term : SolutionText.terms(this.solutions.get(j).get(i), at)) {
                    products.computeIfAbsent(term.product(), product -> new ArrayList<>())
                            .add(new WrittenTerm(term.coefficient(), this.constants.get(j).getName()));
                }
            }
            return Stream.concat(products.entrySet().stream().flatMap(entry -> SolutionText.multiplied(entry.getValue(),
                    entry.getKey()).stream()), SolutionText.terms(added.get(i), this.variable).stream()).toList();
        }, this.constants);
    }

    /**
     * {@return the solution with the given values at a point}
     * @param point the point t₀
     * @param values the value of each function there, in their order
     */
    DifferentialSystemSolution starting(final ExactNumber point, final List<ExactNumber> values) {
        return starting(find(point, values));
    }

    /** {@return the constants c_1, c_2, … of c_1·φ_1(t - t₀) + c_2·φ_2(t - t₀) + … + p(t)} */
    private Found find(final ExactNumber point, final List<ExactNumber> values) {
        // this way only values of the φ at 0 are needed, which are exact
        final String shifted = point.signum() == 0 ? this.variable : "(" + this.variable
                + SolutionText.plus("", ExponentialPolynomial.constant(point.negate()), this.variable) + ")";
        final int size = values.size();
        final ExactNumber[][] rows = new ExactNumber[size][size];
        final List<ExponentialPolynomial> right = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                rows[i][j] = this.solutions.get(j).get(i).at(ExactNumber.ZERO).constantValue().orElseThrow();
            }
            right.add(ExponentialPolynomial.constant(values.get(i)).plus(this.particular.get(i).at(point).negate()));
        }
        return new Found(shifted, rows, right, StartingValues.eliminate(Stream.of(rows).map(ExactNumber[]::clone)
                .toArray(ExactNumber[][]::new), new ArrayList<>(right)));
    }

    private DifferentialSystemSolution starting(final Found found) {
        return solution(i -> {
            final Map<String, ExponentialPolynomial> products = new LinkedHashMap<>();
            for (int j = 0; j < this.solutions.size(); j++) {
                for (final WrittenTerm term : SolutionText.terms(this.solutions.get(j).get(i), found.shifted())) {
                    products.merge(term.product(), found.constants().get(j).times(ExponentialPolynomial.constant(
                            term.coefficient())), ExponentialPolynomial::plus);
                }
            }
            for (final WrittenTerm term : SolutionText.terms(this.particular.get(i), this.variable)) {
                products.merge(term.product(), ExponentialPolynomial.constant(term.coefficient()),
                        ExponentialPolynomial::plus);
            }
            return products.entrySet().stream().flatMap(entry -> SolutionText.multiplied(
                    SolutionText.terms(entry.getValue(), ""), entry.getKey()).stream()).toList();
        }, List.of());
    }

    private DifferentialSystemSolution solution(final IntFunction<List<WrittenTerm>> terms, final List<Variable> free) {
        final List<Relation> formulas = IntStream.range(0, this.functions.size()).mapToObj(i ->
                ExpressionParser.parseRelation(this.functions.get(i) + " = " + SolutionText.sum(terms.apply(i)))).toList();
        return new DifferentialSystemSolution(formulas, free);
    }

    /** {@return the steps to the general solution} */
    List<Step> steps() {
        final List<Step> steps = new ArrayList<>();
        final boolean hasRightSide = this.rightSide.stream().anyMatch(part -> !part.terms().isEmpty());
        steps.add(Step.of("system.matrix", vector(this.functions.stream().map(name -> name + "'").toList()) + " = "
                + matrixLatex(this.matrix) + " " + vector(this.functions) + (hasRightSide ? " + "
                + functionVector(this.rightSide) : "")));
        steps.add(Step.of("system.characteristic", "\\det\\left(" + LAMBDA + " I - A\\right) = " + LaplaceTransform.latex(
                RationalTerm.polynomial(EigenChains.characteristicPolynomial(this.matrix), "\u03bb")) + " = 0"));
        steps.add(Step.of("system.eigenvalues", LinearSolver.rootsLatex(this.chains.stream().map(chain ->
                new Root(chain.value().toComplexNumber(), chain.multiplicity())).toList(), LAMBDA)));
        for (final EigenChains chain : this.chains) {
            addEigenvectors(steps, chain);
        }
        final List<ExponentialPolynomial> none = this.functions.stream().map(name -> ExponentialPolynomial.ZERO).toList();
        steps.add(Step.of(hasRightSide ? "system.homogeneous" : "system.general", general(this.variable, none).toLatex()));
        if (hasRightSide) {
            final String name = vector(this.functions.stream().map(function -> Latex.variable(function) + "_{p}").toList());
            steps.add(Step.of("system.guess", name + " = " + IntStream.range(0, this.guess.size()).mapToObj(i -> "u_{"
                    + (i + 1) + "}" + (this.guess.get(i).isEmpty() ? "" : " \\cdot " + LaplaceTransform.latex(
                    this.guess.get(i)))).collect(Collectors.joining(" + "))));
            steps.add(Step.of("system.particular", name + " = " + functionVector(this.particular)));
            steps.add(Step.of("system.add", general().toLatex()));
        }
        return steps;
    }

    /** {@return the steps to the solution with the given values at a point} */
    List<Step> steps(final ExactNumber point, final List<ExactNumber> values) {
        final List<Step> steps = steps();
        final Found found = find(point, values);
        if (point.signum() != 0) {
            steps.add(Step.of("system.shift", general(found.shifted(), this.particular).toLatex(),
                    Map.of("point", this.variable + " = " + point)));
        }
        final List<String> names = this.constants.stream().map(Variable::getName).toList();
        final String equations = DifferentialSystemSolution.system(IntStream.range(0, names.size())
                .mapToObj(i -> LaplaceTransform.latex(LinearSolver.combination(List.of(found.rows()[i]), names)) + " = "
                        + constantLatex(found.right().get(i))).toList());
        final String solved = DifferentialSystemSolution.system(IntStream.range(0, names.size())
                .mapToObj(i -> LaplaceTransform.latex(names.get(i)) + " = " + constantLatex(found.constants().get(i)))
                .toList());
        steps.add(Step.of("system.startingValues", equations));
        if (!equations.equals(solved)) {
            steps.add(Step.of("system.constants", solved));
        }
        steps.add(Step.of("system.solution", starting(found).toLatex()));
        return steps;
    }

    private void addEigenvectors(final List<Step> steps, final EigenChains eigen) {
        final ExactComplex value = eigen.value();
        final String name = LAMBDA + " = " + value.toLatex();
        final String shifted = matrixLatex(EigenChains.minus(this.matrix, value));
        final List<String> first = eigen.chains().stream().map(chain -> vector(chain.get(0))).toList();
        steps.add(Step.of(first.size() == 1 ? "system.eigenvector" : "system.eigenvectors", name + ": \\quad " + shifted
                + " v = 0" + GAP + (first.size() == 1 ? "v = " + first.get(0) : IntStream.range(0, first.size())
                .mapToObj(i -> "v_{" + (i + 1) + "} = " + first.get(i)).collect(Collectors.joining(GAP)))));
        for (final List<List<ExactComplex>> chain : eigen.chains()) {
            for (int i = 1; i < chain.size(); i++) {
                steps.add(Step.of("system.generalized", shifted + " w" + (chain.size() > 2 ? "_{" + i + "}" : "") + " = "
                        + vector(chain.get(i - 1)) + GAP + "w" + (chain.size() > 2 ? "_{" + i + "}" : "") + " = "
                        + vector(chain.get(i))));
            }
        }
        final boolean isChain = eigen.chains().get(0).size() > 1;
        final String rule = value.isReal() ? isChain ? "system.chainSolutions" : "system.solutions"
                : isChain ? "system.complexChainSolutions" : "system.complexSolutions";
        steps.add(Step.of(rule, eigen.solutions().stream().map(this::functionVector)
                .collect(Collectors.joining(GAP)), Map.of("t", this.variable)));
    }

    /** {@return functions of the variable below each other} */
    private String functionVector(final List<ExponentialPolynomial> parts) {
        return vector(parts.stream().map(part -> LaplaceTransform.latex(SolutionText.sum(SolutionText.terms(part,
                this.variable)))).toList());
    }

    private static String constantLatex(final ExponentialPolynomial constant) {
        return LaplaceTransform.latex(SolutionText.sum(SolutionText.terms(constant, "")));
    }

    private static String matrixLatex(final ExactComplex[][] matrix) {
        return "\\begin{pmatrix} " + Stream.of(matrix).map(row -> Stream.of(row).map(ExactComplex::toLatex)
                .collect(Collectors.joining(" & "))).collect(Collectors.joining(" \\\\ ")) + " \\end{pmatrix}";
    }

    /** {@return the entries, numbers or LaTeX, below each other} */
    private static String vector(final List<?> entries) {
        return "\\begin{pmatrix} " + entries.stream().map(entry -> entry instanceof ExactComplex number ? number.toLatex()
                : entry.toString()).collect(Collectors.joining(" \\\\ ")) + " \\end{pmatrix}";
    }

    /** {@return one solution of x' = A·x + f} */
    private List<ExponentialPolynomial> particular() {
        final Map<Exponent, Integer> degrees = new LinkedHashMap<>();
        this.rightSide.forEach(part -> part.terms().keySet().forEach(key -> degrees.merge(
                new Exponent(key.rate(), key.frequency()), key.power(), Math::max)));
        final List<Map<Key, ExactComplex>> terms = Stream.of(this.matrix)
                .<Map<Key, ExactComplex>>map(row -> new LinkedHashMap<>()).toList();
        degrees.forEach((exponent, degree) -> {
            // when a + bi is an eigenvalue, higher powers of t are needed
            int highest = degree;
            ExactComplex[] solution = undetermined(exponent, highest);
            while (solution.length == 0) {
                highest++;
                solution = undetermined(exponent, highest);
            }
            for (int power = highest; power >= 0; power--) {
                final Map<Key, ExactComplex> form = new LinkedHashMap<>();
                ExponentialPolynomial.addTo(form, power, exponent.rate(), exponent.frequency(),
                        new ExactComplex(ExactNumber.ONE, ExactNumber.ONE));
                SolutionText.terms(new ExponentialPolynomial(form), this.variable)
                        .forEach(term -> this.guess.add(term.product()));
                for (int i = 0; i < this.matrix.length; i++) {
                    ExponentialPolynomial.addTo(terms.get(i), power, exponent.rate(), exponent.frequency(),
                            solution[power * this.matrix.length + i]);
                }
            }
        });
        return terms.stream().map(ExponentialPolynomial::new).toList();
    }

    /**
     * {@return the coefficients of a polynomial U(t) for which U·e^(rt) solves x' = A·x + P(t)·e^(rt), those of each power
     * after the ones of the power below; none when no U of this degree does}
     *
     * <p>That is the case when U' + r·U = A·U + P. For each power k of t, (A - r)·U_k - (k + 1)·U_(k+1) = -P_k.
     */
    private ExactComplex[] undetermined(final Exponent exponent, final int degree) {
        final int size = this.matrix.length;
        final int unknowns = size * (degree + 1);
        final ExactComplex rate = new ExactComplex(exponent.rate(), exponent.frequency());
        final ExactComplex[][] rows = new ExactComplex[unknowns][unknowns + 1];
        for (int power = 0; power <= degree; power++) {
            final Key key = new Key(power, exponent.rate(), exponent.frequency());
            for (int i = 0; i < size; i++) {
                final ExactComplex[] row = rows[power * size + i];
                Arrays.fill(row, ExactComplex.ZERO);
                System.arraycopy(this.matrix[i], 0, row, power * size, size);
                row[power * size + i] = this.matrix[i][i].subtract(rate);
                if (power < degree) {
                    row[(power + 1) * size + i] = ExactComplex.real(ExactNumber.of(-power - 1));
                }
                row[unknowns] = this.rightSide.get(i).terms().getOrDefault(key, ExactComplex.ZERO).negate();
            }
        }
        final List<Integer> pivots = ExactElimination.reduce(rows, unknowns + 1);
        if (pivots.contains(unknowns)) {
            return new ExactComplex[0];
        }
        // unknowns that can be chosen are 0
        final ExactComplex[] solution = new ExactComplex[unknowns];
        Arrays.fill(solution, ExactComplex.ZERO);
        for (int row = 0; row < pivots.size(); row++) {
            solution[pivots.get(row)] = rows[row][unknowns];
        }
        return solution;
    }
}
