package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.internal.StringUtils;
import io.github.mjephter2.mathutils.steps.Solution;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An immutable m × n matrix of real numbers, with at least one row and one column.
 *
 * <p>Entries are finite {@code double} values. Every operation returns a new matrix, and an
 * operation whose result would overflow throws {@link ArithmeticException}. The entry -0.0 is
 * stored as 0.0, so {@code equals} treats them as the same number. Rows and columns are
 * counted from 0.</p>
 */
public final class Matrix {

    private final int rows;
    private final int columns;
    /** Entries row by row: entry (i, j) is at i * columns + j. */
    private final double[] entries;

    /** Takes ownership of an array whose entries are finite and free of -0.0. */
    private Matrix(final int rows, final int columns, final double[] entries) {
        this.rows = rows;
        this.columns = columns;
        this.entries = entries;
    }

    /**
     * {@return the matrix with the given rows, such as {@code Matrix.of(new double[] {1, 2}, new double[] {3, 4})}}
     * @param rows the rows, all of the same length, at least one
     * @throws IllegalArgumentException when there are no rows, a row is empty, the rows have
     *         different lengths, or an entry is NaN or infinite
     */
    public static Matrix of(final double[]... rows) {
        if (rows.length == 0) {
            throw new IllegalArgumentException("A matrix needs at least one row");
        }
        final int columns = rows[0].length;
        if (columns == 0) {
            throw new IllegalArgumentException("A matrix needs at least one column");
        }
        final double[] entries = new double[rows.length * columns];
        for (int i = 0; i < rows.length; i++) {
            if (rows[i].length != columns) {
                throw new IllegalArgumentException("Every row needs " + columns + " entries, but row "
                        + i + " has " + rows[i].length);
            }
            for (int j = 0; j < columns; j++) {
                final double entry = rows[i][j];
                if (!Double.isFinite(entry)) {
                    throw new IllegalArgumentException("Matrix entries must be finite, got " + entry);
                }
                entries[i * columns + j] = entry + 0.0;
            }
        }
        return new Matrix(rows.length, columns, entries);
    }

    /**
     * {@return the matrix whose rows are the given vectors}
     * @param rows the rows, all of the same length, at least one
     * @throws IllegalArgumentException when there are no vectors or their dimensions differ
     */
    public static Matrix ofRows(final RealVector... rows) {
        final double[][] arrays = new double[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            arrays[i] = rows[i].toArray();
        }
        return of(arrays);
    }

    /**
     * {@return the matrix whose columns are the given vectors}
     * @param columns the columns, all of the same length, at least one
     * @throws IllegalArgumentException when there are no vectors or their dimensions differ
     */
    public static Matrix ofColumns(final RealVector... columns) {
        return ofRows(columns).transpose();
    }

    /**
     * {@return the m × n matrix of zeros}
     * @param rows the rows, all of the same length, at least one
     * @param columns the columns, all of the same length, at least one
     * @throws IllegalArgumentException when either size is below 1
     */
    public static Matrix zero(final int rows, final int columns) {
        checkSize(rows, columns);
        return new Matrix(rows, columns, new double[rows * columns]);
    }

    /**
     * {@return the n × n identity matrix I: 1 on the diagonal and 0 elsewhere}
     * @param size the number of rows and columns
     * @throws IllegalArgumentException when the size is below 1
     */
    public static Matrix identity(final int size) {
        checkSize(size, size);
        final double[] entries = new double[size * size];
        for (int i = 0; i < size; i++) {
            entries[i * size + i] = 1.0;
        }
        return new Matrix(size, size, entries);
    }

    /**
     * {@return the square matrix with the given entries on its diagonal and 0 elsewhere}
     * @param diagonal the entries on the diagonal
     * @throws IllegalArgumentException when there are no entries, or an entry is NaN or infinite
     */
    public static Matrix diagonal(final double... diagonal) {
        final RealVector checked = RealVector.of(diagonal);
        final int size = checked.dimension();
        final double[] entries = new double[size * size];
        for (int i = 0; i < size; i++) {
            entries[i * size + i] = checked.get(i);
        }
        return new Matrix(size, size, entries);
    }

