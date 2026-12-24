package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static java.util.stream.Collectors.joining;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The steps that show how a system of differential equations is solved. */
class SystemStepsTests {

    private static List<Step> steps(final String system) {
        return DifferentialSystem.parse(system).solveWithSteps().steps();
    }

    private static List<Step> steps(final String system, final String conditions) {
        return DifferentialSystem.parse(system).solveWithSteps(SystemConditions.parse(conditions)).steps();
    }

    /** {@return each step as its rule and its LaTeX, with [a; b] for a vector and {a; b} for equations} */
    private static List<String> written(final List<Step> steps) {
        return steps.stream().map(step -> (step.rule() + ": " + step.latex()).replace("system.", "")
                .replace(" \\\\ ", "; ").replace("\\begin{pmatrix} ", "[").replace(" \\end{pmatrix}", "]")
                .replace("\\begin{cases} ", "{").replace(" \\end{cases}", "}").replace("\\quad ", "")
                .replace("\\lambda", "L").replace(" \\cdot ", "*").replace("\\left(", "(").replace("\\right)", ")")).toList();
    }

    @Test
    void findEigenvaluesAndEigenvectors() {
        assertEquals(List.of(
                "matrix: [x'; y'] = [1 & 2; 3 & 2] [x; y]",
                "characteristic: \\det(L I - A) = L^{2} - 3L - 4 = 0",
                "eigenvalues: L = 4, L = -1",
                "eigenvector: L = 4: [-3 & 2; 3 & -2] v = 0, v = [2; 3]",
                "solutions: [2e^{4t}; 3e^{4t}]",
                "eigenvector: L = -1: [2 & 2; 3 & 3] v = 0, v = [1; -1]",
                "solutions: [e^{-t}; -e^{-t}]",
                "general: {x = 2C_{1}*e^{4t} + C_{2}*e^{-t}; y = 3C_{1}*e^{4t} - C_{2}*e^{-t}}"),
                written(steps("x' = x + 2y, y' = 3x + 2y")));
    }

    @Test
    void takeTheRealAndTheImaginaryPart() {
        final List<Step> steps = steps("x' = -2y, y' = 2x");
        assertEquals(List.of(
                "eigenvalues: L = \\pm 2i",
                "eigenvector: L = 2i: [-2i & -2; 2 & -2i] v = 0, v = [1; -i]",
                "complexSolutions: [\\cos(2t); \\sin(2t)], [\\sin(2t); -\\cos(2t)]"), written(steps).subList(2, 5));
        assertEquals("With Euler's formula e^(ibt) = cos(bt) + i sin(bt), the real part and the imaginary part of v "
                + "e^(\u03bbt) are two solutions without i.", Explanations.of(steps.get(4)));
    }

    @Test
    void findGeneralizedEigenvectors() {
        assertEquals(List.of(
                "eigenvector: L = 2: [0 & 1; 0 & 0] v = 0, v = [1; 0]",
                "generalized: [0 & 1; 0 & 0] w = [1; 0], w = [0; 1]",
                "chainSolutions: [e^{2t}; 0], [t*e^{2t}; e^{2t}]"),
                written(steps("x' = 2x + y, y' = 2y")).subList(3, 6));
        assertEquals(List.of(
                "generalized: [0 & 1 & 0; 0 & 0 & 1; 0 & 0 & 0] w_{1} = [1; 0; 0], w_{1} = [0; 1; 0]",
                "generalized: [0 & 1 & 0; 0 & 0 & 1; 0 & 0 & 0] w_{2} = [0; 1; 0], w_{2} = [0; 0; 1]"),
                written(steps("x' = y, y' = z, z' = 0*x")).subList(4, 6));
    }

    @Test
    void addOneSolutionOfTheFullSystem() {
        final List<String> steps = written(steps("x' = y + 1, y' = x - sin(t)"));
        assertEquals("matrix: [x'; y'] = [0 & 1; 1 & 0] [x; y] + [1; -\\sin(t)]", steps.get(0));
        assertEquals(List.of(
                "homogeneous: {x = C_{1}*e^{t} + C_{2}*e^{-t}; y = C_{1}*e^{t} - C_{2}*e^{-t}}",
                "guess: [x_{p}; y_{p}] = u_{1} + u_{2}*\\cos(t) + u_{3}*\\sin(t)",
                "particular: [x_{p}; y_{p}] = [\\frac{\\sin(t)}{2}; -1 + \\frac{\\cos(t)}{2}]",
                "add: {x = C_{1}*e^{t} + C_{2}*e^{-t} + \\frac{\\sin(t)}{2}; "
                        + "y = C_{1}*e^{t} - C_{2}*e^{-t} - 1 + \\frac{\\cos(t)}{2}}"), steps.subList(7, 11));
    }

    @Test
    void guessHigherPowersWhenATermSolvesTheSystemAlready() {
        assertEquals("guess: [x_{p}; y_{p}] = u_{1}*t*e^{t} + u_{2}*e^{t}",
                written(steps("x' = y + e^t, y' = x")).get(8));
    }

    @Test
    void findTheConstantsForStartingValues() {
        final List<Step> steps = steps("x' = x + 2y, y' = 3x + 2y", "y(0) = -1, x(0) = 1");
        assertEquals(List.of(
                "startingValues: {2C_{1} + C_{2} = 1; 3C_{1} - C_{2} = -1}",
                "constants: {C_{1} = 0; C_{2} = 1}",
                "solution: {x = e^{-t}; y = -e^{-t}}"), written(steps).subList(8, 11));
    }

    @Test
    void writeTheSolutionFromTheStartingPointOn() {
        final List<Step> steps = steps("x' = 2x, y' = y", "x(1) = 3, y(1) = 5");
        assertEquals(List.of(
                "shift: {x = C_{1}*e^{2*(t - 1)}; y = C_{2}*e^{t - 1}}",
                "startingValues: {C_{1} = 3; C_{2} = 5}",
                "solution: {x = 3e^{2*(t - 1)}; y = 5e^{t - 1}}"), written(steps).subList(8, 11));
        assertEquals("The constants are easier to find when the solution is written with the distance from t = 1. That only "
                + "changes the constants.", Explanations.of(steps.get(8)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "x' = x, y' = y                        | matrix characteristic eigenvalues eigenvectors solutions general",
        "x' = y, y' = -x, z' = u, u' = x - z   | matrix characteristic eigenvalues eigenvector generalized "
                + "complexChainSolutions general",
        "x' = y, y' = 0*x, z' = 0*x            | matrix characteristic eigenvalues eigenvectors generalized chainSolutions "
                + "general"})
    void useTheRulesThatFit(final String system, final String rules) {
        assertEquals(rules, steps(system).stream().map(step -> step.rule().replace("system.", "")).collect(joining(" ")));
    }

    @Test
    void leadToTheSolution() {
        final DifferentialSystem system = DifferentialSystem.parse("x' = y + t, y' = -x");
        final SystemConditions conditions = SystemConditions.parse("x(1/2) = 1, y(1/2) = 0");
        assertEquals(system.solve(), system.solveWithSteps().result());
        assertEquals(system.solve(conditions), system.solveWithSteps(conditions).result());
        assertThrows(NullPointerException.class, () -> system.solveWithSteps(null));
        final SystemConditions other = SystemConditions.parse("x(0) = 1");
        assertThrows(IllegalArgumentException.class, () -> system.solveWithSteps(other));
    }
}
