package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import io.github.mjephter2.mathutils.parser.MathConstant;
import io.github.mjephter2.mathutils.parser.Operator;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * A sum of terms xⁿ·e^(ax)·cos(bx) and xⁿ·e^(ax)·sin(bx) with exact coefficients, such as x²·eˣ - 3sin(2x).
 * Sums and products of such functions are again of this kind.
 *
 * <p>It is held as the real part of a sum of c·xⁿ·e^((a + bi)x) with complex coefficients c and b at least
 * 0, so cos(bx) has the coefficient 1 and sin(bx) the coefficient -i. A term with b = 0 has a real
 * coefficient.
 *
 * @param terms the coefficient of each term, none of them 0
 */
record ExponentialPolynomial(Map<Key, ExactComplex> terms) {

    static final ExponentialPolynomial ZERO = new ExponentialPolynomial(Map.of());

    /** The largest whole power of a sum that is multiplied out. */
    private static final int MAX_POWER = 100;

    /** The most terms a product may have. */
    private static final int MAX_TERMS = 1000;

    private static final ExactComplex HALF = ExactComplex.real(ExactNumber.fraction(1, 2));

    /**
     * What sets a term xⁿ·e^((a + bi)x) apart from the others.
     * @param power the power n of the variable
     * @param rate the rate a of the exponential
     * @param frequency the frequency b of the wave, at least 0
     */
    record Key(int power, ExactNumber rate, ExactNumber frequency) {
    }

    ExponentialPolynomial {
        terms = Collections.unmodifiableMap(new LinkedHashMap<>(terms));
    }

    /** {@return the function an expression in one variable stands for, when it is of this kind} */
    static Optional<ExponentialPolynomial> of(final Expression expression) {
        return new Reader().fold(expression);
    }

    private static ExponentialPolynomial of(final int power, final ExactNumber rate, final ExactNumber frequency,
                                            final ExactComplex coefficient) {
        final Map<Key, ExactComplex> terms = new LinkedHashMap<>();
        addTo(terms, power, rate, frequency, coefficient);
        return new ExponentialPolynomial(terms);
    }

    static ExponentialPolynomial constant(final ExactNumber value) {
        return of(0, ExactNumber.ZERO, ExactNumber.ZERO, ExactComplex.real(value));
    }

    /** Adds the real part of c·xⁿ·e^((a + bi)x), for any b, to the terms. */
    static void addTo(final Map<Key, ExactComplex> terms, final int power, final ExactNumber rate,
                      final ExactNumber frequency, final ExactComplex coefficient) {
        // a number and its conjugate have the same real part
        final boolean isTurned = frequency.signum() < 0;
        final ExactComplex turned = isTurned ? conjugate(coefficient) : coefficient;
        final ExactComplex added = frequency.signum() == 0 ? ExactComplex.real(turned.re()) : turned;
        final Key key = new Key(power, rate, isTurned ? frequency.negate() : frequency);
        final ExactComplex sum = terms.getOrDefault(key, ExactComplex.ZERO).add(added);
        if (sum.isZero()) {
            terms.remove(key);
        } else {
            terms.put(key, sum);
        }
    }

    private static ExactComplex conjugate(final ExactComplex number) {
        return new ExactComplex(number.re(), number.im().negate());
    }

    /** {@return the value of a function that is a constant} */
    Optional<ExactNumber> constantValue() {
        if (this.terms.isEmpty()) {
            return Optional.of(ExactNumber.ZERO);
        }
        final ExactComplex value = this.terms.get(new Key(0, ExactNumber.ZERO, ExactNumber.ZERO));
        return Optional.ofNullable(value).filter(constant -> this.terms.size() == 1).map(ExactComplex::re);
    }

    /** {@return k for a function k·x with k other than 0} */
    private Optional<ExactNumber> slope() {
        final ExactComplex value = this.terms.get(new Key(1, ExactNumber.ZERO, ExactNumber.ZERO));
        return Optional.ofNullable(value).filter(slope -> this.terms.size() == 1).map(ExactComplex::re);
    }

