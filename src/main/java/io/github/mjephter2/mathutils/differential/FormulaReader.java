package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import io.github.mjephter2.mathutils.parser.MathConstant;
import io.github.mjephter2.mathutils.parser.MathFunction;

/** Reads an expression as a {@link FormulaSum}. */
final class FormulaReader extends TreeFold<FormulaSum> {

    private static final FormulaSum MINUS_ONE = FormulaSum.number(ExactNumber.of(-1));

    private FormulaReader() {
    }

    /**
     * {@return the expression as a sum of products}
     * @throws UnsupportedOperationException when it has no such form, as 2^x and log(x) have none
     * @throws ArithmeticException when it divides by 0 or holds a number that has no exact form
     */
    static FormulaSum read(final Expression expression) {
        return new FormulaReader().fold(expression);
    }

    @Override
    protected FormulaSum leaf(final Expression node) {
        if (node instanceof NumberLiteral number) {
            return FormulaSum.number(ExactNumber.of(number.value()));
        }
        if (node instanceof Constant constant) {
            return constant.constant() == MathConstant.E ? FormulaSum.ONE.exponential()
                    : FormulaSum.symbol(constant.constant().constantName());
        }
        return FormulaSum.symbol(((VariableReference) node).variable().getName());
    }

    @Override
    protected FormulaSum negation(final Negation node, final FormulaSum operand) {
        return operand.times(MINUS_ONE);
    }

    @Override
    protected FormulaSum binary(final BinaryOperation node, final FormulaSum left, final FormulaSum right) {
        return switch (node.operator()) {
            case ADD -> left.plus(right);
            case SUBTRACT -> left.minus(right);
            case MULTIPLY -> left.times(right);
            case DIVIDE -> left.times(right.inverse());
            case POWER -> power(left, right);
        };
    }

    private static FormulaSum power(final FormulaSum base, final FormulaSum exponent) {
        final boolean isPowerOfE = base.single().filter(term -> term.getKey().powers().isEmpty()
                && !term.getKey().exponent().isZero() && term.getValue().equals(ExactNumber.ONE)).isPresent();
        if (isPowerOfE) {
            return base.single().orElseThrow().getKey().exponent().times(exponent).exponential();
        }
        return base.power(exponent.value().orElseThrow(() -> new UnsupportedOperationException(
                "Only e can have a power that is not a number")));
    }

    @Override
    protected FormulaSum call(final FunctionCall node, final FormulaSum argument) {
        return switch (node.function()) {
            case SIN, COS, LN, ARCTAN, ABS -> argument.call(node.function());
            case TAN -> argument.call(MathFunction.SIN).times(argument.call(MathFunction.COS).inverse());
            case COT -> argument.call(MathFunction.COS).times(argument.call(MathFunction.SIN).inverse());
            case SEC -> argument.call(MathFunction.COS).inverse();
            case CSC -> argument.call(MathFunction.SIN).inverse();
            case EXP -> argument.exponential();
            case SQRT -> argument.power(ExactNumber.fraction(1, 2));
            case FLOOR, CEIL -> throw new UnsupportedOperationException("Step functions are not supported");
            case LOG -> throw new UnsupportedOperationException("The logarithm to base 10 is not supported");
        };
    }
}
