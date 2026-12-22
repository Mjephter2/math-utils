package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static io.github.mjephter2.mathutils.calculus.univariate.equations.LinearEquationStepsTests.polynomial;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link PolynomialEquation#solveComplex()}: exact and numeric roots of any degree.
 */
class PolynomialComplexRootsTests {

    private static ComplexSolution solve(final PolynomialFunction left) {
        return new PolynomialEquation(left, polynomial(0)).solveComplex();
    }

    private static ComplexSolution solve(final String left) {
        return solve((PolynomialFunction) Functions.parseUnivariate(left));
    }

    private static int count(final ComplexSolution solution) {
        return solution.roots().values().stream().mapToInt(Integer::intValue).sum();
    }

    /** The coefficients, highest first, of the product of two polynomials given the same way. */
    private static double[] product(final double[] p, final double... q) {
        final double[] product = new double[p.length + q.length - 1];
        for (int i = 0; i < p.length; i++) {
            for (int j = 0; j < q.length; j++) {
                product[i + j] += p[i] * q[j];
            }
        }
        return product;
    }

    /** Checks that each root makes the polynomial 0, relative to the size of its terms there. */
    private static void assertRootsSolve(final double[] highToLow, final ComplexSolution solution) {
        for (final ComplexNumber root : solution.roots().keySet()) {
            double re = 0;
            double im = 0;
            double scale = 0;
            for (final double coefficient : highToLow) {
                final double next = re * root.real() - im * root.imaginary() + coefficient;
                im = re * root.imaginary() + im * root.real();
                re = next;
                scale = scale * root.modulus() + Math.abs(coefficient);
            }
            assertTrue(Math.hypot(re, im) <= 1e-12 * scale, () -> root + " is not a root");
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^2 + 1; {-i, i}",
            "x^3 - 8; {-1 - i√3, -1 + i√3, 2}",
            "x^3 + 8; {-2, 1 - i√3, 1 + i√3}",
            "x^3 - 2; {-2^(1/3)/2 - i·√3·2^(1/3)/2, -2^(1/3)/2 + i·√3·2^(1/3)/2, 2^(1/3)}",
            "x^4 - 1; {-1, -i, i, 1}",
            "x^4 + 1; {-√2/2 - i√2/2, -√2/2 + i√2/2, √2/2 - i√2/2, √2/2 + i√2/2}",
            "x^4 + 4; {-1 - i, -1 + i, 1 - i, 1 + i}",
            "x^4 + 9; {-√6/2 - i√6/2, -√6/2 + i√6/2, √6/2 - i√6/2, √6/2 + i√6/2}",
            "x^6 + 64; {-√3 - i, -√3 + i, -2i, 2i, √3 - i, √3 + i}"
    })
    void aPowerEqualToANumber(final String left, final String roots) {
        assertEquals(roots, solve(left).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^4 + 5x^2 + 4; {-2i, -i, i, 2i}",
            "x^4 - x^2 - 2; {-√2, -i, i, √2}",
            "x^4 + x^2 + 1; {-1/2 - i√3/2, -1/2 + i√3/2, 1/2 - i√3/2, 1/2 + i√3/2}",
            "x^4 + 2x^2 + 9; {-1 - i√2, -1 + i√2, 1 - i√2, 1 + i√2}",
            "x^8 + x^4 + 1; {-√3/2 - i/2, -√3/2 + i/2, -1/2 - i√3/2, -1/2 + i√3/2, "
                    + "1/2 - i√3/2, 1/2 + i√3/2, √3/2 - i/2, √3/2 + i/2}",
            "x^6 - 9x^3 + 8; {-1 - i√3, -1 + i√3, -1/2 - i√3/2, -1/2 + i√3/2, 1, 2}"
    })
    void aQuadraticInAPower(final String left, final String roots) {
        assertEquals(roots, solve(left).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^3 - x^2 + x - 1; {-i, i, 1}",
            "(x - 1/13)(x^2 + x/17 + 1); {-1/34 - i√1155/34, -1/34 + i√1155/34, 1/13}",
            "(x^2 - 2)(x^2 + x + 1); {-√2, -1/2 - i√3/2, -1/2 + i√3/2, √2}",
            "(x^2 + x + 1)(x^2 + 2x + 5)(x - 3); {-1 - 2i, -1 + 2i, -1/2 - i√3/2, -1/2 + i√3/2, 3}",
            "x^5 - x^3 + x; {-√3/2 - i/2, -√3/2 + i/2, 0, √3/2 - i/2, √3/2 + i/2}",
            "2147483647x^3 - 2147483647; {-1/2 - i√3/2, -1/2 + i√3/2, 1}"
    })
    void factorsWithFractionsAsCoefficients(final String left, final String roots) {
        assertEquals(roots, solve(left).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "(x^2 + 1)^2 * (x - 3)^3 * x^2; {-i (×2), 0 (×2), i (×2), 3 (×3)}",
            "(x^2 + x + 1)^5; {-1/2 - i√3/2 (×5), -1/2 + i√3/2 (×5)}",
            "(x^2 - 2)^2; {-√2 (×2), √2 (×2)}",
            "x^4; {0 (×4)}",
            "(x - 1)^3; {1 (×3)}"
    })
    void repeatedRootsAreCounted(final String left, final String roots) {
        assertEquals(roots, solve(left).toString());
    }

