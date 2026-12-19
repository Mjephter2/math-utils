package io.github.mjephter2.mathutils.parser;

import java.util.Optional;

/**
 * The sign between the two sides of an equation or inequality, such as the = in x + 1 = 3.
 */
public enum RelationOperator {

    /** a = b */
    EQUAL_TO("="),
    /** a &lt; b */
    LESS_THAN("<"),
    /** a &lt;= b */
    LESS_THAN_OR_EQUAL_TO("<="),
    /** a &gt; b */
    GREATER_THAN(">"),
    /** a &gt;= b */
    GREATER_THAN_OR_EQUAL_TO(">=");

    private final String symbol;

    RelationOperator(final String symbol) {
        this.symbol = symbol;
    }

    /**
     * {@return the sign as it is written, such as "&lt;="}
     */
    public String symbol() {
        return symbol;
    }

    /**
     * {@return the operator written with the given sign, such as {@link #LESS_THAN} for "&lt;"}
     * @param symbol the symbol, such as <code>&lt;=</code>
     */
    public static Optional<RelationOperator> fromSymbol(final String symbol) {
        for (final RelationOperator operator : values()) {
            if (operator.symbol.equals(symbol)) {
                return Optional.of(operator);
            }
        }
        return Optional.empty();
    }
}
