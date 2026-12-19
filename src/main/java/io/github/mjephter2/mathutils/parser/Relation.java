package io.github.mjephter2.mathutils.parser;

import java.util.Objects;

/**
 * Two expressions compared by a sign, such as the equation x^2 = 4 or the inequality
 * 2x + 1 &lt; 5, read by {@link ExpressionParser#parseRelation}.
 * @param left - the left side
 * @param operator - the sign between the sides
 * @param operatorIndex - where the sign is in the text, counting from 0
 * @param right - the right side
 */
public record Relation(Expression left, RelationOperator operator, int operatorIndex, Expression right) {

    /**
     * Checks the values given.
     * @param left the left side
     * @param operator the sign between the sides
     * @param operatorIndex where the sign is in the text, counting from 0
     * @param right the right side
     * @throws NullPointerException when a side or the operator is null
     * @throws IllegalArgumentException when the sign is not between the sides
     */
    public Relation {
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(right, "right");
        if (operatorIndex < left.end() || right.start() < operatorIndex + operator.symbol().length()) {
            throw new IllegalArgumentException("The sign at index " + operatorIndex
                    + " must be between the sides, which end at " + left.end() + " and start at " + right.start());
        }
    }
}
