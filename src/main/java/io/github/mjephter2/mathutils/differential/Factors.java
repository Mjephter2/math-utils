package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import io.github.mjephter2.mathutils.differential.FormulaSum.Atom;
import io.github.mjephter2.mathutils.differential.FormulaSum.Product;
import io.github.mjephter2.mathutils.differential.FormulaSum.Symbol;
import io.github.mjephter2.mathutils.internal.ExactComplex;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Splits a {@link FormulaSum} into factors: a number and what all its products share, then factors of polynomials. */
final class Factors {

    /** Products by their total power, then by their text. */
    private static final Comparator<Product> ORDER = Comparator.comparingDouble((Product product) -> product.powers()
            .values().stream().mapToDouble(ExactNumber::doubleValue).sum()).thenComparing(FormulaText::of);

    private Factors() {
    }

    /** {@return the product that counts as the first of a sum, such as x² in 1 + x²} */
    static Product leading(final FormulaSum sum) {
        return sum.terms().keySet().stream().max(ORDER).orElseThrow();
    }

    /** {@return the greatest common factor of the numbers in a sum, with the sign of the leading one} */
    static ExactNumber scale(final FormulaSum sum) {
        final ExactNumber scale = positiveScale(sum);
        return sum.terms().get(leading(sum)).signum() < 0 ? scale.negate() : scale;
    }

    /** {@return the greatest common factor of the numbers in a sum that is not 0, above 0} */
    static ExactNumber positiveScale(final FormulaSum sum) {
        BigInteger top = BigInteger.ZERO;
        BigInteger bottom = BigInteger.ONE;
        for (final ExactNumber number : sum.terms().values()) {
            if (!number.isRational()) {
                final ExactNumber leading = sum.terms().get(leading(sum));
                return leading.signum() < 0 ? leading.negate() : leading;
            }
            top = top.gcd(number.wholePart());
            bottom = bottom.multiply(number.denominator()).divide(bottom.gcd(number.denominator()));
        }
        return whole(top).divide(whole(bottom));
    }

    private static ExactNumber whole(final BigInteger value) {
        return ExactNumber.of(new BigDecimal(value));
    }

    /** {@return factors whose product is the given sum of at least two terms} */
    static List<FormulaSum> of(final FormulaSum sum) {
        final List<FormulaSum> factors = new ArrayList<>();
        final Product shared = shared(sum);
        final FormulaSum first = FormulaSum.term(shared, scale(sum));
        factors.add(first);
        // one power after the other, so that a denominator goes away before anything is multiplied out
        FormulaSum rest = sum.times(FormulaSum.term(new Product(Map.of(), shared.exponent()), scale(sum)).inverse());
        for (final Map.Entry<Atom, ExactNumber> factor : shared.powers().entrySet()) {
            rest = rest.raised(factor.getKey(), factor.getValue().negate());
        }
        final Set<Atom> atoms = new LinkedHashSet<>();
        rest.terms().keySet().forEach(product -> atoms.addAll(product.powers().keySet()));
        final Optional<List<ExactNumber>> polynomial = atoms.size() == 1
                && atoms.iterator().next() instanceof Symbol symbol ? rest.polynomial(symbol.name()) : Optional.empty();
        if (polynomial.isPresent() && polynomial.get().stream().allMatch(ExactNumber::isRational)) {
            factors.addAll(ofPolynomial(polynomial.get(), ((Symbol) atoms.iterator().next()).name()));
        } else {
            factors.add(rest);
        }
        return factors;
    }

    /** {@return the lowest power of each atom, and of e, among the products} */
    private static Product shared(final FormulaSum sum) {
        final Map<Atom, ExactNumber> lowest = new LinkedHashMap<>();
        for (final Product product : sum.terms().keySet()) {
            product.powers().keySet().forEach(atom -> lowest.put(atom, sum.terms().keySet().stream()
                    .map(other -> other.power(atom)).min(Comparator.comparingDouble(ExactNumber::doubleValue)).orElseThrow()));
        }
        lowest.values().removeIf(power -> power.signum() == 0);
        final FormulaSum some = sum.terms().keySet().stream().map(Product::exponent)
                .filter(exponent -> !exponent.isZero()).findFirst().orElse(FormulaSum.ZERO);
        if (some.isZero()) {
            return new Product(lowest, some);
        }
        final FormulaSum unit = some.times(ExactNumber.ONE.divide(scale(some)));
        ExactNumber least = null;
        for (final Product product : sum.terms().keySet()) {
            final Optional<ExactNumber> ratio = ratio(product.exponent(), unit);
            if (ratio.isEmpty()) {
                return new Product(lowest, FormulaSum.ZERO);
            }
            least = least == null || ratio.get().doubleValue() < least.doubleValue() ? ratio.get() : least;
        }
        return new Product(lowest, unit.times(least));
    }

