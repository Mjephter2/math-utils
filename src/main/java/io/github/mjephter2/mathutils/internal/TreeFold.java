package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Computes a value for a syntax tree from the values of its nodes, operands first, without
 * recursion: long sums and products are deeper along one side than the call stack allows.
 * @param <T> the type of the values
 */
public abstract class TreeFold<T> {

    /** Makes a fold; the methods below say what it computes. */
    protected TreeFold() {
    }

    /** {@return a node whose operands have values waiting on the value stack} */
    private record Pending(Expression node) {
    }

    /**
     * {@return the value of the whole tree}
     * @param root the top node of the tree
     */
    public final T fold(final Expression root) {
        final Deque<Object> work = new ArrayDeque<>();
        final Deque<T> values = new ArrayDeque<>();
        work.push(root);
        while (!work.isEmpty()) {
            final Object item = work.pop();
            if (item instanceof Pending pending) {
                values.push(combine(pending.node(), values));
            } else if (item instanceof Negation negation) {
                work.push(new Pending(negation));
                work.push(negation.operand());
            } else if (item instanceof BinaryOperation operation) {
                work.push(new Pending(operation));
                work.push(operation.right());
                work.push(operation.left());
            } else if (item instanceof FunctionCall call) {
                work.push(new Pending(call));
                work.push(call.argument());
            } else {
                values.push(leaf((Expression) item));
            }
        }
        return values.pop();
    }

    private T combine(final Expression node, final Deque<T> values) {
        if (node instanceof Negation negation) {
            return negation(negation, values.pop());
        }
        if (node instanceof FunctionCall call) {
            return call(call, values.pop());
        }
        final T right = values.pop();
        final T left = values.pop();
        return binary((BinaryOperation) node, left, right);
    }

    /**
     * {@return the value of a number, constant or variable}
     * @param node the number, constant or variable
     */
    protected abstract T leaf(Expression node);

    /**
     * {@return the value of a negation, from its operand's}
     * @param node the negation
     * @param operand the value of its operand
     */
    protected abstract T negation(Negation node, T operand);

    /**
     * {@return the value of a binary operation, from its operands'}
     * @param node the operation
     * @param left the value of its left operand
     * @param right the value of its right operand
     */
    protected abstract T binary(BinaryOperation node, T left, T right);

    /**
     * {@return the value of a function call, from its argument's}
     * @param node the call
     * @param argument the value of its argument
     */
    protected abstract T call(FunctionCall node, T argument);
}
