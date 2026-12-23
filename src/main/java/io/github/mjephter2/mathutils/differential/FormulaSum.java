package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.parser.MathConstant;
import io.github.mjephter2.mathutils.parser.MathFunction;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A formula written as a sum of products, such as 2x²·e^(x²)/3 - ln(x)/(x + 1), with every number exact. Each
 * product is made of powers of symbols, function values and sums, times one power of e. Products that are the same
 * are added up and factors that cancel are left out, so formulas can be compared and their terms matched.
 *
 * <p>Methods throw an {@link UnsupportedOperationException} for a result that has no such form, or that would be
 * too long, and an {@link ArithmeticException} for a division by 0 or a number that cannot be held exactly.
 */
final class FormulaSum {

    /** The most products of a sum. */
    static final int MAX_TERMS = 400;

    private static final int MAX_POWER = 50;

    static final FormulaSum ZERO = new FormulaSum(Map.of());

    static final FormulaSum ONE = number(ExactNumber.ONE);

    private static final ExactNumber HALF = ExactNumber.fraction(1, 2);

    /** Tangents with the fraction of π that is their angle. */
    private static final Map<ExactNumber, ExactNumber> KNOWN_ANGLES = Map.of(ExactNumber.ONE, ExactNumber.fraction(1, 4),
            ExactNumber.of(3).sqrt().orElseThrow(), ExactNumber.fraction(1, 3),
            ExactNumber.fraction(1, 3).sqrt().orElseThrow(), ExactNumber.fraction(1, 6));

    /** What a product holds powers of. */
    sealed interface Atom permits Symbol, Call, Group {
    }

    /** A variable, or a constant such as π. */
    record Symbol(String name) implements Atom {
    }

    /** The value of a function: sin, cos, ln, arctan or abs, or tan in an answer. */
    record Call(MathFunction function, FormulaSum argument) implements Atom {
    }

    /**
     * A sum with several terms that a power below 0 or a fraction as power keeps from being multiplied out. Its
     * numbers have no common factor.
     */
    record Group(FormulaSum sum) implements Atom {
    }

    /**
     * A product without its number.
     * @param powers the power of each atom, never 0
     * @param exponent u in the factor e^u
     */
    record Product(Map<Atom, ExactNumber> powers, FormulaSum exponent) {

        static final Product EMPTY = new Product(Map.of(), new FormulaSum(Map.of()));

        /** {@return the power of an atom, 0 when it is not there} */
        ExactNumber power(final Atom atom) {
            return this.powers.getOrDefault(atom, ExactNumber.ZERO);
        }

        /** {@return this product times a power of an atom, without multiplying anything out} */
        Product times(final Atom atom, final ExactNumber power) {
            final Map<Atom, ExactNumber> changed = new LinkedHashMap<>(this.powers);
            addPower(changed, atom, power);
            return new Product(changed, this.exponent);
        }

        /** {@return this product times another, without multiplying anything out} */
        Product and(final Product other) {
            Product product = new Product(this.powers, this.exponent.plus(other.exponent));
            for (final Map.Entry<Atom, ExactNumber> factor : other.powers.entrySet()) {
                product = product.times(factor.getKey(), factor.getValue());
            }
            return product;
        }

        private static void addPower(final Map<Atom, ExactNumber> powers, final Atom atom, final ExactNumber power) {
            final ExactNumber sum = powers.getOrDefault(atom, ExactNumber.ZERO).add(power);
            if (sum.signum() == 0) {
                powers.remove(atom);
            } else {
                powers.put(atom, sum);
            }
        }
    }

    private final Map<Product, ExactNumber> terms;
    private final int hash;

    private FormulaSum(final Map<Product, ExactNumber> terms) {
        this.terms = terms;
        this.hash = terms.hashCode();
    }

    /** {@return the number in front of each product, never 0, in the order they are written} */
    Map<Product, ExactNumber> terms() {
        return this.terms;
    }

    static FormulaSum number(final ExactNumber value) {
        return term(Product.EMPTY, value);
    }

    static FormulaSum symbol(final String name) {
        return atom(new Symbol(name));
    }

    static FormulaSum atom(final Atom atom) {
        return term(new Product(Map.of(atom, ExactNumber.ONE), new FormulaSum(Map.of())), ExactNumber.ONE);
    }

    static FormulaSum term(final Product product, final ExactNumber coefficient) {
        return new FormulaSum(coefficient.signum() == 0 ? Map.of() : Map.of(product, coefficient));
    }

    /** Adds a number of times a product to some terms. */
    static void addTo(final Map<Product, ExactNumber> terms, final Product product, final ExactNumber coefficient) {
        final ExactNumber sum = terms.getOrDefault(product, ExactNumber.ZERO).add(coefficient);
        if (sum.signum() == 0) {
            terms.remove(product);
        } else if (terms.put(product, sum) == null && terms.size() > MAX_TERMS) {
            throw new UnsupportedOperationException("The formula gets too long");
        }
    }

