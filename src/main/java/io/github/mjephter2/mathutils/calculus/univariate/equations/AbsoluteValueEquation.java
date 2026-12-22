package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * An absolute value equal to a number, |g(x)| = c: no solution for c below 0, g(x) = 0 for c = 0,
 * and otherwise the solutions of g(x) = c together with those of g(x) = -c, so |x - 3| = 2 gives
 * x - 3 = 2 or x - 3 = -2, that is x = 5 or x = 1.
 */
final class AbsoluteValueEquation {

    private final AbsoluteValueFunction absolute;
    private final double number;

    private AbsoluteValueEquation(final AbsoluteValueFunction absolute, final double number) {
        this.absolute = absolute;
        this.number = number;
    }

    /**
     * {@return the equation as an absolute value equal to a number, when one side is an absolute
     * value and the other a number}
     * @param left the left side
     * @param right the right side
     * @param varName the variable of the equation
     */
    static Optional<AbsoluteValueEquation> of(final UnivariateFunction left, final UnivariateFunction right,
            final String varName) {
        if (left instanceof AbsoluteValueFunction absolute) {
            return GeneralEquation.numberValueOf(right, varName).map(number -> new AbsoluteValueEquation(absolute, number));
        }
        if (right instanceof AbsoluteValueFunction absolute) {
            return GeneralEquation.numberValueOf(left, varName).map(number -> new AbsoluteValueEquation(absolute, number));
        }
        return Optional.empty();
    }

    /** {@return the equations g(x) = c and g(x) = -c, or g(x) = 0 alone for c = 0; none for c below 0} */
    private List<GeneralEquation> cases() {
        final UnivariateFunction inner = this.absolute.getInnerFunction();
        if (this.number < 0) {
            return List.of();
        }
        if (this.number == 0) {
            return List.of(new GeneralEquation(inner, new ConstantFunction("c", 0)));
        }
        return List.of(new GeneralEquation(inner, new ConstantFunction("c", this.number)),
                new GeneralEquation(inner, new ConstantFunction("c", -this.number)));
    }

    /**
     * {@return the solutions of every case put together, exact where each case gives them exactly}
     * @throws UnsupportedOperationException when a case cannot be solved
     */
    EquationSolution solve() {
        return combined(cases().stream().map(GeneralEquation::solve).toList());
    }

    private static EquationSolution combined(final List<EquationSolution> solutions) {
        // every case has the same inner function, so either all cases give families, as for
        // |sin x| = 1/2, or none does
        if (solutions.stream().anyMatch(solution -> !solution.families().isEmpty())) {
            return EquationSolution.ofFamilies(solutions.stream().flatMap(solution -> solution.families().stream()).toList());
        }
        final Map<Double, Integer> multiplicities = new TreeMap<>();
        final Map<Double, ExactValue> exactValues = new LinkedHashMap<>();
        for (final EquationSolution solution : solutions) {
            solution.roots().forEach((root, multiplicity) -> {
                multiplicities.merge(root, multiplicity, Integer::sum);
                final ExactValue exact = solution.exactValues().get(root);
                if (exact != null) {
                    exactValues.putIfAbsent(root, exact);
                }
            });
        }
        final Map<ExactValue, Integer> exact = new LinkedHashMap<>();
        final Map<Double, Integer> approximate = new TreeMap<>();
        multiplicities.forEach((root, multiplicity) -> {
            if (exactValues.containsKey(root)) {
                exact.put(exactValues.get(root), multiplicity);
            } else {
                approximate.put(root, multiplicity);
            }
        });
        return EquationSolution.ofExactValuesAndRoots(exact, approximate);
    }

    /**
     * {@return the solutions with their steps: {@code absoluteValue.negative} (value {@code number})
     * when the number is below 0; otherwise {@code absoluteValue.zero} for 0, or
     * {@code absoluteValue.split} (value {@code number}) giving both cases, then the steps of each
     * case as substeps of a {@code absoluteValue.case} step giving that case's solutions, and
     * {@code absoluteValue.solutions} giving them all}
     * @param varName the variable of the equation
     */
    Solution<EquationSolution> solveWithSteps(final String varName) {
        final String inner = GeneralEquation.sideLatex(this.absolute.getInnerFunction(), varName);
        final String numberText = Latex.plainNumber(this.number);
        final String numberLatex = Latex.number(this.number);
        final String absoluteLatex = GeneralEquation.sideLatex(this.absolute, varName);
        final List<Step> steps = new ArrayList<>();
        if (this.number < 0) {
            steps.add(Step.of("absoluteValue.negative", absoluteLatex + " \\geq 0 > " + numberLatex,
                    Map.of("number", numberText)));
            return new Solution<>(EquationSolution.none(), steps);
        }
        if (this.number == 0) {
            steps.add(Step.of("absoluteValue.zero", inner + " = 0"));
        } else {
            steps.add(Step.of("absoluteValue.split", inner + " = " + numberLatex + " \\quad \\text{or} \\quad "
                    + inner + " = " + Latex.number(-this.number), Map.of("number", numberText)));
        }
        final List<EquationSolution> solutions = new ArrayList<>();
        for (final GeneralEquation equation : cases()) {
            final Solution<EquationSolution> solved = equation.solveWithSteps();
            solutions.add(solved.result());
            final String other = Latex.number(((ConstantFunction) equation.getRightSide()).getValue());
            steps.add(new Step("absoluteValue.case", inner + " = " + other + ": \\quad " + Latex.variable(varName)
                    + " \\in " + GeneralEquation.pointsLatex(solved.result()), Map.of(), solved.steps()));
        }
        final EquationSolution answer = combined(solutions);
        steps.add(Step.of("absoluteValue.solutions", Latex.variable(varName) + " \\in " + GeneralEquation.pointsLatex(answer)));
        return new Solution<>(answer, steps);
    }
}
