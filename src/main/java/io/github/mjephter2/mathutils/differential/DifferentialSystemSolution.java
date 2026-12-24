package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.ExpressionPrinter;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.Relation;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The solution of a {@link DifferentialSystem}: a formula for each unknown function, such as x = C_1·e^(4t) + C_2·e^(-t)
 * and y = C_1·e^(4t) - C_2·e^(-t). The same choice of the {@linkplain #constants() constants} in all of them gives
 * functions that solve the system together.
 *
 * @param formulas the formulas, in the order of {@link DifferentialSystem#functionNames()}, with the function alone on the
 * left side of each
 * @param constants the constants that can be any real number, such as C_1 and C_2
 * @since 2.0.0
 */
public record DifferentialSystemSolution(List<Relation> formulas, List<Variable> constants) {

    /**
     * Makes unchangeable copies of the lists.
     * @param formulas the formulas
     * @param constants the constants
     * @throws NullPointerException when a list or an entry is null
     */
    public DifferentialSystemSolution {
        formulas = List.copyOf(formulas);
        constants = List.copyOf(constants);
    }

    /**
     * {@return the right sides of the formulas as functions of the variable and the constants, for working out their values
     * and derivatives}
     */
    public List<MultivariateFunction> functions() {
        return this.formulas.stream().map(formula -> Functions.parse(ExpressionPrinter.print(formula.right()))).toList();
    }

    /** {@return the formulas as text, such as {@code x = C_1*cos(t), y = C_1*sin(t)}} */
    @Override
    public String toString() {
        return this.formulas.stream().map(ExpressionPrinter::print).collect(Collectors.joining(", "));
    }

    /** {@return the formulas as LaTeX, below each other} */
    public String toLatex() {
        return system(this.formulas.stream().map(LatexPrinter::print).toList());
    }

    /** {@return equations in LaTeX below each other, with a brace when there are several} */
    static String system(final List<String> equations) {
        return equations.size() == 1 ? equations.get(0)
                : "\\begin{cases} " + String.join(" \\\\ ", equations) + " \\end{cases}";
    }
}
