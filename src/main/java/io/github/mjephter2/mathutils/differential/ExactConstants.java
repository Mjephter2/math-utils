package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.MathFunction;

import java.util.Optional;

/**
 * Works out the exact value of an expression with no variables, such as 3/2 or 2·sqrt(3). The value is
 * empty for an expression with a variable, π or e in it, or one that an {@link ExactNumber} cannot hold.
 */
final class ExactConstants extends TreeFold<Optional<ExactNumber>> {

    /** The largest whole power that is worked out. */
    private static final int MAX_POWER = 100;

    private ExactConstants() {
    }

    /** {@return the exact value of the expression, when it is a constant that can be held exactly} */
    static Optional<ExactNumber> of(final Expression expression) {
        return new ExactConstants().fold(expression);
    }

    @Override
    protected Optional<ExactNumber> leaf(final Expression node) {
        return node instanceof NumberLiteral number ? Optional.of(ExactNumber.of(number.value())) : Optional.empty();
    }

    @Override
    protected Optional<ExactNumber> negation(final Negation node, final Optional<ExactNumber> operand) {
        return operand.map(ExactNumber::negate);
    }

    @Override
    protected Optional<ExactNumber> binary(final BinaryOperation node, final Optional<ExactNumber> left,
                                           final Optional<ExactNumber> right) {
        if (left.isEmpty() || right.isEmpty()) {
            return Optional.empty();
        }
        final ExactNumber a = left.get();
        final ExactNumber b = right.get();
        try {
            return switch (node.operator()) {
                case ADD -> Optional.of(a.add(b));
                case SUBTRACT -> Optional.of(a.subtract(b));
                case MULTIPLY -> Optional.of(a.multiply(b));
                case DIVIDE -> Optional.of(a.divide(b));
                case POWER -> power(a, b);
            };
        } catch (ArithmeticException e) {
            // a division by 0, or two different square roots such as √2 + √3
            return Optional.empty();
        }
    }

    @Override
    protected Optional<ExactNumber> call(final FunctionCall node, final Optional<ExactNumber> argument) {
        return node.function() == MathFunction.SQRT
                ? argument.filter(value -> value.signum() >= 0).flatMap(ExactNumber::sqrt) : Optional.empty();
    }

    private static Optional<ExactNumber> power(final ExactNumber base, final ExactNumber exponent) {
        final double size = Math.abs(exponent.doubleValue());
        if (!exponent.isInteger() || size > MAX_POWER) {
            return Optional.empty();
        }
        ExactNumber result = ExactNumber.ONE;
        for (int i = 0; i < size; i++) {
            result = result.multiply(base);
        }
        return Optional.of(exponent.signum() < 0 ? ExactNumber.ONE.divide(result) : result);
    }
}
