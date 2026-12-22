package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;

/**
 * Writes the parts of curve equations as plain text.
 */
final class CurveText {

    private CurveText() {
    }

    /**
     * {@return a variable minus a shift, squared, such as "(x - 1)^2", "(y + 2)^2" or, for a shift
     * of 0, "x^2"}
     * @param variable the variable's name
     * @param shift the value subtracted from the variable
     */
    static String shiftedSquare(final String variable, final double shift) {
        return shift == 0 ? variable + "^2" : "(" + shifted(variable, shift) + ")^2";
    }

    /**
     * {@return a variable minus a shift, such as "x - 1", "y + 2" or, for a shift of 0, "x"}
     * @param variable the variable's name
     * @param shift the value subtracted from the variable
     */
    static String shifted(final String variable, final double shift) {
        if (shift == 0) {
            return variable;
        }
        final String sign = shift > 0 ? " - " : " + ";
        return variable + sign + Latex.plainNumber(Math.abs(shift));
    }

    /**
     * {@return the square of a length: its value, such as "9", when that has at most four decimal
     * places or is within rounding of a simple fraction, as the square of √7 is of 7, and otherwise
     * the length squared, such as "1.2345678901234567^2"}
     * @param length the length; positive and finite
     */
    static String square(final double length) {
        final double square = length * length;
        if (!Double.isFinite(square)) {
            return Latex.plainNumber(length) + "^2";
        }
        if (Latex.isShort(square)) {
            return Latex.plainNumber(square);
        }
        // The square of √7 comes out as 7.000000000000001; a fraction that close is what was meant.
        return ExactNumber.recognize(square).filter(ExactNumber::isRational).map(CurveText::fraction)
                .orElseGet(() -> Latex.plainNumber(length) + "^2");
    }

    /** {@return a fraction as a short decimal, such as 0.01, or else as a fraction, such as 1/3} */
    private static String fraction(final ExactNumber fraction) {
        final double value = fraction.doubleValue();
        return Latex.isShort(value) ? Latex.plainNumber(value) : fraction.toString();
    }
}
