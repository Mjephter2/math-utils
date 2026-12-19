package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.core.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for simplify() on {@link AbsoluteValueFunction}, {@link RationalFunction} and
 * {@link PieceWiseFunction}.
 */
public class AbsRationalPieceWiseSimplifyTests {

    private static final double[] POINTS = {-3, -1.5, -0.5, 0.25, 1, 2, 3.5};

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static ConstantFunction constant(final double value) {
        return new ConstantFunction("c", value, false);
    }

    /** log₁₀(100), a function whose simplified form is the constant 2. */
    private static LogFunction logOfHundred() {
        return LogFunction.builder().funcName("l").varName("x").body(constant(100)).base(10).build();
    }

    private static AbsoluteValueFunction abs(final UnivariateFunction inner) {
        return AbsoluteValueFunction.builder().funcName("f").varName("x").innerFunction(inner).build();
    }

    private static RationalFunction ratio(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder().funcName("f").varName("x").numerator(numerator).denominator(denominator).build();
    }

    private static PieceWiseFunction pieces(final Object... functionsAndRanges) {
        final Map<UnivariateFunction, Range> map = new LinkedHashMap<>();
        for (int i = 0; i < functionsAndRanges.length; i += 2) {
            map.put((UnivariateFunction) functionsAndRanges[i], (Range) functionsAndRanges[i + 1]);
        }
        return new PieceWiseFunction("f", "x", map);
    }

    private static void assertSameValues(final UnivariateFunction expected, final UnivariateFunction actual) {
        for (final double x : POINTS) {
            assertEquals(expected.evaluate(x), actual.evaluate(x), 1e-12, "at x = " + x);
        }
    }

    // ---------- absolute value ----------

    @Nested
    class AbsoluteValue {

        @ParameterizedTest(name = "|{0}| = {1}")
        @CsvSource({"-4, 4", "0, 0", "2.5, 2.5"})
        void constantInnerFunctionGivesAConstant(final double value, final double expected) {
            final UnivariateFunction simplified = abs(constant(value)).simplify();
            assertInstanceOf(ConstantFunction.class, simplified);
            assertEquals(expected, simplified.evaluate(0.0), 0.0);
            assertEquals("f", simplified.getFuncName());
        }

        @Test
        void constantPolynomialInnerFunctionGivesAConstant() {
            final UnivariateFunction simplified = abs(polynomial(-2.5)).simplify();
            assertInstanceOf(ConstantFunction.class, simplified);
            assertEquals(2.5, simplified.evaluate(0.0), 0.0);
        }

        @Test
        void innerFunctionThatSimplifiesToAConstantGivesAConstant() {
            final UnivariateFunction simplified = abs(logOfHundred()).simplify();
            assertInstanceOf(ConstantFunction.class, simplified);
            assertEquals(2.0, simplified.evaluate(0.0), 1e-15);
        }

        @Test
        void variableInnerFunctionStaysAnAbsoluteValue() {
            final AbsoluteValueFunction f = abs(polynomial(1, -1));
            final UnivariateFunction simplified = f.simplify();
            assertInstanceOf(AbsoluteValueFunction.class, simplified);
            assertEquals("f", simplified.getFuncName());
            assertEquals("x", simplified.getVarName());
            assertSameValues(f, simplified);
        }

        @Test
        void nestedAbsoluteValueOfAConstantSimplifiesAllTheWay() {
            final UnivariateFunction simplified = abs(abs(constant(-3))).simplify();
            assertInstanceOf(ConstantFunction.class, simplified);
            assertEquals(3.0, simplified.evaluate(0.0), 0.0);
        }

        @Test
        void originalIsUnchanged() {
            final AbsoluteValueFunction f = abs(polynomial(1, -1));
            final String before = f.printFunc();
            f.simplify();
            assertEquals(before, f.printFunc());
        }
    }

    // ---------- rational ----------

    @Nested
    class Rational {

        @ParameterizedTest(name = "{0} / {1} = {2}")
        @CsvSource({"6, 3, 2", "-6, 4, -1.5", "0, 5, 0", "1, 0, Infinity", "-1, 0, -Infinity"})
        void constantOverConstantGivesTheQuotient(final double numerator, final double denominator, final double expected) {
            final UnivariateFunction simplified = ratio(constant(numerator), constant(denominator)).simplify();
            assertInstanceOf(ConstantFunction.class, simplified);
            assertEquals(expected, simplified.evaluate(0.0), 0.0);
            assertEquals("f", simplified.getFuncName());
        }

        @Test
        void zeroOverZeroIsNaN() {
            assertTrue(Double.isNaN(ratio(constant(0), constant(0)).simplify().evaluate(0.0)));
        }