    @Test
    void bothSidesCanHoldTerms() {
        assertEquals("{-i, i, 1}", new PolynomialEquation(polynomial(1, 0, 1, 0), polynomial(1, 0, 1))
                .solveComplex().toString());
    }

    @Test
    void lowDegrees() {
        assertEquals("{5/2}", solve(polynomial(2, -5)).toString());
        assertEquals(ComplexSolution.none(), solve(polynomial(3)));
        assertEquals(ComplexSolution.everyNumber(), solve(polynomial(0)));
    }

    @Test
    void rootsWithNoExactFormAreDoubles() {
        final ComplexSolution solution = solve("x^5 - x - 1");
        assertEquals(5, count(solution));
        assertTrue(solution.roots().keySet().stream().noneMatch(ComplexNumber::isExact));
        assertRootsSolve(new double[] {1, 0, 0, 0, -1, -1}, solution);
        // x^5 + x + 1 = (x^2 + x + 1)(x^3 - x^2 + 1), whose cubic has no exact roots here
        final ComplexSolution mixed = solve("x^5 + x + 1");
        assertEquals(2, mixed.roots().keySet().stream().filter(ComplexNumber::isExact).count());
        assertRootsSolve(new double[] {1, 0, 0, 0, 1, 1}, mixed);
    }

