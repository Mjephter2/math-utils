package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for getDomain() on {@link CompositeFunction} (a product), {@link ComplexFunction} (a sum)
 * and {@link PieceWiseFunction}.
 */
public class CombinationDomainTests {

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

    private static SquareRootFunction sqrt(final Function body) {
        return new SquareRootFunction("r", "x", body);
    }

    private static NaturalLogFunction ln(final Function body) {
        return new NaturalLogFunction("l", "x", body);
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder()
                .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(polynomial(1, 0)).build();
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static ComplexFunction sum(final CompositeFunction... terms) {
        return ComplexFunction.builder().funcName("s").varName("x").functions(List.of(terms)).build();
    }

    private static PieceWiseFunction pieces(final Object... functionsAndRanges) {
        final Map<Function, Range> map = new LinkedHashMap<>();
        for (int i = 0; i < functionsAndRanges.length; i += 2) {
            map.put((Function) functionsAndRanges[i], (Range) functionsAndRanges[i + 1]);
        }
        return new PieceWiseFunction("f", "x", map);
    }

    // ---------- products ----------

    @Nested
    class Products {

        @Test
        void polynomialsAreDefinedEverywhere() {
            assertEquals(RealSet.of(Range.all()), product(polynomial(1, 0), polynomial(1, -1)).getDomain());
        }

        @Test
        void constantsOnlyAreDefinedEverywhere() {
            assertEquals(RealSet.of(Range.all()),
                    product(new ConstantFunction("c", 2.0, false), new ConstantFunction("d", 3.0, false)).getDomain());
        }

        @Test
        void squareRootFactorLimitsTheDomain() {
            // x · √x on [0, ∞)
            assertEquals(RealSet.of(Range.atLeast(0)), product(polynomial(1, 0), sqrt(polynomial(1, 0))).getDomain());
        }

        @Test
        void twoRootsGiveTheOverlap() {
            // √x · √(2 - x) on [0, 2]
            assertEquals(RealSet.of(Range.closed(0, 2)), product(sqrt(polynomial(1, 0)), sqrt(polynomial(-1, 2))).getDomain());
        }

        @Test
        void rootsThatNeverOverlapGiveAnEmptyDomain() {
            // √x · √(-x - 1): x ≥ 0 and x ≤ -1
            assertEquals(RealSet.empty(), product(sqrt(polynomial(1, 0)), sqrt(polynomial(-1, -1))).getDomain());
        }

        @Test
        void oddRootDoesNotLimitTheDomain() {
            final RadicalFunction cubeRoot = RadicalFunction.builder()
                    .funcName("r").varName("x").rootIndex(3).body(polynomial(1, 0)).build();
            assertEquals(RealSet.of(Range.atLeast(0)), product(cubeRoot, sqrt(polynomial(1, 0))).getDomain());
        }

        @Test
        void trigFactorDoesNotLimitTheDomain() {
            assertEquals(RealSet.of(Range.atLeast(0.5)), product(sine(), sqrt(polynomial(2, -1))).getDomain());
        }

        @Test
        void logFactorLimitsTheDomain() {
            // ln x · √(3 - x) on (0, 3]
            assertEquals(RealSet.of(Range.openClosed(0, 3)), product(ln(polynomial(1, 0)), sqrt(polynomial(-1, 3))).getDomain());
        }

        @Test
        void factorWithoutADomainThrows() {
            final TrigonometricFunction sine = sine();
            assertThrows(UnsupportedOperationException.class, () -> product(polynomial(1, 0), sqrt(sine)).getDomain());
        }
    }

    // ---------- sums ----------

    @Nested
    class Sums {

        @Test
        void sumIsDefinedWhereEveryTermIs() {
            // x + √x on [0, ∞)
            assertEquals(RealSet.of(Range.atLeast(0)),
                    sum(product(polynomial(1, 0)), product(sqrt(polynomial(1, 0)))).getDomain());
        }

        @Test
        void twoRootTermsGiveTheOverlap() {
            // √x + 3√(2 - x) on [0, 2]
            assertEquals(RealSet.of(Range.closed(0, 2)),
                    sum(product(sqrt(polynomial(1, 0))), product(polynomial(3), sqrt(polynomial(-1, 2)))).getDomain());
        }

        @Test
        void polynomialTermsAreDefinedEverywhere() {
            assertEquals(RealSet.of(Range.all()), sum(product(polynomial(1, 0)), product(sine())).getDomain());
        }
    }

    // ---------- piecewise ----------

    @Nested
    class PieceWise {

        @Test
        void piecesThatJoinGiveOneRange() {
            assertEquals(RealSet.of(Range.all()),
                    pieces(polynomial(1, 0), Range.lessThan(0), polynomial(2), Range.atLeast(0)).getDomain());
        }

        @Test
        void gapsStayInTheDomain() {
            assertEquals(RealSet.of(Range.atMost(0), Range.atLeast(2)),
                    pieces(polynomial(2), Range.atLeast(2), polynomial(1, 0), Range.atMost(0)).getDomain());
        }

        @Test
        void missingJoinPointIsLeftOut() {
            assertEquals(RealSet.of(Range.lessThan(0), Range.greaterThan(0)),
                    pieces(polynomial(-1), Range.lessThan(0), polynomial(1), Range.greaterThan(0)).getDomain());
        }

        @Test
        void pieceIsCutToItsOwnDomain() {
            // ln x on [-1, 1] only counts (0, 1]; x on (1, 3] joins it
            assertEquals(RealSet.of(Range.openClosed(0, 3)),
                    pieces(ln(polynomial(1, 0)), Range.closed(-1, 1), polynomial(1, 0), Range.openClosed(1, 3)).getDomain());
        }

        @Test
        void squareRootPiece() {
            // √x on (-∞, 4] counts only [0, 4]; 2 on (4, ∞)
            assertEquals(RealSet.of(Range.atLeast(0)),
                    pieces(sqrt(polynomial(1, 0)), Range.atMost(4), polynomial(2), Range.greaterThan(4)).getDomain());
        }

        @Test
        void defaultFunctionIsDefinedEverywhere() {
            assertEquals(RealSet.of(Range.all()), PieceWiseFunction.defaultFunction().getDomain());
        }
    }
}
