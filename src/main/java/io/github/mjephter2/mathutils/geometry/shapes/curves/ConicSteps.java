package io.github.mjephter2.mathutils.geometry.shapes.curves;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Records the steps that take a conic's general-form equation to its standard form: grouping the
 * x and y terms, completing the squares, and reading off the curve. When the equation has no xy
 * term every number is exact, so a radius of √7 stays √7. An equation with an xy term describes a
 * turned curve, which is described with rounded numbers.
 */
final class ConicSteps {

    private final ConicEquation equation;
    private final ConicKind kind;
    private final List<Step> steps = new ArrayList<>();

    private ConicSteps(final ConicEquation equation) {
        this.equation = equation;
        this.kind = equation.kind();
    }

    /**
     * {@return the steps that take the equation to its standard form and say what it describes}
     * @param equation the equation
     */
    static List<Step> of(final ConicEquation equation) {
        final ConicSteps recorder = new ConicSteps(equation);
        recorder.record();
        return recorder.steps;
    }

    private void record() {
        this.add(Step.of("conic.general", generalLatex(this.equation) + " = 0"));
        if (this.equation.b() != 0) {
            this.turned();
            return;
        }
        final ExactNumber a = ExactNumber.of(this.equation.a());
        final ExactNumber c = ExactNumber.of(this.equation.c());
        final ExactNumber d = ExactNumber.of(this.equation.d());
        final ExactNumber e = ExactNumber.of(this.equation.e());
        final ExactNumber f = ExactNumber.of(this.equation.f());
        if (a.signum() == 0) {
            this.parabolic(c, e, d, f, "y", "x");
        } else if (c.signum() == 0) {
            this.parabolic(a, d, e, f, "x", "y");
        } else {
            this.central(a, c, d, e, f);
        }
    }

    /**
     * Adds a step, unless it would only repeat the equation of the step before it, as grouping
     * does when there is nothing to group.
     */
    private void add(final Step step) {
        final boolean repeats = !this.steps.isEmpty() && !step.latex().isEmpty()
                && this.steps.get(this.steps.size() - 1).latex().equals(step.latex());
        if (!repeats) {
            this.steps.add(step);
        }
    }

    private void turned() {
        final double theta = Math.atan2(this.equation.b(), this.equation.a() - this.equation.c()) / 2;
        this.add(Step.of("conic.turned", "\\theta = \\frac{1}{2}\\arctan\\frac{B}{A - C} \\approx "
                + Latex.rounded(theta), values("angle", Latex.rounded(theta))));
        this.add(this.equation.shape()
                .map(shape -> Step.of("conic.turnedResult", "", values("shape", this.kindName(), "details",
                        details(shape))))
                .orElseGet(() -> Step.of("conic.turnedDegenerate", "", values("shape", this.kindName()))));
    }

    /**
     * {@return what a turned curve looks like, in short numbers: exact when they are simple
     * fractions or their square roots, such as √2, else rounded after ≈}
     */
    static String details(final Conic shape) {
        if (shape instanceof Parabola parabola) {
            return "vertex " + point(parabola.vertex()) + ", focal length " + brief(parabola.focalLength())
                    + ", opening toward " + angle(parabola.direction());
        }
        // A turned curve has an xy term, so it is never a circle, which has none.
        final boolean ellipse = shape instanceof Ellipse;
        final Point2D center = ellipse ? ((Ellipse) shape).center() : ((Hyperbola) shape).center();
        final double a = ellipse ? ((Ellipse) shape).a() : ((Hyperbola) shape).a();
        final double b = ellipse ? ((Ellipse) shape).b() : ((Hyperbola) shape).b();
        final double rotation = ellipse ? ((Ellipse) shape).rotation() : ((Hyperbola) shape).rotation();
        return "center " + point(center) + ", semi-axes a " + equalTo(a) + " and b " + equalTo(b)
                + ", turned by " + angle(rotation);
    }

    /** The largest denominator of a fraction of π that an angle is written as. */
    private static final int LARGEST_ANGLE_DENOMINATOR = 24;

    /** {@return an angle as a fraction of π, such as "π/4" or "3π/4", or in radians after ≈} */
    static String angle(final double radians) {
        return ExactNumber.recognize(radians / Math.PI)
                // recognize reads a double as a fraction, never as a square root
                .filter(turns -> turns.denominator().compareTo(BigInteger.valueOf(LARGEST_ANGLE_DENOMINATOR)) <= 0)
                .map(turns -> {
                    final BigInteger top = turns.wholePart();
                    final String pi = top.abs().equals(BigInteger.ONE) ? "π" : top.abs() + "π";
                    final String sign = top.signum() < 0 ? "-" : "";
                    return turns.denominator().equals(BigInteger.ONE) ? sign + pi
                            : sign + pi + "/" + turns.denominator();
                })
                .orElseGet(() -> "≈ " + Latex.rounded(radians) + " radians");
    }

