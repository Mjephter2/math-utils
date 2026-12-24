package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import io.github.mjephter2.mathutils.differential.ExponentialPolynomial.Key;
import io.github.mjephter2.mathutils.differential.RationalReader.Fraction;
import io.github.mjephter2.mathutils.internal.ExactComplex;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A fraction of polynomials P(s)/Q(s) split into a sum of simpler ones, with a power of one factor of Q below each
 * line. The factors are s - a for real roots and (s - a)² + d for pairs of complex ones.
 *
 * @param factors the factors of Q
 * @param terms the fractions, from the highest power of each factor down
 */
record PartialFractions(List<Factor> factors, List<RationalTerm> terms) {

    /** The factors of real roots before the others, each kind from the largest root down, and then from
     * the slowest wave up. */
    private static final Comparator<Factor> ORDER = Comparator.comparing((Factor factor) -> factor.distance().signum())
            .thenComparing(factor -> factor.center().doubleValue(), Comparator.reverseOrder())
            .thenComparing(factor -> Math.abs(factor.distance().doubleValue()));

    /**
     * A factor of Q and how many times it occurs.
     * @param center a
     * @param distance d, or 0 for the factor s - a. It is below 0 for a pair of real roots a ± √-d, which are kept
     * together when the two square roots of different pairs could not be added up.
     * @param multiplicity how many times the factor occurs
     */
    record Factor(ExactNumber center, ExactNumber distance, int multiplicity) {

        /** {@return the factor itself, not to its power} */
        ExactPolynomial base() {
            return new ExactPolynomial(this.distance.signum() == 0 ? List.of(this.center.negate(), ExactNumber.ONE)
                    : List.of(this.center.multiply(this.center).add(this.distance), this.center.add(this.center).negate(),
                            ExactNumber.ONE));
        }

        /** {@return the text of a power of the factor, empty for the power 0} */
        String text(final int power, final String variable) {
            return power == 0 ? "" : new RationalTerm(List.of(ExactNumber.ONE), this.center, this.distance, power)
                    .denominator(variable);
        }
    }

    /**
     * {@return the fraction split up, or nothing when its factors have no exact form that is found}
     * @param fraction a fraction whose degree above the line is below that under it
     */
    static Optional<PartialFractions> of(final Fraction fraction) {
        final List<Factor> factors = new ArrayList<>();
        // each root that occurs k times is a simple root of the k-th part, so its place is found accurately
        ExactPolynomial rest = fraction.bottom();
        for (int multiplicity = 1; rest.degree() > 0; multiplicity++) {
            final ExactPolynomial repeated = rest.commonFactor(rest.derivative());
            final ExactPolynomial distinct = rest.divide(repeated).quotient();
            final ExactPolynomial simple = distinct.divide(distinct.commonFactor(repeated)).quotient();
            if (simple.degree() > 0) {
                for (final Root root : CharacteristicRoots.of(simple.coefficients())) {
                    final Optional<ExactComplex> exact = CharacteristicRoots.exact(root);
                    if (exact.isEmpty()) {
                        return Optional.empty();
                    }
                    final ExactNumber height = exact.get().im();
                    factors.add(new Factor(exact.get().re(), height.multiply(height), multiplicity));
                }
            }
            rest = repeated;
        }
        factors.sort(ORDER);
        return split(fraction, factors).or(() -> split(fraction, paired(factors)));
    }

    private static Optional<PartialFractions> split(final Fraction fraction, final List<Factor> factors) {
        try {
            final ExactPolynomial product = factors.stream().map(factor -> factor.base().power(factor.multiplicity()))
                    .reduce(ExactPolynomial.ONE, ExactPolynomial::times);
            if (!product.equals(fraction.bottom())) {
                return Optional.empty();
            }
            return Optional.of(new PartialFractions(factors, factors.stream()
                    .flatMap(factor -> terms(fraction, factor).stream()).toList()));
        } catch (ArithmeticException e) {
            // two different square roots meet
            return Optional.empty();
        }
    }

    /** {@return the fractions with a power of one factor, the highest power first} */
    private static List<RationalTerm> terms(final Fraction fraction, final Factor factor) {
        final ExactPolynomial base = factor.base();
        final ExactPolynomial power = base.power(factor.multiplicity());
        final ExactPolynomial others = fraction.bottom().divide(power).quotient();
        ExactPolynomial numerator = fraction.top().times(others.inverse(power)).divide(power).remainder();
        final List<RationalTerm> terms = new ArrayList<>();
        for (int exponent = factor.multiplicity(); exponent > 0; exponent--) {
            final ExactPolynomial.Division division = numerator.divide(base);
            if (!division.remainder().isZero()) {
                terms.add(new RationalTerm(division.remainder().coefficients(), factor.center(), factor.distance(),
                        exponent));
            }
            numerator = division.quotient();
        }
        return terms;
    }

