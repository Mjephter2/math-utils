package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.core.Range;

import java.util.Map;

/** Simple sample functions of x shared by tests. */
public final class DefaultFunctions {

    private DefaultFunctions() {
    }

    /** The constant 1. */
    public static UnivariateFunction constant() {
        return ConstantFunction.builder().funcName("DefaultConstantFunction").value(1).build();
    }

    /** The polynomial x. */
    public static UnivariateFunction polynomial() {
        return PolynomialFunction.from("1x", "DefaultPolynomialFunction", "x");
    }

    /** ln x. */
    public static UnivariateFunction log() {
        return LogFunction.builder().funcName("DefaultLogFunction").varName("x").base(Math.E).body(polynomial()).build();
    }

    /** √x. */
    public static UnivariateFunction radical() {
        return RadicalFunction.builder().funcName("DefaultRadicalFunction").varName("x").rootIndex(2).body(polynomial())
                .build();
    }

    /** e^x. */
    public static UnivariateFunction exponential() {
        return ExponentialFunction.builder().funcName("DefaultExponentialFunction").base(Math.E).exponent(polynomial())
                .build();
    }

    /** |x|. */
    public static UnivariateFunction absoluteValue() {
        return AbsoluteValueFunction.builder().funcName("DefaultAbsoluteValueFunction").varName("x")
                .innerFunction(polynomial()).build();
    }

    /** arctan x. */
    public static UnivariateFunction arcTangent() {
        return ArcTangentFunction.builder().funcName("arctan").varName("x").innerFunction(PolynomialFunction.from("1x", "x", "x"))
                .build();
    }

    /** 1 / x. */
    public static UnivariateFunction rational() {
        return RationalFunction.builder().funcName("DefaultRationalFunction").numerator(constant()).denominator(polynomial())
                .varName("x").build();
    }

    /** 1 for x &lt; 0 and -1 for x ≥ 0. */
    public static UnivariateFunction pieceWise() {
        return new PieceWiseFunction("DefaultPieceWiseFunction", "x", Map.of(
                constant(), Range.lessThan(0),
                ConstantFunction.builder().funcName("ConstantFunc_-1").value(-1).build(), Range.atLeast(0)));
    }
}