    /** The longest text a number is written exactly with, such as "-3√11/22"; longer ones are rounded. */
    private static final int LONGEST_EXACT = 12;

    /** {@return a number exactly when it is a simple fraction or its square root, else rounded after ≈} */
    static String brief(final double value) {
        return exact(value).orElseGet(() -> "≈ " + Latex.rounded(value));
    }

    /** {@return "= " and a number when it is exact, else "≈ " and the number rounded} */
    static String equalTo(final double value) {
        return exact(value).map(number -> "= " + number).orElseGet(() -> "≈ " + Latex.rounded(value));
    }

    /** {@return a number when it is a simple fraction or its square root, such as √2 or -1/16} */
    private static Optional<String> exact(final double value) {
        return ExactNumber.recognize(value)
                .filter(number -> number.toString().length() <= LONGEST_EXACT)
                .or(() -> ExactNumber.recognize(value * value)
                        .filter(square -> square.toString().length() <= LONGEST_EXACT)
                        .flatMap(ExactNumber::sqrt)
                        .map(root -> value < 0 ? root.negate() : root))
                .map(ExactNumber::toString);
    }

    /** {@return a point exactly when both of its coordinates are exact, else rounded after ≈} */
    static String point(final Point2D point) {
        final Optional<String> x = exact(point.x());
        final Optional<String> y = exact(point.y());
        if (x.isPresent() && y.isPresent()) {
            return "(" + x.get() + ", " + y.get() + ")";
        }
        return "≈ (" + Latex.rounded(point.x()) + ", " + Latex.rounded(point.y()) + ")";
    }

    private String kindName() {
        return switch (this.kind) {
            // An equation with an xy term is never a circle, which needs B = 0.
            case CIRCLE, ELLIPSE -> "an ellipse";
            case PARABOLA -> "a parabola";
            case HYPERBOLA -> "a hyperbola";
            case POINT -> "a single point";
            case LINE -> "one line";
            case PARALLEL_LINES -> "two parallel lines";
            case INTERSECTING_LINES -> "two lines that cross";
            case EMPTY -> "no points at all";
        };
    }

    /**
     * Records A(x - h)^2 + C(y - k)^2 = G, then what it describes.
     */
    private void central(final ExactNumber a, final ExactNumber c, final ExactNumber d, final ExactNumber e,
                         final ExactNumber f) {
        final ExactNumber p = d.divide(a);
        final ExactNumber q = e.divide(c);
        final ExactNumber right = f.negate();
        this.add(Step.of("conic.group", join(group(a, "x", p), group(c, "y", q)) + " = " + right.toLatex()));
        final ExactNumber halfP = p.divide(ExactNumber.of(2));
        final ExactNumber halfQ = q.divide(ExactNumber.of(2));
        final ExactNumber addX = halfP.multiply(halfP);
        final ExactNumber addY = halfQ.multiply(halfQ);
        final ExactNumber g = right.add(a.multiply(addX)).add(c.multiply(addY));
        final String center = point(halfP.negate(), halfQ.negate());
        if (p.signum() != 0 || q.signum() != 0) {
            this.add(Step.of("conic.completeSquares",
                    join(completed(a, "x", p, addX), completed(c, "y", q, addY)) + " = " + right.toLatex()
                            + added(a, addX) + added(c, addY),
                    values("xSquare", addX.toString(), "ySquare", addY.toString())));
            this.add(Step.of("conic.squares", join(factored(a, square("x", halfP)),
                    factored(c, square("y", halfQ))) + " = " + g.toLatex()));
        }
        final boolean sameSign = a.signum() == c.signum();
        if (g.signum() == 0) {
            this.add(Step.of(sameSign ? "conic.point" : "conic.crossingLines", "",
                    values("center", center)));
            return;
        }
        final ExactNumber alongX = g.divide(a);
        final ExactNumber alongY = g.divide(c);
        if (sameSign && alongX.signum() < 0) {
            this.add(Step.of("conic.emptySum", "", values("right", g.toString())));
            return;
        }
        if (this.kind == ConicKind.CIRCLE) {
            if (!a.equals(ExactNumber.ONE)) {
                this.add(Step.of("conic.divide", square("x", halfP) + " + " + square("y", halfQ) + " = "
                        + alongX.toLatex(), values("a", a.toString())));
            }
            final String radicand = "\\sqrt{" + alongX.toLatex() + "}";
            final String radius = root(alongX);
            this.add(Step.of("conic.circle", "r = " + radicand + (radius.equals(radicand) ? "" : " = " + radius),
                    values("center", center, "radius", rootText(alongX))));
            return;
        }
        if (sameSign) {
            this.add(Step.of("conic.standardForm", fraction(square("x", halfP), alongX) + " + "
                    + fraction(square("y", halfQ), alongY) + " = 1", values("g", g.toString())));
            this.add(Step.of("conic.ellipse", "a = " + root(alongX) + ", \\; b = " + root(alongY),
                    values("center", center, "a", rootText(alongX), "b", rootText(alongY))));
            return;
        }
        final boolean opensSideways = alongX.signum() > 0;
        final ExactNumber transverse = opensSideways ? alongX : alongY;
        final ExactNumber conjugate = (opensSideways ? alongY : alongX).negate();
        final String positive = opensSideways ? fraction(square("x", halfP), alongX) : fraction(square("y", halfQ), alongY);
        final String negative = opensSideways ? fraction(square("y", halfQ), conjugate) : fraction(square("x", halfP), conjugate);
        this.add(Step.of("conic.standardForm", positive + " - " + negative + " = 1", values("g", g.toString())));
        this.add(Step.of("conic.hyperbola", "a = " + root(transverse) + ", \\; b = " + root(conjugate),
                values("center", center, "direction", opensSideways ? "left and right" : "up and down",
                        "a", rootText(transverse), "b", rootText(conjugate))));
    }