    ExponentialPolynomial negate() {
        return times(constant(ExactNumber.of(-1)));
    }

    ExponentialPolynomial plus(final ExponentialPolynomial other) {
        final Map<Key, ExactComplex> sum = new LinkedHashMap<>(this.terms);
        other.terms.forEach((key, coefficient) -> addTo(sum, key.power(), key.rate(), key.frequency(), coefficient));
        return new ExponentialPolynomial(sum);
    }

    /**
     * {@return the product of this function and another}
     * @throws ArithmeticException when it holds two different square roots or too many terms
     */
    ExponentialPolynomial times(final ExponentialPolynomial other) {
        final Map<Key, ExactComplex> product = new LinkedHashMap<>();
        this.terms.forEach((a, first) -> other.terms.forEach((b, second) -> {
            // Re(z)·Re(w) = (Re(z·w) + Re(z·w̄))/2
            final ExactComplex half = first.multiply(HALF);
            final int power = a.power() + b.power();
            final ExactNumber rate = a.rate().add(b.rate());
            addTo(product, power, rate, a.frequency().add(b.frequency()), half.multiply(second));
            addTo(product, power, rate, a.frequency().subtract(b.frequency()), half.multiply(conjugate(second)));
            if (product.size() > MAX_TERMS) {
                throw new ArithmeticException("Too many terms");
            }
        }));
        return new ExponentialPolynomial(product);
    }

    /** {@return the derivative} */
    ExponentialPolynomial derivative() {
        final Map<Key, ExactComplex> derivative = new LinkedHashMap<>();
        this.terms.forEach((key, coefficient) -> {
            addTo(derivative, key.power(), key.rate(), key.frequency(),
                    coefficient.multiply(new ExactComplex(key.rate(), key.frequency())));
            if (key.power() > 0) {
                addTo(derivative, key.power() - 1, key.rate(), key.frequency(),
                        coefficient.multiply(ExactComplex.real(ExactNumber.of(key.power()))));
            }
        });
        return new ExponentialPolynomial(derivative);
    }

    /**
     * {@return the value at a point, kept exactly as a function whose value at 1 it is: x²·e^(3x) at 2 is
     * 4e⁶, held as 4·e^(6x)}
     * @param point the point
     */
    ExponentialPolynomial at(final ExactNumber point) {
        final Map<Key, ExactComplex> value = new LinkedHashMap<>();
        this.terms.forEach((key, coefficient) -> {
            ExactComplex scaled = coefficient;
            for (int i = 0; i < key.power(); i++) {
                scaled = scaled.multiply(ExactComplex.real(point));
            }
            addTo(value, 0, key.rate().multiply(point), key.frequency().multiply(point), scaled);
        });
        return new ExponentialPolynomial(value);
    }

    /** {@return the value at 1 as a decimal} */
    double valueAtOne() {
        double value = 0;
        for (final Map.Entry<Key, ExactComplex> term : this.terms.entrySet()) {
            final double frequency = term.getKey().frequency().doubleValue();
            value += Math.exp(term.getKey().rate().doubleValue()) * (term.getValue().re().doubleValue()
                    * Math.cos(frequency) - term.getValue().im().doubleValue() * Math.sin(frequency));
        }
        return value;
    }

    /** {@return 1 divided by this function, when it is a single c·e^(ax)} */
    private Optional<ExponentialPolynomial> reciprocal() {
        if (this.terms.size() != 1) {
            return Optional.empty();
        }
        final Map.Entry<Key, ExactComplex> term = this.terms.entrySet().iterator().next();
        final Key key = term.getKey();
        return key.power() > 0 || key.frequency().signum() > 0 ? Optional.empty()
                : Optional.of(of(0, key.rate().negate(), ExactNumber.ZERO, term.getValue().inverse()));
    }

