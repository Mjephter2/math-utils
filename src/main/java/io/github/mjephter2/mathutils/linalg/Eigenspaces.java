package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.internal.StringUtils;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Works out the eigenvectors of a matrix A for each eigenvalue λ, by solving (A - λI) · v = 0.
 *
 * <p>When the parts of λ are fractions, or numbers a + b√n with the same n, every number on the way is
 * of that kind too, so the row reduction is exact. Otherwise it is done with doubles.</p>
 */
final class Eigenspaces {

    private final Matrix matrix;
    private final boolean withSteps;
    private final List<Eigenspace> spaces = new ArrayList<>();
    /** One step for each eigenvalue. */
    private final List<Step> steps = new ArrayList<>();

    private Eigenspaces(final Matrix matrix, final Map<ComplexNumber, Integer> eigenvalues, final boolean withSteps) {
        this.matrix = matrix;
        this.withSteps = withSteps;
        eigenvalues.forEach(this::add);
    }

    /**
     * {@return the eigenspaces, in the order of {@link Matrix#eigenvalues()}}
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when an eigenvalue or an entry of an eigenvector is too large for a double
     */
    static List<Eigenspace> of(final Matrix matrix) {
        return List.copyOf(new Eigenspaces(matrix, matrix.eigenvalues(), false).spaces);
    }

    /** {@return the eigenspaces with the steps that find them (see {@link Matrix#eigenspacesWithSteps()})} */
    static Solution<List<Eigenspace>> withSteps(final Matrix matrix) {
        final Solution<Map<ComplexNumber, Integer>> eigenvalues = matrix.eigenvaluesWithSteps();
        final Eigenspaces work = new Eigenspaces(matrix, eigenvalues.result(), true);
        final List<Step> steps = new ArrayList<>();
        final List<Step> found = eigenvalues.steps();
        steps.add(new Step("eigenspaces.eigenvalues", found.get(found.size() - 1).latex(), Map.of(), found));
        steps.addAll(work.steps);
        return new Solution<>(List.copyOf(work.spaces), steps);
    }

    private void add(final ComplexNumber eigenvalue, final int multiplicity) {
        final List<Step> parts = new ArrayList<>();
        final List<List<ComplexNumber>> basis = staysExact(List.of(eigenvalue)) ? exactBasis(eigenvalue, parts)
                : NumericEigenvectors.of(this.matrix, eigenvalue, multiplicity);
        this.spaces.add(new Eigenspace(eigenvalue, multiplicity, basis));
        if (!this.withSteps) {
            return;
        }
        final String vectors = StringUtils.join(basis.stream().map(Eigenspaces::latex).toList(), ", \\quad ", "", "");
        final String rule = parts.isEmpty() ? "eigenspaces.numeric"
                : basis.size() == 1 ? "eigenspaces.vector" : "eigenspaces.vectors";
        parts.add(Step.of(rule, vectors, Map.of("count", Integer.toString(basis.size()))));
        this.steps.add(new Step("eigenspaces.solve", "\\lambda = " + eigenvalue.toLatex() + ": \\quad " + vectors,
                Map.of("eigenvalue", eigenvalue.toString()), parts));
    }

    /** {@return a vector as a column in LaTeX} */
    private static String latex(final List<ComplexNumber> vector) {
        return StringUtils.join(vector.stream().map(ComplexNumber::toLatex).toList(), " \\\\ ",
                "\\begin{bmatrix} ", " \\end{bmatrix}");
    }

    /** {@return whether sums, products and quotients of the numbers and fractions can all be held exactly} */
    static boolean staysExact(final Collection<ComplexNumber> values) {
        final List<ExactValue> parts = values.stream()
                .flatMap(value -> Stream.of(value.exactReal(), value.exactImaginary())).flatMap(Optional::stream).toList();
        return parts.size() == 2 * values.size() && parts.stream().allMatch(ExactNumber.class::isInstance)
                && parts.stream().map(part -> ((ExactNumber) part).radicand())
                        .filter(radicand -> !radicand.equals(BigInteger.ONE)).distinct().count() <= 1;
    }

