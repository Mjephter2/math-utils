package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link NumberStrings#gcdWithSteps}, the gcd with the steps of Euclid's algorithm. */
class NumberStringsGcdStepsTests {

    private static List<String> rules(final List<Step> steps) {
        return steps.stream().map(Step::rule).toList();
    }

    @Test
    void dividesUntilTheRemainderIsZero() {
        final Solution<String> solution = NumberStrings.gcdWithSteps("1071", "462");
        assertEquals("21", solution.result());
        final List<Step> steps = solution.steps();
        assertEquals(List.of("gcd.divide", "gcd.divide", "gcd.divide", "gcd.last"), rules(steps));
        assertEquals("1071 = 2 \\cdot 462 + 147", steps.get(0).latex());
        assertEquals(Map.of("a", "1071", "b", "462", "quotient", "2", "remainder", "147"), steps.get(0).values());
        assertEquals(List.of("a", "b", "quotient", "remainder"), List.copyOf(steps.get(0).values().keySet()));
        assertEquals("462 = 3 \\cdot 147 + 21", steps.get(1).latex());
        assertEquals("147 = 7 \\cdot 21 + 0", steps.get(2).latex());
        assertEquals("\\gcd(1071, 462) = 21", steps.get(3).latex());
        assertEquals(Map.of("gcd", "21"), steps.get(3).values());
        assertEquals("Divide 1071 by 462: 1071 = 2 · 462 + 147. A number that divides both 1071 and 462 also divides "
                + "the remainder 147, and the other way round, so the gcd of 1071 and 462 is the gcd of 462 and 147.",
                Explanations.of(steps.get(0)));
        assertEquals("The remainder is 0, so the last number divided by, 21, is the gcd.", Explanations.of(steps.get(3)));
    }

    @Test
    void startsWithTheLargerNumber() {
        final List<Step> steps = NumberStrings.gcdWithSteps("462", "1071").steps();
        assertEquals("1071 = 2 \\cdot 462 + 147", steps.get(0).latex());
        assertEquals("\\gcd(462, 1071) = 21", steps.get(3).latex());
    }

    @Test
    void equalNumbersTakeOneDivision() {
        final Solution<String> solution = NumberStrings.gcdWithSteps("12", "12");
        assertEquals("12", solution.result());
        assertEquals(List.of("12 = 1 \\cdot 12 + 0", "\\gcd(12, 12) = 12"), solution.steps().stream().map(Step::latex).toList());
    }

    @Test
    void dropsTheSigns() {
        final Solution<String> solution = NumberStrings.gcdWithSteps("-48", "18");
        assertEquals("6", solution.result());
        final Step first = solution.steps().get(0);
        assertEquals("gcd.ignoreSigns", first.rule());
        assertEquals("\\gcd(-48, 18) = \\gcd(48, 18)", first.latex());
        assertEquals("A number and its negative have the same divisors, so drop the signs: the gcd of -48, 18 is the gcd "
                + "of 48, 18.", Explanations.of(first));
        assertEquals("48 = 2 \\cdot 18 + 12", solution.steps().get(1).latex());
    }

    @Test
    void zeroIsNotNegative() {
        assertEquals(List.of("gcd.zero"), rules(NumberStrings.gcdWithSteps("-0", "5").steps()));
    }

    @Test
    void zeroAndANumber() {
        final Solution<String> solution = NumberStrings.gcdWithSteps("0", "35");
        assertEquals("35", solution.result());
        assertEquals("\\gcd(0, 35) = 35", solution.steps().get(0).latex());
        assertEquals("Every whole number divides 0, so the gcd of 0 and 35 is 35.", Explanations.of(solution.steps().get(0)));
        assertEquals("35", NumberStrings.gcdWithSteps("35", "0").result());
        assertEquals("0", NumberStrings.gcdWithSteps("0", "0").result());
    }