    /**
     * {@return the number of rows, m}
     */
    public int rows() {
        return this.rows;
    }

    /**
     * {@return the number of columns, n}
     */
    public int columns() {
        return this.columns;
    }

    /**
     * {@return whether the matrix has as many rows as columns}
     */
    public boolean isSquare() {
        return this.rows == this.columns;
    }

    /**
     * {@return the entry in a row and column}
     * @param row the row index, counted from 0
     * @param column the column index, counted from 0
     * @throws IndexOutOfBoundsException when the row or column is outside the matrix
     */
    public double get(final int row, final int column) {
        checkRow(row);
        checkColumn(column);
        return this.entries[row * this.columns + column];
    }

    /**
     * {@return a row as a vector}
     * @param row the row index, counted from 0
     * @throws IndexOutOfBoundsException when the row is outside the matrix
     */
    public RealVector row(final int row) {
        checkRow(row);
        return RealVector.of(Arrays.copyOfRange(this.entries, row * this.columns, (row + 1) * this.columns));
    }

    /**
     * {@return a column as a vector}
     * @param column the column index, counted from 0
     * @throws IndexOutOfBoundsException when the column is outside the matrix
     */
    public RealVector column(final int column) {
        checkColumn(column);
        final double[] values = new double[this.rows];
        for (int i = 0; i < this.rows; i++) {
            values[i] = this.entries[i * this.columns + column];
        }
        return RealVector.of(values);
    }

    /**
     * {@return the entries as a new array of rows; changing it does not change the matrix}
     */
    public double[][] toArray() {
        final double[][] array = new double[this.rows][];
        for (int i = 0; i < this.rows; i++) {
            array[i] = Arrays.copyOfRange(this.entries, i * this.columns, (i + 1) * this.columns);
        }
        return array;
    }

    /**
     * {@return the sum A + B, entry by entry}
     * @param other the other matrix
     * @throws IllegalArgumentException when the sizes differ
     * @throws ArithmeticException when an entry of the sum overflows
     */
    public Matrix add(final Matrix other) {
        checkSameSize(other);
        final double[] sum = new double[this.entries.length];
        for (int k = 0; k < sum.length; k++) {
            sum[k] = this.entries[k] + other.entries[k];
        }
        return result(this.rows, this.columns, sum, "The sum");
    }

    /**
     * {@return the difference A - B, entry by entry}
     * @param other the other matrix
     * @throws IllegalArgumentException when the sizes differ
     * @throws ArithmeticException when an entry of the difference overflows
     */
    public Matrix subtract(final Matrix other) {
        checkSameSize(other);
        final double[] difference = new double[this.entries.length];
        for (int k = 0; k < difference.length; k++) {
            difference[k] = this.entries[k] - other.entries[k];
        }
        return result(this.rows, this.columns, difference, "The difference");
    }

    /**
     * {@return the matrix multiplied by a number, c · A}
     * @param factor the number to multiply by
     * @throws IllegalArgumentException when the factor is NaN or infinite
     * @throws ArithmeticException when an entry of the product overflows
     */
    public Matrix scale(final double factor) {
        if (!Double.isFinite(factor)) {
            throw new IllegalArgumentException("The factor must be finite, got " + factor);
        }
        final double[] product = new double[this.entries.length];
        for (int k = 0; k < product.length; k++) {
            product[k] = this.entries[k] * factor;
        }
        return result(this.rows, this.columns, product, "The product");
    }

    /**
     * {@return the opposite matrix, -A}
     */
    public Matrix negate() {
        final double[] opposite = new double[this.entries.length];
        for (int k = 0; k < opposite.length; k++) {
            opposite[k] = -this.entries[k] + 0.0;
        }
        return new Matrix(this.rows, this.columns, opposite);
    }

