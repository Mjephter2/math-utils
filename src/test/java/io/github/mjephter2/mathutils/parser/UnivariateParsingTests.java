package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnivariateParsingTests {

    private static final double TOLERANCE = 1e-12;

    private static UnivariateFunction parse(final String text) {
        return Functions.parseUnivariate(text);
    }

    private static ParseException error(final String text) {
        return assertThrows(ParseException.class, () -> Functions.parseUnivariate(text));
    }

    @Nested
    class Variables {

        @Test
        void theVariableInTheText() {
            assertEquals("t", parse("t^2 + 1").getVarName());
            assertEquals("x_1", parse("sin(x_1)").getVarName());
        }

        @Test
        void sameVariableManyTimes() {
            assertEquals(12.0, parse("x*x + x*sin(x - x)").evaluate(Math.sqrt(12)), TOLERANCE);
        }

        @Test
        void textWithoutAVariableIsAConstant() {
            final UnivariateFunction f = parse("2pi");
            assertInstanceOf(ConstantFunction.class, f);
            assertEquals(2 * Math.PI, f.evaluate(0.0));
            assertEquals("f", f.getFuncName());
            assertEquals(4.0, parse("2 * (1 + 1)").evaluate(0.0));
        }

        @Test
        void twoVariablesThrow() {
            final ParseException e = error("x^2 + sin(-x*y)");
            assertEquals(13, e.getIndex());
            assertEquals("A function of one variable can't have both x and y at index 13 in \"x^2 + sin(-x*y)\"",
                    e.getMessage());
        }

        @Test
        void syntaxErrorsAndNullThrow() {
            assertEquals(3, error("x +").getIndex());
            assertThrows(NullPointerException.class, () -> Functions.parseUnivariate(null));
        }
    }

    @Nested
    class Polynomials {

        @Test
        void polynomialExpressionsArePolynomials() {
            final PolynomialFunction p = assertInstanceOf(PolynomialFunction.class, parse("x^2 - 3x + 2"));
            assertEquals(0.0, p.evaluate(1.0));
            assertEquals(0.0, p.evaluate(2.0));
            assertEquals(6.0, p.evaluate(-1.0));
            assertEquals("f", p.getFuncName());
        }

        @Test
        void productsAndPowersOfPolynomials() {
            final PolynomialFunction p = assertInstanceOf(PolynomialFunction.class, parse("2(x - 1)(x + 1)^3"));
            assertEquals(2 * 2 * 64.0, p.evaluate(3.0));
            assertInstanceOf(PolynomialFunction.class, parse("x/2 + 1"));
            assertEquals(2.5, parse("x/2 + 1").evaluate(3.0));
        }

        @Test
        void negationOfAPolynomial() {
            assertEquals(-3.0, assertInstanceOf(PolynomialFunction.class, parse("-x")).evaluate(3.0));
        }

        @Test
        void zerothPowerIsOne() {
            assertEquals(1.0, assertInstanceOf(ConstantFunction.class, parse("(x + 1)^0")).evaluate(0.0));
            assertEquals(1.0, assertInstanceOf(ConstantFunction.class, parse("sin(x)^0")).evaluate(0.0));
        }

        @Test
        void exactDerivativeAndIntegral() {
            final UnivariateFunction f = parse("x^3 - 2x");
            assertEquals(3 * 4 - 2.0, f.derivative().evaluate(2.0), TOLERANCE);
            assertEquals(1.0 / 3, parse("x^2").integral(0, 1), TOLERANCE);
        }

        @Test
        void differenceOfEqualPolynomialsIsZero() {
            assertInstanceOf(TrigonometricFunction.class, parse("x - x + sin(x)"));
            assertInstanceOf(TrigonometricFunction.class, parse("sin(x) + (x - x)"));
        }
    }

    @Nested
    class FunctionCalls {

        @Test
        void trigonometricFunctions() {
            final String[] names = {"sin", "cos", "tan", "sec", "csc", "cot"};
            final TrigonometricFunctionType[] types = {TrigonometricFunctionType.SINE, TrigonometricFunctionType.COSINE,
                    TrigonometricFunctionType.TANGENT, TrigonometricFunctionType.SECANT,
                    TrigonometricFunctionType.COSECANT, TrigonometricFunctionType.COTANGENT};
            for (int i = 0; i < names.length; i++) {
                final TrigonometricFunction f = assertInstanceOf(TrigonometricFunction.class,
                        parse(names[i] + "(2x)"));
                assertEquals(types[i], f.getTrigonometricFunctionType());
                assertEquals(f.evaluate(0.35), Functions.parse(names[i] + "(2x)")
                        .evaluate(java.util.Map.of(new Variable("x"), 0.35)),
                        TOLERANCE);
            }
        }

        @Test
        void otherFunctions() {
            assertEquals(Math.atan(0.7), assertInstanceOf(ArcTangentFunction.class, parse("arctan(x)")).evaluate(0.7),
                    TOLERANCE);
            final ExponentialFunction exp = assertInstanceOf(ExponentialFunction.class, parse("exp(x)"));
            assertEquals(Math.E, exp.getBase());
            assertEquals(Math.exp(0.7), exp.evaluate(0.7), TOLERANCE);
            assertEquals(Math.log(0.7), assertInstanceOf(NaturalLogFunction.class, parse("ln(x)")).evaluate(0.7),
                    TOLERANCE);
            final LogFunction log = assertInstanceOf(LogFunction.class, parse("log(x)"));
            assertEquals(10.0, log.getBase());
            assertEquals(2.0, log.evaluate(100.0), TOLERANCE);
            assertEquals(3.0, assertInstanceOf(SquareRootFunction.class, parse("sqrt(x)")).evaluate(9.0), TOLERANCE);
            assertEquals(2.0, assertInstanceOf(AbsoluteValueFunction.class, parse("abs(x)")).evaluate(-2.0));
            assertEquals(2.0, assertInstanceOf(StepFunction.class, parse("floor(x)")).evaluate(2.5));
            assertEquals(3.0, assertInstanceOf(StepFunction.class, parse("ceil(x)")).evaluate(2.5));
            assertEquals(7.0, assertInstanceOf(ConstantFunction.class, parse("floor(2.7) + ceil(4.1)")).evaluate(0.0));
        }

        @Test
        void functionsOfConstantsAreFolded() {
            assertEquals(0.0, assertInstanceOf(ConstantFunction.class, parse("sin(pi)")).evaluate(0.0));
            assertEquals(1.0, parse("ln(e) * x").evaluate(1.0));
        }

        @Test
        void functionsOfConstantsWithNoFiniteValueThrow() {
            assertEquals(4, error("x + ln(0)").getIndex());
            assertEquals("sqrt(-1) is not a finite real number at index 0 in \"sqrt(-1) + x\"",
                    error("sqrt(-1) + x").getMessage());
        }
    }

    @Nested
    class Combinations {

        @Test
        void sumsOfOtherFunctions() {
            final ComplexFunction f = assertInstanceOf(ComplexFunction.class, parse("x + sin(x) + 2cos(x) + 3"));
            assertEquals(4, f.getFunctions().size());
            assertEquals(1 + Math.sin(1) + 2 * Math.cos(1) + 3, f.evaluate(1.0), TOLERANCE);
        }

        @Test
        void sumWithASumOnTheRight() {
            final ComplexFunction f = assertInstanceOf(ComplexFunction.class, parse("x + (sin(x) + cos(x))"));
            assertEquals(3, f.getFunctions().size());
        }

        @Test
        void differences() {
            assertEquals(1 - Math.sin(1), parse("x - sin(x)").evaluate(1.0), TOLERANCE);
            assertEquals(-Math.sin(1), parse("-sin(x)").evaluate(1.0), TOLERANCE);
            assertInstanceOf(TrigonometricFunction.class, parse("sin(x) - 0"));
        }

        @Test
        void productsOfOtherFunctions() {
            final CompositeFunction f = assertInstanceOf(CompositeFunction.class, parse("2x sin(x) cos(x) tan(x)"));
            assertEquals(3, f.getTrigonometricFunctions().size());
            assertEquals(2 * Math.sin(1) * Math.cos(1) * Math.tan(1), f.evaluate(1.0), TOLERANCE);
            assertEquals("x", f.getVarName());
            assertEquals(2 * Math.sin(1), parse("sin(x) * 2").evaluate(1.0), TOLERANCE);
            assertEquals("x", parse("2 sin(x)").getVarName());
            assertEquals(Math.sin(1) * Math.cos(1) * Math.exp(1) * Math.log(1.5),
                    parse("(sin(x)cos(x))(exp(x)ln(x + 0.5))").evaluate(1.0), TOLERANCE);
        }

        @Test
        void productsWithZeroOrOne() {
            assertEquals(0.0, assertInstanceOf(ConstantFunction.class, parse("0 sin(x)")).evaluate(0.0));
            assertEquals(0.0, assertInstanceOf(ConstantFunction.class, parse("sin(x) * (x - x)")).evaluate(0.0));
            assertInstanceOf(TrigonometricFunction.class, parse("1 * sin(x)"));
            assertInstanceOf(TrigonometricFunction.class, parse("sin(x) * 1"));
        }

        @Test
        void quotients() {
            final RationalFunction f = assertInstanceOf(RationalFunction.class, parse("sin(x) / x"));
            assertEquals(Math.sin(2) / 2, f.evaluate(2.0), TOLERANCE);
            assertEquals(0.5, assertInstanceOf(RationalFunction.class, parse("1/x")).evaluate(2.0));
            assertEquals(Math.sin(2) / 4, parse("sin(x) / 4").evaluate(2.0), TOLERANCE);
            assertEquals(0.0, parse("0 / sin(x)").evaluate(2.0));
        }

        @ParameterizedTest
        @ValueSource(strings = {"sin(x)/0", "x/(1 - 1)", "x/0.0"})
        void divisionByZeroThrows(final String text) {
            final ParseException e = error(text);
            assertEquals(text.indexOf('/') + 1, e.getIndex());
            assertTrue(e.getMessage().startsWith("Division by zero"));
        }

        @Test
        void foldedConstantsThatAreNotFiniteThrow() {
            final String big = "1" + "0".repeat(308);
            assertEquals(4, error("x + " + big + "*10").getIndex());
            assertEquals(0, error(big + " + " + big + " + x").getIndex());
        }
    }

    @Nested
    class Powers {

        @Test
        void wholePowersOfOtherFunctions() {
            final CompositeFunction f = assertInstanceOf(CompositeFunction.class, parse("sin(x)^2"));
            assertEquals(2, f.getTrigonometricFunctions().size());
            assertEquals(Math.pow(Math.sin(1), 2), f.evaluate(1.0), TOLERANCE);
        }

        @Test
        void negativeWholePowers() {
            assertEquals(0.25, assertInstanceOf(RationalFunction.class, parse("x^-2")).evaluate(2.0));
            assertEquals(1 / Math.sin(1), parse("sin(x)^-1").evaluate(1.0), TOLERANCE);
        }

        @Test
        void negativePowerOfZeroThrows() {
            final ParseException e = error("(x - x)^-1");
            assertEquals(0, e.getIndex());
            assertTrue(e.getMessage().startsWith("Division by zero"));
        }

        @Test
        void halfPowerIsASquareRoot() {
            assertEquals(3.0, assertInstanceOf(SquareRootFunction.class, parse("(x + 5)^(1/2)")).evaluate(4.0),
                    TOLERANCE);
        }

        @Test
        void fractionPowerIsTheRealRootOfAWholePower() {
            final RadicalFunction cubeRoot = assertInstanceOf(RadicalFunction.class, parse("x^(1/3)"));
            assertEquals(3.0, cubeRoot.getRootIndex());
            assertEquals(-2.0, cubeRoot.evaluate(-8.0), TOLERANCE);
            final RadicalFunction twoThirds = assertInstanceOf(RadicalFunction.class, parse("x^(2/3)"));
            assertEquals(3.0, twoThirds.getRootIndex());
            assertEquals(4.0, twoThirds.evaluate(-8.0), TOLERANCE);
            assertEquals(2.0, parse("(x + 1)^(1/3)").evaluate(7.0), TOLERANCE);
            assertEquals(-1.0, parse("sin(x)^(1/3)").evaluate(-Math.PI / 2), TOLERANCE);
            assertEquals(32.0, parse("x^(5/3)").evaluate(8.0), 1e-12);
            assertEquals(-128.0, parse("x^(7/3)").evaluate(-8.0), 1e-12);
            assertEquals(1.0 / 32, parse("x^(-5/3)").evaluate(8.0), 1e-12);
        }

        @Test
        void fractionWithDenominatorTwoIsASquareRoot() {
            assertEquals(8.0, assertInstanceOf(SquareRootFunction.class, parse("x^1.5")).evaluate(4.0), TOLERANCE);
            assertEquals(8.0, assertInstanceOf(SquareRootFunction.class, parse("x^(3/2)")).evaluate(4.0), TOLERANCE);
            assertEquals(3.0, assertInstanceOf(SquareRootFunction.class, parse("x^(2/4)")).evaluate(9.0), TOLERANCE);
            assertTrue(Double.isNaN(parse("x^(3/2)").evaluate(-4.0)));
        }

        @Test
        void negativeFractionPowerIsOneOverTheRoot() {
            final RationalFunction f = assertInstanceOf(RationalFunction.class, parse("x^(-1/3)"));
            assertInstanceOf(RadicalFunction.class, f.getDenominator());
            assertEquals(0.5, f.evaluate(8.0), TOLERANCE);
            assertEquals(0.25, parse("x^-0.5").evaluate(16.0), TOLERANCE);
            assertEquals(0.25, parse("x^(-2/3)").evaluate(8.0), TOLERANCE);
        }

        @Test
        void negativeFractionPowerOfZeroThrows() {
            final ParseException e = error("(x - x)^(-1/3)");
            assertEquals(0, e.getIndex());
            assertTrue(e.getMessage().startsWith("Division by zero"));
        }

        @Test
        void largestRootIndexAndLargePowersUnderARoot() {
            final RadicalFunction f = assertInstanceOf(RadicalFunction.class, parse("x^(1/100)"));
            assertEquals(100.0, f.getRootIndex());
            assertEquals(2.0, f.evaluate(Math.pow(2, 100)), TOLERANCE);
            final double expected = Math.pow(1.001, 99_999.0 / 100);
            assertEquals(expected, parse("x^(99999/100)").evaluate(1.001), 1e-9 * expected);
            assertEquals(1.0, parse("sin(x)^(1000/3)").evaluate(Math.PI / 2), TOLERANCE);
        }

        @Test
        void everyFractionInLowestTermsIsReadWithItsDenominatorAsTheRoot() {
            for (int q = 2; q <= UnivariateBuilder.MAX_ROOT_INDEX; q++) {
                for (int p = 1; p <= 200; p++) {
                    if (java.math.BigInteger.valueOf(p).gcd(java.math.BigInteger.valueOf(q)).intValue() == 1) {
                        final RadicalFunction f = assertInstanceOf(RadicalFunction.class, parse("x^(" + p + "/" + q + ")"));
                        assertEquals(q, f.getRootIndex(), p + "/" + q);
                    }
                }
            }
        }

        @Test
        void writtenFractionPowersAreReadBack() {
            for (final String text : new String[] {"x^(1/3)", "(x^2 - 2)^(1/5)", "x^(-1/3)"}) {
                final UnivariateFunction f = parse(text);
                final UnivariateFunction again = parse(FormulaWriter.text(f));
                for (final double x : new double[] {-3.5, 2.0, 7.25}) {
                    assertEquals(f.evaluate(x), again.evaluate(x), TOLERANCE);
                }
            }
        }

        @Test
        void positiveConstantToAFunction() {
            final ExponentialFunction f = assertInstanceOf(ExponentialFunction.class, parse("2^x"));
            assertEquals(2.0, f.getBase());
            assertEquals(8.0, f.evaluate(3.0), TOLERANCE);
            assertEquals(Math.E, assertInstanceOf(ExponentialFunction.class, parse("e^(2x)")).getBase());
        }

        @Test
        void constantPowers() {
            assertEquals(8.0, parse("2^3").evaluate(0.0));
            assertEquals(4, error("x + 0^-1").getIndex());
        }

        @ParameterizedTest
        @ValueSource(strings = {"x^x", "(-2)^x", "0^x", "x^0.123", "x^(1/101)", "sin(x)^(1003/3)", "x^3000000000", "sin(x)^1001"})
        void powersThatOneVariableTypesCannotHoldThrow(final String text) {
            final ParseException e = error(text);
            assertEquals(0, e.getIndex());
            assertTrue(e.getMessage().startsWith("A function of one variable can't hold " + text + ": "));
            assertTrue(e.getMessage().contains("; Functions.parse can at index 0"));
        }

        @Test
        void largestPowerOfAFunctionThatIsNotAPolynomial() {
            final UnivariateFunction f = parse("sin(x)^1000");
            assertEquals(Math.pow(Math.sin(1.5), 1000), f.evaluate(1.5), 1e-12);
        }
    }

    @Nested
    class LargeInputs {

        @Test
        @Timeout(10)
        void highPowerOfAPolynomial() {
            final PolynomialFunction p = assertInstanceOf(PolynomialFunction.class, parse("(x + 1)^200"));
            assertEquals(Math.pow(2, 200), p.evaluate(1.0), Math.pow(2, 200) * 1e-12);
        }

        @Test
        @Timeout(10)
        void polynomialOfTenThousandTerms() {
            final StringBuilder text = new StringBuilder("1");
            for (int i = 1; i < 10_000; i++) {
                text.append(" + x^").append(i % 7);
            }
            assertEquals(10_000.0, assertInstanceOf(PolynomialFunction.class, parse(text.toString())).evaluate(1.0));
        }

        @Test
        @Timeout(10)
        void sumOfTwoThousandTerms() {
            final ComplexFunction f = assertInstanceOf(ComplexFunction.class,
                    parse("sin(x)^2 + cos(x)^2 + ".repeat(1_000) + "0"));
            assertEquals(2_000, f.getFunctions().size());
            assertEquals(1_000.0, f.evaluate(0.3), 1e-9);
        }
    }
}
