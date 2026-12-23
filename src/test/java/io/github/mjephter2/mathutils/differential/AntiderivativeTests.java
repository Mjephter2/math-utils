package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.parser.ExpressionParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Exact antiderivatives of formulas. */
class AntiderivativeTests {

    private static FormulaSum read(final String text) {
        return FormulaReader.read(ExpressionParser.parse(text));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "0                      | 0",
        "2/x                    | 2*ln(abs(x))",
        "x^(5/2)                | 2*x^(7/2)/7",
        "pi*x                   | pi*x^2/2",
        "x^2*sin(x)             | -x^2*cos(x) + 2*x*sin(x) + 2*cos(x)",
        "x*e^(x^2)              | e^(x^2)/2",
        "x^3*e^(x^2)            | x^2*e^(x^2)/2 - e^(x^2)/2",
        "e^(2x)*cos(x)          | 2*cos(x)*e^(2*x)/5 + sin(x)*e^(2*x)/5",
        "cos(x)*e^(sin(x))      | e^(sin(x))",
        // rational functions
        "1/(x + 1)              | ln(abs(x + 1))",
        "2x/(x^2 + 1)           | ln(x^2 + 1)",
        "x/(x + 1)              | x - ln(abs(x + 1))",
        "1/(x^2 - 1)            | ln(abs(x - 1))/2 - ln(abs(x + 1))/2",
        "1/(x^2/(2x + 1) - x/(2x + 1)) | 3*ln(abs(x - 1)) - ln(abs(x))",
        "1/(x/(x - 1) + x)      | ln(abs(x)) + 1/x",
        "1/(x^2 + 1)            | arctan(x)",
        "1/(x^2 + 1)^2          | arctan(x)/2 + x/(2*(x^2 + 1))",
        "1/(x^2 + 4x + 5)       | arctan(x + 2)",
        "1/(x^2 - 2)            | sqrt(2)*ln(abs(x - sqrt(2)))/4 - sqrt(2)*ln(abs(x + sqrt(2)))/4",
        "1/(x^2 + 2sqrt(2)x + 2) | x/(x^2 + 2sqrt(2)*x + 2) + sqrt(2)*x^2/(2*(x^2 + 2sqrt(2)*x + 2))",
        "1/(2x + 3)^2           | -(1/(2*(2*x + 3)))",
        "1/(x*(1 - x/10))       | ln(abs(x)) - ln(abs(x - 10))",
        // roots
        "x*sqrt(x^2 + 1)        | x^2*sqrt(x^2 + 1)/3 + sqrt(x^2 + 1)/3",
        "x/sqrt(1 - x^2)        | -sqrt(1 - x^2)",
        "sin(sqrt(x))/sqrt(x)   | -2*cos(sqrt(x))",
        // logarithms and arctan
        "ln(x)                  | x*ln(x) - x",
        "ln(x)/x                | ln(x)^2/2",
        "1/(x*ln(x))            | ln(abs(ln(x)))",
        "cos(ln(x))             | x*cos(ln(x))/2 + x*sin(ln(x))/2",
        "arctan(x)              | x*arctan(x) - ln(x^2 + 1)/2",
        "ln(x)*e^x + e^x/x      | ln(x)*e^x",
        // trigonometric functions
        "tan(x)                 | -ln(abs(cos(x)))",
        "cot(x)                 | ln(abs(sin(x)))",
        "sec(x)                 | ln(abs(1 + sin(x))) - ln(abs(cos(x)))",
        "csc(x)                 | -ln(abs(1 + cos(x))) + ln(abs(sin(x)))",
        "sec(x)^2               | sin(x)/cos(x)",
        "sin(x)^2               | x/2 - cos(x)*sin(x)/2",
        "sin(x)*cos(x)          | -(cos(x)^2/2)",
        // waves of several angles
        "sin(2x)/cos(x)         | -2*cos(x)",
        "x*sin(2x)/sin(x)       | 2*x*sin(x) + 2*cos(x)",
        "e^x*cos(3x)/cos(x)     | 4*cos(x)^2*e^x/5 + 8*cos(x)*sin(x)*e^x/5 - 7*e^x/5",
        // exponentials below the line
        "e^x/(e^x + 1)          | ln(e^x + 1)",
        "1/(1 + e^x)            | -ln(1 + e^x) + x",
        "x*e^x/(x + 1)^2        | e^x/(x + 1)",
        "abs(x)                 | x*abs(x)/2",
    })
    void antiderivatives(final String text, final String expected) {
        assertEquals(expected, Antiderivative.of(read(text), "x").orElseThrow().toString());
    }

    @Test
    void theLogarithmNeedsNoAbsoluteValueWhereTheFormulaIsOnlyDefinedAboveZero() {
        assertEquals("ln(x)^2/2 + ln(x)", Antiderivative.of(read("ln(x)/x + 1/x"), "x").orElseThrow().toString());
        assertEquals("2*sqrt(x) + ln(x)", Antiderivative.of(read("1/sqrt(x) + 1/x"), "x").orElseThrow().toString());
        assertEquals("ln(abs(x)) + e^(ln(x + 2)^2)", Antiderivative.of(
                read("1/x + 2ln(x + 2)e^(ln(x + 2)^2)/(x + 2)"), "x").orElseThrow().toString());
    }

    @Test
    void otherSymbolsAreConstants() {
        assertEquals("a*x^2/2 + x*sin(a)", Antiderivative.of(read("a*x + sin(a)"), "x").orElseThrow().toString());
        assertEquals("a^2*x/2", Antiderivative.of(read("a*x"), "a").orElseThrow().toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"e^x/x", "e^(x^2)", "sin(x)/x", "1/ln(x)", "sqrt(x^3 + 1)", "1/(x^2 + sqrt(2)x + sqrt(3))",
        "1/(x^4 + x + 1)", "sin(x^2)*sin(x)/x", "sin(12x)/(x*sin(x))", "sin(2x)/(x*cos(3x))", "1/(x^2 - pi)", "1/(sqrt(2)x^2 + x + 1)",
        "x^3/(x^3/(x + 1) + ln(x))"})
    void formulasWithNoneThatIsFound(final String text) {
        assertEquals(Optional.empty(), Antiderivative.of(read(text), "x"));
    }

    @Test
    void highPowers() {
        // 14 rounds are enough for 13 integrations by parts
        assertTrue(Antiderivative.of(read("x^12*e^x"), "x").isPresent());
        assertEquals(Optional.empty(), Antiderivative.of(read("x^40*e^x"), "x"));
        assertEquals("x^51/51", Antiderivative.of(read("x^50"), "x").orElseThrow().toString());
    }

    @Test
    void theDerivativeOfARandomFormulaIsIntegratedBack() {
        final Random random = new Random(3);
        final String[] factors = {"x", "x^2", "e^x", "e^(-2x)", "sin(x)", "cos(x)", "ln(x)", "1/x", "1/(x + 1)", "sqrt(x)",
            "1/(x^2 + 1)", "e^(x^2)", "arctan(x)"};
        for (int i = 0; i < 300; i++) {
            final String text = factors[random.nextInt(factors.length)] + "*" + factors[random.nextInt(factors.length)]
                    + " + " + (1 + random.nextInt(5)) + "*" + factors[random.nextInt(factors.length)];
            final FormulaSum derivative = read(text).derivative("x");
            final FormulaSum found = Antiderivative.of(derivative, "x").orElseThrow(() -> new AssertionError(text));
            assertTrue(NormalForm.of(found.derivative("x").minus(derivative), new FormulaSum.Symbol("x")).isEmpty(), text);
        }
    }
}
