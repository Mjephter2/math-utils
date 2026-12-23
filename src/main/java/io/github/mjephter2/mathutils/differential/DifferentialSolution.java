package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.ExpressionPrinter;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.Relation;

import java.util.List;

/**
 * The solution of a {@link DifferentialEquation}: a formula such as y = C_1·eˣ + C_2·e⁻ˣ, in which every
 * choice of the {@linkplain #constants() constants} gives one function that solves the equation.
 *
 * @since 2.0.0
 */
public final class DifferentialSolution {

    private final Relation formula;
    private final List<Variable> constants;

    DifferentialSolution(final Relation formula, final List<Variable> constants) {
        this.formula = formula;
        this.constants = List.copyOf(constants);
    }

    /** {@return the formula, with the unknown function alone on the left side} */
    public Relation formula() {
        return this.formula;
    }

    /** {@return the constants in the formula that can be any real number, such as C_1 and C_2} */
    public List<Variable> constants() {
        return this.constants;
    }

    /**
     * {@return the right side of the formula as a function of the variable and the constants, for working
     * out its values and derivatives}
     */
    public MultivariateFunction function() {
        final Expression right = this.formula.right();
        return Functions.parse(ExpressionPrinter.print(right));
    }

    /** {@return the formula as text, such as {@code y = C_1*e^x + C_2*e^(-x)}} */
    @Override
    public String toString() {
        return ExpressionPrinter.print(this.formula);
    }

    /** {@return the formula as LaTeX} */
    public String toLatex() {
        return LatexPrinter.print(this.formula);
    }
}
