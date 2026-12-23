package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.ExpressionPrinter;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.Relation;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The solution of a {@link DifferentialEquation}: a formula such as y = C_1·eˣ + C_2·e⁻ˣ, in which every
 * choice of the {@linkplain #constants() constants} gives one function that solves the equation.
 *
 * <p>Some equations need more than that. A solution with a square root has two {@linkplain #formulas() formulas}, one
 * for each sign. One that cannot be solved for the unknown function is {@linkplain #isImplicit() implicit}, such as
 * ln|y| + y²/2 = x + C. And there may be {@linkplain #constantSolutions() constant solutions}, such as y = 0, that no
 * choice of the constants gives.
 *
 * @since 2.0.0
 */
public final class DifferentialSolution {

    private final List<Relation> formulas;
    private final List<Relation> constantSolutions;
    private final List<Variable> constants;
    private final boolean isImplicit;

    DifferentialSolution(final Relation formula, final List<Variable> constants) {
        this(List.of(formula), List.of(), constants, false);
    }

    DifferentialSolution(final List<Relation> formulas, final List<Relation> constantSolutions,
                         final List<Variable> constants, final boolean isImplicit) {
        this.formulas = List.copyOf(formulas);
        this.constantSolutions = List.copyOf(constantSolutions);
        this.constants = List.copyOf(constants);
        this.isImplicit = isImplicit;
    }

    /** {@return the first of the {@linkplain #formulas() formulas}, which is the only one for most equations} */
    public Relation formula() {
        return this.formulas.get(0);
    }

    /**
     * {@return the formulas for the unknown function: one, or two that differ in the sign of a root} The unknown
     * function is alone on the left side of each, unless the solution is {@linkplain #isImplicit() implicit}.
     */
    public List<Relation> formulas() {
        return this.formulas;
    }

    /**
     * {@return the solutions with a constant value that the {@linkplain #formulas() formulas} do not give, such as
     * y = 0} An equation with sin(y) or cos(y) can have endlessly many, which are not listed.
     */
    public List<Relation> constantSolutions() {
        return this.constantSolutions;
    }

    /**
     * {@return whether the formula is an equation that the unknown function fulfills, and not a formula for its
     * values}
     */
    public boolean isImplicit() {
        return this.isImplicit;
    }

    /** {@return the constants in the formula that can be any real number, such as C_1 and C_2} */
    public List<Variable> constants() {
        return this.constants;
    }

    /**
     * {@return the right side of the first formula as a function of the variable and the constants, for working
     * out its values and derivatives}
     * @throws UnsupportedOperationException when the solution is {@linkplain #isImplicit() implicit}
     */
    public MultivariateFunction function() {
        if (this.isImplicit) {
            throw new UnsupportedOperationException("The solution is not solved for the unknown function: " + this);
        }
        final Expression right = formula().right();
        return Functions.parse(ExpressionPrinter.print(right));
    }

    private String joined(final Function<Relation, String> writer, final String separator) {
        return Stream.concat(this.formulas.stream(), this.constantSolutions.stream()).map(writer)
                .collect(Collectors.joining(separator));
    }

    /**
     * {@return the formulas and the constant solutions as text, such as {@code y = C_1*e^x + C_2*e^(-x)} or
     * {@code y = -1/(x + C) or y = 0}}
     */
    @Override
    public String toString() {
        return joined(ExpressionPrinter::print, " or ");
    }

    /** {@return the formulas and the constant solutions as LaTeX} */
    public String toLatex() {
        return joined(LatexPrinter::print, " \\text{ or } ");
    }
}