    /**
     * {@return the matrix product A · B, where A is m × n and B is n × p; the result is m × p}
     * @param other the other matrix
     * @throws IllegalArgumentException when A's column count differs from B's row count
     * @throws ArithmeticException when an entry of the product overflows
     */
    public Matrix multiply(final Matrix other) {
        if (this.columns != other.rows) {
            throw new IllegalArgumentException("Cannot multiply a " + size() + " matrix by a " + other.size()
                    + " matrix: the first needs as many columns as the second has rows");
        }
        final int p = other.columns;
        final double[] product = new double[this.rows * p];
        // Row i of the product is the sum of A(i, k) times row k of B: reads both arrays in order.
        for (int i = 0; i < this.rows; i++) {
            for (int k = 0; k < this.columns; k++) {
                final double a = this.entries[i * this.columns + k];
                if (a != 0.0) {
                    for (int j = 0; j < p; j++) {
                        product[i * p + j] += a * other.entries[k * p + j];
                    }
                }
            }
        }
        for (int i = 0; i < this.rows; i++) {
            for (int j = 0; j < p; j++) {
                if (!Double.isFinite(product[i * p + j])) {
                    // A partial sum overflowed; the dot product rescales and throws only on real overflow.
                    product[i * p + j] = row(i).dot(other.column(j));
                }
            }
        }
        return result(this.rows, p, product, "The product");
    }

    /**
     * {@return the product A · v of the matrix and a column vector; the result has one entry per row}
     * @param vector the vector, one entry per column
     * @throws IllegalArgumentException when the vector's dimension differs from the column count
     * @throws ArithmeticException when an entry of the product overflows
     */
    public RealVector multiply(final RealVector vector) {
        if (this.columns != vector.dimension()) {
            throw new IllegalArgumentException("Cannot multiply a " + size() + " matrix by a vector with "
                    + vector.dimension() + " entries");
        }
        final double[] product = new double[this.rows];
        for (int i = 0; i < this.rows; i++) {
            product[i] = row(i).dot(vector);
        }
        return RealVector.of(product);
    }

    /**
     * {@return the transpose Aᵀ: row i of A becomes column i}
     */
    public Matrix transpose() {
        final double[] transposed = new double[this.entries.length];
        for (int i = 0; i < this.rows; i++) {
            for (int j = 0; j < this.columns; j++) {
                transposed[j * this.rows + i] = this.entries[i * this.columns + j];
            }
        }
        return new Matrix(this.columns, this.rows, transposed);
    }

    /**
     * {@return the trace: the sum of the diagonal entries of a square matrix}
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when the sum overflows
     */
    public double trace() {
        checkSquare("The trace");
        double sum = 0.0;
        for (int i = 0; i < this.rows; i++) {
            sum += this.entries[i * this.columns + i];
        }
        if (!Double.isFinite(sum)) {
            throw new ArithmeticException("The trace overflows a double");
        }
        return sum;
    }

    /**
     * {@return the LU (lower–upper) decomposition P · A = L · U of a square matrix, with partial pivoting}
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when the elimination overflows a {@code double}
     */
    public LUDecomposition lu() {
        return new LUDecomposition(this);
    }

    /**
     * {@return the determinant det(A) of a square matrix, computed from its LU decomposition, so expect
     * small rounding errors unless the matrix is triangular with no row swaps needed} A determinant too small for a {@code double} is 0.
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when the determinant is too large for a {@code double}
     */
    public double determinant() {
        return lu().determinant();
    }

    /**
     * {@return the inverse A⁻¹ of a square matrix, with A · A⁻¹ = A⁻¹ · A = I, computed from its LU
     * decomposition}
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when the matrix is singular (see {@link LUDecomposition#isSingular()}),
     *         or when an entry of the inverse overflows a {@code double}
     */
    public Matrix inverse() {
        return lu().inverse();
    }

    /**
     * {@return the vector x with A · x = b, for a square matrix A with a unique solution}
     * To solve for several right-hand sides, call {@link #lu()} once and then
     * {@link LUDecomposition#solve(RealVector)} for each.
     * @param b the right-hand side, one entry per row
     * @throws IllegalArgumentException when the matrix is not square, or b's dimension differs
     *         from its size
     * @throws ArithmeticException when the matrix is singular, so there is no unique solution,
     *         or when the solution overflows a {@code double}
     */
    public RealVector solve(final RealVector b) {
        return lu().solve(b);
    }