    @Test
    void oneNumber() {
        final Solution<String> solution = NumberStrings.gcdWithSteps("-15");
        assertEquals("15", solution.result());
        assertEquals(List.of("gcd.ignoreSigns", "gcd.single"), rules(solution.steps()));
        assertEquals("\\gcd(15) = 15", solution.steps().get(1).latex());
        assertEquals("The gcd of one number is that number, 15.", Explanations.of(solution.steps().get(1)));
    }

    @Test
    void severalNumbersTwoAtATime() {
        final Solution<String> solution = NumberStrings.gcdWithSteps("84", "36", "120");
        assertEquals("12", solution.result());
        final List<Step> steps = solution.steps();
        assertEquals(List.of("gcd.combine", "gcd.combine"), rules(steps));
        assertEquals("\\gcd(84, 36) = 12", steps.get(0).latex());
        assertEquals(Map.of("soFar", "84", "next", "36", "gcd", "12"), steps.get(0).values());
        assertEquals(List.of("gcd.divide", "gcd.divide", "gcd.last"), rules(steps.get(0).substeps()));
        assertEquals("\\gcd(12, 120) = 12", steps.get(1).latex());
        assertEquals("120 = 10 \\cdot 12 + 0", steps.get(1).substeps().get(0).latex());
        assertEquals("Find the gcd two numbers at a time: the gcd of 84 and 36 is 12.", Explanations.of(steps.get(0)));
    }

    @Test
    void stopsOnceTheGcdIsOne() {
        final Solution<String> solution = NumberStrings.gcdWithSteps("9", "4", "100", "250");
        assertEquals("1", solution.result());
        assertEquals(List.of("gcd.combine", "gcd.one"), rules(solution.steps()));
        assertEquals("\\gcd(1, 100, 250) = 1", solution.steps().get(1).latex());
        assertEquals("The gcd so far is 1, and no number larger than 1 divides 1, so the gcd stays 1 whatever 100, 250 are.",
                Explanations.of(solution.steps().get(1)));
    }

    @Test
    void agreesWithGcd() {
        final String[][] cases = {{"270", "192"}, {"17", "5"}, {"1", "1"}, {"0", "7", "14"}, {"-6", "-9", "-15"},
            {"123456789012345678901234567890", "987654321098765432109876543210"}};
        for (final String[] numbers : cases) {
            assertEquals(NumberStrings.gcd(numbers), NumberStrings.gcdWithSteps(numbers).result(), String.join(",", numbers));
        }
    }

    @Test
    @Timeout(10)
    void consecutiveFibonacciNumbersTakeTheMostSteps() {
        // Euclid needs the most divisions on neighbouring Fibonacci numbers: F(1001) and F(1000)
        // (209 digits) take 999 divisions, all but the last with quotient 1
        String previous = "0";
        String current = "1";
        for (int i = 1; i < 1001; i++) {
            final String next = NumberStrings.add(previous, current);
            previous = current;
            current = next;
        }
        final Solution<String> solution = NumberStrings.gcdWithSteps(current, previous);
        assertEquals("1", solution.result());
        assertEquals(1000, solution.steps().size());
        assertTrue(solution.steps().subList(0, 998).stream().allMatch(s -> s.values().get("quotient").equals("1")));
    }

    @Test
    @Timeout(10)
    void manyLargeNumbers() {
        final String[] numbers = new String[200];
        for (int i = 0; i < numbers.length; i++) {
            numbers[i] = NumberStrings.multiply("7".repeat(100), String.valueOf(i + 2));
        }
        final Solution<String> solution = NumberStrings.gcdWithSteps(numbers);
        assertEquals("7".repeat(100), solution.result());
        assertEquals(199, solution.steps().size());
    }

    @Test
    void rejectsMissingOrBadNumbers() {
        assertThrows(NullPointerException.class, () -> NumberStrings.gcdWithSteps((String[]) null));
        assertThrows(IllegalArgumentException.class, NumberStrings::gcdWithSteps);
        assertThrows(NumberFormatException.class, () -> NumberStrings.gcdWithSteps("12", "1.5"));
    }
}
