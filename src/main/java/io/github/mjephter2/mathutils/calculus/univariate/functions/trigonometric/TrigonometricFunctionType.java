package io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric;

/**
 * Represents the type of trigonometric function
 */
public enum  TrigonometricFunctionType {

    COSINE("Cosine", "cos"),
    SINE("Sine", "sin"),
    TANGENT("Tangent", "tan"),
    SECANT("Secant", "sec"),
    COSECANT("Cosecant", "csc"),
    COTANGENT("Cotangent", "cot");

    private final String name;
    private final String shortName;

    TrigonometricFunctionType(final String name, final String shortName) {
        this.name = name;
        this.shortName = shortName;
    }

    public static TrigonometricFunctionType fromString(final String name) {
        for (final TrigonometricFunctionType type : TrigonometricFunctionType.values()) {
            if (type.getName().equalsIgnoreCase(name)) {
                return type;
            }
        }
        throw new IllegalArgumentException("No trigonometric function type with name " + name);
    }

    /** The usual abbreviation of the type's name, such as "sin" for {@link #SINE}. */
    public static String toShortName(final TrigonometricFunctionType type) {
        return type.getShortName();
    }

    public String getName() {
        return this.name;
    }

    public String getShortName() {
        return this.shortName;
    }
}