    /**
     * {@return the reduced row echelon form (RREF) from Gauss–Jordan elimination: each nonzero row starts
     * with a leading 1, each leading 1 is to the right of the one above and is the only nonzero
     * entry in its column, and zero rows come last}
     *
     * <p>Entries that rounding leaves tiny count as zero: at most max(m, n) · ε · ‖A‖∞ for the
     * matrix scaled so its largest entry is between 1 and 2, where ε is the gap between 1 and the
     * next {@code double} and ‖A‖∞ is the largest sum of absolute values in a row.</p>
     * @throws ArithmeticException when an entry of the result overflows a {@code double}
     */
    public Matrix reducedRowEchelonForm() {
        return new RowReduction(this).result();
    }

    /**
     * {@return the reduced row echelon form worked out by hand, with each row operation as a step}
     *
     * <p>Unlike {@link #reducedRowEchelonForm()}, the work is done in exact fractions: each entry is
     * read as the number it is written as, so 0.5 is 1/2 and 0.1 is 1/10, and an entry is 0 only
     * when it is exactly 0. Columns are taken left to right, and the pivot of a column is the first
     * entry at or below the current row that is not 0. The steps are:</p>
     * <ul>
     *   <li>{@code rref.start}: the matrix, with value {@code size} such as "2 × 3";</li>
     *   <li>{@code rref.pivot} for each pivot column: the matrix after it, with values
     *       {@code column} and {@code row} (counted from 1), and as substeps the row operations, in
     *       order: {@code rref.swap} (values {@code first}, {@code second}, {@code column}),
     *       {@code rref.scale} (values {@code row}, {@code pivot}) and {@code rref.subtract} or
     *       {@code rref.add} (values {@code row}, {@code entry}, {@code column}, {@code multiple},
     *       {@code pivotRow}), each with LaTeX such as {@code R_{2} \to R_{2} - 3R_{1}};</li>
     *   <li>{@code rref.noPivot} for a column with only zeros from the current row down (values
     *       {@code column}, {@code row});</li>
     *   <li>{@code rref.done}: the rank, with value {@code rank}.</li>
     * </ul>
     * <p>Values are plain text, with fractions such as -1/3.</p>
     * @throws ArithmeticException when an entry of the result overflows a {@code double}
     */
    public Solution<Matrix> reducedRowEchelonFormWithSteps() {
        return ExactRowReduction.of(this);
    }

    /**
     * {@return the rank: the number of linearly independent rows (equally, columns), found by row
     * reduction with the tolerance described in {@link #reducedRowEchelonForm()}}
     */
    public int rank() {
        return new RowReduction(this).rank();
    }

    /**
     * {@return the characteristic polynomial p(λ) = det(λI - A) of a square matrix, whose roots are the
     * eigenvalues of A} It has degree n and starts with λⁿ; the coefficient of λⁿ⁻¹ is minus the
     * {@linkplain #trace() trace}, and the constant is the determinant times (-1)ⁿ. The variable is
     * named {@code λ}.
     *
     * <p>The coefficients are worked out in exact fractions, with each entry read as the number it
     * is written as (0.1 is 1/10), and rounded once to a {@code double} at the end. One too small
     * for a {@code double} is 0.</p>
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when a coefficient is too large for a {@code double}
     * @since 2.0.0
     */
    public PolynomialFunction characteristicPolynomial() {
        return new CharacteristicPolynomial(this, false).polynomial();
    }

