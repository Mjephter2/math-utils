package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;

import java.util.List;

/**
 * A square matrix A written as P · D · P⁻¹, where D is 0 except on its diagonal. The diagonal of D holds
 * the eigenvalues of A, and the columns of P are eigenvectors for them, in the same order.
 *
 * <p>This makes powers easy: A<sup>k</sup> = P · D<sup>k</sup> · P⁻¹, and D<sup>k</sup> only has the
 * powers of the eigenvalues on its diagonal.</p>
 *
 * @param eigenvalues the diagonal of D, with an eigenvalue as often as it has eigenvectors in P
 * @param p the rows of P
 * @param inverse the rows of P⁻¹
 * @since 2.0.0
 */
public record Diagonalization(List<ComplexNumber> eigenvalues, List<List<ComplexNumber>> p,
                              List<List<ComplexNumber>> inverse) {

    /**
     * Checks the sizes and makes unchangeable copies of the rows.
     * @param eigenvalues the diagonal of D
     * @param p the rows of P
     * @param inverse the rows of P⁻¹
     * @throws IllegalArgumentException when a part is null, or P or P⁻¹ does not have as many rows and
     *     columns as there are eigenvalues
     */
    public Diagonalization {
        if (eigenvalues == null || p == null || inverse == null) {
            throw new IllegalArgumentException("A diagonalization needs eigenvalues, P and the inverse of P");
        }
        eigenvalues = List.copyOf(eigenvalues);
        p = square(p, eigenvalues.size());
        inverse = square(inverse, eigenvalues.size());
    }

    private static List<List<ComplexNumber>> square(final List<List<ComplexNumber>> rows, final int size) {
        if (rows.size() != size || rows.stream().anyMatch(row -> row.size() != size)) {
            throw new IllegalArgumentException("P and its inverse need " + size + " rows and columns");
        }
        return rows.stream().map(List::copyOf).toList();
    }
}
