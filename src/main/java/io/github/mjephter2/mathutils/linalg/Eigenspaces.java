package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Works out the eigenvectors of a matrix A for each eigenvalue λ, by solving (A - λI) · v = 0.
 *
 * <p>When the parts of λ are fractions, or numbers a + b√n with the same n, every number on the way is
 * of that kind too, so the row reduction is exact. Otherwise it is done with doubles.</p>
 */
final class Eigenspaces {

    private Eigenspaces() {
    }

    /**
     * {@return the eigenspaces, in the order of {@link Matrix#eigenvalues()}}
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when an eigenvalue or an entry of an eigenvector is too large for a double
     */
    static List<Eigenspace> of(final Matrix matrix) {
        final List<Eigenspace> spaces = new ArrayList<>();
        matrix.eigenvalues().forEach((value, multiplicity) -> spaces.add(new Eigenspace(value, multiplicity,
                staysExact(value) ? exactBasis(matrix, value) : NumericEigenvectors.of(matrix, value, multiplicity))));
        return List.copyOf(spaces);
    }

    /** {@return whether sums, products and quotients of the number and fractions can all be held exactly} */
    private static boolean staysExact(final ComplexNumber value) {
        final List<ExactValue> parts = Stream.of(value.exactReal(), value.exactImaginary()).flatMap(Optional::stream)
                .toList();
        return parts.size() == 2 && parts.stream().allMatch(ExactNumber.class::isInstance)
                && parts.stream().map(part -> ((ExactNumber) part).radicand())
                        .filter(radicand -> !radicand.equals(BigInteger.ONE)).distinct().count() <= 1;
    }

    private static List<List<ComplexNumber>> exactBasis(final Matrix matrix, final ComplexNumber eigenvalue) {
        final int n = matrix.rows();
        final ComplexNumber[][] a = new ComplexNumber[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                final ComplexNumber entry = ComplexNumber.of(ExactNumber.of(matrix.get(i, j)), ExactNumber.ZERO);
                a[i][j] = i == j ? entry.subtract(eigenvalue) : entry;
            }
        }
        final List<Integer> pivots = reduce(a);
        final List<List<ComplexNumber>> basis = new ArrayList<>();
        for (int free = 0; free < n; free++) {
            if (pivots.contains(free)) {
                continue;
            }
            // The unknown without a pivot is 1, the others without one are 0
            final ComplexNumber[] vector = new ComplexNumber[n];
            Arrays.fill(vector, ComplexNumber.ZERO);
            vector[free] = ComplexNumber.ONE;
            for (int r = 0; r < pivots.size(); r++) {
                vector[pivots.get(r)] = a[r][free].negate();
            }
            basis.add(withoutFractions(vector));
        }
        return basis;
    }

    /** Brings the rows to reduced row echelon form, and returns the column of each row's leading 1. */
    private static List<Integer> reduce(final ComplexNumber[][] a) {
        final int n = a.length;
        final List<Integer> pivots = new ArrayList<>();
        for (int c = 0; c < n; c++) {
            final int r = pivots.size();
            int pivotRow = r;
            while (pivotRow < n && isZero(a[pivotRow][c])) {
                pivotRow++;
            }
            if (pivotRow == n) {
                continue;
            }
            final ComplexNumber[] row = a[pivotRow];
            a[pivotRow] = a[r];
            a[r] = row;
            final ComplexNumber pivot = row[c];
            for (int j = c; j < n; j++) {
                row[j] = row[j].divide(pivot);
            }
            for (int i = 0; i < n; i++) {
                final ComplexNumber factor = a[i][c].negate();
                if (i == r || isZero(factor)) {
                    continue;
                }
                for (int j = c; j < n; j++) {
                    if (!isZero(row[j])) {
                        a[i][j] = a[i][j].add(factor.multiply(row[j]));
                    }
                }
            }
            pivots.add(c);
        }
        return pivots;
    }

    /** {@return whether an exact number is 0; a nonzero one can have 0 as its nearest double} */
    private static boolean isZero(final ComplexNumber number) {
        return number.isReal() && number.exactReal().orElseThrow().signum() == 0;
    }

    /**
     * {@return the vector times the smallest positive fraction that leaves no denominators, so that
     * (-1/2, 1) becomes (-1, 2)}
     */
    private static List<ComplexNumber> withoutFractions(final ComplexNumber[] vector) {
        final List<ExactNumber> parts = Arrays.stream(vector)
                .flatMap(entry -> Stream.of(entry.exactReal(), entry.exactImaginary()))
                .map(part -> (ExactNumber) part.orElseThrow()).toList();
        BigInteger multiple = BigInteger.ONE;
        for (final ExactNumber part : parts) {
            multiple = multiple.divide(multiple.gcd(part.denominator())).multiply(part.denominator());
        }
        BigInteger divisor = BigInteger.ZERO;
        for (final ExactNumber part : parts) {
            final BigInteger scale = multiple.divide(part.denominator());
            divisor = divisor.gcd(part.wholePart().multiply(scale)).gcd(part.rootCoefficient().multiply(scale));
        }
        final ComplexNumber factor = ComplexNumber.of(CharacteristicPolynomial.fraction(multiple, divisor), ExactNumber.ZERO);
        return Arrays.stream(vector).map(factor::multiply).toList();
    }
}
