package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.ExactComplex;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Finds the roots of the characteristic equation a_n·rⁿ + … + a_1·r + a_0 = 0 of a linear differential
 * equation with constant coefficients.
 */
final class CharacteristicRoots {

    /** Real roots before complex ones, each kind from the largest real part down. */
    private static final Comparator<Root> ORDER = Comparator.comparing((Root root) -> !root.value().isReal())
            .thenComparing(root -> root.value().real(), Comparator.reverseOrder())
            .thenComparing(root -> root.value().imaginary());

    private CharacteristicRoots() {
    }

    /**
     * A root and how many times it occurs. A root a + bi with b above 0 also stands for a - bi, which
     * occurs as many times.
     */
    record Root(ComplexNumber value, int multiplicity) {
    }

    /**
     * {@return the roots, with one of each pair a ± bi}
     * @param coefficients a_0 to a_n, where a_n is not 0 and n is at least 1
     */
    static List<Root> of(final List<ExactNumber> coefficients) {
        return exact(coefficients).orElseGet(() -> solved(coefficients)).stream()
                .filter(root -> root.value().imaginary() >= 0).sorted(ORDER).toList();
    }

    /** {@return the root as an exact complex number, when both its parts are fractions or square roots} */
    static Optional<ExactComplex> exact(final Root root) {
        return root.value().exactReal().orElse(null) instanceof ExactNumber
                && root.value().exactImaginary().orElse(null) instanceof ExactNumber
                ? Optional.of(ExactComplex.of(root.value())) : Optional.empty();
    }

    /** {@return the roots by formula for a degree of 1 or 2, when they can be held exactly} */
    private static Optional<List<Root>> exact(final List<ExactNumber> coefficients) {
        try {
            final ExactNumber c = coefficients.get(0);
            final ExactNumber b = coefficients.get(1);
            if (coefficients.size() == 2) {
                return Optional.of(List.of(root(c.negate().divide(b), ExactNumber.ZERO, 1)));
            }
            if (coefficients.size() > 3) {
                return Optional.empty();
            }
            final ExactNumber a = coefficients.get(2);
            final ExactNumber twice = a.add(a);
            final ExactNumber middle = b.negate().divide(twice);
            final ExactNumber discriminant = b.multiply(b).subtract(twice.multiply(c.add(c)));
            if (discriminant.signum() == 0) {
                return Optional.of(List.of(root(middle, ExactNumber.ZERO, 2)));
            }
            final ExactNumber size = discriminant.signum() < 0 ? discriminant.negate() : discriminant;
            final Optional<ExactNumber> distance = size.sqrt().map(value -> value.divide(twice));
            return distance.map(d -> discriminant.signum() > 0
                    ? List.of(root(middle.add(d), ExactNumber.ZERO, 1), root(middle.subtract(d), ExactNumber.ZERO, 1))
                    : List.of(root(middle, d.signum() < 0 ? d.negate() : d, 1)));
        } catch (ArithmeticException e) {
            // two different square roots meet, such as √2 and √3
            return Optional.empty();
        }
    }

    private static Root root(final ExactNumber real, final ExactNumber imaginary, final int multiplicity) {
        return new Root(ComplexNumber.of(real, imaginary), multiplicity);
    }

    private static List<Root> solved(final List<ExactNumber> coefficients) {
        final Map<ComplexNumber, Integer> roots = new PolynomialEquation(polynomial(coefficients, "r"),
                polynomial(List.of(ExactNumber.ZERO), "r")).solveComplex().roots();
        return roots.entrySet().stream().map(root -> new Root(root.getKey(), root.getValue())).toList();
    }

    /** {@return the left side of the characteristic equation, a polynomial in the given variable} */
    static PolynomialFunction polynomial(final List<ExactNumber> coefficients, final String variable) {
        return new PolynomialFunction(IntStream.range(0, coefficients.size())
                .mapToObj(i -> new PolynomialTerm(coefficients.get(i).doubleValue(), variable, i)).toList(),
                "p", variable);
    }
}
