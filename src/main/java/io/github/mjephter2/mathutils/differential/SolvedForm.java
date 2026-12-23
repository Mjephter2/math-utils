package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.FormulaSum.Atom;
import io.github.mjephter2.mathutils.differential.FormulaSum.Call;
import io.github.mjephter2.mathutils.differential.FormulaSum.Group;
import io.github.mjephter2.mathutils.differential.FormulaSum.Product;
import io.github.mjephter2.mathutils.differential.FormulaSum.Symbol;
import io.github.mjephter2.mathutils.parser.MathFunction;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * An equation G(y) = F(x) + C solved for y, with a constant that may stand for another number than the C in it.
 */
interface SolvedForm {

    /** {@return y for a constant, once for each sign when it is ± a root} */
    List<FormulaSum> values(FormulaSum constant);

    /** {@return the constant for which y is y₀ at x₀} */
    FormulaSum constant(FormulaSum x0, FormulaSum y0);

    /** {@return which of the {@link #values} takes the value y₀, or empty when both do} */
    default Optional<Integer> branch(final ExactNumber y0) {
        return Optional.of(0);
    }

    /** {@return the equation solved for y, or empty when none of the ways to do that fits} */
    static Optional<SolvedForm> of(final FormulaSum left, final FormulaSum right, final String variable,
                                   final String function) {
        final Optional<SolvedForm> logarithms = ofLogarithms(left, right, variable, function);
        if (logarithms.isPresent()) {
            return logarithms;
        }
        final Optional<SolvedForm> square = left.polynomial(function).filter(numbers -> numbers.size() == 3)
                .map(numbers -> new Root(new Line(ExactNumber.ONE, numbers.get(1).divide(numbers.get(2).add(numbers.get(2)))),
                        ExactNumber.of(2), right.times(ExactNumber.ONE.divide(numbers.get(2))), variable));
        return square.isPresent() || left.terms().size() > 1 ? square
                : ofProduct(left, right, variable, function);
    }

    /** {@return the solution of c·h(u) = F + C, where u = my + n and h is a power, e^u or arctan} */
    private static Optional<SolvedForm> ofProduct(final FormulaSum left, final FormulaSum right, final String variable,
                                                  final String function) {
        final Product product = left.terms().keySet().iterator().next();
        final FormulaSum sum = right.times(ExactNumber.ONE.divide(left.terms().get(product)));
        if (product.powers().isEmpty()) {
            return Line.of(product.exponent(), function).map(line -> new Inverse(line, MathFunction.LN, sum, variable));
        }
        final Map.Entry<Atom, ExactNumber> factor = product.powers().entrySet().iterator().next();
        if (product.powers().size() > 1 || !product.exponent().isZero()) {
            return Optional.empty();
        }
        if (factor.getKey() instanceof Call call) {
            return call.function() == MathFunction.ARCTAN && factor.getValue().equals(ExactNumber.ONE)
                    ? Line.of(call.argument(), function).map(line -> new Inverse(line, MathFunction.TAN, sum, variable))
                    : Optional.empty();
        }
        return Line.of(factor.getKey() instanceof Group group ? group.sum() : FormulaSum.atom(factor.getKey()), function)
                .map(line -> new Root(line, factor.getValue(), sum, variable));
    }

    /**
     * {@return the solution of k_1·ln|u_1| + k_2·ln|u_2| + … = F + C, which is u_1^k_1·u_2^k_2·… = C·e^F} Here C is any
     * number but 0, and 0 gives a solution with a constant value.
     */
    private static Optional<SolvedForm> ofLogarithms(final FormulaSum left, final FormulaSum right,
                                                     final String variable, final String function) {
        final ExactNumber scale = Factors.positiveScale(left);
        final Product powers = IntegratingFactorSolver.factor(left.times(ExactNumber.ONE.divide(scale)));
        if (!powers.exponent().isZero()) {
            return Optional.empty();
        }
        final Product exponential = IntegratingFactorSolver.factor(right.times(ExactNumber.ONE.divide(scale)));
        FormulaSum above = FormulaSum.ONE;
        FormulaSum below = FormulaSum.ONE;
        for (final Map.Entry<Atom, ExactNumber> factor : powers.powers().entrySet()) {
            final FormulaSum base = factor.getKey() instanceof Group group ? group.sum()
                    : FormulaSum.atom(factor.getKey());
            final double power = factor.getValue().doubleValue();
            if (Math.abs(power) != 1 && Math.abs(power) != 2) {
                return Optional.empty();
            }
            final FormulaSum part = Math.abs(power) == 2 ? base.times(base) : base;
            above = power > 0 ? above.times(part) : above;
            below = power < 0 ? below.times(part) : below;
        }
        // 1/v = C·E is v = C/E
        final boolean isReciprocal = above.equals(FormulaSum.ONE);
        final Product other = isReciprocal ? reciprocal(exponential) : exponential;
        final Optional<List<ExactNumber>> top = (isReciprocal ? below : above).polynomial(function);
        final Optional<List<ExactNumber>> bottom = (isReciprocal ? above : below).polynomial(function);
        return top.flatMap(u -> bottom.flatMap(v -> ofQuotient(u, v, other, variable)));
    }

