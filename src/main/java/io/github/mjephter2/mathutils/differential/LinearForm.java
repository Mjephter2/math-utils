package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import io.github.mjephter2.mathutils.parser.Operator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

/**
 * A linear differential equation brought to one side: a_n(x)·y⁽ⁿ⁾ + … + a_1(x)·y' + a_0(x)·y + r(x) = 0.
 * The coefficients are keyed by the order of the derivative they multiply, 0 for the function itself,
 * and one that is 0 is left out.
 *
 * @param coefficients the coefficients a_0(x) to a_n(x) that are not 0, by order
 * @param rest the part r(x) without the unknown function; empty when it is 0
 */
record LinearForm(TreeMap<Integer, Expression> coefficients, Optional<Expression> rest) {

    /** The key, among the parts of an expression, of the part without the unknown function. */
    private static final int REST = -1;

    private static final Expression ONE = new NumberLiteral(1, 0, 1);

    /**
     * {@return the equation left = right in this form, or empty when it is not linear in the unknown
     * function and its derivatives, such as y' = y²}
     * @param orders the order of the derivative each variable name stands for
     */
    static Optional<LinearForm> of(final Expression left, final Expression right, final Map<String, Integer> orders) {
        final Reader reader = new Reader(orders);
        final Optional<Map<Integer, Expression>> difference = reader.fold(new BinaryOperation(Operator.SUBTRACT,
                left, right, 0, 1));
        return difference.map(parts -> {
            final TreeMap<Integer, Expression> coefficients = new TreeMap<>(parts);
            coefficients.values().removeIf(LinearForm::isZero);
            final Optional<Expression> rest = Optional.ofNullable(coefficients.remove(REST));
            return new LinearForm(coefficients, rest);
        });
    }

    /** {@return the coefficients a_0 to a_n as numbers, or empty when one is not a constant known exactly} */
    Optional<List<ExactNumber>> constants() {
        final List<ExactNumber> constants = new ArrayList<>();
        for (int order = 0; order <= this.coefficients.lastKey(); order++) {
            final Expression coefficient = this.coefficients.get(order);
            final Optional<ExactNumber> value = coefficient == null ? Optional.of(ExactNumber.ZERO)
                    : ExactConstants.of(coefficient);
            if (value.isEmpty()) {
                return Optional.empty();
            }
            constants.add(value.get());
        }
        return Optional.of(constants);
    }

    /** {@return -r(x), when it is made of powers, exponentials and waves} */
    Optional<ExponentialPolynomial> rightSide() {
        return this.rest.map(ExponentialPolynomial::of).orElse(Optional.of(ExponentialPolynomial.ZERO))
                .map(ExponentialPolynomial::negate);
    }

    private static boolean isZero(final Expression expression) {
        return ExactConstants.of(expression).filter(value -> value.signum() == 0).isPresent();
    }

    /** Splits an expression into its parts by order, when it is linear. */
    private static final class Reader extends TreeFold<Optional<Map<Integer, Expression>>> {

        private final Map<String, Integer> orders;

        Reader(final Map<String, Integer> orders) {
            this.orders = orders;
        }

        @Override
        protected Optional<Map<Integer, Expression>> leaf(final Expression node) {
            final Integer order = node instanceof VariableReference variable
                    ? this.orders.get(variable.variable().getName()) : null;
            return Optional.of(order == null ? Map.of(REST, node) : Map.of(order, ONE));
        }

        @Override
        protected Optional<Map<Integer, Expression>> negation(final Negation node,
                                                              final Optional<Map<Integer, Expression>> operand) {
            return operand.map(parts -> each(parts, Reader::negate));
        }

        @Override
        protected Optional<Map<Integer, Expression>> binary(final BinaryOperation node,
                                                            final Optional<Map<Integer, Expression>> left,
                                                            final Optional<Map<Integer, Expression>> right) {
            if (left.isEmpty() || right.isEmpty()) {
                return Optional.empty();
            }
            final Map<Integer, Expression> a = left.get();
            final Map<Integer, Expression> b = right.get();
            return switch (node.operator()) {
                case ADD -> Optional.of(sum(a, b));
                case SUBTRACT -> Optional.of(sum(a, each(b, Reader::negate)));
                case MULTIPLY -> isFree(a) ? Optional.of(each(b, part -> multiply(a.get(REST), part)))
                        : Optional.of(b).filter(Reader::isFree)
                        .map(factor -> each(a, part -> multiply(factor.get(REST), part)));
                case DIVIDE -> Optional.of(b).filter(Reader::isFree)
                        .map(divisor -> each(a, part -> join(Operator.DIVIDE, part, divisor.get(REST))));
                case POWER -> isFree(a) && isFree(b)
                        ? Optional.of(Map.of(REST, join(Operator.POWER, a.get(REST), b.get(REST)))) : Optional.empty();
            };
        }

        @Override
        protected Optional<Map<Integer, Expression>> call(final FunctionCall node,
                                                          final Optional<Map<Integer, Expression>> argument) {
            return argument.filter(Reader::isFree)
                    .map(parts -> Map.of(REST, new FunctionCall(node.function(), parts.get(REST), 0, 1)));
        }

        /** {@return whether the parts hold no unknown function} */
        private static boolean isFree(final Map<Integer, Expression> parts) {
            return parts.size() == 1 && parts.containsKey(REST);
        }

        private static Map<Integer, Expression> each(final Map<Integer, Expression> parts,
                                                     final UnaryOperator<Expression> change) {
            final Map<Integer, Expression> changed = new TreeMap<>();
            parts.forEach((order, part) -> changed.put(order, change.apply(part)));
            return changed;
        }

        private static Map<Integer, Expression> sum(final Map<Integer, Expression> a, final Map<Integer, Expression> b) {
            final Map<Integer, Expression> sum = new TreeMap<>(a);
            b.forEach((order, part) -> sum.merge(order, part, (one, other) -> join(Operator.ADD, one, other)));
            return sum;
        }

        private static Expression multiply(final Expression factor, final Expression part) {
            return part == ONE ? factor : join(Operator.MULTIPLY, factor, part);
        }

        private static Expression negate(final Expression part) {
            return new Negation(part, 0, 1);
        }

        private static Expression join(final Operator operator, final Expression left, final Expression right) {
            return new BinaryOperation(operator, left, right, 0, 1);
        }
    }
}
