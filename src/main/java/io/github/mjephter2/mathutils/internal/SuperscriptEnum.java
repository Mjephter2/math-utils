package io.github.mjephter2.mathutils.internal;

/**
 * Enum for digit superscript characters
 */
public enum SuperscriptEnum {
    ZERO("⁰"),
    ONE("¹"),
    TWO("²"),
    THREE("³"),
    FOUR("⁴"),
    FIVE("⁵"),
    SIX("⁶"),
    SEVEN("⁷"),
    EIGHT("⁸"),
    NINE("⁹"),
    DOT("˙");

    private final String superscript;

    SuperscriptEnum(final String superscript) {
        this.superscript = superscript;
    }

    public String getSuperscript() {
        return this.superscript;
    }
}
