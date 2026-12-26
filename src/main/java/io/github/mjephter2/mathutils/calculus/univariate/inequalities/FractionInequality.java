package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.parser.FormulaWriter;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * An inequality whose sides are polynomials, or sums, products and quotients of polynomials, such
 * as (x - 1)/(x + 2) &lt;= 0. Which side is larger can only change where the sides are equal or
 * where a denominator is 0, so those points cut the real line into intervals that are each kept or
 * not from one point inside.
 */
final class FractionInequality {

    /** How far two points worked out numerically can be from each other and still be the same, relative to their size. */
    private static final double TOLERANCE = 1e-9;

    /** The most characters an exact value in a step has, such as -1234/5678; a longer one is rounded. */
    private static final int LONGEST_VALUE = 10;

    private static final UnivariateFunction ZERO = new ConstantFunction("z", 0);

    private final UnivariateFunction left;
    private final UnivariateFunction right;
    private final InequalityType type;
    private final List<UnivariateFunction> denominators = new ArrayList<>();

    private FractionInequality(final UnivariateFunction left, final UnivariateFunction right, final InequalityType type) {
        this.left = left;
        this.right = right;
        this.type = type;
        addDenominators(left, this.denominators);
        addDenominators(right, this.denominators);
    }

    /** {@return the inequality, or empty when a side is not made of polynomials alone} */
    static Optional<FractionInequality> of(final UnivariateFunction left, final UnivariateFunction right,
            final InequalityType type) {
        return isMadeOfPolynomials(left) && isMadeOfPolynomials(right)
                ? Optional.of(new FractionInequality(left, right, type)) : Optional.empty();
    }

    /** {@return whether the function is a polynomial, or a sum, product or quotient of polynomials} */
    private static boolean isMadeOfPolynomials(final UnivariateFunction function) {
        if (function instanceof RationalFunction fraction) {
            return isMadeOfPolynomials(fraction.getNumerator()) && isMadeOfPolynomials(fraction.getDenominator());
        } else if (function instanceof CompositeFunction product) {
            return product.getRadicalFactors().isEmpty() && product.getExponentialFunctions().isEmpty()
                    && product.getTrigonometricFunctions().isEmpty()
                    && Stream.concat(product.getRationalFunctions().stream(), product.getOthers().stream())
                            .allMatch(FractionInequality::isMadeOfPolynomials);
        } else if (function instanceof ComplexFunction sum) {
            return sum.getFunctions().stream().allMatch(FractionInequality::isMadeOfPolynomials);
        }
        return function instanceof PolynomialFunction || function instanceof ConstantFunction;
    }

    /** {@return the numbers where both sides are defined and the inequality holds} */
    RealSet solve() {
        final EquationSolution equal = whereEqual(this.left, this.right);
        if (isUndefinedEverywhere()) {
            return RealSet.empty();
        } else if (!equal.intervals().isEmpty()) {
            return this.type.holds(0) ? equal.intervals() : RealSet.empty();
        }
        final List<Range> kept = new ArrayList<>();
        final List<Point> points = points(equal);
        for (int i = 0; i <= points.size(); i++) {
            final Range interval = interval(points, i);
            if (this.type.holds(signAt(testPoint(interval)))) {
                kept.add(interval);
            }
            if (i < points.size() && points.get(i).isRoot && this.type.holds(0)) {
                kept.add(Range.singleton(points.get(i).value));
            }
        }
        return RealSet.of(kept);
    }

    /** {@return whether a denominator is 0 wherever it is defined, as in 1/(x - x), so that a side is defined nowhere} */
    private boolean isUndefinedEverywhere() {
        return this.denominators.stream().anyMatch(denominator -> !whereEqual(denominator, ZERO).intervals().isEmpty());
    }

    /**
     * {@return the points where the comparison can change, in increasing order: the zeros of the
     * denominators and the roots given}
     */
    private List<Point> points(final EquationSolution equal) {
        final List<Point> points = new ArrayList<>();
        this.denominators.forEach(denominator -> addNew(points, whereEqual(denominator, ZERO), false));
        addNew(points, equal, true);
        points.sort(Comparator.comparingDouble(Point::value));
        return points;
    }

    /** {@return the open interval before the point with the given index, or after the last one} */
    private static Range interval(final List<Point> points, final int index) {
        return Range.open(index == 0 ? Double.NEGATIVE_INFINITY : points.get(index - 1).value,
                index == points.size() ? Double.POSITIVE_INFINITY : points.get(index).value);
    }

