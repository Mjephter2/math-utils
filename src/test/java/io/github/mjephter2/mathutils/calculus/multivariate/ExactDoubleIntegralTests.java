package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExactDoubleIntegralTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final ExactNumber ROOT2 = ExactNumber.of(2).sqrt().orElseThrow();
    private static final ExactNumber ROOT3 = ExactNumber.of(3).sqrt().orElseThrow();
    private static final ExactNumber ROOT8 = ExactNumber.of(8).sqrt().orElseThrow();

    private static Optional<String> integral(final String text, final long x0, final long x1, final long y0,
                                             final long y1) {
        return MultivariateIntegrals.exactDoubleIntegral(Functions.parse(text), X, ExactNumber.of(x0),
                ExactNumber.of(x1), Y, ExactNumber.of(y0), ExactNumber.of(y1)).map(ExactNumber::toString);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 - y^2 | -2 | 2 | -2 | 2 | 0",
        "x^2 + y^2 | 0 | 1 | 0 | 1 | 2/3",
        "x*y | 0 | 1 | 0 | 2 | 1",
        "x y^2 + 1/2 | 0 | 3 | -1 | 1 | 6",
        "(x + y/3)^2 | 0 | 1 | 0 | 1 | 29/54",
        "(x - y)^3 | 0 | 2 | 0 | 1 | 3/2",
        "2 | 0 | 3 | 1 | 2 | 6",
        "x/4 | 0 | 2 | 0 | 1 | 1/2",
        "0.25 x | 0 | 2 | 0 | 1 | 1/2",
        "y | -1 | 1 | 0 | 2 | 4",
        "(x^2 + 1)(y - 1) | 0 | 3 | 0 | 2 | 0",
        "x^2 - 2x y + y^2 - (x - y)^2 | -5 | 5 | -5 | 5 | 0",
    })
    void integratesPolynomialsExactly(final String text, final long x0, final long x1, final long y0, final long y1,
                                      final String expected) {
        assertEquals(Optional.of(expected), integral(text, x0, x1, y0, y1));
    }

    @Test
    void agreesWithTheNumericIntegral() {
        final String text = "3x^3 y - 2x y^2 + x^2/7 - 5";
        final double exact = MultivariateIntegrals.exactDoubleIntegral(Functions.parse(text), X, ExactNumber.of(-1),
                ExactNumber.of(2), Y, ExactNumber.fraction(1, 2), ExactNumber.of(3)).orElseThrow().doubleValue();
        final double numeric = MultivariateIntegrals.doubleIntegral(Functions.parse(text), X, -1, 2, Y, 0.5, 3);
        assertEquals(numeric, exact, 1e-6);
    }

    @Test
    void keepsSquareRootsInTheBounds() {
        assertEquals(Optional.of(ROOT2.multiply(ExactNumber.of(2))),
                MultivariateIntegrals.exactDoubleIntegral(Functions.parse("x"), X, ExactNumber.ZERO,
                        ROOT2, Y, ExactNumber.ZERO, ROOT8));
    }

    @Test
    void givesNothingForTwoDifferentSquareRoots() {
        assertEquals(Optional.empty(), MultivariateIntegrals.exactDoubleIntegral(Functions.parse("x + y"), X,
                ExactNumber.ZERO, ROOT2, Y, ExactNumber.ZERO,
                ROOT3));
    }

    @ParameterizedTest
    @CsvSource({"sin(x) y", "x e^y", "pi x", "1/(x + 1)", "sqrt(x) + y", "x^-1 + y"})
    void givesNothingForOtherFunctions(final String text) {
        assertEquals(Optional.empty(), integral(text, 1, 2, 1, 2));
    }

    @Test
    void checksTheVariables() {
        final ExactNumber one = ExactNumber.ONE;
        assertThrows(IllegalArgumentException.class, () -> MultivariateIntegrals.exactDoubleIntegral(
                Functions.parse("x"), X, one, one, X, one, one));
        assertThrows(IllegalArgumentException.class, () -> MultivariateIntegrals.exactDoubleIntegral(
                Functions.parse("x + z"), X, one, one, Y, one, one));
        assertEquals(Optional.of(ExactNumber.ZERO), MultivariateIntegrals.exactDoubleIntegral(
                Functions.parse("y + z"), Y, one, one, Z, one, one));
    }

    @Test
    void rejectsNulls() {
        final ExactNumber one = ExactNumber.ONE;
        final var f = Functions.parse("x");
        assertThrows(NullPointerException.class, () -> MultivariateIntegrals.exactDoubleIntegral(null, X, one, one, Y, one, one));
        assertThrows(NullPointerException.class, () -> MultivariateIntegrals.exactDoubleIntegral(f, null, one, one, Y, one, one));
        assertThrows(NullPointerException.class, () -> MultivariateIntegrals.exactDoubleIntegral(f, X, null, one, Y, one, one));
        assertThrows(NullPointerException.class, () -> MultivariateIntegrals.exactDoubleIntegral(f, X, one, null, Y, one, one));
        assertThrows(NullPointerException.class, () -> MultivariateIntegrals.exactDoubleIntegral(f, X, one, one, null, one, one));
        assertThrows(NullPointerException.class, () -> MultivariateIntegrals.exactDoubleIntegral(f, X, one, one, Y, null, one));
        assertThrows(NullPointerException.class, () -> MultivariateIntegrals.exactDoubleIntegral(f, X, one, one, Y, one, null));
    }

    @Test
    @Timeout(5)
    void integratesAHighPowerQuickly() {
        // (x + y)^30 over the unit square is (2^32 - 2)/(31·32).
        assertEquals(Optional.of(ExactNumber.fraction((1L << 32) - 2, 31 * 32).toString()),
                integral("(x + y)^30", 0, 1, 0, 1));
    }
}
