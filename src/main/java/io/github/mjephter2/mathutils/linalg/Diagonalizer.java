package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.internal.StringUtils;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Writes a matrix as P · D · P⁻¹ from its eigenspaces. The inverse of P is exact when its entries
 * have at most one square root among them, and is worked out with doubles otherwise.
 */
final class Diagonalizer {

    private final boolean withSteps;
    private final List<Step> steps = new ArrayList<>();

    private Diagonalizer(final boolean withSteps) {
        this.withSteps = withSteps;
    }

    /** {@return the diagonalization, or empty when there are too few eigenvectors} */
    static Optional<Diagonalization> of(final Matrix matrix) {
        return new Diagonalizer(false).diagonalize(matrix.eigenspaces());
    }

    /** {@return the diagonalization with its steps (see {@link Matrix#diagonalizationWithSteps()})} */
    static Solution<Optional<Diagonalization>> withSteps(final Matrix matrix) {
        final Solution<List<Eigenspace>> spaces = matrix.eigenspacesWithSteps();
        final Diagonalizer work = new Diagonalizer(true);
        // the first step finds the eigenvalues, each of the others the eigenvectors of one of them
        final List<String> found = spaces.steps().stream().skip(1).map(Step::latex).toList();
        work.steps.add(new Step("diagonalization.eigenvectors", StringUtils.join(found, ", \\qquad ", "", ""),
                Map.of(), spaces.steps()));
        return new Solution<>(work.diagonalize(spaces.result()), work.steps);
    }

    private Optional<Diagonalization> diagonalize(final List<Eigenspace> spaces) {
        for (final Eigenspace space : spaces) {
            if (space.dimension() < space.multiplicity()) {
                this.steps.add(Step.of("diagonalization.tooFew", "", Map.of("eigenvalue", space.eigenvalue().toString(),
                        "multiplicity", Integer.toString(space.multiplicity()),
                        "count", Integer.toString(space.dimension()))));
                return Optional.empty();
            }
        }
        final List<ComplexNumber> eigenvalues = new ArrayList<>();
        final List<List<ComplexNumber>> vectors = new ArrayList<>();
        for (final Eigenspace space : spaces) {
            for (final List<ComplexNumber> vector : space.basis()) {
                eigenvalues.add(space.eigenvalue());
                vectors.add(vector);
            }
        }
        final int n = vectors.size();
        final List<List<ComplexNumber>> p = IntStream.range(0, n)
                .mapToObj(row -> vectors.stream().map(vector -> vector.get(row)).toList()).toList();
        if (!this.withSteps) {
            return Optional.of(new Diagonalization(eigenvalues, p, inverse(p)));
        }
        final String d = latex(IntStream.range(0, n).mapToObj(row -> IntStream.range(0, n)
                .mapToObj(column -> row == column ? eigenvalues.get(row) : ComplexNumber.ZERO).toList()).toList());
        this.steps.add(Step.of("diagonalization.matrices", "P = " + latex(p) + ", \\quad D = " + d,
                Map.of("size", Integer.toString(n))));
        final List<List<ComplexNumber>> inverse = inverse(p);
        this.steps.add(Step.of("diagonalization.done", "A = P D P^{-1} = " + latex(p) + " " + d + " " + latex(inverse)));
        return Optional.of(new Diagonalization(eigenvalues, p, inverse));
    }

    /** {@return the inverse of a matrix with an inverse, after adding the step that finds it} */
    private List<List<ComplexNumber>> inverse(final List<List<ComplexNumber>> p) {
        final boolean exact = Eigenspaces.staysExact(p.stream().flatMap(Collection::stream).toList());
        final List<Step> parts = new ArrayList<>();
        final List<List<ComplexNumber>> inverse = exact ? exactInverse(p, parts) : numericInverse(p);
        if (this.withSteps) {
            this.steps.add(new Step(exact ? "diagonalization.inverse" : "diagonalization.numericInverse",
                    "P^{-1} = " + latex(inverse), Map.of(), parts));
        }
        return inverse;
    }

    /** {@return the inverse, by row reduction of P with the identity matrix to its right} */
    private List<List<ComplexNumber>> exactInverse(final List<List<ComplexNumber>> p, final List<Step> parts) {
        final int n = p.size();
        final ExactComplex[][] a = new ExactComplex[n][2 * n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                a[i][j] = ExactComplex.of(p.get(i).get(j));
                a[i][n + j] = i == j ? ExactComplex.ONE : ExactComplex.ZERO;
            }
        }
        if (this.withSteps) {
            parts.add(Step.of("diagonalization.beside", ExactRowReduction.latex(a)));
        }
        parts.addAll(new ExactRowReduction(a, this.withSteps).steps());
        return IntStream.range(0, n).mapToObj(row -> IntStream.range(n, 2 * n)
                .mapToObj(column -> a[row][column].toComplexNumber()).toList()).toList();
    }

    /**
     * {@return the inverse, worked out with doubles} The complex matrix X + iY is inverted as the real
     * matrix with the blocks X, -Y above Y, X, whose inverse has the same form.
     * @throws ArithmeticException when the columns are too close to combinations of each other for doubles
     */
    private static List<List<ComplexNumber>> numericInverse(final List<List<ComplexNumber>> p) {
        final int n = p.size();
        // Columns are scaled to a largest entry of 1, so that long eigenvectors do not hide short ones
        final double[] sizes = IntStream.range(0, n).mapToDouble(column -> p.stream()
                .mapToDouble(row -> row.get(column).modulus()).max().orElseThrow()).toArray();
        final double[][] blocks = new double[2 * n][2 * n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                final ComplexNumber entry = p.get(i).get(j);
                blocks[i][j] = entry.real() / sizes[j];
                blocks[n + i][n + j] = blocks[i][j];
                blocks[n + i][j] = entry.imaginary() / sizes[j];
                blocks[i][n + j] = -blocks[n + i][j];
            }
        }
        final Matrix inverse = Matrix.of(blocks).inverse();
        return IntStream.range(0, n).mapToObj(row -> IntStream.range(0, n).mapToObj(column ->
                ComplexNumber.approximate(inverse.get(row, column) / sizes[row],
                        inverse.get(n + row, column) / sizes[row])).toList()).toList();
    }

    /** {@return the matrix with the given rows, in LaTeX} */
    private static String latex(final List<List<ComplexNumber>> rows) {
        return StringUtils.join(rows.stream()
                .map(row -> StringUtils.join(row.stream().map(ComplexNumber::toLatex).toList(), " & ", "", ""))
                .toList(), " \\\\ ", "\\begin{bmatrix} ", " \\end{bmatrix}");
    }
}