    /** {@return the point inside an interval that decides whether it is kept} */
    private static double testPoint(final Range interval) {
        return PolynomialInequality.pointInside(interval.getLowerBound(), interval.getUpperBound());
    }

    /**
     * {@return the solution and its steps} See {@link GeneralInequality#solveWithSteps()}.
     */
    Solution<RealSet> solveWithSteps() {
        final RealSet answer = solve();
        final Map<Double, ExactValue> exact = exactValues();
        final String x = Latex.variable(varName());
        final List<Step> steps = new ArrayList<>();
        if (isUndefinedEverywhere()) {
            steps.add(Step.of("inequality.undefinedEverywhere", x + " \\in " + Latex.set(answer)));
            return new Solution<>(answer, steps);
        }
        for (final UnivariateFunction denominator : this.denominators) {
            if (isNumber(denominator)) {
                continue;
            }
            final EquationSolution zeros = whereEqual(denominator, ZERO);
            final String latex = FormulaWriter.latex(denominator);
            steps.add(zeros.roots().isEmpty() ? Step.of("inequality.denominatorNeverZero", latex + " \\ne 0")
                    : Step.of("inequality.denominatorZeros", latex + " = 0 \\iff " + x + " \\in " + latexList(zeros),
                            Map.of("zeros", textList(zeros))));
        }
        final Solution<EquationSolution> equal = equation(this.left, this.right).solveWithSteps();
        final String sides = FormulaWriter.latex(this.left) + " = " + FormulaWriter.latex(this.right);
        if (!equal.result().intervals().isEmpty()) {
            steps.add(Step.of("inequality.sidesAlwaysEqual", sides));
        } else {
            addTests(steps, equal, sides, x);
        }
        if (!equal.result().intervals().isEmpty() || !equal.result().roots().isEmpty()) {
            final String where = equal.result().intervals().isEmpty() ? latexList(equal.result())
                    : Latex.set(equal.result().intervals(), exact);
            steps.add(this.type.holds(0) ? Step.of("inequality.equalKept", x + " \\in " + where)
                    : Step.of("inequality.equalDropped", x + " \\notin " + where));
        }
        steps.add(Step.of("inequality.interval", x + " \\in " + Latex.set(answer, exact)));
        return new Solution<>(answer, steps);
    }

    /** Adds the step that finds where the sides are equal, then one that tests a point in each interval. */
    private void addTests(final List<Step> steps, final Solution<EquationSolution> equal, final String sides,
            final String x) {
        final EquationSolution roots = equal.result();
        steps.add(roots.roots().isEmpty()
                ? new Step("inequality.sidesNeverEqual", sides.replace(" = ", " \\ne "), Map.of(), equal.steps())
                : new Step("inequality.sidesEqual", sides + " \\iff " + x + " \\in " + latexList(roots),
                        Map.of("roots", textList(roots)), equal.steps()));
        final List<Point> points = points(roots);
        for (int i = 0; i <= points.size(); i++) {
            final double point = testPoint(interval(points, i));
            final boolean kept = this.type.holds(signAt(point));
            final Map<String, String> values = new LinkedHashMap<>();
            values.put("variable", varName());
            values.put("interval", "(" + (i == 0 ? "-\u221e" : points.get(i - 1)) + ", "
                    + (i == points.size() ? "\u221e" : points.get(i)) + ")");
            values.put("point", Latex.plainNumber(point));
            values.put("left", text(this.left, point));
            values.put("right", text(this.right, point));
            steps.add(Step.of(kept ? "inequality.sidesKept" : "inequality.sidesDropped",
                    x + " = " + Latex.number(point) + ": \\quad " + latex(this.left, point) + " "
                            + LinearInequality.symbol(kept ? this.type : this.type.negation()) + " "
                            + latex(this.right, point), values));
        }
    }

    /** {@return the variable of the inequality: a constant has none, so it takes the other side's, or x} */
    private String varName() {
        return Stream.of(this.left, this.right).map(UnivariateFunction::getVarName).filter(Objects::nonNull)
                .findFirst().orElse("x");
    }

    private static boolean isNumber(final UnivariateFunction function) {
        return ExactBounds.asPolynomial(function).filter(polynomial -> polynomial.getDegree() == 0).isPresent();
    }

    /** {@return the value of a side at a point as LaTeX, exact when it is a short fraction} */
    private static String latex(final UnivariateFunction side, final double point) {
        return shortValue(side, point).map(ExactValue::toLatex).orElseGet(() -> Latex.rounded(side.evaluate(point)));
    }

    /** {@return the value of a side at a point as plain text, exact when it is a short fraction} */
    private static String text(final UnivariateFunction side, final double point) {
        return shortValue(side, point).map(ExactValue::toString).orElseGet(() -> Latex.rounded(side.evaluate(point)));
    }

