package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.differential.ExponentialPolynomial.Key;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.Relation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Solves a linear system x' = A·x + f(t) with constant coefficients, where f is made of powers of t, exponentials,
 * sines and cosines.
 */
final class LinearSystemSolver {

    private final List<String> functions;
    private final String variable;
    /** Solutions of x' = A·x that all others are sums of, each as its parts. */
    private final List<List<ExponentialPolynomial>> solutions;
    /** One solution of the full system. */
    private final List<ExponentialPolynomial> particular;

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
        this.solutions = chains.stream().flatMap(chain -> chain.solutions().stream()).toList();
        this.particular = particular(matrix, rightSide);
    }

    /** {@return the solution C_1·φ_1 + C_2·φ_2 + … + p with free constants} */
    DifferentialSystemSolution general() {
        final String letter = Stream.of("C", "K", "A", "B").filter(name -> !this.functions.contains(name)
                && !name.equals(this.variable)).findFirst().orElse("D");
        final List<Variable> constants = IntStream.rangeClosed(1, this.functions.size())
                .mapToObj(i -> new Variable(letter + "_" + i)).toList();
        return solution(i -> {
            // what each product such as e^t*cos(2*t) is multiplied by
            final Map<String, List<WrittenTerm>> products = new LinkedHashMap<>();
            for (int j = 0; j < this.solutions.size(); j++) {
                for (final WrittenTerm term : SolutionText.terms(this.solutions.get(j).get(i), this.variable)) {
                    products.computeIfAbsent(term.product(), product -> new ArrayList<>())
                            .add(new WrittenTerm(term.coefficient(), constants.get(j).getName()));
                }
            }
            return Stream.concat(products.entrySet().stream().flatMap(entry -> SolutionText.multiplied(entry.getValue(),
                    entry.getKey()).stream()), SolutionText.terms(this.particular.get(i), this.variable).stream()).toList();
        }, constants);
    }

    /**
     * {@return the solution with the given values at a point}
     * @param point the point t₀
     * @param values the value of each function there, in their order
     */
    DifferentialSystemSolution starting(final ExactNumber point, final List<ExactNumber> values) {
        // written as c_1·φ_1(t - t₀) + c_2·φ_2(t - t₀) + … + p(t), so that only values of the φ at 0 are needed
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
        final List<ExponentialPolynomial> constants = StartingValues.eliminate(rows, right);
        return solution(i -> {
            final Map<String, ExponentialPolynomial> products = new LinkedHashMap<>();
            for (int j = 0; j < size; j++) {
                for (final WrittenTerm term : SolutionText.terms(this.solutions.get(j).get(i), shifted)) {
                    products.merge(term.product(), constants.get(j).times(ExponentialPolynomial.constant(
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

    private DifferentialSystemSolution solution(final IntFunction<List<WrittenTerm>> terms, final List<Variable> constants) {
        final List<Relation> formulas = IntStream.range(0, this.functions.size()).mapToObj(i ->
                ExpressionParser.parseRelation(this.functions.get(i) + " = " + SolutionText.sum(terms.apply(i)))).toList();
        return new DifferentialSystemSolution(formulas, constants);
    }

    /** {@return one solution of x' = A·x + f} */
    private static List<ExponentialPolynomial> particular(final ExactComplex[][] matrix,
                                                          final List<ExponentialPolynomial> rightSide) {
        final Map<Exponent, Integer> degrees = new LinkedHashMap<>();
        rightSide.forEach(part -> part.terms().keySet().forEach(key -> degrees.merge(
                new Exponent(key.rate(), key.frequency()), key.power(), Math::max)));
        final List<Map<Key, ExactComplex>> terms = Stream.of(matrix)
                .<Map<Key, ExactComplex>>map(row -> new LinkedHashMap<>()).toList();
        degrees.forEach((exponent, degree) -> {
            // when a + bi is an eigenvalue, higher powers of t are needed
            int highest = degree;
            ExactComplex[] solution = undetermined(matrix, rightSide, exponent, highest);
            while (solution.length == 0) {
                highest++;
                solution = undetermined(matrix, rightSide, exponent, highest);
            }
            for (int power = highest; power >= 0; power--) {
                for (int i = 0; i < matrix.length; i++) {
                    ExponentialPolynomial.addTo(terms.get(i), power, exponent.rate(), exponent.frequency(),
                            solution[power * matrix.length + i]);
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
    private static ExactComplex[] undetermined(final ExactComplex[][] matrix, final List<ExponentialPolynomial> rightSide,
                                               final Exponent exponent, final int degree) {
        final int size = matrix.length;
        final int unknowns = size * (degree + 1);
        final ExactComplex rate = new ExactComplex(exponent.rate(), exponent.frequency());
        final ExactComplex[][] rows = new ExactComplex[unknowns][unknowns + 1];
        for (int power = 0; power <= degree; power++) {
            final Key key = new Key(power, exponent.rate(), exponent.frequency());
            for (int i = 0; i < size; i++) {
                final ExactComplex[] row = rows[power * size + i];
                Arrays.fill(row, ExactComplex.ZERO);
                System.arraycopy(matrix[i], 0, row, power * size, size);
                row[power * size + i] = matrix[i][i].subtract(rate);
                if (power < degree) {
                    row[(power + 1) * size + i] = ExactComplex.real(ExactNumber.of(-power - 1));
                }
                row[unknowns] = rightSide.get(i).terms().getOrDefault(key, ExactComplex.ZERO).negate();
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
