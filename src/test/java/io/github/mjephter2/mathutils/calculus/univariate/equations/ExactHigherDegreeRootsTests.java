package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that an equation between polynomials of degree 3 or more gives its roots exactly when its
 * coefficients are known exactly: rational roots, then the roots of what is left.
 */
class ExactHigherDegreeRootsTests {

    private static String solve(final String equation) {
        return Functions.parseEquation(equation).solve().toString();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // rational roots only
            "x^3 - 6x^2 + 11x - 6 = 0; {1, 2, 3}",
            "x^3 = -8; {-2}",
            "(x - 1)^3 = 0; {1 (×3)}",
            "2x^3 - 3x^2 + 1 = 0; {-1/2, 1 (×2)}",
            "x^4 - 5x^2 + 4 = 0; {-2, -1, 1, 2}",
            "x^3 - x^2 = 0; {0 (×2), 1}",
            "6x^3 - 11x^2 + 6x - 1 = 0; {1/3, 1/2, 1}",
            // rational roots, then a quadratic
            "x^3 - 2x = 0; {-√2, 0, √2}",
            "x^3 - 2x^2 - 2x + 4 = 0; {-√2, √2, 2}",
            "x^4 - 3x^2 + 2 = 0; {-√2, -1, 1, √2}",
            "x^3 - x^2 - x - 2 = 0; {2}",
            "x^4 - 2x^3 = 0; {0 (×3), 2}",
            // rational roots, then a linear part
            "x^3 + x^2 - x - 1 = 0; {-1 (×2), 1}",
            // a·xⁿ + c
            "x^3 = 2; {2^(1/3)}",
            "x^3 + 2 = 0; {-2^(1/3)}",
            "x^4 = 2; {-2^(1/4), 2^(1/4)}",
            "x^4 = 9; {-√3, √3}",
            "2x^3 = 1; {(1/2)^(1/3)}",
            "x^4 + 1 = 0; ∅",
            "x^5 - 2x^2 = 0; {0 (×2), 2^(1/3)}",
            // a·x²ᵏ + b·xᵏ + c
            "x^4 - 5x^2 + 6 = 0; {-√3, -√2, √2, √3}",
            "x^6 - 3x^3 + 2 = 0; {1, 2^(1/3)}",
            "x^6 + 3x^3 + 2 = 0; {-2^(1/3), -1}",
            "x^8 - 5x^4 + 4 = 0; {-√2, -1, 1, √2}",
            "x^4 + 5x^2 + 6 = 0; ∅",
            // a product of factors with fractions as coefficients
            "x^4 - x^3 - 4x^2 + x + 1 = 0; {(-1 - √5)/2, 1 - √2, (-1 + √5)/2, 1 + √2}",
            "(x^2 - 2)(x^2 + x + 1) = 0; {-√2, √2}",
            "(x^2 - x - 1)(x^2 - 3)(x - 1) = 0; {-√3, (1 - √5)/2, 1, (1 + √5)/2, √3}",
            "(x^3 - 2)(x^2 - 2) = 0; {-√2, 2^(1/3), √2}",
            "(x^3 - 2)(x^2 + 1) = 0; {2^(1/3)}",
            "(x^2 + 1)(x^2 + x + 1) = 0; ∅",
            "x^4 + 1/2 x^3 + 1/6 x^2 - 5/6 x - 1/3 = 0; {(3 - √57)/12, (3 + √57)/12}",
            // repeated factors
            "(x^2 - 2)^2 (x^2 + x + 1) = 0; {-√2 (×2), √2 (×2)}",
            "(x^2 - 3)(x^2 - x - 1)^2 = 0; {-√3, (1 - √5)/2 (×2), (1 + √5)/2 (×2), √3}",
            // nothing exact left over: no rational root, and not of a form solved exactly
            "x^5 - x - 1 = 0; {1.1673039782614185}",
            "x^4 - 4x^2 + 1 = 0; {-1.9318516525781364, -0.5176380902050415, 0.5176380902050415, 1.9318516525781364}",
            // a coefficient that is not known exactly
            "x^3 = pi; {1.4645918875615234}",
            "pi x^3 = 0; {0 (×3)}",
            "x^3 = sqrt(2); {1.122462048309373}"})
    void rootsAreExactWherePossible(final String equation, final String expected) {
        assertEquals(expected, solve(equation));
    }

    @Test
    void exactRootsKeepTheirDoubles() {
        final EquationSolution solution = Functions.parseEquation("x^3 - 2x = 0").solve();
        assertEquals(Map.of(-Math.sqrt(2), 1, 0.0, 1, Math.sqrt(2), 1), solution.roots());
        assertEquals(3, solution.exactValues().size());
    }

    @Test
    void exactAndDecimalRootsAreListedTogether() {
        // (x - 1)(x⁴ - 4x² + 1) has the rational root 1 and four roots that are only decimals
        final EquationSolution solution = Functions.parseEquation("(x - 1)(x^4 - 4x^2 + 1) = 0").solve();
        assertEquals(5, solution.roots().size());
        assertEquals(1, solution.exactValues().size());
        assertEquals("1", solution.exactValues().get(1.0).toString());
    }

    @Test
    void aFactorWithoutExactRootsGivesDecimalsBesideTheExactRoots() {
        final EquationSolution solution = Functions.parseEquation("(x^2 - 2)(x^5 - x - 1)^2 = 0").solve();
        assertEquals(3, solution.roots().size());
        assertEquals("[-√2, √2]", solution.exactValues().values().toString());
        final double decimal = solution.roots().keySet().stream()
                .filter(root -> !solution.exactValues().containsKey(root)).findFirst().orElseThrow();
        assertEquals(1.1673039782614187, decimal, 1e-12);
        assertEquals(2, solution.roots().get(decimal));
    }

    @Test
    void rootsCloseTogetherAreCountedOnceEach() {
        // 1.38045.. is a simple root of the first factor, (5 - √5)/2 = 1.38196.. a double root of the last
        final EquationSolution solution =
                Functions.parseEquation("(x^4 - 5x^3 + 4x + 4)(x - 3)(x^2 - 5x + 5)^2 = 0").solve();
        assertEquals("[(5 - √5)/2, 3, (5 + √5)/2]", solution.exactValues().values().toString());
        assertEquals(List.of(1, 2, 1, 2, 1), List.copyOf(new TreeMap<>(solution.roots()).values()));
    }

    @Test
    void productsOfManyFactorsAreSolvedQuickly() {
        final String quadratics = IntStream.rangeClosed(3, 12).mapToObj(k -> "(x^2 - " + k + "x + 1)")
                .collect(Collectors.joining());
        final String cubics = IntStream.rangeClosed(3, 9).mapToObj(k -> "(x^3 - " + k + "x + 1)")
                .collect(Collectors.joining());
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals(20, Functions.parseEquation(quadratics + " = 0").solve().exactValues().size());
            final EquationSolution decimals = Functions.parseEquation(cubics + " = 0").solve();
            assertEquals(21, decimals.roots().size());
            assertEquals(Set.of(1), Set.copyOf(decimals.roots().values()));
        });
    }

    @Test
    void highDegreesAreSolvedQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals("{-1, 1}", solve("x^200 - 1 = 0"));
            assertEquals("{-3^(1/60), 3^(1/60)}", solve("x^60 = 3"));
            assertEquals("{-2^(1/50), -1, 1, 2^(1/50)}", solve("x^100 - 3x^50 + 2 = 0"));
            assertEquals("{1/2, 1, 3/2, 2, 5/2, 3}",
                    solve("(2x - 1)(x - 1)(2x - 3)(x - 2)(2x - 5)(x - 3) = 0"));
        });
    }
}