    /** {@return the factors with p + q√n and p - q√n put together, which gives numbers without the root} */
    private static List<Factor> paired(final List<Factor> factors) {
        final List<Factor> paired = new ArrayList<>();
        for (final Factor factor : factors) {
            final ExactNumber center = factor.center();
            if (center.isRational() || factor.distance().signum() != 0) {
                paired.add(factor);
            } else if (center.rootCoefficient().signum() > 0) {
                final ExactNumber middle = ExactNumber.of(new BigDecimal(center.wholePart()))
                        .divide(ExactNumber.of(new BigDecimal(center.denominator())));
                final ExactNumber root = center.subtract(middle);
                paired.add(new Factor(middle, root.multiply(root).negate(), factor.multiplicity()));
            }
        }
        paired.sort(ORDER);
        return paired;
    }

    /**
     * {@return the function whose transform is a fraction with a power of one factor below the line}
     * @throws ArithmeticException when it has no exact form
     */
    static ExponentialPolynomial function(final RationalTerm term) {
        final Map<Key, ExactComplex> function = new LinkedHashMap<>();
        if (term.distance().signum() == 0) {
            ExponentialPolynomial.addTo(function, term.power() - 1, term.center(), ExactNumber.ZERO,
                    ExactComplex.real(term.numerator().get(0).divide(factorial(term.power() - 1))));
            return new ExponentialPolynomial(function);
        }
        final boolean isWave = term.distance().signum() > 0;
        final ExactNumber height = (isWave ? term.distance() : term.distance().negate()).sqrt().orElseThrow();
        final ExactComplex offset = isWave ? new ExactComplex(ExactNumber.ZERO, height) : ExactComplex.real(height);
        addAt(function, term, offset, isWave ? ExactNumber.of(2) : ExactNumber.ONE);
        if (!isWave) {
            addAt(function, term, offset.negate(), ExactNumber.ONE);
        }
        return new ExponentialPolynomial(function);
    }

    /**
     * Adds the part of the function that belongs to the root r = a + o of the factor. With u = s - r, the fraction is
     * N(r + u)/(uⁿ·(u + 2o)ⁿ), and each c·u⁻ᵏ in it gives c·tᵏ⁻¹·e^(rt)/(k - 1)!.
     * @param offset o
     * @param scale 2 for one of a pair of complex roots, whose parts have the same real part, and 1 for a real root
     */
    private static void addAt(final Map<Key, ExactComplex> function, final RationalTerm term, final ExactComplex offset,
                              final ExactNumber scale) {
        final int n = term.power();
        final ExactNumber slope = term.numerator().size() > 1 ? term.numerator().get(1) : ExactNumber.ZERO;
        final ExactComplex root = ExactComplex.real(term.center()).add(offset);
        final ExactComplex value = root.multiply(ExactComplex.real(slope)).add(ExactComplex.real(term.numerator().get(0)));
        final ExactComplex inverse = offset.add(offset).inverse();
        // the coefficients of (u + 2o)⁻ⁿ, one power of u after the other
        ExactComplex series = ExactComplex.real(scale);
        for (int i = 0; i < n; i++) {
            series = series.multiply(inverse);
        }
        ExactComplex before = ExactComplex.ZERO;
        for (int i = 0; i < n; i++) {
            final ExactComplex coefficient = series.multiply(value).add(before.multiply(ExactComplex.real(slope)));
            ExponentialPolynomial.addTo(function, n - 1 - i, root.re(), root.im(),
                    coefficient.multiply(ExactComplex.real(ExactNumber.ONE.divide(factorial(n - 1 - i)))));
            before = series;
            series = series.multiply(inverse).multiply(ExactComplex.real(ExactNumber.fraction(-(n + i), i + 1)));
        }
    }

    private static ExactNumber factorial(final int n) {
        BigInteger product = BigInteger.ONE;
        for (int i = 2; i <= n; i++) {
            product = product.multiply(BigInteger.valueOf(i));
        }
        return ExactNumber.of(new BigDecimal(product));
    }
}
