package io.github.mjephter2.mathutils.calculus.univariate.inequalities;


import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * An inequality between two polynomials of degree 1 or less, such as 2x + 1 {@code <} x + 4.
 */
public final class LinearInequality implements Inequality {

    private static final Logger LOGGER = Logger.getLogger(LinearInequality.class.getName());

    private final InequalityType type;
    private final PolynomialFunction leftSide;
    private final PolynomialFunction rightSide;

    /**
     * The inequality left (type) right between two polynomials of degree 1 or less.
     * @param type the comparison between the sides
     * @param leftSide the left side
     * @param rightSide the right side
     * @throws IllegalArgumentException when a side is null or has a degree above 1
     */
    public LinearInequality(final InequalityType type, final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        if (leftSide == null || rightSide == null) {
            throw new IllegalArgumentException("Null argument(s) passed.");
        }

        if (leftSide.getTerms().stream().anyMatch(term -> term.getExponent() > 1) ||
                rightSide.getTerms().stream().anyMatch(term -> term.getExponent() > 1)) {
            throw new IllegalArgumentException("Invalid degree(s) passed.");
        }

        this.type = type;
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Solves the inequality. Both sides are reduced to slope · x  (type)  constant, with
     * slope = (left x coefficient) - (right x coefficient) and
     * constant = (right constant) - (left constant). Either side may be the zero polynomial,
     * which has no terms (as in x ≥ 0).
     * <ul>
     *   <li>slope 0: the inequality 0 (type) constant holds for every x or for none.</li>
     *   <li>otherwise: x (type) constant / slope, with the type reversed when the slope is
     *   negative. NOT_EQUAL_TO gives every number except constant / slope.</li>
     *   <li>EQUAL_TO is an equation rather than an inequality: it is solved as one (the single
     *   point constant / slope, every x or none when the slope is 0) and a warning is logged.</li>
     * </ul>
     * The bound constant / slope is worked out exactly; {@link #exactValues()} gives its exact value.
     */
    @Override
    public RealSet solve() {
        final double slope = coefficient(this.leftSide, 1) - coefficient(this.rightSide, 1);
        final double constant = coefficient(this.rightSide, 0) - coefficient(this.leftSide, 0);

        if (this.type == InequalityType.EQUAL_TO) {
            LOGGER.warning(() -> "Inequality " + this + " presented as equality; solving it as an equation.");
        }

        if (slope == 0) {
            final boolean holds = switch (this.type) {
                case LESS_THAN -> 0 < constant;
                case LESS_THAN_OR_EQUAL_TO -> 0 <= constant;
                case GREATER_THAN -> 0 > constant;
                case GREATER_THAN_OR_EQUAL_TO -> 0 >= constant;
                case NOT_EQUAL_TO -> 0 != constant;
                case EQUAL_TO -> 0 == constant;
            };
            return holds ? RealSet.all() : RealSet.empty();
        }

        final double bound = exactBound().map(ExactNumber::doubleValue).orElse(constant / slope) + 0.0;
        // Dividing by a negative slope flips the inequality (= and ≠ have no direction to flip)
        final InequalityType solvedType = slope < 0
                && this.type != InequalityType.NOT_EQUAL_TO && this.type != InequalityType.EQUAL_TO
                ? InequalityType.reverse(this.type)
                : this.type;
        return switch (solvedType) {
            case LESS_THAN -> RealSet.of(Range.lessThan(bound));
            case LESS_THAN_OR_EQUAL_TO -> RealSet.of(Range.atMost(bound));
            case GREATER_THAN -> RealSet.of(Range.greaterThan(bound));
            case GREATER_THAN_OR_EQUAL_TO -> RealSet.of(Range.atLeast(bound));
            case NOT_EQUAL_TO -> RealSet.ofValues(bound).complement();
            case EQUAL_TO -> RealSet.ofValues(bound);
        };
    }

    /**
     * {@return the exact value of the bound of {@link #solve()}'s answer, keyed by the bound as it
     * appears there, such as 1/3 for 3x &gt; 1; empty when the variable cancels out, or when a
     * coefficient is not known exactly, such as NaN (not a number), an infinite one or one like π} The answer can be written with these values by
     * {@link RealSet#toString(Map)} and {@link Latex#set(RealSet, Map)}.
     */
    public Map<Double, ExactNumber> exactValues() {
        return exactBound().map(bound -> Map.of(bound.doubleValue() + 0.0, bound)).orElse(Map.of());
    }

    /**
     * {@return constant / slope, worked out exactly, when every coefficient is known exactly (see
     * {@link ExactNumber#recognize(double)}) and the slope is not 0}
     */
    private Optional<ExactNumber> exactBound() {
        final Optional<ExactNumber> leftSlope = ExactNumber.recognize(coefficient(this.leftSide, 1));
        final Optional<ExactNumber> rightSlope = ExactNumber.recognize(coefficient(this.rightSide, 1));
        final Optional<ExactNumber> leftConstant = ExactNumber.recognize(coefficient(this.leftSide, 0));
        final Optional<ExactNumber> rightConstant = ExactNumber.recognize(coefficient(this.rightSide, 0));
        if (leftSlope.isEmpty() || rightSlope.isEmpty() || leftConstant.isEmpty() || rightConstant.isEmpty()) {
            return Optional.empty();
        }
        final ExactNumber slope = leftSlope.get().subtract(rightSlope.get());
        // Sides such as 0.30000000000000004x and 0.3x stand for the same slope: leave those to the doubles.
        return slope.signum() == 0 ? Optional.empty()
                : Optional.of(rightConstant.get().subtract(leftConstant.get()).divide(slope));
    }

    /**
     * Solves the inequality as {@link #solve()} does and records each step, written as LaTeX.
     * The steps, each named by its rule:
     * <ol>
     *   <li>{@code inequality.collect}: the variable terms are gathered on the left and the
     *   numbers on the right, giving a·x (type) c;</li>
     *   <li>{@code inequality.divide}: both sides are divided by a, when a is not 1 (value
     *   {@code a}); {@code inequality.divideAndFlip} when a is negative, which reverses the
     *   sign (except = and ≠, which have no direction);</li>
     *   <li>{@code inequality.interval}: the answer in interval notation.</li>
     * </ol>
     * When a is 0 the variable cancels: the steps are {@code inequality.noVariable}, showing
     * 0 (type) c, then {@code inequality.alwaysTrue} or {@code inequality.neverTrue}.
     * @return the solution and its steps
     */
    public Solution<RealSet> solveWithSteps() {
        final double slope = coefficient(this.leftSide, 1) - coefficient(this.rightSide, 1);
        final double constant = coefficient(this.rightSide, 0) - coefficient(this.leftSide, 0);
        final String x = Latex.variable(this.leftSide.getVarName());
        final RealSet answer = solve();
        final List<Step> steps = new ArrayList<>();
        if (slope == 0) {
            steps.add(Step.of("inequality.noVariable", "0 " + symbol(this.type) + " " + Latex.number(constant)));
            steps.add(Step.of(answer.isAll() ? "inequality.alwaysTrue" : "inequality.neverTrue",
                    x + " \\in " + Latex.set(answer)));
            return new Solution<>(answer, steps);
        }
        final String variableTerm = slope == 1 ? x : (slope == -1 ? "-" : Latex.number(slope)) + x;
        steps.add(Step.of("inequality.collect", variableTerm + " " + symbol(this.type) + " " + Latex.number(constant)));
        if (slope != 1) {
            final boolean flips = slope < 0 && this.type != InequalityType.EQUAL_TO
                    && this.type != InequalityType.NOT_EQUAL_TO;
            final InequalityType solvedType = flips ? InequalityType.reverse(this.type) : this.type;
            steps.add(Step.of(flips ? "inequality.divideAndFlip" : "inequality.divide",
                    x + " " + symbol(solvedType) + " " + exactBound().map(ExactNumber::toLatex)
                            .orElseGet(() -> Latex.number(constant / slope)),
                    Map.of("a", Latex.plainNumber(slope))));
        }
        steps.add(Step.of("inequality.interval", x + " \\in " + Latex.set(answer, exactValues())));
        return new Solution<>(answer, steps);
    }

    /** {@return the sign of a type written as LaTeX} */
    static String symbol(final InequalityType type) {
        return switch (type) {
            case LESS_THAN -> "<";
            case LESS_THAN_OR_EQUAL_TO -> "\\le";
            case GREATER_THAN -> ">";
            case GREATER_THAN_OR_EQUAL_TO -> "\\ge";
            case EQUAL_TO -> "=";
            case NOT_EQUAL_TO -> "\\ne";
        };
    }

    /** {@return the sum of a side's coefficients for the given exponent (0 when it has none)} */
    private static double coefficient(final PolynomialFunction side, final int exponent) {
        return side.getTerms().stream()
                .filter(term -> term.getExponent() == exponent)
                .mapToDouble(PolynomialTerm::getCoefficient)
                .sum();
    }

    @Override
    public String toString() {
        return this.leftSide.formula() + " " +  this.type.getSymbol() + " " + this.rightSide.formula();
    }

    /**
     * {@return the type}
     */
    public InequalityType getType() {
        return this.type;
    }

    /**
     * {@return the left side}
     */
    public PolynomialFunction getLeftSide() {
        return this.leftSide;
    }

    /**
     * {@return the right side}
     */
    public PolynomialFunction getRightSide() {
        return this.rightSide;
    }
}
