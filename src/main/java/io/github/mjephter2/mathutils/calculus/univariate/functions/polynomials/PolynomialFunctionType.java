package io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials;

/**
 * Enum of different types of Polynomial functions
 */
public enum PolynomialFunctionType {

    LINEAR("Linear"),
    QUADRATIC("Quadratic"),
    CUBIC("Cubic"),
    HIGHER_DEGREES("Higher Degrees");

    private final String name;

    PolynomialFunctionType(String name) {
        this.name = name;
    }

    public static PolynomialFunctionType fromString(final String name) {
        for (final PolynomialFunctionType type: PolynomialFunctionType.values()) {
            if (type.getName().equalsIgnoreCase(name)) {
                return type;
            }
        }
        throw  new IllegalArgumentException("No such PolynomialFunction types found!");
    }

    public String getName() {
        return this.name;
    }
}
