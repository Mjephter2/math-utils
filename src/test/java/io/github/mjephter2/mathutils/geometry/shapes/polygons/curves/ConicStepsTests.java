package io.github.mjephter2.mathutils.geometry.shapes.polygons.curves;

import io.github.mjephter2.mathutils.geometry.shapes.curves.Circle;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Conic;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ConicEquation;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Ellipse;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Hyperbola;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Parabola;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ConicStepsTests {

    private static Solution<Optional<Conic>> steps(final String equation) {
        return Functions.parseConic(equation).shapeWithSteps();
    }

    private static List<String> rules(final Solution<Optional<Conic>> solution) {
        return solution.steps().stream().map(Step::rule).toList();
    }

    private static List<String> latex(final Solution<Optional<Conic>> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    private static Step last(final Solution<Optional<Conic>> solution) {
        return solution.steps().get(solution.steps().size() - 1);
    }

    // A circle is found by completing both squares; the radius is the square root of the right side.
    @Test
    public void circle() {
        final Solution<Optional<Conic>> solution = steps("x^2 + y^2 - 4x + 6y = 3");
        assertEquals(List.of("conic.general", "conic.group", "conic.completeSquares", "conic.squares", "conic.circle"),
                rules(solution));
        assertEquals(List.of("x^{2} + y^{2} - 4x + 6y - 3 = 0",
                "\\left(x^{2} - 4x\\right) + \\left(y^{2} + 6y\\right) = 3",
                "\\left(x^{2} - 4x + 4\\right) + \\left(y^{2} + 6y + 9\\right) = 3 + 4 + 9",
                "\\left(x - 2\\right)^{2} + \\left(y + 3\\right)^{2} = 16",
                "r = \\sqrt{16} = 4"), latex(solution));
        assertEquals(Map.of("center", "(2, -3)", "radius", "4"), last(solution).values());
        assertInstanceOf(Circle.class, solution.result().orElseThrow());
        assertEquals(solution.result(), Functions.parseConic("x^2 + y^2 - 4x + 6y = 3").shape());
    }

    // Equal square coefficients other than 1 are divided out, and a radius that is not whole stays a root.
    @Test
    public void circleWithRootRadius() {
        final Solution<Optional<Conic>> solution = steps("2x^2 + 2y^2 = 14");
        assertEquals(List.of("conic.general", "conic.group", "conic.divide", "conic.circle"), rules(solution));
        assertEquals(List.of("2x^{2} + 2y^{2} - 14 = 0", "2x^{2} + 2y^{2} = 14", "x^{2} + y^{2} = 7",
                "r = \\sqrt{7}"), latex(solution));
        assertEquals("\u221a7", last(solution).values().get("radius"));
        assertEquals("x^2 + y^2 = 7", solution.result().orElseThrow().toString());
    }

    // Negative square coefficients are divided out too.
    @Test
    public void circleWithNegativeSquares() {
        final Solution<Optional<Conic>> solution = steps("-x^2 - y^2 = -4");
        assertEquals(List.of("conic.general", "conic.group", "conic.divide", "conic.circle"), rules(solution));
        assertEquals("x^{2} + y^{2} = 4", solution.steps().get(2).latex());
        assertEquals("r = \\sqrt{4} = 2", last(solution).latex());
    }

    // An ellipse is written in standard form, with its semi-axes read from the denominators.
    @Test
    public void ellipse() {
        final Solution<Optional<Conic>> solution = steps("9x^2 + 4y^2 - 18x + 16y = 11");
        assertEquals(List.of("conic.general", "conic.group", "conic.completeSquares", "conic.squares",
                "conic.standardForm", "conic.ellipse"), rules(solution));
        assertEquals(List.of("9x^{2} + 4y^{2} - 18x + 16y - 11 = 0",
                "9\\left(x^{2} - 2x\\right) + 4\\left(y^{2} + 4y\\right) = 11",
                "9\\left(x^{2} - 2x + 1\\right) + 4\\left(y^{2} + 4y + 4\\right) = 11 + 9 \\cdot 1 + 4 \\cdot 4",
                "9\\left(x - 1\\right)^{2} + 4\\left(y + 2\\right)^{2} = 36",
                "\\frac{\\left(x - 1\\right)^{2}}{4} + \\frac{\\left(y + 2\\right)^{2}}{9} = 1",
                "a = 2, \\; b = 3"), latex(solution));
        assertEquals(Map.of("center", "(1, -2)", "a", "2", "b", "3"), last(solution).values());
        assertInstanceOf(Ellipse.class, solution.result().orElseThrow());
    }

    // Fraction coefficients are written as fractions, and semi-axes that are not whole stay roots.
    @Test
    public void ellipseWithFractions() {
        final Solution<Optional<Conic>> solution = steps("x^2/2 + y^2/3 = 1");
        assertEquals(List.of("\\frac{1}{2}x^{2} + \\frac{1}{3}y^{2} - 1 = 0", "\\frac{1}{2}x^{2} + \\frac{1}{3}y^{2} = 1",
                "\\frac{x^{2}}{2} + \\frac{y^{2}}{3} = 1", "a = \\sqrt{2}, \\; b = \\sqrt{3}"), latex(solution));
    }

    // A hyperbola that opens left and right keeps the x term first.
    @Test
    public void hyperbola() {
        final Solution<Optional<Conic>> solution = steps("16x^2 - 9y^2 - 32x - 36y = 164");
        assertEquals(List.of("conic.general", "conic.group", "conic.completeSquares", "conic.squares",
                "conic.standardForm", "conic.hyperbola"), rules(solution));
        assertEquals(List.of("16x^{2} - 9y^{2} - 32x - 36y - 164 = 0",
                "16\\left(x^{2} - 2x\\right) - 9\\left(y^{2} + 4y\\right) = 164",
                "16\\left(x^{2} - 2x + 1\\right) - 9\\left(y^{2} + 4y + 4\\right) = 164 + 16 \\cdot 1 - 9 \\cdot 4",
                "16\\left(x - 1\\right)^{2} - 9\\left(y + 2\\right)^{2} = 144",
                "\\frac{\\left(x - 1\\right)^{2}}{9} - \\frac{\\left(y + 2\\right)^{2}}{16} = 1",
                "a = 3, \\; b = 4"), latex(solution));
        assertEquals("left and right", last(solution).values().get("direction"));
        assertInstanceOf(Hyperbola.class, solution.result().orElseThrow());
    }

    // A hyperbola that opens up and down puts the y term first.
    @Test
    public void verticalHyperbola() {
        final Solution<Optional<Conic>> solution = steps("4y^2 - x^2 = 4");
        assertEquals(List.of("conic.general", "conic.group", "conic.standardForm", "conic.hyperbola"), rules(solution));
        assertEquals("y^{2} - \\frac{x^{2}}{4} = 1", solution.steps().get(2).latex());
        assertEquals(Map.of("center", "(0, 0)", "direction", "up and down", "a", "1", "b", "2"),
                last(solution).values());
    }

    // Two squares that add up to 0 only meet at one point.
    @Test
    public void point() {
        final Solution<Optional<Conic>> solution = steps("x^2 + y^2 = 0");
        assertEquals(List.of("conic.general", "conic.point"), rules(solution));
        assertEquals(Map.of("center", "(0, 0)"), last(solution).values());
        assertTrue(solution.result().isEmpty());
    }

    // A difference of two squares equal to 0 is a pair of crossing lines.
    @Test
    public void crossingLines() {
        final Solution<Optional<Conic>> solution = steps("x^2 = y^2");
        assertEquals(List.of("conic.general", "conic.crossingLines"), rules(solution));
        assertTrue(solution.result().isEmpty());
    }

    // Two squares can never add up to a negative number.
    @Test
    public void emptySum() {
        final Solution<Optional<Conic>> solution = steps("x^2 + y^2 = -1");
        assertEquals(List.of("conic.general", "conic.group", "conic.emptySum"), rules(solution));
        assertEquals(Map.of("right", "-1"), last(solution).values());
        assertTrue(solution.result().isEmpty());
    }

    // A parabola is written in vertex form, and its focal length comes from 4p.
    @Test
    public void parabola() {
        final Solution<Optional<Conic>> solution = steps("y = 2x^2 - 12x + 19");
        assertEquals(List.of("conic.general", "conic.groupOne", "conic.completeSquare", "conic.squares",
                "conic.vertexForm", "conic.parabola"), rules(solution));
        assertEquals(List.of("-2x^{2} + 12x + y - 19 = 0", "-2\\left(x^{2} - 6x\\right) = -y + 19",
                "-2\\left(x^{2} - 6x + 9\\right) = -y + 19 - 2 \\cdot 9", "-2\\left(x - 3\\right)^{2} = -y + 1",
                "\\left(x - 3\\right)^{2} = \\frac{1}{2}\\left(y - 1\\right)",
                "4p = \\frac{1}{2} \\Rightarrow p = \\frac{1}{8}"), latex(solution));
        assertEquals(Map.of("vertex", "(3, 1)", "p", "1/8", "direction", "up"), last(solution).values());
        assertInstanceOf(Parabola.class, solution.result().orElseThrow());
    }

    // A parabola in y opens left or right.
    @Test
    public void sidewaysParabola() {
        final Solution<Optional<Conic>> solution = steps("y^2 - 2y + x = 0");
        assertEquals(List.of("conic.general", "conic.groupOne", "conic.completeSquare", "conic.squares",
                "conic.vertexForm", "conic.parabola"), rules(solution));
        assertEquals(Map.of("vertex", "(1, 1)", "p", "-1/4", "direction", "left"), last(solution).values());
    }

    // A parabola already in vertex form has no square to complete, and no step repeats the one before it.
    @ParameterizedTest
    @ValueSource(strings = {"x^2 - 4y = 0", "y^2 = 4x"})
    public void parabolaInVertexForm(final String equation) {
        final Solution<Optional<Conic>> solution = steps(equation);
        assertEquals(List.of("conic.general", "conic.groupOne", "conic.parabola"), rules(solution));
        assertEquals("4p = 4 \\Rightarrow p = 1", last(solution).latex());
    }

    // One square equal to 0 is one line.
    @Test
    public void oneLine() {
        final Solution<Optional<Conic>> solution = steps("(x - 1)^2 = 0");
        assertEquals(List.of("conic.general", "conic.groupOne", "conic.completeSquare", "conic.squares",
                "conic.oneLine"), rules(solution));
        assertEquals("x = 1", last(solution).latex());
        assertTrue(solution.result().isEmpty());
    }

    // One square equal to a positive number is two parallel lines, at the two square roots.
    @Test
    public void parallelLines() {
        final Solution<Optional<Conic>> solution = steps("x^2 - 2x = 3");
        assertEquals(List.of("conic.general", "conic.groupOne", "conic.completeSquare", "conic.squares",
                "conic.parallelLines"), rules(solution));
        assertEquals("x - 1 = \\pm 2", last(solution).latex());
        assertEquals("x = \\pm \\frac{\\sqrt{2}}{2}", last(steps("2x^2 = 1")).latex());
        assertTrue(solution.result().isEmpty());
    }

    // One square can never equal a negative number.
    @Test
    public void emptySquare() {
        final Solution<Optional<Conic>> solution = steps("x^2 - 2x = -3");
        assertEquals("conic.emptySquare", last(solution).rule());
        assertEquals("\\left(x - 1\\right)^{2} = -2 < 0", last(solution).latex());
        assertTrue(solution.result().isEmpty());
    }

    // An xy term turns the axes first; the shape is then named from the turned equation.
    @Test
    public void turned() {
        final Solution<Optional<Conic>> solution = steps("xy = 1");
        assertEquals(List.of("conic.general", "conic.turned", "conic.turnedResult"), rules(solution));
        assertEquals("\\theta = \\frac{1}{2}\\arctan\\frac{B}{A - C} \\approx 0.7854", solution.steps().get(1).latex());
        assertEquals("a hyperbola", last(solution).values().get("shape"));
        assertInstanceOf(Hyperbola.class, solution.result().orElseThrow());
        assertEquals("an ellipse", last(steps("x^2 + 2xy + 3y^2 = 1")).values().get("shape"));
        assertEquals("a parabola", last(steps("x^2 + 2xy + y^2 + x = 0")).values().get("shape"));
    }

    // A turned curve is described with short numbers: exact where they are simple, else rounded.
    @Test
    public void turnedDetailsUseShortNumbers() {
        assertEquals("center (0, 0), semi-axes a = √2 and b = √2, turned by π/4",
                last(steps("xy = 1")).values().get("details"));
        assertEquals("center (0, 0), semi-axes a = √2 and b = √6, turned by π/4",
                last(steps("x^2 + xy + y^2 = 3")).values().get("details"));
        assertEquals("vertex (-1/16, -3/16), focal length √2/16, opening toward 3π/4",
                last(steps("x^2 + 2xy + y^2 + x = 0")).values().get("details"));
        assertEquals("center (0, 0), semi-axes a ≈ 0.5663 and b ≈ 1.0648, turned by ≈ 0.2318 radians",
                last(steps("3x^2 + xy + y^2 = 1")).values().get("details"));
    }

    // A turned equation that is not a curve says what it is instead.
    @Test
    public void turnedDegenerate() {
        final Solution<Optional<Conic>> solution = steps("x^2 + 2xy + y^2 = 0");
        assertEquals(List.of("conic.general", "conic.turned", "conic.turnedDegenerate"), rules(solution));
        assertEquals(Map.of("shape", "one line"), last(solution).values());
        assertEquals(Map.of("shape", "no points at all"), last(steps("x^2 + 2xy + y^2 = -1")).values());
        assertEquals(Map.of("shape", "a single point"), last(steps("x^2 + xy + y^2 = 0")).values());
        assertEquals(Map.of("shape", "two parallel lines"), last(steps("x^2 + 2xy + y^2 = 1")).values());
        assertEquals(Map.of("shape", "two lines that cross"), last(steps("xy = 0")).values());
    }

    // Every step has an explanation, and the result is always the shape the equation describes.
    @Test
    public void randomEquationsMatchTheirShape() {
        final Random random = new Random(7);
        for (int i = 0; i < 2000; i++) {
            final int a = random.nextInt(9) - 4;
            final int b = random.nextInt(3) - 1;
            final int c = random.nextInt(9) - 4;
            if (a == 0 && b == 0 && c == 0) {
                continue;
            }
            final ConicEquation equation = new ConicEquation(a, b, c, random.nextInt(21) - 10, random.nextInt(21) - 10,
                    random.nextInt(41) - 20);
            final Solution<Optional<Conic>> solution = equation.shapeWithSteps();
            assertEquals(equation.shape(), solution.result(), equation.toString());
            assertEquals("conic.general", solution.steps().get(0).rule());
            for (final Step step : solution.steps()) {
                assertFalse(Explanations.of(step).isBlank(), step.rule());
            }
        }
    }
}
