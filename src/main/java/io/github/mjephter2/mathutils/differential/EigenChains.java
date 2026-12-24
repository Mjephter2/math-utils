package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import io.github.mjephter2.mathutils.differential.ExponentialPolynomial.Key;
import io.github.mjephter2.mathutils.internal.ExactComplex;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * An eigenvalue λ of a matrix A with chains of vectors v_1, v_2, …, v_k, where v_1 is an eigenvector and
 * (A - λ)·v_(j+1) = v_j. Each v_j gives the solution (v_j + t·v_(j-1) + t²/2·v_(j-2) + …)·e^(λt) of x' = A·x.
 *
 * @param value λ, with an imaginary part of at least 0. When it is above 0, λ stands for its conjugate as well.
 * @param multiplicity how many times λ is a root of the characteristic polynomial, the sum of the lengths of the chains
 * @param chains the chains, the longest first
 */
record EigenChains(ExactComplex value, int multiplicity, List<List<List<ExactComplex>>> chains) {

    /** {@return the coefficients of det(λ - A), from the constant up} */
    static List<ExactNumber> characteristicPolynomial(final ExactComplex[][] matrix) {
        // Faddeev and LeVerrier: M_k = A·M_(k-1) + c_(n-k+1)·I and c_(n-k) = -trace(A·M_k)/k
        final int size = matrix.length;
        final ExactNumber[] coefficients = new ExactNumber[size + 1];
        coefficients[size] = ExactNumber.ONE;
        ExactComplex[][] product = minus(matrix, ExactComplex.ZERO);
        for (int k = 1; k <= size; k++) {
            ExactNumber trace = ExactNumber.ZERO;
            for (int i = 0; i < size; i++) {
                trace = trace.add(product[i][i].re());
            }
            final ExactNumber coefficient = trace.divide(ExactNumber.of(-k));
            coefficients[size - k] = coefficient;
            product = ExactElimination.times(matrix, minus(product, ExactComplex.real(coefficient.negate())));
        }
        return List.of(coefficients);
    }

    /**
     * {@return the eigenvalues of a real matrix with their chains, or nothing when they have no exact form that is found}
     * @throws ArithmeticException when two different square roots meet
     */
    static Optional<List<EigenChains>> of(final ExactComplex[][] matrix) {
        final List<EigenChains> all = new ArrayList<>();
        for (final Root root : CharacteristicRoots.of(characteristicPolynomial(matrix))) {
            final Optional<EigenChains> chains = CharacteristicRoots.exact(root)
                    .flatMap(value -> of(matrix, value, root.multiplicity()));
            if (chains.isEmpty()) {
                return Optional.empty();
            }
            all.add(chains.get());
        }
        return Optional.of(all);
    }

    private static Optional<EigenChains> of(final ExactComplex[][] matrix, final ExactComplex value,
                                            final int multiplicity) {
        final ExactComplex[][] shifted = minus(matrix, value);
        // the vectors that the first, second, … power of A - λ turns into 0
        final List<List<ExactComplex[]>> kernels = new ArrayList<>(List.of(List.of()));
        ExactComplex[][] power = shifted;
        int size = 0;
        while (size < multiplicity) {
            final List<ExactComplex[]> kernel = ExactElimination.kernel(power);
            if (kernel.size() == size) {
                // the root was only close to an eigenvalue
                return Optional.empty();
            }
            size = kernel.size();
            kernels.add(kernel);
            power = ExactElimination.times(power, shifted);
        }
        final List<List<ExactComplex[]>> chains = new ArrayList<>();
        for (int length = kernels.size() - 1; length > 0; length--) {
            final int level = length;
            final List<ExactComplex[]> known = new ArrayList<>(kernels.get(level - 1));
            chains.forEach(chain -> known.add(chain.get(level - 1)));
            final List<ExactComplex[]> vectors = Stream.concat(known.stream(), kernels.get(level).stream()).toList();
            for (final int index : ExactElimination.independent(vectors)) {
                if (index >= known.size()) {
                    chains.add(chain(shifted, vectors.get(index), level));
                }
            }
        }
        return Optional.of(new EigenChains(value, multiplicity, chains.stream().map(EigenChains::scaled).toList()));
    }

    /** {@return the chain that ends in a vector} */
    private static List<ExactComplex[]> chain(final ExactComplex[][] shifted, final ExactComplex[] last, final int length) {
        final List<ExactComplex[]> chain = new ArrayList<>();
        chain.add(last);
        while (chain.size() < length) {
            chain.add(0, ExactElimination.times(shifted, chain.get(0)));
        }
        return chain;
    }

    /** {@return the chain times a number that makes the first entry of its eigenvector real and leaves no fractions} */
    private static List<List<ExactComplex>> scaled(final List<ExactComplex[]> chain) {
        final ExactComplex first = Arrays.stream(chain.get(0)).filter(entry -> !entry.isZero()).findFirst().orElseThrow()
                .inverse();
        final List<List<ExactComplex>> scaled = chain.stream().map(vector -> Arrays.stream(vector).map(first::multiply)
                .toList()).toList();
        final BigInteger common = scaled.stream().flatMap(List::stream).flatMap(entry -> Stream.of(entry.re(), entry.im()))
                .map(ExactNumber::denominator).reduce(BigInteger.ONE, (a, b) -> a.multiply(b.divide(a.gcd(b))));
        final ExactComplex factor = ExactComplex.real(ExactNumber.of(new BigDecimal(common)));
        return scaled.stream().map(vector -> vector.stream().map(factor::multiply).toList()).toList();
    }

    /** {@return A - λ} */
    private static ExactComplex[][] minus(final ExactComplex[][] matrix, final ExactComplex value) {
        final ExactComplex[][] shifted = ExactElimination.copy(matrix);
        IntStream.range(0, matrix.length).forEach(i -> shifted[i][i] = shifted[i][i].subtract(value));
        return shifted;
    }

    /**
     * {@return the real solutions of x' = A·x that the chains give, as many as λ counts for; each as its parts} For a
     * complex λ, the real parts of the complex solutions come before the imaginary ones.
     */
    List<List<ExponentialPolynomial>> solutions() {
        final List<ExactComplex> parts = this.value.isReal() ? List.of(ExactComplex.ONE)
                // the real part of -i·z is the imaginary part of z
                : List.of(ExactComplex.ONE, new ExactComplex(ExactNumber.ZERO, ExactNumber.of(-1)));
        return parts.stream().flatMap(part -> this.chains.stream().flatMap(chain -> IntStream.range(0, chain.size())
                .mapToObj(last -> solution(chain, last, part)))).toList();
    }

    private List<ExponentialPolynomial> solution(final List<List<ExactComplex>> chain, final int last,
                                                 final ExactComplex part) {
        return IntStream.range(0, chain.get(0).size()).mapToObj(i -> {
            final Map<Key, ExactComplex> terms = new LinkedHashMap<>();
            ExactComplex factor = part;
            for (int power = 0; power <= last; power++) {
                ExponentialPolynomial.addTo(terms, power, this.value.re(), this.value.im(),
                        chain.get(last - power).get(i).multiply(factor));
                factor = factor.multiply(ExactComplex.real(ExactNumber.fraction(1, power + 1)));
            }
            return new ExponentialPolynomial(terms);
        }).toList();
    }
}