    /** {@return the sum of the terms, which may not change after this} */
    static FormulaSum ofTerms(final Map<Product, ExactNumber> terms) {
        return new FormulaSum(terms);
    }

    boolean isZero() {
        return this.terms.isEmpty();
    }

    /** {@return the value, when this is a number} */
    Optional<ExactNumber> value() {
        return isZero() ? Optional.of(ExactNumber.ZERO)
                : Optional.ofNullable(this.terms.get(Product.EMPTY)).filter(value -> this.terms.size() == 1);
    }

    /** {@return the only product and its number, when there is just one} */
    Optional<Map.Entry<Product, ExactNumber>> single() {
        return this.terms.size() == 1 ? Optional.of(this.terms.entrySet().iterator().next()) : Optional.empty();
    }

    FormulaSum plus(final FormulaSum other) {
        final Map<Product, ExactNumber> sum = new LinkedHashMap<>(this.terms);
        other.terms.forEach((product, coefficient) -> addTo(sum, product, coefficient));
        return new FormulaSum(sum);
    }

    FormulaSum minus(final FormulaSum other) {
        return plus(other.times(ExactNumber.of(-1)));
    }

    FormulaSum times(final ExactNumber factor) {
        final Map<Product, ExactNumber> scaled = new LinkedHashMap<>();
        this.terms.forEach((product, coefficient) -> addTo(scaled, product, coefficient.multiply(factor)));
        return new FormulaSum(scaled);
    }

    FormulaSum times(final FormulaSum other) {
        final Map<Product, ExactNumber> products = new LinkedHashMap<>();
        this.terms.forEach((a, x) -> other.terms.forEach((b, y) -> {
            final Map<Atom, ExactNumber> powers = new LinkedHashMap<>(a.powers());
            b.powers().forEach((atom, power) -> Product.addPower(powers, atom, power));
            addMultipliedOut(products, new Product(powers, a.exponent().plus(b.exponent())), x.multiply(y));
        }));
        return new FormulaSum(products);
    }

    /** {@return this times a power of an atom, which adds to the power it already has in each product} */
    FormulaSum raised(final Atom atom, final ExactNumber power) {
        final Map<Product, ExactNumber> raised = new LinkedHashMap<>();
        this.terms.forEach((product, coefficient) -> addMultipliedOut(raised, product.times(atom, power), coefficient));
        return new FormulaSum(raised);
    }

    /** Adds a product to the terms after multiplying out sums with a whole power above 0. */
    private static void addMultipliedOut(final Map<Product, ExactNumber> terms, final Product product,
                                         final ExactNumber coefficient) {
        for (final Map.Entry<Atom, ExactNumber> factor : product.powers().entrySet()) {
            if (factor.getKey() instanceof Group group && factor.getValue().signum() > 0
                    && factor.getValue().isInteger()) {
                term(product.times(group, factor.getValue().negate()), coefficient)
                        .times(group.sum().power(factor.getValue()))
                        .terms.forEach((part, number) -> addTo(terms, part, number));
                return;
            }
        }
        addTo(terms, product, coefficient);
    }

    /** {@return 1 divided by this, with a polynomial split into factors} */
    FormulaSum inverse() {
        if (isZero()) {
            throw new ArithmeticException("Division by 0");
        }
        if (this.terms.size() > 1) {
            return Factors.of(this).stream().map(factor -> factor.terms.size() > 1 ? factor.groupInverse()
                    : factor.inverse()).reduce(ONE, FormulaSum::times);
        }
        final Map.Entry<Product, ExactNumber> only = single().orElseThrow();
        final Map<Atom, ExactNumber> powers = new LinkedHashMap<>();
        only.getKey().powers().forEach((atom, power) -> powers.put(atom, power.negate()));
        final Map<Product, ExactNumber> inverse = new LinkedHashMap<>();
        addMultipliedOut(inverse, new Product(powers, only.getKey().exponent().times(ExactNumber.of(-1))),
                ExactNumber.ONE.divide(only.getValue()));
        return new FormulaSum(inverse);
    }

    /** {@return 1 divided by this, as one group to the power -1 times a number} */
    private FormulaSum groupInverse() {
        final ExactNumber scale = Factors.scale(this);
        return term(new Product(Map.of(new Group(times(ExactNumber.ONE.divide(scale))), ExactNumber.of(-1)), ZERO),
                ExactNumber.ONE.divide(scale));
    }