    /**
     * {@return the characteristic polynomial det(λI - A), as {@link #characteristicPolynomial()} gives it, with
     * the steps of working it out by hand}
     *
     * <p>The steps are:</p>
     * <ul>
     *   <li>{@code charpoly.matrix}: the matrix λI - A, with value {@code size} such as "2 × 2";</li>
     *   <li>its determinant, in one of these ways:
     *     <ul>
     *       <li>{@code charpoly.triangular} for a triangular matrix: the product of the diagonal
     *           entries;</li>
     *       <li>{@code charpoly.twoByTwo} for any other 2 × 2 matrix: the products of the diagonals;</li>
     *       <li>{@code charpoly.expandRow} for any other 3 × 3 matrix: the expansion along the first
     *           row, with each 2 × 2 determinant as a substep {@code charpoly.minor} (value
     *           {@code column}, counted from 1), then {@code charpoly.substituteMinors};</li>
     *       <li>{@code charpoly.coefficients} for a larger matrix (value {@code size}, the number of
     *           rows), with a substep {@code charpoly.coefficient} (values {@code k},
     *           {@code coefficient}) for each coefficient after the first, by the Faddeev–LeVerrier
     *           method;</li>
     *     </ul></li>
     *   <li>{@code charpoly.done}: the polynomial multiplied out, left out for a 1 × 1 matrix.</li>
     * </ul>
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when a coefficient is too large for a {@code double}
     * @since 2.0.0
     */
    public Solution<PolynomialFunction> characteristicPolynomialWithSteps() {
        return new CharacteristicPolynomial(this, true).withSteps();
    }

    /**
     * {@return the eigenvalues of a square matrix, each mapped to its multiplicity as a root of the
     * {@linkplain #characteristicPolynomial() characteristic polynomial}, by increasing real part and then by
     * increasing imaginary part} An eigenvalue is a number λ with A · v = λv for some vector v other
     * than 0. The multiplicities add up to the number of rows, and the map cannot be changed.
     *
     * <p>For a matrix of up to 25 rows, with each entry read as the number it is written as,
     * eigenvalues that are fractions are always exact, and so are others with a simple exact form
     * when the coefficients of the characteristic polynomial fit in a {@code double}: [[1, 2],
     * [1, 1]] gives 1 - √2 and 1 + √2, and [[0, -1], [1, 0]] gives -i and i. Any other eigenvalue is
     * the {@code double} nearest to it, up to a rounding error.</p>
     *
     * <p>The eigenvalues of a larger matrix are doubles, worked out with the QR algorithm. Those that
     * agree up to rounding errors count as one that repeats, but an eigenvalue that repeats and has
     * too few eigenvectors can still come out as several close to each other. Those of a
     * symmetric matrix are real.</p>
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when an eigenvalue is too large for a {@code double}
     * @since 2.0.0
     */
    public Map<ComplexNumber, Integer> eigenvalues() {
        return new Eigenvalues(this, false).values();
    }

    /**
     * {@return the eigenvalues of a square matrix, as {@link #eigenvalues()} gives them, with the steps of finding them by
     * hand}
     *
     * <p>The steps for a matrix of up to 25 rows are:</p>
     * <ul>
     *   <li>{@code eigenvalues.polynomial}: the characteristic polynomial, with the steps of
     *       {@link #characteristicPolynomialWithSteps()} as substeps;</li>
     *   <li>{@code eigenvalues.factor}: the polynomial with a factor λ - r for each eigenvalue r that
     *       is a fraction, left out when there is none and for a 1 × 1 matrix;</li>
     *   <li>for the factor that is left, if any, one of {@code eigenvalues.quadratic}, with the steps
     *       of the quadratic formula as substeps; {@code eigenvalues.otherRoots}, when its
     *       roots have an exact form; and {@code eigenvalues.approximateRoots}, when they are
     *       found as decimals;</li>
     *   <li>{@code eigenvalues.done}: every eigenvalue, with its multiplicity when above 1 (value
     *       {@code size}, the number of rows).</li>
     * </ul>
     * <p>For a larger matrix they are {@code eigenvalues.numeric} (value {@code size}) and
     * {@code eigenvalues.done}.</p>
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when an eigenvalue or a coefficient of the characteristic polynomial is
     *         too large for a {@code double}
     * @since 2.0.0
     */
    public Solution<Map<ComplexNumber, Integer>> eigenvaluesWithSteps() {
        return new Eigenvalues(this, true).solution();
    }

