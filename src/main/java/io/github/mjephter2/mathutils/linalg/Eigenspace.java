package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;

import java.util.List;

/**
 * An eigenvalue λ of a matrix A with its eigenvectors: the vectors v with A · v = λv, which, together
 * with the vector 0, are all the combinations of the vectors in a basis.
 *
 * @param eigenvalue the eigenvalue λ
 * @param multiplicity how many times λ is a root of the characteristic polynomial (its algebraic
 *     multiplicity)
 * @param basis eigenvectors that no combination of the others gives, each with one entry per row of the
 *     matrix; at least one and at most as many as the multiplicity
 * @since 2.0.0
 */
public record Eigenspace(ComplexNumber eigenvalue, int multiplicity, List<List<ComplexNumber>> basis) {

    /**
     * Checks the parts and makes unchangeable copies of the vectors.
     * @param eigenvalue the eigenvalue
     * @param multiplicity its multiplicity
     * @param basis the basis of eigenvectors
     * @throws IllegalArgumentException when the eigenvalue or the basis is null, or there are no
     *     vectors or more than the multiplicity
     */
    public Eigenspace {
        if (eigenvalue == null || basis == null) {
            throw new IllegalArgumentException("An eigenspace needs an eigenvalue and a basis");
        }
        if (basis.isEmpty() || basis.size() > multiplicity) {
            throw new IllegalArgumentException("An eigenvalue with multiplicity " + multiplicity
                    + " cannot have a basis of " + basis.size() + " eigenvectors");
        }
        basis = basis.stream().map(List::copyOf).toList();
    }

    /**
     * {@return the number of vectors in the basis (the geometric multiplicity of the eigenvalue)}
     */
    public int dimension() {
        return this.basis.size();
    }
}
