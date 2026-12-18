package io.github.mjephter2.mathutils.internal;

import lombok.experimental.UtilityClass;

import java.util.Map;

/**
 * Utility class for converting digits to superscript characters
 */
@UtilityClass
public final class SuperscriptUtil {

    /**
     * Map of digits to superscript characters
     */
    private static final Map<Integer, SuperscriptEnum> digitToSuperscript = Map.of(
            0, SuperscriptEnum.ZERO,
            1, SuperscriptEnum.ONE,
            2, SuperscriptEnum.TWO,
            3, SuperscriptEnum.THREE,
            4, SuperscriptEnum.FOUR,
            5, SuperscriptEnum.FIVE,
            6, SuperscriptEnum.SIX,
            7, SuperscriptEnum.SEVEN,
            8, SuperscriptEnum.EIGHT,
            9, SuperscriptEnum.NINE
    );

    /**
     * Converts the given integer to a superscript string
     * @param number -> integer to convert
     * @return the superscript string
     */
    public static String convertToSuperscript(final int number) {
        final StringBuilder sb = new StringBuilder();
        final char[] digits = String.valueOf(number).toCharArray();
        for (final char digit : digits) {
            sb.append(digitToSuperscript.get(Character.getNumericValue(digit)).getSuperscript());
        }
        return sb.toString();
    }

    /**
     * Converts the given double to a superscript string
     * @param number -> double to convert
     * @return the superscript string
     */
    public static String convertToSuperscript(final Double number) {
        final StringBuilder sb = new StringBuilder();
        final char[] digits = String.valueOf(number).toCharArray();
        for (final char digit : digits) {
            sb.append(digitToSuperscript.getOrDefault(Character.getNumericValue(digit), SuperscriptEnum.DOT).getSuperscript());
        }
        return sb.toString();
    }
}