    /**
     * {@return the eigenvalues of a square matrix with a basis of eigenvectors for each, in the order of
     * {@link #eigenvalues()}} An eigenvector for λ is a vector v other than 0 with A · v = λv.
     *
     * <p>When the parts of λ are fractions, or numbers a + b√n with the same n, the eigenvectors are
     * exact and written without fractions: [[1, 2], [1, 1]] gives (-√2, 1) for 1 - √2 and (√2, 1)
     * for 1 + √2. For any other λ the entries are doubles, the eigenvectors have length 1, and the
     * largest entry of each is a positive real number.</p>
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when an eigenvalue or an entry of an eigenvector is too large for a
     *         {@code double}
     * @since 2.0.0
     */
    public List<Eigenspace> eigenspaces() {
        return Eigenspaces.of(this);
    }

    /**
     * {@return the eigenvalues of a square matrix with a basis of eigenvectors for each, as {@link #eigenspaces()}
     * gives them, with the steps of finding them by hand}
     *
     * <p>The steps are:</p>
     * <ul>
     *   <li>{@code eigenspaces.eigenvalues}: the eigenvalues, with the steps of
     *       {@link #eigenvaluesWithSteps()} as substeps;</li>
     *   <li>{@code eigenspaces.solve} for each eigenvalue λ (value {@code eigenvalue}): its
     *       eigenvectors, found by solving (A - λI) · v = 0, with these substeps:
     *     <ul>
     *       <li>{@code eigenspaces.subtract} (value {@code eigenvalue}): the matrix A - λI;</li>
     *       <li>its row reduction, as {@code rref.pivot} and {@code rref.noPivot} steps (see
     *           {@link #reducedRowEchelonFormWithSteps()});</li>
     *       <li>{@code eigenspaces.free} (value {@code free}, such as "v₂, v₃"): the solutions, with
     *           each unknown that has a pivot written in terms of those that have none;</li>
     *       <li>{@code eigenspaces.vector} or {@code eigenspaces.vectors} (value {@code count}): the
     *           basis.</li>
     *     </ul>
     *     When the eigenvectors are found as decimals, {@code eigenspaces.numeric} (value {@code count})
     *     is the only substep.</li>
     * </ul>
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when an eigenvalue, a coefficient of the characteristic polynomial or an
     *         entry of an eigenvector is too large for a {@code double}
     * @since 2.0.0
     */
    public Solution<List<Eigenspace>> eigenspacesWithSteps() {
        return Eigenspaces.withSteps(this);
    }

    /**
     * {@return this square matrix A written as P · D · P⁻¹ with D diagonal, or empty when it cannot be
     * written that way}
     *
     * <p>The columns of P are the eigenvectors that {@link #eigenspaces()} gives, in that order. There is
     * no such form when an eigenvalue has fewer independent eigenvectors than its multiplicity, as for the
     * matrix with the rows (3, 1) and (0, 3). P⁻¹ is exact when the entries of P are and have at most one
     * square root among them.</p>
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when a number is too large for a {@code double}, or the eigenvectors are
     *         decimals too close to combinations of each other to tell them apart
     * @since 2.0.0
     */
    public Optional<Diagonalization> diagonalization() {
        return Diagonalizer.of(this);
    }

    /**
     * {@return this square matrix written as P · D · P⁻¹, as {@link #diagonalization()} gives it, with the
     * steps of finding it by hand}
     *
     * <p>The steps are:</p>
     * <ul>
     *   <li>{@code diagonalization.eigenvectors}: the eigenvectors, with the steps of
     *       {@link #eigenspacesWithSteps()} as substeps;</li>
     *   <li>{@code diagonalization.tooFew} (values {@code eigenvalue}, {@code multiplicity} and
     *       {@code count}): an eigenvalue with too few eigenvectors, so that there is no such form; or
     *       the steps below;</li>
     *   <li>{@code diagonalization.matrices} (value {@code size}): the matrices P and D;</li>
     *   <li>{@code diagonalization.inverse}: the inverse of P, with the substeps
     *       {@code diagonalization.beside} (P with the identity matrix to its right) and its row reduction,
     *       as {@code rref.pivot} steps; or {@code diagonalization.numericInverse}, when it is worked
     *       out with decimals;</li>
     *   <li>{@code diagonalization.done}: the product.</li>
     * </ul>
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when a number is too large for a {@code double}, or the eigenvectors are
     *         decimals too close to combinations of each other to tell them apart
     * @since 2.0.0
     */
    public Solution<Optional<Diagonalization>> diagonalizationWithSteps() {
        return Diagonalizer.withSteps(this);
    }