    /**
     * {@return this to a constant power} The square root of a product is only taken when its value does not depend
     * on the signs of its factors: x² has the root |x|, not x.
     */
    FormulaSum power(final ExactNumber power) {
        if (power.isInteger()) {
            if (Math.abs(power.doubleValue()) > MAX_POWER) {
                throw new UnsupportedOperationException("The power " + power + " is too large");
            }
            final FormulaSum base = power.signum() < 0 ? inverse() : this;
            FormulaSum result = ONE;
            for (int i = Math.abs((int) power.doubleValue()); i > 0; i--) {
                result = result.times(base);
            }
            return result;
        }
        if (!power.isRational()) {
            throw new UnsupportedOperationException("The power " + power + " is not a fraction");
        }
        if (isZero()) {
            if (power.signum() < 0) {
                throw new ArithmeticException("Division by 0");
            }
            return ZERO;
        }
        if (this.terms.size() > 1) {
            final ExactNumber scale = Factors.positiveScale(this);
            return root(scale, power).times(term(new Product(Map.of(
                    new Group(times(ExactNumber.ONE.divide(scale))), power), ZERO), ExactNumber.ONE));
        }
        final Map.Entry<Product, ExactNumber> only = single().orElseThrow();
        final Map<Atom, ExactNumber> powers = new LinkedHashMap<>();
        only.getKey().powers().forEach((atom, old) -> {
            if (only.getKey().powers().size() > 1 || old.multiply(HALF).isInteger()) {
                throw new UnsupportedOperationException("The sign of a root is not known");
            }
            powers.put(atom, old.multiply(power));
        });
        return root(only.getValue(), power).times(term(new Product(powers, only.getKey().exponent().times(power)),
                ExactNumber.ONE));
    }

    /** {@return a number to a fraction as power} */
    private static FormulaSum root(final ExactNumber number, final ExactNumber power) {
        if (number.equals(ExactNumber.ONE)) {
            return ONE;
        }
        final ExactNumber twice = power.add(power);
        if (number.signum() < 0 || !twice.isInteger()) {
            throw new UnsupportedOperationException("The number " + number + " has no exact power " + power);
        }
        return number(number.sqrt().orElseThrow(() -> new UnsupportedOperationException("The root of " + number
                + " has no exact form"))).power(twice);
    }

    /** {@return e to the power of this, where e^(k·ln(u)) is u^k} */
    FormulaSum exponential() {
        FormulaSum result = ONE;
        FormulaSum rest = ZERO;
        for (final Map.Entry<Product, ExactNumber> term : this.terms.entrySet()) {
            final Map<Atom, ExactNumber> powers = term.getKey().powers();
            if (term.getKey().exponent().isZero() && powers.size() == 1 && term.getValue().isRational()
                    && powers.entrySet().iterator().next().getKey() instanceof Call call
                    && call.function() == MathFunction.LN && powers.get(call).equals(ExactNumber.ONE)) {
                result = result.times(call.argument().power(term.getValue()));
            } else {
                rest = rest.plus(term(term.getKey(), term.getValue()));
            }
        }
        return result.times(term(new Product(Map.of(), rest), ExactNumber.ONE));
    }

    /** {@return the value of sin, cos, tan, ln, arctan or abs at this, worked out for a few numbers} */
    FormulaSum call(final MathFunction function) {
        final Optional<ExactNumber> value = value();
        if (value.isPresent() && value.get().signum() == 0) {
            if (function == MathFunction.LN) {
                throw new ArithmeticException("The logarithm of 0");
            }
            return function == MathFunction.COS ? ONE : ZERO;
        }
        if (value.isPresent() && function == MathFunction.LN && value.get().equals(ExactNumber.ONE)) {
            return ZERO;
        }
        if (value.isPresent() && function == MathFunction.ABS) {
            return value.get().signum() < 0 ? times(ExactNumber.of(-1)) : this;
        }
        if (function == MathFunction.LN) {
            if (value.isPresent() && value.get().signum() < 0) {
                throw new ArithmeticException("The logarithm of a number below 0");
            }
            final Optional<Map.Entry<Product, ExactNumber>> only = single();
            if (only.isPresent() && only.get().getKey().powers().isEmpty() && only.get().getValue().equals(ExactNumber.ONE)) {
                return only.get().getKey().exponent();
            }
            return atom(new Call(function, this));
        }
        if (value.isPresent() && function == MathFunction.ARCTAN) {
            for (final Map.Entry<ExactNumber, ExactNumber> known : KNOWN_ANGLES.entrySet()) {
                if (known.getKey().equals(value.get()) || known.getKey().negate().equals(value.get())) {
                    return symbol(MathConstant.PI.constantName()).times(value.get().signum() < 0 ? known.getValue().negate()
                            : known.getValue());
                }
            }
        }
        final boolean isNegative = Factors.scale(this).signum() < 0;
        final FormulaSum result = atom(new Call(function, isNegative ? times(ExactNumber.of(-1)) : this));
        return isNegative && function != MathFunction.COS && function != MathFunction.ABS
                ? result.times(ExactNumber.of(-1)) : result;
    }

