package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

/**
 * Enum representing the type of inequality
 */
public enum InequalityType {

    /** {@code <} */
    LESS_THAN("<"),
    /** {@code <=} */
    LESS_THAN_OR_EQUAL_TO("<="),
    /** {@code >} */
    GREATER_THAN(">"),
    /** {@code >=} */
    GREATER_THAN_OR_EQUAL_TO(">="),
    /** {@code =} */
    EQUAL_TO("="),
    /** {@code !=} */
    NOT_EQUAL_TO("!=");

    private final String symbol;

    InequalityType(String symbol) {
        this.symbol = symbol;
    }

    /**
     * {@return the symbol}
     */
    public String getSymbol() {
        return symbol;
    }

    /**
     * The type written with the given symbol, such as {@code <=}.
     * @param symbol the symbol
     * @return the type with that symbol, or null when no type has it
     */
    public static InequalityType fromSymbol(String symbol) {
        for (InequalityType type : InequalityType.values()) {
            if (type.getSymbol().equals(symbol)) {
                return type;
            }
        }
        return null;
    }

    /**
     * {@return whether two numbers compare this way}
     * @param sign the sign of the first minus the second: -1, 0 or 1
     */
    boolean holds(final double sign) {
        return switch (this) {
            case LESS_THAN -> sign < 0;
            case LESS_THAN_OR_EQUAL_TO -> sign <= 0;
            case GREATER_THAN -> sign > 0;
            case GREATER_THAN_OR_EQUAL_TO -> sign >= 0;
            case NOT_EQUAL_TO -> sign != 0;
            case EQUAL_TO -> sign == 0;
        };
    }

    /** {@return the type that holds exactly when this one does not} */
    InequalityType negation() {
        return switch (this) {
            case LESS_THAN -> GREATER_THAN_OR_EQUAL_TO;
            case LESS_THAN_OR_EQUAL_TO -> GREATER_THAN;
            case GREATER_THAN -> LESS_THAN_OR_EQUAL_TO;
            case GREATER_THAN_OR_EQUAL_TO -> LESS_THAN;
            case EQUAL_TO -> NOT_EQUAL_TO;
            case NOT_EQUAL_TO -> EQUAL_TO;
        };
    }

    /**
     * The type that holds after multiplying both sides by a negative number: {@code <} becomes
     * {@code >}, {@code <=} becomes {@code >=} and the other way round. {@code =} becomes {@code !=}
     * and {@code !=} becomes {@code =}.
     * @param type the type to reverse
     * @return the reversed type
     */
    public static InequalityType reverse(InequalityType type) {
        switch (type) {
            case LESS_THAN:
                return GREATER_THAN;
            case LESS_THAN_OR_EQUAL_TO:
                return GREATER_THAN_OR_EQUAL_TO;
            case GREATER_THAN:
                return LESS_THAN;
            case GREATER_THAN_OR_EQUAL_TO:
                return LESS_THAN_OR_EQUAL_TO;
            case EQUAL_TO:
                return NOT_EQUAL_TO;
            default:
                return EQUAL_TO;
        }
    }
}
