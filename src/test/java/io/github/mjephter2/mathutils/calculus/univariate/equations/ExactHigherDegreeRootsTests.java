package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.Map;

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
            // nothing exact left over: no rational root, and not of a form solved exactly
            "x^5 - x - 1 = 0; {1.1673039782614185}",
            "x^4 - 4x^2 + 1 = 0; {-1.9318516525781364, -0.5176380902050415, 0.5176380902050415, 1.9318516525781364}",
            "x^4 - x^3 - 4x^2 + x + 1 = 0; {-1.618033988749895, -0.4142135623730951, 0.6180339887498949, 2.414213562373095}",
            // a coefficient that is not known exactly
            "x^3 = pi; {1.4645918875615234}",
            "pi x^3 = 0; {0.0 (×3)}",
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