    /** {@return the derivative by a variable} */
    FormulaSum derivative(final String variable) {
        FormulaSum sum = ZERO;
        for (final Map.Entry<Product, ExactNumber> term : this.terms.entrySet()) {
            final Product product = term.getKey();
            final FormulaSum whole = term(product, term.getValue());
            for (final Map.Entry<Atom, ExactNumber> factor : product.powers().entrySet()) {
                final FormulaSum inner = derivative(factor.getKey(), variable);
                if (!inner.isZero()) {
                    // u^k gives k·u^(k-1)·u'
                    final FormulaSum lowered = term(product, term.getValue().multiply(factor.getValue()))
                            .raised(factor.getKey(), ExactNumber.of(-1));
                    sum = sum.plus(lowered.times(inner));
                }
            }
            sum = sum.plus(whole.times(product.exponent().derivative(variable)));
        }
        return sum;
    }

    private static FormulaSum derivative(final Atom atom, final String variable) {
        if (atom instanceof Symbol symbol) {
            return symbol.name().equals(variable) ? ONE : ZERO;
        }
        if (atom instanceof Group group) {
            return group.sum().derivative(variable);
        }
        final Call call = (Call) atom;
        final FormulaSum u = call.argument();
        final FormulaSum inner = u.derivative(variable);
        if (inner.isZero()) {
            return ZERO;
        }
        return inner.times(switch (call.function()) {
            case SIN -> u.call(MathFunction.COS);
            case COS -> u.call(MathFunction.SIN).times(ExactNumber.of(-1));
            case LN -> u.inverse();
            case ARCTAN -> ONE.plus(u.times(u)).inverse();
            // |u|' = |u|·u'/u
            default -> atom(call).times(u.inverse());
        });
    }

    /** {@return this formula with a value in place of a symbol} */
    FormulaSum at(final String name, final FormulaSum value) {
        FormulaSum sum = ZERO;
        for (final Map.Entry<Product, ExactNumber> term : this.terms.entrySet()) {
            FormulaSum product = term.getKey().exponent().at(name, value).exponential().times(term.getValue());
            for (final Map.Entry<Atom, ExactNumber> factor : term.getKey().powers().entrySet()) {
                final Atom atom = factor.getKey();
                final FormulaSum base = atom instanceof Symbol symbol ? symbol.name().equals(name) ? value : atom(atom)
                        : atom instanceof Group group ? group.sum().at(name, value)
                        : ((Call) atom).argument().at(name, value).call(((Call) atom).function());
                product = product.times(base.power(factor.getValue()));
            }
            sum = sum.plus(product);
        }
        return sum;
    }

    /** {@return whether a symbol appears in this formula} */
    boolean holds(final String name) {
        return this.terms.keySet().stream().anyMatch(product -> product.exponent().holds(name)
                || product.powers().keySet().stream().anyMatch(atom -> atom instanceof Symbol symbol
                ? symbol.name().equals(name) : atom instanceof Group group ? group.sum().holds(name)
                : ((Call) atom).argument().holds(name)));
    }

    /**
     * {@return the coefficients of this as a polynomial in a variable, from the constant up, or empty when it is not
     * one with numbers as coefficients}
     */
    Optional<List<ExactNumber>> polynomial(final String variable) {
        final Symbol symbol = new Symbol(variable);
        int degree = 0;
        for (final Product product : this.terms.keySet()) {
            final ExactNumber power = product.power(symbol);
            if (!product.exponent().isZero() || product.powers().size() > (power.signum() == 0 ? 0 : 1)
                    || power.signum() < 0 || !power.isInteger()) {
                return Optional.empty();
            }
            degree = Math.max(degree, (int) power.doubleValue());
        }
        final ExactNumber[] coefficients = new ExactNumber[degree + 1];
        Arrays.fill(coefficients, ExactNumber.ZERO);
        this.terms.forEach((product, number) -> coefficients[(int) product.power(symbol).doubleValue()] = number);
        return Optional.of(List.of(coefficients));
    }

    /** {@return the polynomial with the given coefficients, from the constant up} */
    static FormulaSum polynomial(final List<ExactNumber> coefficients, final String variable) {
        final Map<Product, ExactNumber> terms = new LinkedHashMap<>();
        for (int i = coefficients.size() - 1; i >= 0; i--) {
            addTo(terms, i == 0 ? Product.EMPTY : Product.EMPTY.times(new Symbol(variable), ExactNumber.of(i)),
                    coefficients.get(i));
        }
        return new FormulaSum(terms);
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof FormulaSum sum && this.hash == sum.hash && this.terms.equals(sum.terms);
    }

    @Override
    public int hashCode() {
        return this.hash;
    }

    /** {@return the formula as text that the parser reads} */
    @Override
    public String toString() {
        return FormulaText.of(this);
    }
}
