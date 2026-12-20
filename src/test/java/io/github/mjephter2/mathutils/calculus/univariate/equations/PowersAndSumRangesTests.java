package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactLogarithm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Solution;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for powers set equal to a number, such as e^x = 2 giving x = ln(2), for sums of powers of
 * the same base, and for the exact ranges of sums found from where their slope is 0, such as
 * e^x - 2x with the range [2 - 2ln(2), ∞).
 */
class PowersAndSumRangesTests {

    private static String solve(final String left, final double right) {
        return GeneralEquation.builder().leftSide(Functions.parseUnivariate(left))
                .rightSide(new ConstantFunction("c", right)).build().solve().toString();
    }

    private static String rangeOf(final String text) {
        final UnivariateFunction function = Functions.parseUnivariate(text);
        return function.getRange().toString(function.exactRangeValues());
    }

    private static ExactValue ln(final long value) {
        return ExactLogarithm.ln(ExactNumber.of(value)).orElseThrow();
    }

    @Nested
    class PowerEqualsANumber {

        @ParameterizedTest
        @CsvSource(delimiter = ';', value = {
                "e^x; 2; {ln(2)}",
                "e^(-2x); 2; {-ln(2)/2}",
                "e^(x + 1); 2; {ln(2) - 1}",
                "e^(2x - 3); 5; {(ln(5) + 3)/2}",
                "e^(x/3); 4; {6ln(2)}",
                "e^x; 0.3333333333333333; {-ln(3)}",
                "e^x; 2.5; {ln(5/2)}",
                "e^x; 1; {0}",
                "e^(x^2); 2.718281828459045; {-1, 1}",
                "2^x; 8; {3}",
                "2^(x - 1); 0.25; {-1}",
                "e^x; 0; ∅",
                "e^x; -1; ∅",
                // a number times a power is the power alone
                "3e^x; 6; {ln(2)}",
                "-e^(2x); -3; {ln(3)/2}",
                "2ln(x); 4; {e^2}",
                "2sqrt(x); 6; {9}"})
        void givesExactRoots(final String left, final double right, final String expected) {
            assertEquals(expected, solve(left, right));
        }

        @Test
        void givesDecimalsWhenTheLogarithmIsNotKnownExactly() {
            // log₂(3) is not a fraction, and x² = ln(2) has no exact roots
            assertEquals(Math.log(3) / Math.log(2), solveRoot("2^x", 3), 1e-12);
            assertEquals(Math.sqrt(Math.log(2)), solveRoot("e^(x^2)", 2), 1e-12);
        }

        private double solveRoot(final String left, final double right) {
            return GeneralEquation.builder().leftSide(Functions.parseUnivariate(left))
                    .rightSide(new ConstantFunction("c", right)).build().solve().roots().keySet().stream()
                    .filter(root -> root > 0).findFirst().orElseThrow();
        }

        @Test
        void givesDecimalsWhenANumberIsNotAFraction() {
            // e^x = π, e^(πx) = 2 and e^(x + π) = 2
            assertEquals(Math.log(Math.PI), solveRoot("e^x", Math.PI), 1e-12);
            assertEquals(Math.log(2) / Math.PI, solveRoot("e^(pi x)", 2), 1e-12);
            assertEquals(Math.log(2) - Math.PI, GeneralEquation.builder().leftSide(Functions.parseUnivariate("e^(x + pi)"))
                    .rightSide(new ConstantFunction("c", 2)).build().solve().roots().keySet().iterator().next(), 1e-12);
        }

        @Test
        void equationsWithAPowerAndAnotherFunctionAreNotSolved() {
            final UnivariateFunction power = Functions.parseUnivariate("e^x");
            final UnivariateFunction negative = ExponentialFunction.builder().funcName("b").varName("x").base(-2)
                    .exponent(new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "p", "x"))
                    .build();
            for (final UnivariateFunction[] sides : new UnivariateFunction[][] {
                    {power, Functions.parseUnivariate("x")}, {Functions.parseUnivariate("x"), power},
                    {Functions.parseUnivariate("ln(x)"), power}, {new ConstantFunction("c", 2), negative}}) {
                assertThrows(UnsupportedOperationException.class,
                        () -> GeneralEquation.builder().leftSide(sides[0]).rightSide(sides[1]).build().solve());
            }
        }

        @Test
        void numberEqualsANumberTimesAPower() {
            assertEquals("{ln(2)}", GeneralEquation.builder().leftSide(new ConstantFunction("c", 6))
                    .rightSide(Functions.parseUnivariate("3e^x")).build().solve().toString());
        }