    /** {@return the solution of u/v = C·E, where u and v are polynomials of degree 1 in y or in y²} */
    private static Optional<SolvedForm> ofQuotient(final List<ExactNumber> u, final List<ExactNumber> v,
                                                   final Product exponential, final String variable) {
        final int degree = Math.max(u.size(), v.size()) - 1;
        final boolean isEven = Stream.of(u, v).allMatch(numbers -> numbers.size() == 1
                || numbers.size() == 3 && numbers.get(1).signum() == 0);
        return degree == 1 || isEven
                ? Optional.of(new Quotient(line(u, degree), line(v, degree), exponential, degree == 2, variable))
                : Optional.empty();
    }

    /** {@return a polynomial that has only a constant term and one of the given degree} */
    private static Line line(final List<ExactNumber> polynomial, final int degree) {
        return new Line(polynomial.size() > degree ? polynomial.get(degree) : ExactNumber.ZERO, polynomial.get(0));
    }

    /** {@return 1 divided by a product} */
    static Product reciprocal(final Product product) {
        final Map<Atom, ExactNumber> powers = new LinkedHashMap<>();
        product.powers().forEach((atom, power) -> powers.put(atom, power.negate()));
        return new Product(powers, product.exponent().times(ExactNumber.of(-1)));
    }

    /** {@return a constant times a product, which is not multiplied out when the constant is a symbol} */
    private static FormulaSum multiple(final FormulaSum constant, final Product product) {
        final Optional<Symbol> symbol = constant.terms().keySet().stream().flatMap(part -> part.powers().keySet().stream())
                .filter(atom -> atom instanceof Symbol && constant.equals(FormulaSum.atom(atom))).map(Symbol.class::cast)
                .findFirst();
        return symbol.isPresent() ? FormulaSum.term(new Product(Map.of(symbol.get(), ExactNumber.ONE), FormulaSum.ZERO)
                .and(product), ExactNumber.ONE) : FormulaSum.term(product, ExactNumber.ONE).times(constant);
    }

    /** {@return a sum to a power, as it is, without multiplying out or taking numbers from under a root} */
    private static FormulaSum raised(final FormulaSum sum, final ExactNumber power) {
        if (sum.terms().size() == 1) {
            try {
                return sum.power(power);
            } catch (UnsupportedOperationException e) {
                // such as the square root of x², whose sign is not known
                return group(sum, power);
            }
        }
        return group(sum, power);
    }

    private static FormulaSum group(final FormulaSum sum, final ExactNumber power) {
        return FormulaSum.term(new Product(Map.of(new Group(sum), power), FormulaSum.ZERO), ExactNumber.ONE);
    }

    /** {@return a formula plus a constant, which comes first when the formula starts with a minus sign} */
    private static FormulaSum sum(final FormulaSum formula, final FormulaSum constant) {
        return formula.terms().values().iterator().next().signum() < 0 ? constant.plus(formula)
                : formula.plus(constant);
    }

    /** u = my + n. */
    record Line(ExactNumber slope, ExactNumber start) {

        static Optional<Line> of(final FormulaSum formula, final String function) {
            return formula.polynomial(function).filter(numbers -> numbers.size() == 2)
                    .map(numbers -> new Line(numbers.get(1), numbers.get(0)));
        }

        FormulaSum at(final FormulaSum y) {
            return y.times(this.slope).plus(FormulaSum.number(this.start));
        }

        /** {@return y for a value of u} */
        FormulaSum solve(final FormulaSum u) {
            return u.minus(FormulaSum.number(this.start)).times(ExactNumber.ONE.divide(this.slope));
        }
    }

    /** u^p = F + C, so u = (F + C)^(1/p), with either sign for an even p. */
    record Root(Line line, ExactNumber power, FormulaSum sum, String variable) implements SolvedForm {