    /** {@return the number k with sum = k·unit, if there is one} */
    static Optional<ExactNumber> ratio(final FormulaSum sum, final FormulaSum unit) {
        final Product leading = leading(unit);
        final ExactNumber ratio = sum.terms().getOrDefault(leading, ExactNumber.ZERO).divide(unit.terms().get(leading));
        return Optional.of(ratio).filter(value -> unit.times(value).equals(sum));
    }

    /**
     * {@return the factors of a polynomial with fractions as coefficients: linear and quadratic ones with
     * fractions as coefficients, and what is left}
     */
    private static List<FormulaSum> ofPolynomial(final List<ExactNumber> polynomial, final String variable) {
        final List<FormulaSum> factors = new ArrayList<>();
        List<ExactNumber> rest = polynomial;
        for (final Root root : polynomial.size() == 2 ? List.<Root>of() : CharacteristicRoots.of(polynomial)) {
            final Optional<List<ExactNumber>> factor = CharacteristicRoots.exact(root).map(Factors::factor);
            for (int i = 0; i < root.multiplicity() && factor.isPresent(); i++) {
                // √2 and -√2 share the factor x² - 2, which divides only once for the two of them
                final Optional<List<ExactNumber>> quotient = divide(rest, factor.get());
                if (quotient.isPresent()) {
                    rest = quotient.get();
                    factors.add(primitive(factor.get(), variable));
                }
            }
        }
        final FormulaSum left = FormulaSum.polynomial(rest, variable);
        // what the factors gained when they were scaled to whole numbers, the rest has to lose
        final FormulaSum product = factors.stream().reduce(FormulaSum.ONE, FormulaSum::times);
        final ExactNumber gained = FormulaSum.polynomial(polynomial, variable).terms().get(leading(
                FormulaSum.polynomial(polynomial, variable))).divide(product.times(left).terms().get(leading(
                product.times(left))));
        factors.add(left.times(gained));
        return factors.stream().filter(factor -> !factor.equals(FormulaSum.ONE)).toList();
    }

    private static FormulaSum primitive(final List<ExactNumber> factor, final String variable) {
        final FormulaSum sum = FormulaSum.polynomial(factor, variable);
        return sum.times(ExactNumber.ONE.divide(scale(sum)));
    }

    /** {@return the lowest polynomial with fractions as coefficients, and 1 in front, that has the root} */
    private static List<ExactNumber> factor(final ExactComplex root) {
        final ExactNumber re = root.re();
        final ExactNumber im = root.im();
        if (im.signum() == 0 && re.isRational()) {
            return List.of(re.negate(), ExactNumber.ONE);
        }
        // a + b√n and a - b√n, or a + bi and a - bi
        final ExactNumber middle = ExactNumber.of(new BigDecimal(re.wholePart())).divide(whole(re.denominator()));
        final ExactNumber distance = re.subtract(middle);
        return List.of(middle.multiply(middle).subtract(distance.multiply(distance)).add(im.multiply(im)),
                middle.add(middle).negate(), ExactNumber.ONE);
    }

    /** {@return the quotient of two polynomials, when nothing remains} */
    private static Optional<List<ExactNumber>> divide(final List<ExactNumber> polynomial, final List<ExactNumber> divisor) {
        final List<ExactNumber> rest = new ArrayList<>(polynomial);
        final List<ExactNumber> quotient = new ArrayList<>();
        final int degree = divisor.size() - 1;
        for (int i = polynomial.size() - 1; i >= degree; i--) {
            final ExactNumber factor = rest.get(i);
            quotient.add(0, factor);
            for (int j = 0; j <= degree; j++) {
                rest.set(i - degree + j, rest.get(i - degree + j).subtract(factor.multiply(divisor.get(j))));
            }
        }
        return Optional.of(quotient).filter(q -> !q.isEmpty() && rest.stream().allMatch(value -> value.signum() == 0));
    }
}