    @Test
    void partsOfAPowerWithNoExactSineAreDoubles() {
        final ComplexSolution solution = solve("x^5 - 1");
        assertEquals(5, count(solution));
        assertRootsSolve(new double[] {1, 0, 0, 0, 0, -1}, solution);
        assertEquals(Math.cos(2 * Math.PI / 5), List.copyOf(solution.roots().keySet()).get(3).real(), 1e-15);
        assertTrue(List.copyOf(solution.roots().keySet()).get(4).isExact());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^4 - 2x^2 - 1; 1, 0, -2, 0, -1",      // x² = 1 ± √2
            "x^6 + x^3 + 1; 1, 0, 0, 1, 0, 0, 1",   // x³ has a real and an imaginary part
            "x^4 + x^2 + 2; 1, 0, 1, 0, 2",         // |x²| = √2
            "x^12 + x^6 + 2; 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 2",
            "x^12 + x^6 + 1; 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1"
    })
    void aQuadraticInAPowerWithoutExactRoots(final String left, final String coefficients) {
        final double[] c = List.of(coefficients.split(", ")).stream().mapToDouble(Double::parseDouble).toArray();
        final ComplexSolution solution = solve(left);
        assertEquals(c.length - 1, count(solution));
        assertRootsSolve(c, solution);
    }

    @Test
    void aRootOnTheImaginaryAxisHasNoRealPart() {
        final long onAxis = solve("x^4 - 2x^2 - 1").roots().keySet().stream()
                .filter(z -> z.real() == 0 && !z.isReal()).count();
        assertEquals(2, onAxis);
    }

    // ---- coefficients known only as doubles ----

    @Test
    void approximateCoefficients() {
        final ComplexSolution solution = solve("x^3 + pi");
        assertEquals(3, count(solution));
        assertRootsSolve(new double[] {1, 0, 0, Math.PI}, solution);
        assertEquals("{0 (×2), 3.141592653589793}", solve("x^3 - pi*x^2").toString());
    }

    @Test
    void approximateCoefficientsWithRepeatedRoots() {
        assertRepeated(List.of(ComplexNumber.approximate(Math.PI, 0)), 3, solve("(x - pi)^3"));
        final double root = Math.sqrt(Math.PI);
        assertRepeated(List.of(ComplexNumber.approximate(0, -root), ComplexNumber.approximate(0, root)), 2,
                solve("(x^2 + pi)^2"));
        final ComplexSolution mixed = solve("(x - pi)^4 * (x + 1)");
        assertEquals(List.of(1, 4), List.copyOf(mixed.roots().values()));
    }

    private static void assertRepeated(final List<ComplexNumber> expected, final int multiplicity,
                                       final ComplexSolution actual) {
        final List<ComplexNumber> roots = List.copyOf(actual.roots().keySet());
        assertEquals(expected.size(), roots.size());
        for (int k = 0; k < roots.size(); k++) {
            assertEquals(expected.get(k).real(), roots.get(k).real(), 1e-10);
            assertEquals(expected.get(k).imaginary(), roots.get(k).imaginary(), 1e-10);
            assertEquals(multiplicity, actual.roots().get(roots.get(k)));
        }
    }

    @Test
    void closeRootsThatDifferAreNotOneRepeatedRoot() {
        final ComplexSolution solution = solve("(x - pi)(x - pi - 0.01)(x + pi)");
        final List<ComplexNumber> roots = List.copyOf(solution.roots().keySet());
        assertEquals(3, roots.size());
        assertEquals(Math.PI, roots.get(1).real(), 1e-10);
        assertEquals(Math.PI + 0.01, roots.get(2).real(), 1e-10);
    }

    // ---- many polynomials, large and small ----

    /**
     * 500 random products of factors x - r and x² + bx + c with small whole numbers, each up to three
     * times: there are as many roots as the degree, every one is exact and solves the equation, and
     * the real ones are those the real solver finds.
     */
    @Test
    void randomProducts() {
        final Random random = new Random(7);
        for (int trial = 0; trial < 500; trial++) {
            double[] c = {1 + random.nextInt(3)};
            for (int factors = 2 + random.nextInt(2); factors > 0; factors--) {
                final double[] factor = random.nextBoolean() ? new double[] {1, random.nextInt(11) - 5}
                        : new double[] {1, random.nextInt(7) - 3, 3 + random.nextInt(6)};
                for (int times = 1 + random.nextInt(random.nextInt(3) + 1); times > 0; times--) {
                    c = product(c, factor);
                }
            }
            final PolynomialEquation equation = new PolynomialEquation(polynomial(c), polynomial(0));
            final ComplexSolution solution = equation.solveComplex();
            assertEquals(c.length - 1, count(solution));
            assertTrue(solution.roots().keySet().stream().allMatch(ComplexNumber::isExact));
            assertRootsSolve(c, solution);
            final Map<Double, Integer> real = equation.solve().roots();
            solution.roots().forEach((root, multiplicity) -> {
                if (root.isReal()) {
                    assertEquals(multiplicity, real.get(root.real()));
                }
            });
            assertEquals(real.size(), solution.roots().keySet().stream().filter(ComplexNumber::isReal).count());
        }
    }

    @Test
    void rootsOfVeryDifferentSizes() {
        final ComplexSolution solution = solve(polynomial(1, -1e10, 1, -1));
        assertRootsSolve(new double[] {1, -1e10, 1, -1}, solution);
        assertEquals(1e-5, List.copyOf(solution.roots().keySet()).get(0).modulus(), 1e-10);
        assertRootsSolve(new double[] {1, 0, 0, 1e-7, 1e20}, solve(polynomial(1, 0, 0, 1e-7, 1e20)));
        assertRootsSolve(new double[] {1e200, 1, 1, 1e-200}, solve(polynomial(1e200, 1, 1, 1e-200)));
        final ComplexSolution large = solve(polynomial(1e305, 0, 0, 0, -1e305, -1e305));
        final ComplexSolution small = solve(polynomial(1, 0, 0, 0, -1, -1));
        assertEquals(small, large);
    }

    @Test
    void highDegreesAreFast() {
        final Random random = new Random(3);
        final double[] c = new double[121];
        for (int k = 0; k < c.length; k++) {
            c[k] = random.nextInt(19) - 9;
        }
        c[0] = 5;
        c[c.length - 1] = 7;
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            final ComplexSolution solution = solve(polynomial(c));
            assertEquals(120, count(solution));
            assertRootsSolve(c, solution);
            assertFalse(solution.isEmpty());
        });
    }

    @Test
    void aRepeatedFactorOfHighDegree() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            final ComplexSolution solution = solve("(x^15 - x - 1)^2");
            assertEquals(15, solution.roots().size());
            assertTrue(solution.roots().values().stream().allMatch(multiplicity -> multiplicity == 2));
        });
    }
}