        @Test
        void constantPolynomialsGiveTheQuotient() {
            final UnivariateFunction simplified = ratio(polynomial(6), polynomial(-4)).simplify();
            assertInstanceOf(ConstantFunction.class, simplified);
            assertEquals(-1.5, simplified.evaluate(0.0), 0.0);
        }

        @Test
        void partsThatSimplifyToConstantsGiveTheQuotient() {
            // log₁₀(100) / 4 = 0.5
            assertEquals(0.5, ratio(logOfHundred(), polynomial(4)).simplify().evaluate(0.0), 1e-15);
        }

        @Test
        void denominatorOfOneGivesTheNumerator() {
            final PolynomialFunction numerator = polynomial(1, 1);
            assertSameValues(numerator, ratio(numerator, constant(1)).simplify());
            assertInstanceOf(PolynomialFunction.class, ratio(numerator, polynomial(1)).simplify());
        }

        @Test
        void otherConstantDenominatorStaysAQuotient() {
            final RationalFunction f = ratio(polynomial(1, 1), constant(2));
            final UnivariateFunction simplified = f.simplify();
            assertInstanceOf(RationalFunction.class, simplified);
            assertSameValues(f, simplified);
        }

        @Test
        void commonFactorsAreNotCancelled() {
            // x / x keeps its hole at 0
            final UnivariateFunction simplified = ratio(polynomial(1, 0), polynomial(1, 0)).simplify();
            assertInstanceOf(RationalFunction.class, simplified);
            assertTrue(Double.isNaN(simplified.evaluate(0.0)));
            assertEquals(1.0, simplified.evaluate(2.0), 0.0);
        }

        @Test
        void constantNumeratorOverAVariableStaysAQuotient() {
            final RationalFunction f = ratio(logOfHundred(), polynomial(1, 0));
            final UnivariateFunction simplified = f.simplify();
            assertInstanceOf(RationalFunction.class, simplified);
            assertInstanceOf(ConstantFunction.class, ((RationalFunction) simplified).getNumerator());
            assertSameValues(f, simplified);
        }
    }

    // ---------- piecewise ----------

    @Nested
    class PieceWise {

        @Test
        void everyPieceIsSimplifiedAndKeepsItsRange() {
            final PieceWiseFunction f = pieces(polynomial(3), Range.lessThan(0), abs(polynomial(1, -1)), Range.atLeast(0));
            final UnivariateFunction simplified = f.simplify();
            assertInstanceOf(PieceWiseFunction.class, simplified);
            final List<PieceWiseFunction.Piece> simplifiedPieces = ((PieceWiseFunction) simplified).getPieces();
            assertEquals(2, simplifiedPieces.size());
            assertInstanceOf(ConstantFunction.class, simplifiedPieces.get(0).function());
            assertEquals(Range.lessThan(0), simplifiedPieces.get(0).range());
            assertEquals(Range.atLeast(0), simplifiedPieces.get(1).range());
            assertSameValues(f, simplified);
        }

        @Test
        void singlePieceOverAllRealNumbersIsThePieceItself() {
            final UnivariateFunction simplified = pieces(abs(constant(-7)), Range.all()).simplify();
            assertInstanceOf(ConstantFunction.class, simplified);
            assertEquals(7.0, simplified.evaluate(0.0), 0.0);
        }

        @Test
        void singlePieceOnPartOfTheLineStaysPiecewise() {
            final PieceWiseFunction f = pieces(polynomial(1, 0), Range.atLeast(0));
            final UnivariateFunction simplified = f.simplify();
            assertInstanceOf(PieceWiseFunction.class, simplified);
            assertThrows(IllegalArgumentException.class, () -> simplified.evaluate(-1.0));
        }

        @Test
        void indefiniteIntegralFlagIsKept() {
            final UnivariateFunction antiderivative = pieces(polynomial(1, 0), Range.lessThan(0), polynomial(2), Range.atLeast(0)).integral();
            assertTrue(antiderivative.simplify().isIndefiniteIntegral());
        }

        @Test
        void piecesThatSimplifyToEqualFunctionsStaySeparate() {
            // x and x / 1 simplify to equal polynomials, each kept on its own range
            final PolynomialFunction x = polynomial(1, 0);
            final PieceWiseFunction f = pieces(x, Range.lessThan(0), ratio(polynomial(1, 0), constant(1)), Range.atLeast(0));
            final PieceWiseFunction simplified = (PieceWiseFunction) f.simplify();
            assertEquals(2, simplified.getPieces().size());
            assertEquals(simplified.getPieces().get(0).function(), simplified.getPieces().get(1).function());
            assertSameValues(f, simplified);
        }

        @Test
        void originalIsUnchanged() {
            final PolynomialFunction three = polynomial(3);
            final PieceWiseFunction f = pieces(three, Range.lessThan(0), polynomial(1, 0), Range.atLeast(0));
            f.simplify();
            assertSame(three, f.getPieces().get(0).function());
        }
    }
}
