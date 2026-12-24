package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.ExpressionPrinter;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.ParseException;
import io.github.mjephter2.mathutils.parser.Relation;
import io.github.mjephter2.mathutils.steps.Solution;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * An ordinary differential equation: an equation for an unknown function of one variable that holds
 * its derivatives, such as y'' + 3y' + 2y = 0. {@link #parse(String)} reads one, {@link #solve()}
 * finds every function that solves it, and {@link #solve(InitialConditions)} the one with given starting values.
 *
 * <p>So far, these equations can be solved:
 * <ul>
 *   <li>linear ones with constant coefficients, a_n·y⁽ⁿ⁾ + … + a_1·y' + a_0·y = f(x), where f is made of powers of
 *       x, exponentials, sines and cosines, such as x·eˣ or cos²(x)</li>
 *   <li>linear ones of order 1, a(x)·y' + b(x)·y = c(x), when a formula is found for the integrals they need</li>
 *   <li>separable ones of order 1, y' = f(x)·g(y), such as y' = y² or logistic growth, on the same condition</li>
 * </ul>
 * For all others that can be solved for their highest derivative, {@link #solveNumerically} works out the values of the
 * solution with given starting values.
 *
 * @since 2.0.0
 */
public final class DifferentialEquation {

    /** The highest derivative as a function of x and of y, y', … in that order. */
    @FunctionalInterface
    private interface HighestDerivative {
        double at(double x, double[] values);
    }

    private final String text;
    private final Relation relation;
    private final String function;
    private final String variable;
    private final int order;
    private final Optional<LinearForm> linear;

    /**
     * @param text the text the equation was read from
     * @param relation the equation, with a Greek letter in place of each derivative
     * @param function the name of the unknown function
     * @param variable the name of the variable
     * @param order the highest order of a derivative in the text
     * @param linear the equation in linear form, when it is linear
     */
    DifferentialEquation(final String text, final Relation relation, final String function, final String variable,
                         final int order, final Optional<LinearForm> linear) {
        this.text = text;
        this.relation = relation;
        this.function = function;
        this.variable = variable;
        // a derivative that cancels out does not count
        this.order = linear.map(form -> form.coefficients().isEmpty() ? 0 : form.coefficients().lastKey())
                .orElse(order);
        this.linear = linear;
    }

    /**
     * {@return the differential equation written in the given text}
     *
     * <p>A derivative is written with primes, as in {@code y'} and {@code y''}, or as {@code dy/dx} and
     * {@code d^2y/dx^2}, up to order 10. The letter that is differentiated is the unknown function, and
     * the only other letter allowed is the variable it depends on: {@code x'' + x = sin(t)} is an equation
     * for x as a function of t. When no other letter appears, the variable is x, or t for a function named
     * x. The function may be written with its variable, as in {@code y'(x) = y(x)}. Everything else is
     * written as {@link ExpressionParser} reads it.
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not two expressions joined by =, holds no derivative or
     * those of two functions, has a second variable, or its derivatives cancel out, as in y' = y' + 1
     */
    public static DifferentialEquation parse(final String text) {
        return EquationReader.read(Objects.requireNonNull(text, "text"));
    }

    /** {@return the order: that of the highest derivative in the equation, such as 2 for y'' + y = 0} */
    public int order() {
        return this.order;
    }

    /** {@return the name of the unknown function, such as y} */
    public String functionName() {
        return this.function;
    }

    /** {@return the name of the variable the unknown function depends on, such as x} */
    public String variableName() {
        return this.variable;
    }

    /**
     * {@return the general solution: a formula with as many constants as the order, that gives every
     * solution of the equation as the constants run through the real numbers}
     *
     * <p>The formula comes from the roots r of the characteristic equation a_n·rⁿ + … + a_1·r + a_0 = 0.
     * They are exact when {@code PolynomialEquation.solveComplex()} finds them exactly, and decimals
     * otherwise. For a right side f(x), one solution of the full equation is added, found by the method of
     * undetermined coefficients, so y'' + y = x gives y = C_1·cos(x) + C_2·sin(x) + x.
     *
     * <p>Other linear equations of order 1 are solved with an integrating factor: x·y' + 2y = x² gives
     * y = C/x² + x²/4. The solution holds on each interval where the coefficients are defined and that of y' is not 0.
     * When it has a root in it, such as √x, it holds where what is under the root is above 0.
     *
     * <p>A separable equation y' = f(x)·g(y) is solved by integrating 1/g(y) and f(x): y' = 2x·y² gives
     * y = 1/(C - x²), and also y = 0. The solution is left implicit when it cannot be solved for y. When g holds a root,
     * such as √y, the formula holds where that root and y' have the sign that the equation gives them.
     * @throws UnsupportedOperationException when the equation is not one of those listed for this class, or a
     * number in it or in its solution has no exact form
     */
    public DifferentialSolution solve() {
        return solver().general();
    }

    /**
     * Solves the equation as {@link #solve()} does and records each step, written as LaTeX. The steps bring the
     * equation to its standard form, solve the characteristic equation, and add up the solutions its roots
     * give. For a right side, they then guess the form of one solution and find its coefficients. For an equation
     * solved with an integrating factor, they find that factor, multiply by it and integrate.
     * @return the solution and its steps
     * @throws UnsupportedOperationException when {@link #solve()} does
     */
    public Solution<DifferentialSolution> solveWithSteps() {
        final EquationSolver solver = solver();
        return new Solution<>(solver.general(), solver.steps());
    }

    /**
     * {@return the one solution that has the given starting values, with no constants left in it} For
     * y'' + y = 0 with y(0) = 1 and y'(0) = 2 that is y = cos(x) + 2sin(x).
     * @param conditions as many starting values as the order of the equation; see
     * {@link InitialConditions#parse(String)}. An equation such as y' = √y has several solutions with y(0) = 0, and then
     * the one that keeps its starting value is returned.
     * @throws NullPointerException when the conditions are null
     * @throws IllegalArgumentException when they are for a function with another name, or when there are more or
     * fewer of them than the order
     * @throws UnsupportedOperationException when {@link #solve()} does, or when the starting point is where a root in
     * the solution is not defined
     * @throws ArithmeticException when the starting values do not give the constants, as y(0) = 1 does not for
     * the solution y = C/x
     */
    public DifferentialSolution solve(final InitialConditions conditions) {
        check(conditions);
        return solver().starting(conditions);
    }

    /**
     * Solves the equation as {@link #solve(InitialConditions)} does and records each step: those of
     * {@link #solveWithSteps()}, then the equations that the starting values give for the constants.
     * @param conditions as many starting values as the order of the equation
     * @return the solution and its steps
     * @throws NullPointerException when {@link #solve(InitialConditions)} does
     * @throws IllegalArgumentException when {@link #solve(InitialConditions)} does
     * @throws UnsupportedOperationException when {@link #solve(InitialConditions)} does
     * @throws ArithmeticException when {@link #solve(InitialConditions)} does
     */
    public Solution<DifferentialSolution> solveWithSteps(final InitialConditions conditions) {
        check(conditions);
        final EquationSolver solver = solver();
        return new Solution<>(solver.starting(conditions), solver.steps(conditions));
    }

    /**
     * Solves a linear equation with constant coefficients and starting values at 0 with the Laplace transform, and records
     * each step, written as LaTeX. The steps transform both sides, which turns the equation into one without
     * derivatives, solve it for the transform of the solution, and turn that back into a function with partial fractions.
     * The solution is that of {@link #solve(InitialConditions)}, though its terms may come in another order.
     * @param conditions as many starting values as the order of the equation, at the point 0
     * @return the solution and its steps
     * @throws NullPointerException when the conditions are null
     * @throws IllegalArgumentException when the conditions do not fit the equation, as for
     * {@link #solve(InitialConditions)}, or are at another point than 0
     * @throws UnsupportedOperationException when the equation is of another kind, or when the partial fractions
     * have no exact form
     */
    public Solution<DifferentialSolution> solveWithLaplaceTransform(final InitialConditions conditions) {
        check(conditions);
        if (conditions.point().signum() != 0) {
            throw new IllegalArgumentException("The Laplace transform needs the starting values at 0, not at "
                    + conditions.point());
        }
        final List<ExactNumber> coefficients = this.linear.flatMap(LinearForm::constants).orElseThrow(() ->
                new UnsupportedOperationException("The Laplace transform only solves linear equations whose coefficients are "
                        + "fractions or square roots: " + this.text));
        final ExponentialPolynomial right = this.linear.get().rightSide().orElseThrow(this::unsupportedRightSide);
        try {
            final LaplaceSolver solver = LaplaceSolver.of(this, coefficients, right, conditions.values()).orElseThrow(() ->
                    new UnsupportedOperationException("The transform of the solution has no partial fractions with fractions or "
                            + "square roots as numbers: " + this.text));
            return new Solution<>(solver.solution(), solver.steps());
        } catch (ArithmeticException e) {
            throw withoutExactForm(e);
        }
    }

    /**
     * {@return the value that the equation gives for its highest derivative} For y' = x + y² that is the slope of the
     * solution through a point (x, y), so the slopes at many points show how all the solutions run. It is infinite or
     * not a number where the equation gives no value.
     * @param x the value of the variable
     * @param values the values of the function and its derivatives below the highest, in this order; as many as the order
     * @throws IllegalArgumentException when there are more or fewer values than the order
     * @throws UnsupportedOperationException when the equation cannot be solved for its highest derivative, such as
     * y'² = y
     */
    public double highestDerivative(final double x, final double... values) {
        if (values.length != this.order) {
            throw new IllegalArgumentException(needed("value", values.length));
        }
        return numeric().at(x, values);
    }

    /**
     * {@return the values of the solution with the given starting values, worked out as decimals} This needs no formula
     * for the solution, so it also works for equations that {@link #solve(InitialConditions)} refuses, such as
     * y' = x + y² or that of a pendulum, y'' = -sin(y).
     *
     * <p>The solution is followed in small steps with a Runge-Kutta method (Dormand and Prince, order 5), which picks the
     * length of each step so that its error stays below about 10⁻¹⁰ of the value.
     * @param conditions as many starting values as the order of the equation
     * @param end where to stop, before or after the starting point
     * @throws NullPointerException when the conditions are null
     * @throws IllegalArgumentException when the conditions do not fit the equation, as for
     * {@link #solve(InitialConditions)}, or when the end is not a finite number other than the starting point
     * @throws UnsupportedOperationException when the equation cannot be solved for its highest derivative, such as
     * y'² = y
     * @throws ArithmeticException when the equation gives no value for the highest derivative at the starting point
     */
    public NumericSolution solveNumerically(final InitialConditions conditions, final double end) {
        check(conditions);
        final double start = conditions.point().doubleValue();
        if (!Double.isFinite(end) || end == start) {
            throw new IllegalArgumentException("The end has to be a finite number other than the starting point " + start
                    + ", not " + end);
        }
        final double[] values = conditions.values().stream().mapToDouble(ExactNumber::doubleValue).toArray();
        final HighestDerivative highest = numeric();
        if (!Double.isFinite(highest.at(start, values))) {
            throw new ArithmeticException("The equation has no value for the highest derivative at the starting values");
        }
        // y, y', … are followed together, where the derivative of each is the next
        return new NumericSolution(RungeKutta.follow((x, state) -> {
            final double[] derivatives = Arrays.copyOfRange(state, 1, state.length + 1);
            derivatives[state.length - 1] = highest.at(x, state);
            return derivatives;
        }, start, values, end), 0);
    }

    /** {@return the highest derivative as a function of the variable and the lower derivatives} */
    private HighestDerivative numeric() {
        final String highest = EquationReader.mark(this.order);
        final LinearForm form = LinearForm.of(this.relation.left(), this.relation.right(), Map.of(highest, this.order))
                .filter(parts -> !parts.coefficients().isEmpty()).orElseThrow(() -> new UnsupportedOperationException(
                        "This differential equation cannot be solved for its highest derivative: " + this.text));
        final MultivariateFunction coefficient = function(form.coefficients().get(this.order));
        final Optional<MultivariateFunction> rest = form.rest().map(this::function);
        final Variable x = new Variable(this.variable);
        final List<Variable> names = IntStream.range(0, this.order)
                .mapToObj(i -> new Variable(i == 0 ? this.function : EquationReader.mark(i))).toList();
        return (at, values) -> {
            final Map<Variable, Double> point = new HashMap<>(Map.of(x, at));
            for (int i = 0; i < values.length; i++) {
                point.put(names.get(i), values[i]);
            }
            return (0 - rest.map(part -> part.evaluate(point)).orElse(0.0)) / coefficient.evaluate(point);
        };
    }

    private MultivariateFunction function(final Expression part) {
        try {
            return Functions.parse(ExpressionPrinter.print(part));
        } catch (ParseException e) {
            throw new UnsupportedOperationException("A part of this equation has no value: " + this.text, e);
        }
    }

    private String needed(final String what, final int count) {
        return "An equation of order " + this.order + " needs " + this.order + " " + what + (this.order == 1 ? "" : "s")
                + ", not " + count;
    }

    private void check(final InitialConditions conditions) {
        if (!conditions.functionName().equals(this.function)) {
            throw new IllegalArgumentException("The equation is for " + this.function + ", but the starting values are for "
                    + conditions.functionName());
        }
        if (conditions.values().size() != this.order) {
            throw new IllegalArgumentException(needed("starting value", conditions.values().size()));
        }
    }

    private EquationSolver solver() {
        if (this.linear.isEmpty()) {
            return separable();
        }
        final LinearForm form = this.linear.get();
        final Optional<EquationSolver> solver = withConstantCoefficients(form);
        if (solver.isPresent()) {
            return solver.get();
        }
        if (this.order > 1) {
            throw form.constants().isPresent() ? unsupportedRightSide() : new UnsupportedOperationException(
                    "Only differential equations of order 1, or whose coefficients are fractions or square roots, can be "
                            + "solved: " + this.text);
        }
        try {
            return new IntegratingFactorSolver(this, read(form.coefficients().get(1)), read(form.coefficients().get(0)),
                    read(form.rest().orElse(null)).times(ExactNumber.of(-1)), constants(1).get(0));
        } catch (ArithmeticException e) {
            throw withoutExactForm(e);
        }
    }

    /** {@return the solver for y' = f(x)·g(y)} */
    private EquationSolver separable() {
        final UnsupportedOperationException problem = new UnsupportedOperationException("This differential equation is not "
                + "linear, and it cannot be written as " + this.function + "' = f(" + this.variable + ")*g(" + this.function
                + "): " + this.text);
        if (this.order > 1) {
            throw problem;
        }
        try {
            return new SeparableSolver(this, Separation.ofEquation(read(this.relation.left()).minus(read(this.relation.right())),
                    EquationReader.mark(1), this.variable, this.function).orElseThrow(() -> problem), constants(1).get(0));
        } catch (ArithmeticException e) {
            throw withoutExactForm(e);
        }
    }

    private UnsupportedOperationException withoutExactForm(final ArithmeticException cause) {
        return new UnsupportedOperationException("A number in this equation or its solution has no exact form: "
                + this.text, cause);
    }

    /** {@return the solver for constant coefficients and a right side of powers, exponentials and waves} */
    private Optional<EquationSolver> withConstantCoefficients(final LinearForm form) {
        final Optional<ExponentialPolynomial> right = form.rightSide();
        if (right.isEmpty()) {
            return Optional.empty();
        }
        try {
            return form.constants().map(coefficients -> new LinearSolver(this, coefficients, right.get(),
                    constants(this.order)));
        } catch (ArithmeticException e) {
            // two different square roots meet, such as √2 and √3
            return Optional.empty();
        }
    }

    private FormulaSum read(final Expression part) {
        try {
            return part == null ? FormulaSum.ZERO : FormulaReader.read(part);
        } catch (UnsupportedOperationException e) {
            throw new UnsupportedOperationException("This differential equation cannot be solved: " + this.text + " ("
                    + e.getMessage() + ")", e);
        }
    }

    private UnsupportedOperationException unsupportedRightSide() {
        return new UnsupportedOperationException("The terms without " + this.function + " can only be sums and products of "
                + "powers of " + this.variable + ", e^(k" + this.variable + "), sin(k" + this.variable + ") and cos(k"
                + this.variable + "), with fractions or a square root as numbers: " + this.text);
    }

    /** {@return names for the constants of a solution: C for one, C_1, C_2 and so on for more} */
    private List<Variable> constants(final int count) {
        final String letter = Stream.of("C", "K", "A")
                .filter(name -> !name.equals(this.function) && !name.equals(this.variable)).findFirst().orElseThrow();
        return count == 1 ? List.of(new Variable(letter))
                : IntStream.rangeClosed(1, count).mapToObj(i -> new Variable(letter + "_" + i)).toList();
    }

    /** {@return the equation as it was written} */
    @Override
    public String toString() {
        return this.text;
    }

    /** {@return the equation as LaTeX, with primes for derivatives, such as {@code y'' + 3y' + 2y = 0}} */
    public String toLatex() {
        return EquationReader.withDerivatives(LatexPrinter.print(this.relation), this.function);
    }
}
