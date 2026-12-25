package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Formulas as exact sums of products: how they are read, written, compared and worked with. */
class FormulaSumTests {

    private static FormulaSum read(final String text) {
        return FormulaReader.read(ExpressionParser.parse(text));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        // numbers, powers and the order of factors
        "0                    | 0",
        "x - x                | 0",
        "x + x                | 2*x",
        "0.5x                 | x/2",
        "-x/2 + 1             | -(x/2) + 1",
        "-2x                  | -2*x",
        "3x/(6x^2)            | 1/(2*x)",
        "sqrt(5)*x/2          | sqrt(5)*x/2",
        "-sqrt(5)*x           | -sqrt(5)*x",
        "(1 + sqrt(5))x/2     | (1 + sqrt(5))*x/2",
        "(1 - sqrt(5))x       | (1 - sqrt(5))*x",
        "x/(2pi)              | x/(2*pi)",
        "ln(x)*x              | x*ln(x)",
        "x^2*x^(-3)           | 1/x",
        // sums are multiplied out, and denominators split into factors
        "(x + 1)^2            | x^2 + 2*x + 1",
        "(x + 1)(x - 1)       | x^2 - 1",
        "1/(x^2 - 1)          | 1/((x - 1)*(x + 1))",
        "1/(2x + 2)           | 1/(2*(x + 1))",
        "1/(1 - x)            | -(1/(x - 1))",
        "1/(x/2 + 1/3)        | 6/(3*x + 2)",
        "1/(x^2 + 1)^2        | 1/(x^2 + 1)^2",
        "1/(x^4 - 4)          | 1/((x^2 - 2)*(x^2 + 2))",
        "1/(x^3 - x^2)        | 1/(x^2*(x - 1))",
        "1/(x^2 - 2x - 1)     | 1/(x^2 - 2*x - 1)",
        "1/(4x^2 - 1)         | 1/((2*x - 1)*(2*x + 1))",
        "1/(x^3 + x + 1)      | 1/(x^3 + x + 1)",
        "1/(x^2 + 2x + 1)     | 1/(x + 1)^2",
        "1/(sqrt(2)x + 1)     | sqrt(2)/(2*(x + sqrt(2)/2))",
        "1/(x + pi)           | 1/(x + pi)",
        "1/(1 - sqrt(2)x)     | -(sqrt(2)/(2*(-(sqrt(2)/2) + x)))",
        "1/(x*y + x)          | 1/(x*(y + 1))",
        "(1/x + 1)^(-1)       | x/(x + 1)",
        // powers of e
        "e                    | e",
        "exp(x)               | e^x",
        "e^2                  | e^2",
        "(2e^x)^2             | 4*e^(2*x)",
        "e^x*e^(2x)           | e^(3*x)",
        "e^x/e^x              | 1",
        "(e^x)^y              | e^(x*y)",
        "e^(2ln(x))           | x^2",
        "e^(x + ln(x)/2)      | sqrt(x)*e^x",
        "e^(2x*ln(x))         | e^(2*x*ln(x))",
        "e^(sqrt(2)ln(x))     | e^(sqrt(2)*ln(x))",
        "e^(ln(x)^2)          | e^(ln(x)^2)",
        "e^(ln(x)*e^x)        | e^(ln(x)*e^x)",
        "1/(e^x + e^(2x))     | e^(-x)/(1 + e^x)",
        "1/(1 + e^(-x))       | e^x/(e^x + 1)",
        "1/(e^x + e^(x^2))    | 1/(e^x + e^(x^2))",
        "2^3                  | 8",
        "(2x)^3               | 8*x^3",
        "x^0                  | 1",
        // roots
        "sqrt(4x)             | 2*sqrt(x)",
        "sqrt(4x + 8)         | 2*sqrt(x + 2)",
        "sqrt(1 - x)          | sqrt(1 - x)",
        "x^(3/2)              | x^(3/2)",
        "x^(-1/2)             | 1/sqrt(x)",
        "x^(1/3)              | x^(1/3)",
        "4^(-3/2)             | 1/8",
        "sqrt(x + 1)^2        | x + 1",
        "sqrt(e^x)            | e^(x/2)",
        "sqrt(sin(x))         | sqrt(sin(x))",
        "0^(1/2)              | 0",
        "sqrt(2x + sqrt(2))   | sqrt(2)*sqrt(x + sqrt(2)/2)",
        // functions
        "tan(x)               | sin(x)/cos(x)",
        "cot(x)               | cos(x)/sin(x)",
        "sec(x)               | 1/cos(x)",
        "csc(2x)              | 1/sin(2*x)",
        "sin(-x)              | -sin(x)",
        "cos(-x)              | cos(x)",
        "arctan(1 - x)        | -arctan(-1 + x)",
        "sin(0) + cos(0)      | 1",
        "arctan(0) + ln(1)    | 0",
        "ln(e^x)              | x",
        "ln(2e^x)             | ln(2*e^x)",
        "ln(x + 1)            | ln(x + 1)",
        "abs(-3) + abs(2)     | 5",
        "abs(x)^2             | abs(x)^2",
        "abs(-2x)             | abs(2*x)",
        "cos(-2x)             | cos(2*x)",
        "sin(x)^2             | sin(x)^2",
    })
    void aFormulaIsBroughtToASumOfProducts(final String text, final String expected) {
        final FormulaSum sum = read(text);
        assertEquals(expected, sum.toString());
        // the text reads back as the same formula
        assertEquals(sum, read(sum.toString()));
    }

    @Test
    void theOrderOfTermsDoesNotMatter() {
        assertEquals(read("1/(x + 1) + e^x"), read("e^x + 1/(1 + x)"));
        assertEquals(read("1/(x + 1) + e^x").hashCode(), read("e^x + 1/(1 + x)").hashCode());
        assertNotEquals(read("x"), read("y"));
        assertNotEquals(read("x"), read("2x"));
        assertFalse(read("x").equals(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2^x", "x^x", "x^sqrt(2)", "log(x)", "x^51", "sqrt(x^2)", "sqrt(x*y)", "sqrt(-2)", "2^(1/3)",
        "sqrt(1 + sqrt(2))", "(x + y + z + 1)^20", "sqrt(-x)", "floor(x)", "ceil(x)"})
    void whatHasNoSuchForm(final String text) {
        assertThrows(UnsupportedOperationException.class, () -> read(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1/(x - x)", "0^(-1/2)", "ln(0)", "ln(-2)", "sqrt(2) + sqrt(3)", "0^(-1)"})
    void whatHasNoValue(final String text) {
        assertThrows(ArithmeticException.class, () -> read(text));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "3                | 0",
        "pi*x             | pi",
        "x^3              | 3*x^2",
        "y^2              | 0",
        "1/(x + 1)        | -(1/(x + 1)^2)",
        "sqrt(x^2 + 1)    | x/sqrt(x^2 + 1)",
        "(x + 1)^(3/2)    | 3*sqrt(x + 1)/2",
        "x*e^(x^2)        | e^(x^2) + 2*x^2*e^(x^2)",
        "sin(2x)*cos(x)   | 2*cos(2*x)*cos(x) - sin(2*x)*sin(x)",
        "ln(x)            | 1/x",
        "ln(abs(x + 1))   | 1/(x + 1)",
        "arctan(2x)       | 2/(4*x^2 + 1)",
        "abs(x)           | abs(x)/x",
        "sin(y)           | 0",
    })
    void derivatives(final String text, final String expected) {
        assertEquals(read(expected), read(text).derivative("x"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 + y          | 3        | 9 + y",
        "e^x/(x + 1)      | 1        | e/2",
        "ln(abs(x))       | -2       | ln(2)",
        "sqrt(x + 2)      | 2        | 2",
        "sin(x) + cos(x)  | 0        | 1",
        "sin(x)           | 1        | sin(1)",
        "arctan(x)*pi     | x + 1    | pi*arctan(x + 1)",
    })
    void aValueInPlaceOfTheVariable(final String text, final String value, final String expected) {
        assertEquals(read(expected), read(text).at("x", read(value)));
    }

    @Test
    void aValueWhereTheFormulaIsNotDefined() {
        assertThrows(ArithmeticException.class, () -> read("1/x").at("x", FormulaSum.ZERO));
        assertThrows(ArithmeticException.class, () -> read("ln(x)").at("x", read("-1")));
    }

    @Test
    void theSymbolsInAFormula() {
        for (final String text : List.of("x", "sin(x)", "e^x", "1/(x + 1)")) {
            assertTrue(read(text).holds("x"), text);
            assertFalse(read(text).holds("y"), text);
        }
    }

    @Test
    void thePolynomialsAmongTheFormulas() {
        assertEquals(Optional.of(List.of(ExactNumber.ONE, ExactNumber.ZERO, ExactNumber.of(3))),
                read("3x^2 + 1").polynomial("x"));
        assertEquals(Optional.of(List.of(ExactNumber.of(5))), read("5").polynomial("x"));
        for (final String text : List.of("1/x", "sqrt(x)", "x*y", "pi", "x*e^x", "x*sin(x)")) {
            assertEquals(Optional.empty(), read(text).polynomial("x"), text);
        }
    }

    @Test
    void longFormulas() {
        // the 351 terms of (x + y + 1)^25
        assertEquals(351, read("(x + y + 1)^25").terms().size());
        assertEquals("1/(x + 1)^50", read("(x + 1)^(-50)").toString());
        assertThrows(UnsupportedOperationException.class, () -> read("(x + y + 1)^30"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x/(x + 1)            | 1 - 1/(x + 1)",
        "(x^2 + x)/(x + 1)    | x",
        "x^3/(x^2 + 1)        | x - x/(x^2 + 1)",
        "sin(x)^2 + cos(x)^2  | 1",
        "sin(x)^4             | (1 - cos(x)^2)^2",
        "cos(x)^2/sin(x)      | 1/sin(x) - sin(x)",
        "tan(x)^2 + 1         | 1/cos(x)^2",
        "tan(x) + cot(x)      | 1/(sin(x)cos(x))",
        "1/(x(x + 1))         | 1/x - 1/(x + 1)",
        "1/((2x + 1)(x^2 + 1))| (4/5)/(2x + 1) + (1 - 2x)/(5(x^2 + 1))",
        "x*(x + 1)^(-3/2)     | (x + 1)^(-1/2) - (x + 1)^(-3/2)",
        "sqrt(x + 1)          | (x + 1)/sqrt(x + 1)",
        "e^x/(e^x + 1)        | 1 - 1/(e^x + 1)",
        "e^(2x)/(e^x + 1)     | e^x - 1 + 1/(e^x + 1)",
        "sin(x)/(1 + sin(x))  | 1 - 1/(1 + sin(x))",
    })
    void equalFormulasHaveTheSameNormalForm(final String text, final String other) {
        final FormulaSum.Symbol x = new FormulaSum.Symbol("x");
        assertEquals(NormalForm.of(read(text), x), NormalForm.of(read(other), x));
        assertTrue(NormalForm.of(read(text).minus(read(other)), x).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"e^(-x)/(e^x + 1)", "e^(x^2)/(e^x + 1)", "1/((x^2 + 1)(x^2 + 4))", "1/(x + pi)", "e^x/(x + 1)",
        "1/(x*sin(x))"})
    void someFormulasAreInNormalFormAsTheyAre(final String text) {
        assertEquals(read(text).terms(), NormalForm.of(read(text), new FormulaSum.Symbol("x")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"(sin(x)*cos(x))^(-50)", "x^50*(x^9 + x^8 + x^5 + x + 1)^(-50)"})
    void someNormalFormsAreTooLong(final String text) {
        final FormulaSum sum = read(text);
        assertThrows(UnsupportedOperationException.class, () -> NormalForm.of(sum, new FormulaSum.Symbol("x")));
    }

    @ParameterizedTest
    @CsvSource({"x^2 + 1, true", "e^x + 1, true", "x^2 + x + 1, true", "x^2 - x + 1, true", "abs(x) + pi, true",
        "sqrt(x) + 2, true", "1/(x^2 + 1) + 1, true", "x + 1, false", "x^2, false", "x^2 + 2x + 1, false", "0, false",
        "-x^2 + x - 1, false", "x^2 - 1, false", "sin(x) + 2, false", "x^3 + 1, false", "x*y + 1, false",
        "1/(x + 1) + 1, false", "x^2 + sqrt(2)x + 3, false", "ln(x)^2 + ln(x) + 1, false"})
    void formulasThatAreAlwaysAboveZero(final String text, final boolean expected) {
        assertEquals(expected, Signs.isPositive(read(text)));
    }
}