        @Override
        public List<FormulaSum> values(final FormulaSum constant) {
            final FormulaSum u = raised(SolvedForm.sum(this.sum, constant), ExactNumber.ONE.divide(this.power));
            return isEven() ? List.of(this.line.solve(u), this.line.solve(u.times(ExactNumber.of(-1))))
                    : List.of(this.line.solve(u));
        }

        private boolean isEven() {
            return this.power.multiply(ExactNumber.fraction(1, 2)).isInteger();
        }

        @Override
        public FormulaSum constant(final FormulaSum x0, final FormulaSum y0) {
            return this.line.at(y0).power(this.power).minus(this.sum.at(this.variable, x0));
        }

        @Override
        public Optional<Integer> branch(final ExactNumber y0) {
            final int sign = this.line.at(FormulaSum.number(y0)).value().orElseThrow().signum();
            return isEven() && sign == 0 ? Optional.empty() : Optional.of(isEven() && sign < 0 ? 1 : 0);
        }
    }

    /** e^u = F + C or arctan(u) = F + C, so u is ln(F + C) or tan(F + C). */
    record Inverse(Line line, MathFunction function, FormulaSum sum, String variable) implements SolvedForm {

        @Override
        public List<FormulaSum> values(final FormulaSum constant) {
            return List.of(this.line.solve(SolvedForm.sum(this.sum, constant).call(this.function)));
        }

        @Override
        public FormulaSum constant(final FormulaSum x0, final FormulaSum y0) {
            final FormulaSum u = this.line.at(y0);
            return (this.function == MathFunction.LN ? u.exponential() : u.call(MathFunction.ARCTAN))
                    .minus(this.sum.at(this.variable, x0));
        }
    }

    /**
     * u/v = K·E for u = az + b and v = cz + d, where z is y or y², so z = (d·K·E - b)/(a - c·K·E). When b is 0 and c is
     * not, this is written as M/(1 + C/E) with M = -d/c and C = -a/(cK), the usual form for logistic growth, or as
     * -M/(C/E - 1) with C = a/(cK) when M is below 0.
     */
    record Quotient(Line above, Line below, Product exponential, boolean isSquare, String variable)
            implements SolvedForm {

        private boolean isLogistic() {
            return this.above.start().signum() == 0 && this.below.slope().signum() != 0;
        }

        /** {@return M} */
        private ExactNumber limit() {
            return this.below.start().divide(this.below.slope()).negate();
        }

        @Override
        public List<FormulaSum> values(final FormulaSum constant) {
            final FormulaSum z = value(constant);
            if (!this.isSquare) {
                return List.of(z);
            }
            final FormulaSum root = raised(z, ExactNumber.fraction(1, 2));
            return List.of(root, root.times(ExactNumber.of(-1)));
        }

        private FormulaSum value(final FormulaSum constant) {
            if (this.below.slope().signum() == 0) {
                return this.above.solve(multiple(constant, this.exponential));
            }
            if (isLogistic()) {
                final FormulaSum part = multiple(constant, reciprocal(this.exponential));
                return limit().signum() < 0
                        ? raised(part.minus(FormulaSum.ONE), ExactNumber.of(-1)).times(limit().negate())
                        : raised(FormulaSum.ONE.plus(part), ExactNumber.of(-1)).times(limit());
            }
            final FormulaSum product = multiple(constant, this.exponential);
            final FormulaSum top = FormulaSum.number(this.above.start().negate()).plus(product.times(this.below.start()));
            final FormulaSum bottom = FormulaSum.number(this.above.slope()).minus(product.times(this.below.slope()));
            if (top.terms().size() < 2) {
                return raised(bottom, ExactNumber.of(-1)).times(top);
            }
            return FormulaSum.term(new Product(Map.of(new Group(top), ExactNumber.ONE, new Group(bottom),
                    ExactNumber.of(-1)), FormulaSum.ZERO), ExactNumber.ONE);
        }

        @Override
        public FormulaSum constant(final FormulaSum x0, final FormulaSum y0) {
            final FormulaSum z = this.isSquare ? y0.times(y0) : y0;
            final FormulaSum k = this.above.at(z).times(this.below.at(z).inverse())
                    .times(FormulaSum.term(this.exponential, ExactNumber.ONE).at(this.variable, x0).inverse());
            if (!isLogistic()) {
                return k;
            }
            final ExactNumber ratio = this.above.slope().divide(this.below.slope());
            return k.inverse().times(limit().signum() < 0 ? ratio : ratio.negate());
        }

        @Override
        public Optional<Integer> branch(final ExactNumber y0) {
            return this.isSquare && y0.signum() == 0 ? Optional.empty()
                    : Optional.of(this.isSquare && y0.signum() < 0 ? 1 : 0);
        }
    }
}
