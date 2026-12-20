package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * An inequality between two polynomials. It is stored as left - right compared with 0.
 */
public final class PolynomialInequality implements Inequality {

    private static final Logger LOGGER = Logger.getLogger(PolynomialInequality.class.getName());

    private final PolynomialFunction leftSide;
    private final PolynomialFunction rightSide;
    private final InequalityType type;
    private final int degree;
    private final boolean givenRightSideIsZero;

    /**
     * The inequality left (type) right, stored as left - right (type) 0.
     * @param type the comparison between the sides
     * @param leftSide the left side
     * @param rightSide the right side
     * @throws IllegalArgumentException when a side is null
     */
    public PolynomialInequality(final InequalityType type, final PolynomialFunction leftSide, final PolynomialFunction rightSide) {
        if (leftSide == null || rightSide == null) {
            throw new IllegalArgumentException("Null argument(s) passed.");
        }

        this.type = type;
        this.givenRightSideIsZero = rightSide.isZeroFunction();
        // Move everything to the left side: left - right (type) 0. The polynomials passed in are unchanged.
        this.leftSide = leftSide.subtract(rightSide);
        this.rightSide = rightSide.subtract(rightSide);
        this.degree = computeDegree();
    }

    private int computeDegree() {
        return Stream.of(this.leftSide.getTerms(), this.rightSide.getTerms())
                .map(terms -> terms.stream()
                        .mapToInt(PolynomialTerm::getExponent)
                        .max()
                        .orElse(0))
                .max(Integer::compareTo)
                .orElse(0);
    }