    /** {@return the eigenvectors, worked out exactly, after adding the steps to a list if there are to be any} */
    private List<List<ComplexNumber>> exactBasis(final ComplexNumber eigenvalue, final List<Step> parts) {
        final int n = this.matrix.rows();
        final ExactComplex lambda = ExactComplex.of(eigenvalue);
        final ExactComplex[][] a = ExactRowReduction.entries(this.matrix);
        for (int i = 0; i < n; i++) {
            a[i][i] = a[i][i].subtract(lambda);
        }
        final String start = this.withSteps ? "A - \\lambda I = " + ExactRowReduction.latex(a) : "";
        final ExactRowReduction reduction = new ExactRowReduction(a, this.withSteps);
        final List<Integer> pivots = reduction.pivots();
        final List<Integer> free = IntStream.range(0, n).filter(column -> !pivots.contains(column)).boxed().toList();
        if (this.withSteps) {
            parts.add(Step.of("eigenspaces.subtract", start, Map.of("eigenvalue", eigenvalue.toString())));
            parts.addAll(reduction.steps());
            parts.add(solutionStep(a, pivots, free));
        }
        final List<List<ComplexNumber>> basis = new ArrayList<>();
        for (final int column : free) {
            // The unknown without a pivot is 1, the others without one are 0
            final ExactComplex[] vector = new ExactComplex[n];
            Arrays.fill(vector, ExactComplex.ZERO);
            vector[column] = ExactComplex.ONE;
            for (int r = 0; r < pivots.size(); r++) {
                vector[pivots.get(r)] = a[r][column].negate();
            }
            basis.add(withoutFractions(vector));
        }
        return basis;
    }

    /**
     * {@return the step that reads the solutions from the reduced matrix: each unknown with a pivot in terms of
     * those without, such as v_{1} = -v_{2} - 2v_{3}}
     */
    private static Step solutionStep(final ExactComplex[][] a, final List<Integer> pivots, final List<Integer> free) {
        final List<String> equations = new ArrayList<>();
        for (int r = 0; r < pivots.size(); r++) {
            final StringBuilder right = new StringBuilder();
            for (final int column : free) {
                final ExactComplex coefficient = a[r][column].negate();
                if (coefficient.isZero()) {
                    continue;
                }
                final boolean minus = coefficient.toString().startsWith("-");
                right.append(right.isEmpty() ? minus ? "-" : "" : minus ? " - " : " + ")
                        .append(ExactRowReduction.coefficient(minus ? coefficient.negate() : coefficient))
                        .append(unknown(column));
            }
            equations.add(unknown(pivots.get(r)) + " = " + (right.isEmpty() ? "0" : right));
        }
        final String names = StringUtils.join(free.stream().map(Eigenspaces::plainUnknown).toList(), ", ", "", "");
        return Step.of("eigenspaces.free", StringUtils.join(equations, ", \\quad ", "", ""), Map.of("free", names));
    }

    private static String unknown(final int column) {
        return "v_{" + (column + 1) + "}";
    }

    /** {@return an unknown as plain text, such as v₁₂ for column 11} */
    private static String plainUnknown(final int column) {
        final StringBuilder text = new StringBuilder("v");
        Integer.toString(column + 1).chars().forEach(digit -> text.append((char) (digit - '0' + '\u2080')));
        return text.toString();
    }

    /**
     * {@return the vector times the smallest positive fraction that leaves no denominators, so that
     * (-1/2, 1) becomes (-1, 2)}
     */
    private static List<ComplexNumber> withoutFractions(final ExactComplex[] vector) {
        final List<ExactNumber> parts = Arrays.stream(vector).flatMap(entry -> Stream.of(entry.re(), entry.im())).toList();
        BigInteger multiple = BigInteger.ONE;
        for (final ExactNumber part : parts) {
            multiple = multiple.divide(multiple.gcd(part.denominator())).multiply(part.denominator());
        }
        BigInteger divisor = BigInteger.ZERO;
        for (final ExactNumber part : parts) {
            final BigInteger scale = multiple.divide(part.denominator());
            divisor = divisor.gcd(part.wholePart().multiply(scale)).gcd(part.rootCoefficient().multiply(scale));
        }
        final ExactComplex factor = ExactComplex.real(CharacteristicPolynomial.fraction(multiple, divisor));
        return Arrays.stream(vector).map(entry -> factor.multiply(entry).toComplexNumber()).toList();
    }
}
