package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.PartialFractions.Factor;
import io.github.mjephter2.mathutils.differential.RationalReader.Fraction;
import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import io.github.mjephter2.mathutils.parser.MathFunction;

import java.util.List;

/** Reads an expression in one variable as one polynomial divided by another, without common factors. */
final class RationalReader extends TreeFold<Fraction> {

    /** The highest degree above or below the line. */
    static final int MAX_DEGREE = 40;

    /**
     * A fraction of two polynomials.
     * @param top what is above the line
     * @param bottom what is below it, with 1 as the coefficient of its highest power
     */
    record Fraction(ExactPolynomial top, ExactPolynomial bottom) {

        /** {@return the fraction in lowest terms} */
        static Fraction reduced(final ExactPolynomial top, final ExactPolynomial bottom) {
            if (bottom.isZero()) {
                throw new ArithmeticException("Division by 0");
            }
            final ExactPolynomial common = top.commonFactor(bottom);
            final ExactNumber scale = ExactNumber.ONE.divide(bottom.leading());
            return new Fraction(top.divide(common).quotient().times(scale), bottom.divide(common).quotient().times(scale));
        }

        /** {@return a partial fraction} */
        static Fraction of(final RationalTerm term) {
            return reduced(new ExactPolynomial(term.numerator()),
                    new Factor(term.center(), term.distance(), term.power()).base().power(term.power()));
        }

        /** {@return this fraction divided by a polynomial other than 0} */
        Fraction over(final ExactPolynomial divisor) {
            return reduced(this.top, this.bottom.times(divisor));
        }

        Fraction plus(final Fraction other) {
            return reduced(this.top.times(other.bottom).plus(other.top.times(this.bottom)), this.bottom.times(other.bottom));
        }

        Fraction times(final Fraction other) {
            return reduced(this.top.times(other.top), this.bottom.times(other.bottom));
        }

        private Fraction inverse() {
            return reduced(this.bottom, this.top);
        }
    }

    private static final Fraction MINUS_ONE = constant(ExactNumber.of(-1));

    private RationalReader() {
    }

    /**
     * {@return the fraction}
     * @throws ArithmeticException when it divides by 0, or is not a fraction of polynomials with fractions or one
     * square root as numbers, or has a degree above {@value #MAX_DEGREE}
     */
    static Fraction read(final Expression expression) {
        return new RationalReader().fold(expression);
    }

    private static Fraction constant(final ExactNumber value) {
        return new Fraction(ExactPolynomial.constant(value), ExactPolynomial.ONE);
    }

    private static ArithmeticException unsupported() {
        return new ArithmeticException("Not a fraction of polynomials");
    }

    @Override
    protected Fraction leaf(final Expression node) {
        return node instanceof VariableReference
                ? new Fraction(new ExactPolynomial(List.of(ExactNumber.ZERO, ExactNumber.ONE)), ExactPolynomial.ONE)
                : constant(ExactConstants.of(node).orElseThrow(RationalReader::unsupported));
    }

    @Override
    protected Fraction negation(final Negation node, final Fraction operand) {
        return operand.times(MINUS_ONE);
    }

    @Override
    protected Fraction binary(final BinaryOperation node, final Fraction left, final Fraction right) {
        final Fraction result = switch (node.operator()) {
            case ADD -> left.plus(right);
            case SUBTRACT -> left.plus(right.times(MINUS_ONE));
            case MULTIPLY -> left.times(right);
            case DIVIDE -> left.times(right.inverse());
            case POWER -> power(left, right);
        };
        if (Math.max(result.top().degree(), result.bottom().degree()) > MAX_DEGREE) {
            throw new ArithmeticException("A degree above " + MAX_DEGREE);
        }
        return result;
    }

    private static Fraction power(final Fraction base, final Fraction exponent) {
        final ExactNumber value = value(exponent);
        final double size = Math.abs(value.doubleValue());
        if (!value.isInteger() || size * Math.max(1, Math.max(base.top().degree(), base.bottom().degree())) > MAX_DEGREE) {
            throw unsupported();
        }
        final Fraction factor = value.signum() < 0 ? base.inverse() : base;
        return new Fraction(factor.top().power((int) size), factor.bottom().power((int) size));
    }

    /** {@return the number that a fraction without the variable stands for} */
    private static ExactNumber value(final Fraction fraction) {
        if (fraction.top().degree() > 0 || fraction.bottom().degree() > 0) {
            throw unsupported();
        }
        return fraction.top().coefficient(0);
    }

    @Override
    protected Fraction call(final FunctionCall node, final Fraction argument) {
        final ExactNumber value = value(argument);
        if (node.function() != MathFunction.SQRT || value.signum() < 0) {
            throw unsupported();
        }
        return constant(value.sqrt().orElseThrow(RationalReader::unsupported));
    }
}