    /**
     * Records S(s - s0)^2 = -L·l + K for the squared variable s and the other variable l, then
     * what it describes.
     * @param square S, the coefficient of s^2; not 0
     * @param sameLinear the coefficient of s
     * @param otherLinear L, the coefficient of l
     * @param constant the constant F
     * @param squared the name of s
     * @param other the name of l
     */
    private void parabolic(final ExactNumber square, final ExactNumber sameLinear, final ExactNumber otherLinear,
                           final ExactNumber constant, final String squared, final String other) {
        final ExactNumber p = sameLinear.divide(square);
        final String rightStart = linear(otherLinear.negate(), other, constant.negate());
        this.add(Step.of("conic.groupOne", group(square, squared, p) + " = " + rightStart,
                values("variable", squared)));
        final ExactNumber half = p.divide(ExactNumber.of(2));
        final ExactNumber add = half.multiply(half);
        final ExactNumber rest = constant.negate().add(square.multiply(add));
        if (p.signum() != 0) {
            this.add(Step.of("conic.completeSquare", completed(square, squared, p, add) + " = " + rightStart
                    + added(square, add), values("square", add.toString())));
            this.add(Step.of("conic.squares", factored(square, square(squared, half)) + " = "
                    + linear(otherLinear.negate(), other, rest)));
        }
        if (otherLinear.signum() == 0) {
            final ExactNumber ratio = rest.divide(square);
            if (ratio.signum() == 0) {
                this.add(Step.of("conic.oneLine", squared + " = " + half.negate().toLatex(),
                        values("variable", squared)));
            } else if (ratio.signum() > 0) {
                this.add(Step.of("conic.parallelLines", shifted(squared, half.negate()) + " = \\pm " + root(ratio),
                        values("variable", squared, "value", ratio.toString())));
            } else {
                this.add(Step.of("conic.emptySquare", square(squared, half) + " = " + ratio.toLatex() + " < 0",
                        values("value", ratio.toString())));
            }
            return;
        }
        // S(s - s0)^2 = -L(l - l0) with l0 = rest / L, so (s - s0)^2 = 4p(l - l0) with 4p = -L/S.
        final ExactNumber l0 = rest.divide(otherLinear);
        final ExactNumber fourP = otherLinear.negate().divide(square);
        this.add(Step.of("conic.vertexForm", square(squared, half) + " = " + multiplier(fourP)
                + (l0.signum() == 0 ? other : "\\left(" + shifted(other, l0) + "\\right)"),
                values("factor", square.toString())));
        final ExactNumber focal = fourP.divide(ExactNumber.of(4));
        final String vertex = squared.equals("x") ? point(half.negate(), l0) : point(l0, half.negate());
        final String direction = other.equals("y") ? (fourP.signum() > 0 ? "up" : "down")
                : (fourP.signum() > 0 ? "right" : "left");
        this.add(Step.of("conic.parabola", "4p = " + fourP.toLatex() + " \\Rightarrow p = "
                + focal.toLatex(), values("vertex", vertex, "p", focal.toString(), "direction", direction)));
    }

    /** {@return a·(s^2 + p·s), with a left out when it is 1} */
    private static String group(final ExactNumber a, final String variable, final ExactNumber p) {
        return factored(a, variable + "^{2}" + signed(p, variable));
    }

    /** {@return a·(s^2 + p·s + add)} */
    private static String completed(final ExactNumber a, final String variable, final ExactNumber p,
                                    final ExactNumber add) {
        return factored(a, variable + "^{2}" + signed(p, variable) + signed(add, ""));
    }