    /** Works out the function an expression stands for. */
    private static final class Reader extends TreeFold<Optional<ExponentialPolynomial>> {

        @Override
        protected Optional<ExponentialPolynomial> leaf(final Expression node) {
            return node instanceof VariableReference
                    ? Optional.of(of(1, ExactNumber.ZERO, ExactNumber.ZERO, ExactComplex.ONE))
                    : ExactConstants.of(node).map(ExponentialPolynomial::constant);
        }

        @Override
        protected Optional<ExponentialPolynomial> negation(final Negation node,
                                                           final Optional<ExponentialPolynomial> operand) {
            return operand.map(ExponentialPolynomial::negate);
        }

        @Override
        protected Optional<ExponentialPolynomial> binary(final BinaryOperation node,
                                                         final Optional<ExponentialPolynomial> left,
                                                         final Optional<ExponentialPolynomial> right) {
            if (node.operator() == Operator.POWER && node.left() instanceof Constant constant
                    && constant.constant() == MathConstant.E) {
                return right.flatMap(Reader::exponential);
            }
            if (left.isEmpty() || right.isEmpty()) {
                return Optional.empty();
            }
            final ExponentialPolynomial a = left.get();
            final ExponentialPolynomial b = right.get();
            try {
                return switch (node.operator()) {
                    case ADD -> Optional.of(a.plus(b));
                    case SUBTRACT -> Optional.of(a.plus(b.negate()));
                    case MULTIPLY -> Optional.of(a.times(b));
                    case DIVIDE -> b.reciprocal().map(a::times);
                    case POWER -> power(a, b);
                };
            } catch (ArithmeticException e) {
                // two different square roots, or too many terms
                return Optional.empty();
            }
        }

        @Override
        protected Optional<ExponentialPolynomial> call(final FunctionCall node,
                                                       final Optional<ExponentialPolynomial> argument) {
            return argument.flatMap(inner -> switch (node.function()) {
                case EXP -> exponential(inner);
                case SIN -> inner.constantValue().isPresent() ? inner.constantValue().filter(value -> value.signum() == 0)
                        .map(ExponentialPolynomial::constant) : inner.slope()
                        .map(k -> of(0, ExactNumber.ZERO, k, new ExactComplex(ExactNumber.ZERO, ExactNumber.of(-1))));
                case COS -> inner.constantValue().isPresent() ? inner.constantValue().filter(value -> value.signum() == 0)
                        .map(value -> constant(ExactNumber.ONE)) : inner.slope()
                        .map(k -> of(0, ExactNumber.ZERO, k, ExactComplex.ONE));
                case SQRT -> inner.constantValue().filter(value -> value.signum() >= 0).flatMap(ExactNumber::sqrt)
                        .map(ExponentialPolynomial::constant);
                default -> Optional.empty();
            });
        }

        private static Optional<ExponentialPolynomial> exponential(final ExponentialPolynomial exponent) {
            return exponent.terms().isEmpty() ? Optional.of(constant(ExactNumber.ONE))
                    : exponent.slope().map(k -> of(0, k, ExactNumber.ZERO, ExactComplex.ONE));
        }

        private static Optional<ExponentialPolynomial> power(final ExponentialPolynomial base,
                                                             final ExponentialPolynomial exponent) {
            final Optional<ExactNumber> whole = exponent.constantValue()
                    .filter(value -> value.isInteger() && Math.abs(value.doubleValue()) <= MAX_POWER);
            if (whole.isEmpty()) {
                return Optional.empty();
            }
            ExponentialPolynomial result = constant(ExactNumber.ONE);
            for (int i = 0; i < Math.abs(whole.get().doubleValue()); i++) {
                result = result.times(base);
            }
            return whole.get().signum() < 0 ? result.reciprocal() : Optional.of(result);
        }
    }
}
