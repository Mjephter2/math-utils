package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;

/**
 * Folds a syntax tree into a polynomial in x and y of degree at most 2, held as its coefficients:
 * {@code c[i][j]} is the coefficient of x^i·y^j, with i + j at most 2.
 */
final class QuadraticBuilder extends TreeFold<double[][]> {

    private final String text;

    /**
     * A builder for the given text, used in error messages.
     * @param text the text the trees were read from
     */
    QuadraticBuilder(final String text) {
        this.text = text;
    }

    private static double[][] zero() {
        return new double[3][3];
    }

    private static double[][] constant(final double value) {
        final double[][] result = zero();
        result[0][0] = value;
        return result;
    }

    private static boolean isConstant(final double[][] polynomial) {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; i + j <= 2; j++) {
                if (i + j > 0 && polynomial[i][j] != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    protected double[][] leaf(final Expression node) {
        if (node instanceof NumberLiteral number) {
            return constant(number.value());
        }
        if (node instanceof Constant constant) {
            return constant(constant.constant().value());
        }
        final String name = ((VariableReference) node).variable().getName();
        final double[][] result = zero();
        if (name.equals("x")) {
            result[1][0] = 1;
        } else if (name.equals("y")) {
            result[0][1] = 1;
        } else {
            throw new ParseException("A conic's equation can only use the variables x and y, but found " + name,
                    this.text, node.start());
        }
        return result;
    }

    @Override
    protected double[][] negation(final Negation node, final double[][] operand) {
        return scale(operand, -1);
    }

    @Override
    protected double[][] binary(final BinaryOperation node, final double[][] left, final double[][] right) {
        return switch (node.operator()) {
            case ADD -> add(left, right, 1);
            case SUBTRACT -> add(left, right, -1);
            case MULTIPLY -> this.multiply(node, left, right);
            case DIVIDE -> this.divide(node, left, right);
            case POWER -> this.power(node, left, right);
        };
    }

    @Override
    protected double[][] call(final FunctionCall node, final double[][] argument) {
        throw new ParseException("A conic's equation can't use the function " + node.function().functionName(),
                this.text, node.start());
    }

    private static double[][] add(final double[][] left, final double[][] right, final double sign) {
        final double[][] result = zero();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; i + j <= 2; j++) {
                result[i][j] = left[i][j] + sign * right[i][j];
            }
        }
        return result;
    }

    private static double[][] scale(final double[][] polynomial, final double factor) {
        final double[][] result = zero();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; i + j <= 2; j++) {
                result[i][j] = polynomial[i][j] * factor;
            }
        }
        return result;
    }

    private double[][] multiply(final Expression node, final double[][] left, final double[][] right) {
        final double[][] result = zero();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; i + j <= 2; j++) {
                for (int k = 0; k < 3; k++) {
                    for (int l = 0; k + l <= 2; l++) {
                        final double product = left[i][j] * right[k][l];
                        if (product == 0) {
                            continue;
                        }
                        if (i + j + k + l > 2) {
                            throw this.tooHigh(node);
                        }
                        result[i + k][j + l] += product;
                    }
                }
            }
        }
        return result;
    }

    private double[][] divide(final BinaryOperation node, final double[][] left, final double[][] right) {
        if (!isConstant(right)) {
            throw new ParseException("A conic's equation can only divide by a number", this.text,
                    node.right().start());
        }
        if (right[0][0] == 0) {
            throw new ParseException("Division by zero", this.text, node.right().start());
        }
        return scale(left, 1 / right[0][0]);
    }

    private double[][] power(final BinaryOperation node, final double[][] base, final double[][] exponent) {
        final double value = exponent[0][0];
        if (!isConstant(exponent) || value != Math.rint(value) || value < 0) {
            throw new ParseException("A conic's equation can only raise to a whole number power 0, 1 or 2", this.text,
                    node.right().start());
        }
        if (isConstant(base)) {
            final double result = Math.pow(base[0][0], value);
            if (!Double.isFinite(result)) {
                throw new ParseException("The power is not a finite number", this.text, node.start());
            }
            return constant(result);
        }
        if (value > 2) {
            throw this.tooHigh(node);
        }
        double[][] result = constant(1);
        for (int i = 0; i < value; i++) {
            result = this.multiply(node, result, base);
        }
        return result;
    }

    private ParseException tooHigh(final Expression node) {
        return new ParseException("A conic's equation can't have terms of degree higher than 2, such as x^3 or x^2y",
                this.text, node.start());
    }
}