    /** {@return the exact value of a side at a point, when it is known and short enough to read} */
    private static Optional<ExactValue> shortValue(final UnivariateFunction side, final double point) {
        return side.exactValueAt(ExactNumber.of(point)).filter(value -> value.toString().length() <= LONGEST_VALUE);
    }

    /** {@return the roots as a LaTeX set, such as \{-2, 2\}, exact where they are known exactly} */
    private static String latexList(final EquationSolution solution) {
        return roots(solution).map(point -> point.exact != null ? point.exact.toLatex() : Latex.number(point.value))
                .collect(Collectors.joining(", ", "\\{", "\\}"));
    }

    /** {@return the roots as plain text, such as -2, 2, exact where they are known exactly} */
    private static String textList(final EquationSolution solution) {
        return roots(solution).map(Point::toString).collect(Collectors.joining(", "));
    }

    private static Stream<Point> roots(final EquationSolution solution) {
        final List<Point> points = new ArrayList<>();
        addNew(points, solution, true);
        return points.stream().sorted(Comparator.comparingDouble(Point::value));
    }

    /**
     * {@return the exact value of each finite bound of {@link #solve()}'s answer that has one, keyed
     * by the bound as it appears there}
     */
    Map<Double, ExactValue> exactValues() {
        final List<ExactValue> known = new ArrayList<>(whereEqual(this.left, this.right).exactValues().values());
        this.denominators.forEach(denominator -> known.addAll(whereEqual(denominator, ZERO).exactValues().values()));
        return ExactBounds.valuesOf(solve(), known);
    }

    /** Adds every denominator in the function, also those inside a numerator or another denominator. */
    private static void addDenominators(final UnivariateFunction function, final List<UnivariateFunction> denominators) {
        if (function instanceof RationalFunction fraction) {
            if (!denominators.contains(fraction.getDenominator())) {
                denominators.add(fraction.getDenominator());
            }
            addDenominators(fraction.getNumerator(), denominators);
            addDenominators(fraction.getDenominator(), denominators);
        } else if (function instanceof CompositeFunction product) {
            product.getRationalFunctions().forEach(factor -> addDenominators(factor, denominators));
            product.getOthers().forEach(factor -> addDenominators(factor, denominators));
        } else if (function instanceof ComplexFunction sum) {
            sum.getFunctions().forEach(term -> addDenominators(term, denominators));
        }
    }

    /** {@return where two functions made of polynomials are equal} */
    private static EquationSolution whereEqual(final UnivariateFunction first, final UnivariateFunction second) {
        return equation(first, second).solve();
    }

    private static GeneralEquation equation(final UnivariateFunction first, final UnivariateFunction second) {
        return GeneralEquation.builder().leftSide(first).rightSide(second).build();
    }

    /** Adds the roots of the solution that are not among the points yet. */
    private static void addNew(final List<Point> points, final EquationSolution solution, final boolean areRoots) {
        for (final double root : solution.roots().keySet()) {
            final Point point = new Point(root, solution.exactValues().get(root), areRoots);
            if (points.stream().noneMatch(point::isSameAs)) {
                points.add(point);
            }
        }
    }

    /**
     * A number where the comparison can change.
     * @param value the number
     * @param exact its exact value, or null when only the double is known
     * @param isRoot whether the sides are equal there, rather than one of them undefined
     */
    private record Point(double value, ExactValue exact, boolean isRoot) {

        /** {@return whether both stand for the same number: equal when both are exact, else within the tolerance} */
        boolean isSameAs(final Point other) {
            return this.exact != null && other.exact != null ? this.exact.equals(other.exact)
                    : Math.abs(this.value - other.value) <= TOLERANCE * Math.max(1, Math.abs(this.value));
        }

        /** {@return the number as plain text, exact when its exact value is known} */
        @Override
        public String toString() {
            return this.exact != null ? this.exact.toString() : Latex.plainNumber(this.value);
        }
    }

    /**
     * {@return the sign of left - right at a point, from the exact values of the sides there when
     * they have them, so that sides that are nearly equal are still told apart}
     */
    private double signAt(final double point) {
        final ExactNumber x = ExactNumber.of(point);
        return this.left.exactValueAt(x).orElse(null) instanceof ExactNumber leftValue
                && this.right.exactValueAt(x).orElse(null) instanceof ExactNumber rightValue
                ? leftValue.subtract(rightValue).signum()
                : Math.signum(this.left.evaluate(point) - this.right.evaluate(point));
    }
}
