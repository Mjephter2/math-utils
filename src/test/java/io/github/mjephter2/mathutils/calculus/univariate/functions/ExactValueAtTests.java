package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that a function's value at an exact x is worked out exactly where it has an exact form,
 * and is close to the value worked out with doubles.
 */
class ExactValueAtTests {

    private static ExactNumber number(final String text) {
        final int slash = text.indexOf('/');
        return slash < 0 ? ExactNumber.of(Long.parseLong(text))
                : ExactNumber.fraction(Long.parseLong(text.substring(0, slash)), Long.parseLong(text.substring(slash + 1)));
    }

    private static String valueAt(final UnivariateFunction function, final String x) {
        final Optional<ExactValue> value = function.exactValueAt(number(x));
        value.ifPresent(exact -> assertEquals(function.evaluate(number(x).doubleValue()), exact.doubleValue(),
                1e-9 * Math.max(1, Math.abs(exact.doubleValue())), function.formula() + " at " + x));
        return value.map(Object::toString).orElse("none");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // polynomials and constants
            "x^2 + 1/3; 1/2; 7/12",
            "3x^3 - 2x; -2; -20",
            "5; 7; 5",
            "pi x; 1; none",
            // roots
            "sqrt(x); 2; √2",
            "sqrt(x); 4; 2",
            "sqrt(x); -1; none",
            "sqrt(x^2 + 1); 1; √2",
            "sqrt(x/8); 1; √2/4",
            "sqrt(sqrt(x)); 2; none",
            // logarithms
            "ln(x); 1; 0",
            "ln(x); 2; ln(2)",
            "log(x); 100; 2",
            "log(x); 1/10; -1",
            "log(x); 3; none",
            "ln(x - 3); 1; none",
            "ln(sqrt(x)); 2; ln(2)/2",
            // powers of e
            "exp(x); 2; e^2",
            "exp(2x + 1); 1; e^3",
            "exp(x/2); 1; e^(1/2)",
            "exp(sqrt(x)); 2; e^(√2)",
            "exp(x) + 1; 1; e + 1",
            "x * exp(x); 2; 2e^2",
            "exp(x) / 2; 3; e^3/2",
            // absolute values
            "abs(x - 3); 1; 2",
            "abs(1 - exp(x)); 1; e - 1",
            "abs(x); 0; 0",
            // quotients
            "1/(x - 1); 3; 1/2",
            "1/(x - 1); 1; none",
            "(x + 1)/sqrt(x); 2; 3√2/2",
            "exp(x)/(x + 1); 1; e/2",
            "x/exp(x); 1; e^(-1)",
            "x/(exp(x) + 1); 1; none",
            "sqrt(x)/sqrt(x + 1); 2; none",
            // products and sums
            "(x - 1)(x + 3); 1/2; -7/4",
            "sqrt(x) * sqrt(x + 1); 2; none",
            "sqrt(x) + sqrt(x + 1); 2; none",
            "exp(x) * exp(x); 1; e^2",
            "exp(x) + exp(x); 1; 2e",
            "sqrt(x) + 1; 2; 1 + √2",
            "sin(x) * x; 1; none",
            "sin(x) + 1; 1; none",
            "sqrt(x) + exp(x); 2; none",
            "exp(x) * sqrt(x); 2; √2·e^2",
            "exp(x) / sqrt(x); 2; √2·e^2/2",
            "exp(x) / (sqrt(x) + 1); 2; none",
            "sin(x) / x; 1; none",
            "x / sin(x); 1; none",
            "ln(sin(x)); 1; none",
            "sin(ln(x)); 2; none",
            "sin(log(x)); 2; none",
            // trigonometric functions
            "sin(x); 0; 0",
            "cos(x); 0; 1",
            "tan(x - 2); 2; 0",
            "sin(x); 1; none",
            "sin(sqrt(x)); 2; none",
            "arctan(x); 0; 0",
            "arctan(x); 1; π/4",
            "arctan(x); -1; -π/4",
            "arctan(sqrt(x)); 3; π/3",
            "arctan(sqrt(x)/3); 3; π/6",
            "arctan(-sqrt(x)); 3; -π/3",
            "arctan(x); 2; none",
            "arctan(sqrt(x)); 2; none",
            "4 arctan(x); 1; π",
            "arctan(x) + 1; 1; (π + 4)/4",
            // constants that are multiples of π or e
            "pi; 0; π",
            "pi/2; 0; π/2",
            "3e; 0; 3e"})
    void valuesAreExactWherePossible(final String function, final String x, final String expected) {
        assertEquals(expected, valueAt(Functions.parseUnivariate(function), x));
    }

    @Test
    void radicalsOfOtherIndicesAreExact() {
        final PolynomialFunction identity = PolynomialFunction.from("x", "p", "x");
        final RadicalFunction cubeRoot = RadicalFunction.builder().funcName("r").varName("x").rootIndex(3).body(identity).build();
        assertEquals("-2", valueAt(cubeRoot, "-8"));
        assertEquals("2^(1/3)", valueAt(cubeRoot, "2"));
        final RadicalFunction fourthRoot = RadicalFunction.builder().funcName("r").varName("x").rootIndex(4).body(identity).build();
        assertEquals("√3", valueAt(fourthRoot, "9"));
        assertEquals("none", valueAt(fourthRoot, "-9"));
        assertEquals("0", valueAt(fourthRoot, "0"));
    }

    @Test
    void aPolynomialWithACoefficientNotKnownExactlyHasNoExactValue() {
        final PolynomialFunction polynomial = new PolynomialFunction(List.of(
                new io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm(Math.PI, "x", 1)),
                "p", "x");
        assertEquals("none", valueAt(polynomial, "1"));
    }

    @Test
    void logarithmsOfOtherBasesAreExact() {
        final PolynomialFunction identity = PolynomialFunction.from("x", "p", "x");
        final LogFunction base4 = LogFunction.builder().funcName("l").varName("x").base(4).body(identity).build();
        assertEquals("3/2", valueAt(base4, "8"));
        assertEquals("-1/2", valueAt(base4, "1/2"));
        // the logarithm of a number just above 8 is close to 3/2, but 4^(3/2) is 8, not that number
        assertEquals("none", valueAt(base4, "8000000000000001/1000000000000000"));
        final LogFunction basePi = LogFunction.builder().funcName("l").varName("x").base(Math.PI).body(identity).build();
        assertEquals("none", valueAt(basePi, "3"));
        assertEquals("0", valueAt(basePi, "1"));
    }

    @Test
    void powersOfOtherBasesAreExact() {
        final PolynomialFunction identity = PolynomialFunction.from("x", "p", "x");
        assertEquals("√2", valueAt(ExponentialFunction.builder().funcName("f").varName("x").base(2).exponent(identity).build(), "1/2"));
        assertEquals("1/8", valueAt(ExponentialFunction.builder().funcName("f").varName("x").base(2).exponent(identity).build(), "-3"));
        assertEquals("none", valueAt(ExponentialFunction.builder().funcName("f").varName("x").base(Math.PI).exponent(identity).build(), "2"));
    }

    @Test
    void trigonometricFunctionsAtZero() {
        final PolynomialFunction identity = PolynomialFunction.from("x", "p", "x");
        final List<String> values = List.of(TrigonometricFunctionType.values()).stream()
                .map(type -> valueAt(TrigonometricFunction.builder().funcName("t").varName("x").trigonometricFunctionType(type)
                        .innerFunction(identity).build(), "0"))
                .toList();
        // cos, sin, tan, sec, csc, cot at 0
        assertEquals(List.of("1", "0", "0", "1", "none", "none"), values);
    }

    @Test
    void aPieceWiseFunctionUsesThePieceHoldingX() {
        final PieceWiseFunction function = new PieceWiseFunction("f", "x", List.of(
                new PieceWiseFunction.Piece(Functions.parseUnivariate("sqrt(x)"), new Range(0, 10, true, false)),
                new PieceWiseFunction.Piece(Functions.parseUnivariate("x^2"), new Range(10, 20, true, true))));
        assertEquals("√2", valueAt(function, "2"));
        assertEquals("144", valueAt(function, "12"));
        assertEquals(Optional.empty(), function.exactValueAt(ExactNumber.of(30)));
    }

    @Test
    void anExactXIsNeeded() {
        for (final String function : List.of("x", "5", "sqrt(x)", "ln(x)", "exp(x)", "abs(x)", "1/x", "x sin(x)",
                "sin(x) + 1", "sin(x)", "arctan(x)")) {
            assertThrows(IllegalArgumentException.class, () -> Functions.parseUnivariate(function).exactValueAt(null),
                    function);
        }
        final UnivariateFunction withoutExactValues = new UnivariateFunction() {
            @Override public String getFuncName() { return "f"; }
            @Override public String getVarName() { return "x"; }
            @Override public FunctionType getFuncType() { return null; }
            @Override public io.github.mjephter2.mathutils.core.RealSet getDomain() { return null; }
            @Override public io.github.mjephter2.mathutils.core.RealSet getRange() { return null; }
            @Override public double evaluate(final double x) { return x; }
            @Override public UnivariateFunction simplify() { return this; }
            @Override public UnivariateFunction derivative() { return this; }
            @Override public UnivariateFunction integral() { return this; }
            @Override public String formula() { return "x"; }
            @Override public UnivariateFunction withName(final String newFuncName) { return this; }
            @Override public double getMaxValue() { return 0; }
            @Override public double getMaxValue(final Range range) { return 0; }
            @Override public double getMinValue() { return 0; }
            @Override public double getMinValue(final Range range) { return 0; }
        };
        assertEquals(Optional.empty(), withoutExactValues.exactValueAt(ExactNumber.ONE));
        assertThrows(IllegalArgumentException.class, () -> withoutExactValues.exactValueAt(null));
    }

    @Test
    void aConstantThatIsAComplicatedMultipleOfPiHasNoExactValue() {
        // 617π/5000: the denominator is too large to tell it from a decimal that only looks like one
        assertEquals(Optional.empty(), new ConstantFunction("c", 0.1234 * Math.PI).exactValueAt(ExactNumber.ZERO));
    }

    @Test
    void largeFunctionsAreWorkedOutQuickly() {
        final StringBuilder sum = new StringBuilder("sqrt(x)");
        for (int k = 1; k < 200; k++) {
            sum.append(" + sqrt(x)");
        }
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals("200√2", valueAt(Functions.parseUnivariate(sum.toString()), "2"));
            assertEquals("1", valueAt(Functions.parseUnivariate("x^500"), "-1"));
            assertEquals(Math.pow(0.5, 500), Functions.parseUnivariate("x^500").exactValueAt(ExactNumber.fraction(1, 2))
                    .orElseThrow().doubleValue(), 1e-160);
        });
    }

    @Test
    void largeSumsOfAnglesAreWorkedOutQuickly() {
        final StringBuilder sum = new StringBuilder("arctan(x)");
        for (int k = 1; k < 200; k++) {
            sum.append(" + arctan(x)");
        }
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals("50π", valueAt(Functions.parseUnivariate(sum.toString()), "1"));
            assertEquals("-50π", valueAt(Functions.parseUnivariate(sum.toString()), "-1"));
        });
    }
}