    /**
     * {@return whether the two matrices have the same size and each pair of entries differs by at most
     * the tolerance}
     * @param other the other matrix
     * @param tolerance the absolute tolerance on the root, greater than 0
     * @throws IllegalArgumentException when the tolerance is negative or NaN
     */
    public boolean equalsWithin(final Matrix other, final double tolerance) {
        if (!(tolerance >= 0.0)) {
            throw new IllegalArgumentException("The tolerance must be 0 or more, got " + tolerance);
        }
        if (this.rows != other.rows || this.columns != other.columns) {
            return false;
        }
        for (int k = 0; k < this.entries.length; k++) {
            if (!(Math.abs(this.entries[k] - other.entries[k]) <= tolerance)) {
                return false;
            }
        }
        return true;
    }

    /**
     * {@return whether the other object is a matrix of the same size with exactly the same entries}
     */
    @Override
    public boolean equals(final Object other) {
        if (!(other instanceof Matrix)) {
            return false;
        }
        final Matrix that = (Matrix) other;
        return this.rows == that.rows && Arrays.equals(this.entries, that.entries);
    }

    @Override
    public int hashCode() {
        return 31 * this.rows + Arrays.hashCode(this.entries);
    }

    /**
     * {@return the matrix as text, row by row, such as "[[1.0, 2.0], [3.0, 4.0]]"}
     */
    @Override
    public String toString() {
        final List<String> rowTexts = new ArrayList<>(this.rows);
        for (int i = 0; i < this.rows; i++) {
            final List<String> entryTexts = new ArrayList<>(this.columns);
            for (int j = 0; j < this.columns; j++) {
                entryTexts.add(Double.toString(this.entries[i * this.columns + j]));
            }
            rowTexts.add(StringUtils.join(entryTexts, ", ", "[", "]"));
        }
        return StringUtils.join(rowTexts, ", ", "[", "]");
    }

    /** {@return the size as text, such as "2 × 3"} */
    private String size() {
        return this.rows + " × " + this.columns;
    }

    private void checkRow(final int row) {
        if (row < 0 || row >= this.rows) {
            throw new IndexOutOfBoundsException("Row " + row + " is outside a " + size() + " matrix");
        }
    }

    private void checkColumn(final int column) {
        if (column < 0 || column >= this.columns) {
            throw new IndexOutOfBoundsException("Column " + column + " is outside a " + size() + " matrix");
        }
    }

    void checkSquare(final String what) {
        if (!isSquare()) {
            throw new IllegalArgumentException(what + " needs a square matrix, got " + size());
        }
    }

    private void checkSameSize(final Matrix other) {
        if (this.rows != other.rows || this.columns != other.columns) {
            throw new IllegalArgumentException("Matrices have different sizes: " + size() + " and " + other.size());
        }
    }

    private static void checkSize(final int rows, final int columns) {
        if (rows < 1 || columns < 1) {
            throw new IllegalArgumentException("A matrix needs at least one row and one column, got "
                    + rows + " × " + columns);
        }
    }

    /** Wraps computed entries, rejecting overflow and storing -0.0 as 0.0. */
    static Matrix result(final int rows, final int columns, final double[] entries, final String what) {
        for (int k = 0; k < entries.length; k++) {
            if (!Double.isFinite(entries[k])) {
                throw new ArithmeticException(what + " overflows a double");
            }
            entries[k] += 0.0;
        }
        return new Matrix(rows, columns, entries);
    }
}
