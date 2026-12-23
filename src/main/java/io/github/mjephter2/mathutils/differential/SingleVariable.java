package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import io.github.mjephter2.mathutils.parser.ParseException;

import java.util.Optional;

/** Finds the name of the one variable in an expression, and none for an expression without variables. */
final class SingleVariable extends TreeFold<Optional<String>> {

    private final String text;
    private Optional<String> name = Optional.empty();

    private SingleVariable(final String text) {
        this.text = text;
    }

    /**
     * {@return the name of the variable}
     * @param expression the expression
     * @param text the text it was read from
     * @throws ParseException when it has a second variable
     */
    static Optional<String> of(final Expression expression, final String text) {
        return new SingleVariable(text).fold(expression);
    }

    @Override
    protected Optional<String> leaf(final Expression node) {
        if (node instanceof VariableReference reference) {
            final String found = reference.variable().getName();
            if (this.name.filter(known -> !known.equals(found)).isPresent()) {
                throw new ParseException("Expected one variable, but found " + this.name.get() + " and " + found,
                        this.text, node.start());
            }
            this.name = Optional.of(found);
        }
        return this.name;
    }

    @Override
    protected Optional<String> negation(final Negation node, final Optional<String> operand) {
        return this.name;
    }

    @Override
    protected Optional<String> binary(final BinaryOperation node, final Optional<String> left,
                                      final Optional<String> right) {
        return this.name;
    }

    @Override
    protected Optional<String> call(final FunctionCall node, final Optional<String> argument) {
        return this.name;
    }
}
