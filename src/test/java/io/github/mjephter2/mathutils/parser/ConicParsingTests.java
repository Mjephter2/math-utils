package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Circle;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ConicEquation;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ConicKind;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Ellipse;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Hyperbola;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Parabola;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ConicParsingTests {

    // Every term is read into its coefficient, with the right side brought over to the left.
    @Test
    public void generalForm() {
        assertEquals(new ConicEquation(1, 0, 1, -4, 6, -3), Functions.parseConic("x^2 + y^2 - 4x + 6y = 3"));
        assertEquals(new ConicEquation(2, -3, 4, 5, -6, 7), Functions.parseConic("2x^2 - 3xy + 4y^2 + 5x - 6y + 7 = 0"));
    }

    // Terms may sit on either side, in any order, and repeat.
    @Test
    public void bothSides() {
        assertEquals(new ConicEquation(-1, 0, 0, 0, 1, 0), Functions.parseConic("y = x^2"));
        assertEquals(new ConicEquation(1, 0, 1, 0, 0, -25), Functions.parseConic("x^2 = 25 - y^2"));
        assertEquals(new ConicEquation(3, 0, 0, 0, 0, 0), Functions.parseConic("x^2 + 2x^2 = 0"));
        assertEquals(new ConicEquation(0, 0, 1, -1, 0, 0), Functions.parseConic("y^2 = x"));
    }

    // Squares of sums are expanded, as in the standard forms of the curves.
    @Test
    public void standardForms() {
        assertEquals(new Circle(new Point2D(1, -2), 3),
                Functions.parseConic("(x - 1)^2 + (y + 2)^2 = 9").shape().orElseThrow());
        assertEquals(new Ellipse(new Point2D(1, -2), 3, 2),
                Functions.parseConic("(x - 1)^2/9 + (y + 2)^2/4 = 1").shape().orElseThrow());
        assertEquals(Parabola.vertical(new Point2D(1, -2), 2),
                Functions.parseConic("(x - 1)^2 = 8(y + 2)").shape().orElseThrow());
        assertEquals(new Hyperbola(new Point2D(1, -2), 3, 4),
                Functions.parseConic("(x - 1)^2/9 - (y + 2)^2/16 = 1").shape().orElseThrow());
    }

    // Products, powers 0 to 2, division by numbers and the constants pi and e are folded in.
    @Test
    public void arithmetic() {
        assertEquals(new ConicEquation(1, 2, 1, 0, 0, -1), Functions.parseConic("(x + y)(x + y) = 1"));
        assertEquals(new ConicEquation(0, 1, 0, 0, 0, -1), Functions.parseConic("x*y = 1"));
        assertEquals(new ConicEquation(1, 0, 0, 1, 0, -1), Functions.parseConic("x^2 + x^1 = y^0"));
        assertEquals(new ConicEquation(0.5, 0, 0, 0, -1, 0), Functions.parseConic("x^2/(4/2) = y"));
        assertEquals(new ConicEquation(Math.PI, 0, 1, 0, 0, -Math.E), Functions.parseConic("pi x^2 + y^2 = e"));
        assertEquals(new ConicEquation(1, 0, 1, 0, 0, -16), Functions.parseConic("x^2 + y^2 = 2^4"));
        assertEquals(new ConicEquation(-1, 0, 0, 0, -1, 0), Functions.parseConic("-x^2 = y"));
    }

    // The kind of the conic follows from the text.
    @ParameterizedTest
    @CsvSource({
            "'x^2 + y^2 = 4', CIRCLE",
            "'x^2 + 4y^2 = 4', ELLIPSE",
            "'y = x^2 - 3x', PARABOLA",
            "'xy = 1', HYPERBOLA",
            "'x^2 + y^2 = 0', POINT",
            "'x^2 = y^2', INTERSECTING_LINES",
            "'(x - y)^2 = 0', LINE",
            "'x^2 = 1', PARALLEL_LINES",
            "'x^2 + y^2 = -1', EMPTY"
    })
    public void kinds(final String text, final ConicKind kind) {
        assertEquals(kind, Functions.parseConic(text).kind());
    }

    // Inequalities are rejected, pointing at the relation.
    @Test
    public void inequality_rejected() {
        final ParseException error = assertThrows(ParseException.class, () -> Functions.parseConic("x^2 + y^2 < 4"));
        assertEquals(10, error.getIndex());
    }

    // Variables other than x and y are rejected, pointing at the variable.
    @Test
    public void otherVariable_rejected() {
        final ParseException error = assertThrows(ParseException.class, () -> Functions.parseConic("x^2 + z^2 = 4"));
        assertEquals(6, error.getIndex());
    }

    // Functions are rejected, even of a number.
    @ParameterizedTest
    @ValueSource(strings = {"sin(x) + y^2 = 1", "x^2 + y^2 = sqrt(2)"})
    public void function_rejected(final String text) {
        assertThrows(ParseException.class, () -> Functions.parseConic(text));
    }

    // Terms of degree 3 or more are rejected, however they are made.
    @ParameterizedTest
    @ValueSource(strings = {"x^3 + y^2 = 1", "x^2 y = 1", "(x + 1)(x + 2)(x + 3) = y", "(x^2)^2 = y", "x(xy) = 1"})
    public void degreeTooHigh_rejected(final String text) {
        assertThrows(ParseException.class, () -> Functions.parseConic(text));
    }

    // A power of x that is negative, a fraction or holds a variable is rejected.
    @ParameterizedTest
    @ValueSource(strings = {"x^(-1) = y^2", "x^0.5 = y^2", "x^y = 1", "y^2 = x^(1/2)"})
    public void badPower_rejected(final String text) {
        assertThrows(ParseException.class, () -> Functions.parseConic(text));
    }

    // Dividing by an expression with a variable, or by zero, is rejected.
    @ParameterizedTest
    @ValueSource(strings = {"x^2/y = 1", "x^2/0 = y", "x^2/(1 - 1) = y"})
    public void badDivision_rejected(final String text) {
        assertThrows(ParseException.class, () -> Functions.parseConic(text));
    }

    // A number raised to a huge power, or a sum that overflows, is rejected.
    @ParameterizedTest
    @ValueSource(strings = {"x^2 = 10^400", "x^2 = 10^308 * 10", "10^200 x^2 = 10^200 * 10^200 * y"})
    public void overflow_rejected(final String text) {
        assertThrows(ParseException.class, () -> Functions.parseConic(text));
    }

    // Equations whose square terms cancel are not conics.
    @ParameterizedTest
    @ValueSource(strings = {"x + y = 1", "x^2 + y = x^2", "3 = 4"})
    public void noSquareTerm_rejected(final String text) {
        assertThrows(ParseException.class, () -> Functions.parseConic(text));
    }

    // Text that is not an equation is rejected.
    @ParameterizedTest
    @ValueSource(strings = {"x^2 + y^2", "x^2 + = 4", ""})
    public void notAnEquation_rejected(final String text) {
        assertThrows(ParseException.class, () -> Functions.parseConic(text));
    }

    // Null text is rejected.
    @Test
    public void null_rejected() {
        assertThrows(NullPointerException.class, () -> Functions.parseConic(null));
    }
}