    /** {@return " + a·add" written as it is added to the right side, or nothing when add is 0} */
    private static String added(final ExactNumber a, final ExactNumber add) {
        if (add.signum() == 0) {
            return "";
        }
        final ExactNumber product = a.multiply(add);
        if (a.equals(ExactNumber.ONE)) {
            return signed(product, "");
        }
        return (a.signum() < 0 ? " - " : " + ") + abs(a).toLatex() + " \\cdot "
                + add.toLatex();
    }

    /** {@return the inner expression, in brackets with a in front unless a is 1} */
    private static String factored(final ExactNumber a, final String inner) {
        final boolean bare = inner.startsWith("\\left(") || !inner.contains(" ");
        final String body = bare ? inner : "\\left(" + inner + "\\right)";
        return multiplier(a) + body;
    }

    /** {@return a number written in front of what it multiplies: nothing for 1, "-" for -1} */
    private static String multiplier(final ExactNumber a) {
        if (a.equals(ExactNumber.ONE)) {
            return "";
        }
        if (a.equals(ExactNumber.ONE.negate())) {
            return "-";
        }
        return a.toLatex();
    }

    /** {@return two terms joined with + or, when the second starts with a minus sign, with -} */
    private static String join(final String first, final String second) {
        return second.startsWith("-") ? first + " - " + second.substring(1) : first + " + " + second;
    }

    /** {@return (s - shift)^2, written as s^2 when the shift is 0} */
    private static String square(final String variable, final ExactNumber half) {
        // The square is (s + half)^2, so the shift is -half.
        final ExactNumber shift = half.negate();
        return shift.signum() == 0 ? variable + "^{2}" : "\\left(" + shifted(variable, shift) + "\\right)^{2}";
    }

    /** {@return s - shift, such as "x - 2" or "y + 3", or just s when the shift is 0} */
    private static String shifted(final String variable, final ExactNumber shift) {
        if (shift.signum() == 0) {
            return variable;
        }
        return variable + (shift.signum() > 0 ? " - " : " + ") + abs(shift).toLatex();
    }

    /** {@return " + c·v" or " - |c|·v", or nothing when c is 0} */
    private static String signed(final ExactNumber coefficient, final String variable) {
        if (coefficient.signum() == 0) {
            return "";
        }
        final ExactNumber size = abs(coefficient);
        final String number = variable.isEmpty() || !size.equals(ExactNumber.ONE) ? size.toLatex() : "";
        return (coefficient.signum() < 0 ? " - " : " + ") + number + variable;
    }

    /** {@return c·v + k, the right side of a parabola's equation} */
    private static String linear(final ExactNumber coefficient, final String variable, final ExactNumber constant) {
        if (coefficient.signum() == 0) {
            return constant.toLatex();
        }
        final String first = coefficient.equals(ExactNumber.ONE) ? variable
                : coefficient.equals(ExactNumber.ONE.negate()) ? "-" + variable
                : coefficient.toLatex() + variable;
        return first + signed(constant, "");
    }

    /** {@return the square over the denominator, as a LaTeX fraction} */
    private static String fraction(final String square, final ExactNumber denominator) {
        if (denominator.equals(ExactNumber.ONE)) {
            return square;
        }
        return "\\frac{" + square + "}{" + denominator.toLatex() + "}";
    }

    private static ExactNumber abs(final ExactNumber number) {
        return number.signum() < 0 ? number.negate() : number;
    }

    /** {@return the square root of a positive fraction, which is always exact} */
    private static String root(final ExactNumber square) {
        return square.sqrt().orElseThrow().toLatex();
    }

    private static String rootText(final ExactNumber square) {
        return square.sqrt().orElseThrow().toString();
    }

    private static String point(final ExactNumber x, final ExactNumber y) {
        return "(" + x + ", " + y + ")";
    }

    private static String generalLatex(final ConicEquation equation) {
        final StringBuilder text = new StringBuilder();
        term(text, equation.a(), "x^{2}");
        term(text, equation.b(), "xy");
        term(text, equation.c(), "y^{2}");
        term(text, equation.d(), "x");
        term(text, equation.e(), "y");
        term(text, equation.f(), "");
        return text.toString();
    }

    private static void term(final StringBuilder text, final double coefficient, final String variables) {
        if (coefficient == 0) {
            return;
        }
        final ExactNumber value = ExactNumber.of(coefficient);
        if (text.length() == 0) {
            text.append(value.signum() < 0 ? "-" : "");
        } else {
            text.append(value.signum() < 0 ? " - " : " + ");
        }
        final ExactNumber size = abs(value);
        if (variables.isEmpty() || !size.equals(ExactNumber.ONE)) {
            text.append(size.toLatex());
        }
        text.append(variables);
    }

    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }
}
