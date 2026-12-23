package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Functions;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Puts a solution back into its equation at a random point, with random constants. */
final class Residual {

    private Residual() {
    }

    /**
     * {@return a_n·y⁽ⁿ⁾ + … + a_0·y - f(x), relative to the size of its terms}
     * @param coefficients a_0 to a_n
     * @param rightSide the text of f
     */
    static double of(final int[] coefficients, final String rightSide, final DifferentialSolution solution,
                     final Random random) {
        final Map<Variable, Double> values = new HashMap<>();
        values.put(new Variable("x"), 0.1 + random.nextDouble());
        solution.constants().forEach(constant -> values.put(constant, 4 * random.nextDouble() - 2));
        MultivariateFunction derivative = solution.function();
        double sum = -Functions.parse(rightSide).evaluate(values);
        double size = 1 + Math.abs(sum);
        for (int i = 0; i < coefficients.length; i++) {
            if (i > 0) {
                derivative = derivative.partialDerivative(new Variable("x"));
            }
            final double part = coefficients[i] * derivative.evaluate(values);
            sum += part;
            size += Math.abs(part);
        }
        return sum / size;
    }
}
