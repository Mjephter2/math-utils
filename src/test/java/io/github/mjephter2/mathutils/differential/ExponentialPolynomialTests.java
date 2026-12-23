package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.parser.ExpressionParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Reading and multiplying out sums of powers of x, exponentials, sines and cosines. */
class ExponentialPolynomialTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x - 1 | y = 0 + x - 1", "(x + 1)*(x - 1) | y = 0 + x^2 - 1", "(x - 2)^3 | y = 0 + x^3 - 6*x^2 + 12*x - 8",
        "sin(x)*cos(x) | y = 0 + sin(2*x)/2", "sin(x)^2 | y = 0 - cos(2*x)/2 + 1/2",
        "sin(x)*sin(3x) | y = 0 - cos(4*x)/2 + cos(2*x)/2", "sin(x) - sin(x) | y = 0", "sin(-x) | y = 0 - sin(x)",
        "(e^x + 1)*(e^(-x) + 1) | y = 0 + 2 + e^(x) + e^(-x)", "x*e^(-x)*3/e^(2x) | y = 0 + 3*x*e^(-3*x)"})
    void multipliesOut(final String text, final String expanded) {
        final ExponentialPolynomial read = ExponentialPolynomial.of(ExpressionParser.parse(text)).orElseThrow();
        assertEquals(expanded, SolutionText.plus("y = 0", read, "x"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"pi*x", "x*pi", "pi^x", "x + e", "e - x", "ln(x)", "ln(ln(x))"})
    void isEmptyForOtherFunctions(final String text) {
        assertEquals(Optional.empty(), ExponentialPolynomial.of(ExpressionParser.parse(text)));
    }
}