        @Test
        void numberOnTheLeft() {
            final ExponentialFunction power = ExponentialFunction.builder().funcName("e").varName("x").base(Math.E)
                    .exponent(new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "p", "x"))
                    .build();
            assertEquals("{ln(2)}", GeneralEquation.builder().leftSide(new ConstantFunction("c", 2)).rightSide(power)
                    .build().solve().toString());
        }

        @Test
        void powersOfBasesThatAreNotAbovePositiveOrOneAreNotSolved() {
            for (final double base : new double[] {-2, 0, 1}) {
                final ExponentialFunction power = ExponentialFunction.builder().funcName("b").varName("x").base(base)
                        .exponent(new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "p", "x"))
                        .build();
                assertThrows(UnsupportedOperationException.class, () -> GeneralEquation.builder().leftSide(power)
                        .rightSide(new ConstantFunction("c", 2)).build().solve());
            }
        }

        @Test
        void productOfTwoFunctionsIsNotIsolated() {
            assertThrows(UnsupportedOperationException.class, () -> solve("x ln(x)", 2));
        }
    }

    @Nested
    class PowerEqualsANumberSteps {

        /** {@return each step of solving the equation as "rule | LaTeX"} */
        private List<String> steps(final String equation) {
            return Functions.solveEquationWithSteps(equation).steps().stream()
                    .map(step -> step.rule() + " | " + step.latex()).toList();
        }

        @Test
        void takesTheNaturalLogarithmOfAPowerOfE() {
            assertEquals(List.of("power.takeLog | x = \\ln\\left(5\\right)", "power.solveExponent | x \\in \\{\\ln 5\\}"),
                    steps("exp(x) = 5"));
        }

        @Test
        void takesTheLogarithmToTheBaseOfThePower() {
            assertEquals(List.of("power.takeLog | x = \\log_{2}\\left(8\\right)", "power.solveExponent | x \\in \\{3\\}"),
                    steps("2^x = 8"));
            assertEquals("2", Functions.solveEquationWithSteps("2^x = 8").steps().get(0).values().get("base"));
        }

        @Test
        void readsAPowerOnTheRightSide() {
            assertEquals(List.of("power.takeLog | x - 1 = \\ln\\left(5\\right)", "power.solveExponent | x \\in \\{\\ln 5 + 1\\}"),
                    steps("5 = e^(x - 1)"));
        }

        @Test
        void isolatesAPowerTimesANumberFirst() {
            assertEquals(List.of("equation.isolate | e^{2x} = 2", "power.takeLog | 2x = \\ln\\left(2\\right)",
                    "power.solveExponent | x \\in \\{\\frac{\\ln 2}{2}\\}"), steps("3e^(2x) = 6"));
        }

        @Test
        void solvesAPolynomialExponent() {
            assertEquals(List.of("power.takeLog | x^{2} = \\log_{10}\\left(100\\right)",
                    "power.solveExponent | x \\in \\{-\\sqrt{2}, \\sqrt{2}\\}"), steps("10^(x^2) = 100"));
        }

        @Test
        void saysAPowerNeverEqualsANegativeNumber() {
            assertEquals(List.of("equation.neverTrue | 2^{x} = -4"), steps("2^x = -4"));
            assertEquals(List.of("equation.neverTrue | e^{x} = -1"), steps("e^x = -1"));
        }

        @Test
        void writesAnExponentThatIsNotAPolynomialAsText() {
            final ExponentialFunction power = ExponentialFunction.builder().funcName("p").varName("x").base(Math.E)
                    .exponent(Functions.parseUnivariate("sqrt(x)")).build();
            final Solution<EquationSolution> solution = GeneralEquation.builder().leftSide(power)
                    .rightSide(new ConstantFunction("c", -1)).build().solveWithSteps();
            assertEquals("equation.neverTrue", solution.steps().get(0).rule());
            assertEquals("e^{" + power.getExponent() + "} = -1", solution.steps().get(0).latex());
        }

        @Test
        void solvesAPowerOfALongPolynomialQuickly() {
            final StringBuilder exponent = new StringBuilder("x");
            for (int i = 2; i <= 40; i++) {
                exponent.append(" + x^").append(i);
            }
            final String equation = "e^(" + exponent + ") = 1";
            assertTimeoutPreemptively(Duration.ofSeconds(10), () -> assertEquals("power.solveExponent",
                    Functions.solveEquationWithSteps(equation).steps().get(1).rule()));
        }
    }

    @Nested
    class SumsOfPowers {

        @ParameterizedTest
        @CsvSource(delimiter = ';', value = {
                // e^x·(1 - e^(-2x)) is 0 where e^(-2x) = 1
                "e^x - e^(-x); {0}",
                "e^(2x) - 2e^x; {ln(2)}",
                "2e^x - e^(-x); {-ln(2)/2}",
                "e^(x^2) - e^(2x); {0, 2}",
                "e^x + e^(-x); ∅"})
        void takeOutAPowerOfTheSameBase(final String sum, final String expected) {
            assertEquals(expected, solve(sum, 0));
        }

        @Test
        void powersOfDifferentBasesAreNotTakenOut() {
            assertThrows(UnsupportedOperationException.class, () -> solve("e^x - 2^x", 0));
            assertThrows(UnsupportedOperationException.class, () -> solve("x e^x + x ln(x)", 0));
        }
    }

    @Nested
    class RangesOfSums {

        @ParameterizedTest
        @CsvSource(delimiter = ';', value = {
                "e^x - 2x; [2 - 2ln(2), ∞)",
                "e^x - 3x; [3 - 3ln(3), ∞)",
                "e^(-x/2) + x; [2 - 2ln(2), ∞)",
                "2e^x + e^(-x); [2√2, ∞)",
                "e^x + e^(-x); [2, ∞)",
                "e^x - x; [1, ∞)",
                "x + e^(-x); [1, ∞)",
                "x - ln(x); [1, ∞)",
                "x^2 - 2ln(x); [1, ∞)",
                "x ln(x) - x; [-1, ∞)",
                "e^x - e^(-x); (-∞, ∞)",
                "x + 1/x; (-∞, -2] ∪ [2, ∞)"})
        void areExact(final String sum, final String expected) {
            assertEquals(expected, rangeOf(sum));
        }

        @Test
        void growthOfAPowerOfTwoIsFoundAtInfinity() {
            // 2^x - x is least where 2^x·ln(2) = 1, at about 0.5288; 2^x only runs past the largest double from x = 1024 on
            final UnivariateFunction function = Functions.parseUnivariate("2^x - x");
            final double turning = -Math.log(Math.log(2)) / Math.log(2);
            assertEquals(Math.pow(2, turning) - turning, function.getRange().infimum(), 1e-9);
            assertEquals(Double.POSITIVE_INFINITY, function.getRange().supremum());
        }

        @Test
        void sumsWhoseSlopeIsNotSolvedAreNotKnown() {
            assertThrows(UnsupportedOperationException.class, () -> Functions.parseUnivariate("sin(x) + x").getRange());
            assertThrows(UnsupportedOperationException.class, () -> Functions.parseUnivariate("sin(x) + x").exactRangeValues());
        }

        @Test
        void largeInputsAreQuick() {
            assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
                assertEquals("[1, ∞)", rangeOf("e^(50x) - 50x"));
                assertEquals("[1000 - 3000ln(10), ∞)", rangeOf("e^x - 1000x"));
            });
        }
    }

    @Nested
    class PowersAtLogarithms {

        @Test
        void powersOfEAtALogarithmAreFractionsOrRoots() {
            assertEquals(Optional.of(ExactNumber.of(2)), Functions.parseUnivariate("e^x").exactValueAt(ln(2)));
            assertEquals(Optional.of(ExactNumber.of(0.25)), Functions.parseUnivariate("e^(-2x)").exactValueAt(ln(2)));
            assertEquals("√2", Functions.parseUnivariate("e^(x/2)").exactValueAt(ln(2)).orElseThrow().toString());
            assertEquals("2 - 2ln(2)", Functions.parseUnivariate("e^x - 2x").exactValueAt(ln(2)).orElseThrow().toString());
        }

        @Test
        void otherPowersAtALogarithmAreNotKnown() {
            final ExactValue onePlusLn2 = ((ExactLogarithm) ln(2)).add(ExactNumber.ONE);
            assertTrue(Functions.parseUnivariate("e^x").exactValueAt(onePlusLn2).isEmpty());
            assertTrue(Functions.parseUnivariate("2^x").exactValueAt(ln(2)).isEmpty());
            assertTrue(Functions.parseUnivariate("e^(x^2)").exactValueAt(ln(2)).isEmpty());
        }

        @Test
        void powersWithANumberExponentAtALogarithm() {
            final ExponentialFunction eight = ExponentialFunction.builder().funcName("b").varName("x").base(2)
                    .exponent(new ConstantFunction("c", 3)).build();
            assertEquals(Optional.of(ExactNumber.of(8)), eight.exactValueAt(ln(2)));
            final ExponentialFunction irrational = ExponentialFunction.builder().funcName("b").varName("x").base(2)
                    .exponent(new ConstantFunction("c", Math.sqrt(2))).build();
            assertTrue(irrational.exactValueAt(ln(2)).isEmpty());
        }

        @Test
        void powersAtANumberAreAsBefore() {
            assertEquals(Optional.of(ExactNumber.of(8)), Functions.parseUnivariate("2^x").exactValueAt((ExactValue) ExactNumber.of(3)));
        }
    }
}