    /**
     * Solves left - right (type) 0. Degree 0 and 1 go to {@link LinearInequality}. A higher degree
     * uses the real roots of left - right ({@link PolynomialFunction#realRoots}): the polynomial
     * keeps one sign between two neighbouring roots, so each gap is kept or not from its sign at
     * one point inside, and each root (where the polynomial is 0) is kept for ≤, ≥ and =.
     * Neighbouring kept pieces are joined, so x² ≥ 0 gives (-∞, ∞) and x² - 4 ≥ 0 gives
     * (-∞, -2] ∪ [2, ∞). EQUAL_TO is an equation rather than an inequality: it gives the roots,
     * and a warning is logged. The roots of a polynomial of degree 2 are worked out exactly, as
     * {@link QuadraticEquation#solve()} does; {@link #exactValues()} gives their exact values.
     */
    @Override
    public RealSet solve() {
        // A linear left side is solved as a linear inequality
        if (this.degree <= 1) {
            return new LinearInequality(this.type, this.leftSide, this.rightSide).solve();
        }

        if (this.type == InequalityType.EQUAL_TO) {
            LOGGER.warning(() -> "Inequality " + this.leftSide + " = 0 presented as equality; solving it as an equation.");
        }

        final List<Double> roots = roots();

        // The pieces of the real line in order: gap, root, gap, root, ..., gap
        final List<Range> pieces = new ArrayList<>();
        final List<Boolean> kept = new ArrayList<>();
        double previous = Double.NEGATIVE_INFINITY;
        for (final double root : roots) {
            pieces.add(Range.open(previous, root));
            kept.add(holds(Math.signum(valueAt(pointInside(previous, root)))));
            pieces.add(Range.closed(root, root));
            kept.add(holds(0));
            previous = root;
        }
        pieces.add(Range.open(previous, Double.POSITIVE_INFINITY));
        kept.add(holds(Math.signum(valueAt(pointInside(previous, Double.POSITIVE_INFINITY)))));

        // Kept pieces that meet (a gap and its kept root) join into one interval
        final List<Range> result = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            if (kept.get(i)) {
                result.add(pieces.get(i));
            }
        }
        return RealSet.of(result);
    }

    /** {@return the real roots of left - right in increasing order, from the exact roots when the degree is 2} */
    private List<Double> roots() {
        return this.degree == 2 ? new ArrayList<>(quadraticRoots().roots().keySet())
                : PolynomialFunction.realRoots(this.leftSide);
    }

    /**
     * {@return the value of left - right at a test point, worked out exactly from the point as
     * {@link ExactNumber#of(double)} reads it and then rounded, so that the value at 5/12 of
     * 12x² - 10x + 2 is exactly -1/12; worked out with doubles when a coefficient is NaN (not a
     * number) or infinite}
     */
    private double valueAt(final double point) {
        final List<PolynomialTerm> terms = this.leftSide.getTerms();
        if (!terms.stream().allMatch(term -> Double.isFinite(term.getCoefficient()))) {
            return this.leftSide.evaluate(point);
        }
        final ExactNumber x = ExactNumber.of(point);
        ExactNumber value = ExactNumber.ZERO;
        for (final PolynomialTerm term : terms) {
            ExactNumber power = ExactNumber.ONE;
            for (int i = 0; i < term.getExponent(); i++) {
                power = power.multiply(x);
            }
            value = value.add(ExactNumber.of(term.getCoefficient()).multiply(power));
        }
        return value.doubleValue();
    }

    private EquationSolution quadraticRoots() {
        return new QuadraticEquation(this.leftSide, this.rightSide).solve();
    }

    /**
     * {@return the exact value of each finite bound of {@link #solve()}'s answer that has one,
     * keyed by the bound as it appears there, such as -√2 and √2 for x² &lt; 2} Bounds are known
     * exactly for degree 1 (see {@link LinearInequality#exactValues()}) and degree 2, when no
     * coefficient is NaN (not a number) or infinite; for a higher degree the map is empty. The
     * answer can be written with these values by {@link RealSet#toString(Map)} and
     * {@link Latex#set(RealSet, Map)}.
     */
    public Map<Double, ExactNumber> exactValues() {
        if (this.degree <= 1) {
            return new LinearInequality(this.type, this.leftSide, this.rightSide).exactValues();
        }
        return this.degree == 2 ? quadraticRoots().exactRoots() : Map.of();
    }

    /**
     * Solves the inequality as {@link #solve()} does and records each step, written as LaTeX.
     * Degree 0 and 1 give the steps of {@link LinearInequality#solveWithSteps()}. A higher
     * degree gives these steps, each named by its rule:
     * <ol>
     *   <li>{@code inequality.moveTermsLeft}: every term is moved to the left, giving
     *   p(x) (type) 0; left out when the right side was already 0;</li>
     *   <li>{@code inequality.roots}: the real roots of p (value {@code roots}), or
     *   {@code inequality.noRoots} when it has none;</li>
     *   <li>{@code inequality.testKept} or {@code inequality.testDropped}, once for each interval
     *   between neighbouring roots: p is evaluated at a point inside it (values
     *   {@code interval}, {@code point} and {@code value}), and the interval is kept when that
     *   value satisfies the inequality;</li>
     *   <li>{@code inequality.rootsKept} or {@code inequality.rootsDropped}, when p has roots:
     *   p is 0 at the roots, which they satisfy only for &le;, &ge; and =;</li>
     *   <li>{@code inequality.interval}: the answer in interval notation.</li>
     * </ol>
     * @return the solution and its steps
     */
    public Solution<RealSet> solveWithSteps() {
        if (this.degree <= 1) {
            return new LinearInequality(this.type, this.leftSide, this.rightSide).solveWithSteps();
        }
        final String x = Latex.variable(this.leftSide.getVarName());
        final RealSet answer = solve();
        final List<Double> roots = roots();
        final Map<Double, ExactNumber> exact = exactValues();
        final List<Step> steps = new ArrayList<>();
        if (!this.givenRightSideIsZero) {
            steps.add(Step.of("inequality.moveTermsLeft",
                    this.leftSide.toLatex() + " " + LinearInequality.symbol(this.type) + " 0"));
        }
        if (roots.isEmpty()) {
            steps.add(Step.of("inequality.noRoots", this.leftSide.toLatex() + " \\ne 0"));
        } else {
            final String rootList = roots.stream().map(root -> latex(root, exact)).collect(Collectors.joining(", "));
            final String rootText = roots.stream().map(root -> text(root, exact)).collect(Collectors.joining(", "));
            steps.add(Step.of("inequality.roots", this.leftSide.toLatex() + " = 0 \\iff " + x
                    + " \\in \\{" + rootList + "\\}", Map.of("roots", rootText)));
        }
        double previous = Double.NEGATIVE_INFINITY;
        for (int i = 0; i <= roots.size(); i++) {
            final double next = i < roots.size() ? roots.get(i) : Double.POSITIVE_INFINITY;
            final double point = pointInside(previous, next);
            final double value = valueAt(point) + 0.0;
            final boolean kept = holds(Math.signum(value));
            final Map<String, String> values = new LinkedHashMap<>();
            values.put("variable", this.leftSide.getVarName());
            values.put("interval", openInterval(previous, next, exact));
            values.put("point", Latex.plainNumber(point));
            values.put("value", Latex.plainNumber(value));
            steps.add(Step.of(kept ? "inequality.testKept" : "inequality.testDropped",
                    x + " = " + Latex.number(point) + ": \\quad " + Latex.number(value) + " "
                            + LinearInequality.symbol(kept ? this.type : negation(this.type)) + " 0",
                    values));
            previous = next;
        }
        if (!roots.isEmpty()) {
            final boolean kept = holds(0);
            steps.add(Step.of(kept ? "inequality.rootsKept" : "inequality.rootsDropped",
                    "0 " + LinearInequality.symbol(kept ? this.type : negation(this.type)) + " 0"));
        }
        steps.add(Step.of("inequality.interval", x + " \\in " + Latex.set(answer, exact)));
        return new Solution<>(answer, steps);
    }

    /** {@return the type that holds exactly when the given one does not} */
    private static InequalityType negation(final InequalityType type) {
        return switch (type) {
            case LESS_THAN -> InequalityType.GREATER_THAN_OR_EQUAL_TO;
            case LESS_THAN_OR_EQUAL_TO -> InequalityType.GREATER_THAN;
            case GREATER_THAN -> InequalityType.LESS_THAN_OR_EQUAL_TO;
            case GREATER_THAN_OR_EQUAL_TO -> InequalityType.LESS_THAN;
            case EQUAL_TO -> InequalityType.NOT_EQUAL_TO;
            case NOT_EQUAL_TO -> InequalityType.EQUAL_TO;
        };
    }

    /** {@return whether a value of left - right with this sign (-1, 0 or 1) satisfies the inequality} */
    private boolean holds(final double sign) {
        return switch (this.type) {
            case LESS_THAN -> sign < 0;
            case LESS_THAN_OR_EQUAL_TO -> sign <= 0;
            case GREATER_THAN -> sign > 0;
            case GREATER_THAN_OR_EQUAL_TO -> sign >= 0;
            case NOT_EQUAL_TO -> sign != 0;
            case EQUAL_TO -> sign == 0;
        };
    }

    /**
     * {@return a point strictly between two neighbouring roots, either of which may be infinite}
     * It is a whole number when one sits well inside, so that the steps are easy to follow:
     * 0 for the whole line, the whole number 1 to 2 below or above the one finite root, or
     * the midpoint rounded to a whole number when that stays in the middle half of the gap.
     */
    private static double pointInside(final double low, final double high) {
        if (Double.isInfinite(low) && Double.isInfinite(high)) {
            return 0;
        } else if (Double.isInfinite(low)) {
            return Math.floor(high) - 1;
        } else if (Double.isInfinite(high)) {
            return Math.ceil(low) + 1;
        }
        final double middle = (low + high) / 2;
        final double rounded = Math.rint(middle);
        return Math.abs(rounded - middle) <= (high - low) / 4 ? rounded + 0.0 : middle;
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

    /**
     * {@return the type}
     */
    public InequalityType getType() {
        return this.type;
    }

    /**
     * {@return the degree}
     */
    public int getDegree() {
        return this.degree;
    }

    @Override
    public String toString() {
        return this.getLeftSide().formula() + " " + this.getType().getSymbol() + " " + this.getRightSide().formula();
    }

    /**
     * {@return the open interval between two neighbouring roots, written as plain text for an
     * explanation, such as {@code (-∞, -2)}, {@code (-2, 2)} or {@code (-∞, ∞)}}
     * @param from the lower end, or negative infinity
     * @param to the upper end, or positive infinity
     */
    private static String openInterval(final double from, final double to, final Map<Double, ExactNumber> exact) {
        return "(" + (Double.isInfinite(from) ? "-\u221e" : text(from, exact)) + ", "
                + (Double.isInfinite(to) ? "\u221e" : text(to, exact)) + ")";
    }

    /** {@return a root as LaTeX, exactly when its exact value is known} */
    private static String latex(final double root, final Map<Double, ExactNumber> exact) {
        final ExactNumber value = exact.get(root);
        return value != null ? value.toLatex() : Latex.number(root);
    }

    /** {@return a root as plain text, exactly when its exact value is known} */
    private static String text(final double root, final Map<Double, ExactNumber> exact) {
        final ExactNumber value = exact.get(root);
        return value != null ? value.toString() : Latex.plainNumber(root);
    }
}
