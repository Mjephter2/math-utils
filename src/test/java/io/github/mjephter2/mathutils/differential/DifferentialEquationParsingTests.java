package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.parser.ParseException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;

/** Reading differential equations from text. */
class DifferentialEquationParsingTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y'' + 3y' + 2y = 0      | 2 | y | x | y'' + 3y' + 2y = 0",
        "dy/dx = 2y              | 1 | y | x | y' = 2y",
        "dy / dt = 2y            | 1 | y | t | y' = 2y",
        "d^2x/dt^2 + 4x = 0      | 2 | x | t | x'' + 4x = 0",
        "d^1y/dx = y             | 1 | y | x | y' = y",
        "x'' + x = 0             | 2 | x | t | x'' + x = 0",
        "P' = P                  | 1 | P | x | P' = P",
        "y'''' = y               | 4 | y | x | {y^{(4)}} = y",
        "y'''''''''' = 0         | 10 | y | x | {y^{(10)}} = 0",
        "y'^2 = x                | 1 | y | x | y'^{2} = x",
        "y^2 y' = u              | 1 | y | u | y^{2}y' = u",
        "xy' + y = 0             | 1 | y | x | xy' + y = 0",
        "y'x = 1                 | 1 | y | x | y'x = 1"})
    void readsTheOrderTheFunctionAndTheVariable(final String text, final int order, final String function,
                                                final String variable, final String latex) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        assertEquals(order, equation.order());
        assertEquals(function, equation.functionName());
        assertEquals(variable, equation.variableName());
        assertEquals(latex, equation.toLatex());
        assertEquals(text, equation.toString());
    }

    /** Typed on a phone, a prime is often a curly quote, and two primes a double quote. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y\u2019\u2019 = y", "y\u2032\u2032 = y", "y\" = y", "y\u201d = y", "y\u2033 = y"})
    void readsEveryKindOfPrime(final String text) {
        assertEquals("y'' = y", DifferentialEquation.parse(text).toLatex());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y'(x) = y(x)            | y | x | y' = y",
        "y'( t ) = 3 y ( t )     | y | t | y' = 3y",
        "x''(t) = -x(t)          | x | t | x'' = -x",
        "s'' + s = cos(t)        | s | t | s'' + s = \\cos\\left(t\\right)",
        "n' = ln(t)              | n | t | n' = \\ln\\left(t\\right)",
        "y' = y(y)               | y | x | y' = yy",
        "y' = xy(x)              | y | x | y' = xy"})
    void theVariableInParenthesesIsNotAFactor(final String text, final String function, final String variable,
                                              final String latex) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        assertEquals(function, equation.functionName());
        assertEquals(variable, equation.variableName());
        assertEquals(latex, equation.toLatex());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y'' = y'' + y'          | 1",
        "y'' - y'' + 2y' = 0*y   | 1",
        "y''' + 0y'' = 0         | 3"})
    void aDerivativeThatCancelsDoesNotCount(final String text, final int order) {
        assertEquals(order, DifferentialEquation.parse(text).order());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y = x                | 0 | A differential equation needs a derivative, such as y' or dy/dx",
        "y' < 2               | 3 | Expected '=' in a differential equation but found '<'",
        "y' + z' = 0          | 5 | Expected derivatives of one function, but found those of y and z",
        "y' = x + t           | 9 | Expected one variable besides y, but found x and t",
        "dy/dx = t            | 8 | Expected one variable besides y, but found x and t",
        "dy/dy = 1            | 4 | The function y cannot depend on itself",
        "d^2y/dx = 1          | 0 | Expected the same order above and below, as in d^2y/dx^2",
        "y''''''''''' = 0     | 0 | The order of a derivative must be from 1 to 10, not 11",
        "d^0y/dx^0 = 0        | 0 | The order of a derivative must be from 1 to 10, not 0",
        "e' = 1               | 0 | The letter e is the number 2.718..., so it cannot name the unknown function",
        "y' = y' + 1          | 3 | The derivatives cancel out",
        "y' = \u03b1          | 5 | Unexpected character '\u03b1'",
        "2 + = y''            | 4 | Expected a number, a name or '(' but found '='",
        "y'' sin y' = 0       | 8 | Expected '(' after sin but found 'y''"})
    void saysWhatIsWrongAndWhere(final String text, final int index, final String problem) {
        final ParseException thrown = assertThrows(ParseException.class, () -> DifferentialEquation.parse(text));
        assertEquals(problem + " at index " + index + " in \"" + text + "\"", thrown.getMessage());
        assertEquals(index, thrown.getIndex());
    }

    @Test
    void needsText() {
        assertThrows(NullPointerException.class, () -> DifferentialEquation.parse(null));
    }

    /** y'' + y + y + … with 20,000 terms is y'' + 20000y = 0. */
    @Test
    void readsAVeryLongEquation() {
        final String text = "y''" + " + y".repeat(20_000) + " = 0";
        final DifferentialSolution solution = assertTimeoutPreemptively(Duration.ofSeconds(20),
                () -> DifferentialEquation.parse(text).solve());
        assertEquals("y = C_1*cos(100*sqrt(2)*x) + C_2*sin(100*sqrt(2)*x)", solution.toString());
    }
}
