package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.CriticalPoints.CriticalPoint;
import io.github.mjephter2.mathutils.calculus.multivariate.CriticalPoints.Type;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.Matrix;
import io.github.mjephter2.mathutils.linalg.RealVector;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CriticalPointsTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final double DELTA = 1e-9;

    private static MultivariatePolynomialTerm term(final double coefficient, final double xPower, final double yPower) {
        if (xPower == 0 && yPower == 0) {
            return new MultivariatePolynomialTerm(Map.of(), coefficient);
        }
        if (xPower == 0) {
            return new MultivariatePolynomialTerm(Map.of(Y, yPower), coefficient);
        }
        if (yPower == 0) {
            return new MultivariatePolynomialTerm(Map.of(X, xPower), coefficient);
        }
        return new MultivariatePolynomialTerm(Map.of(X, xPower, Y, yPower), coefficient);
    }

    private static MultivariatePolynomial polynomial(final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial("f", List.of(X, Y), List.of(terms));
    }

    private static List<CriticalPoint> find(final MultivariateFunction f, final double min, final double max) {
        return CriticalPoints.find(f, X, Y, min, max, min, max);
    }

    private static void assertPoint(final CriticalPoint actual, final double x, final double y, final double value,
                                    final Type type) {
        assertTrue(actual.point().equalsWithin(RealVector.of(x, y), DELTA), () -> "point was " + actual.point());
        assertEquals(value, actual.value(), DELTA);
        assertEquals(type, actual.type());
    }

    @Nested
    class Classification {

        /** x² + y², a bowl with its bottom at the origin */
        @Test
        void bowlHasOneMinimum() {
            final List<CriticalPoint> points = find(polynomial(term(1, 2, 0), term(1, 0, 2)), -3, 3);
            assertEquals(1, points.size());
            assertPoint(points.get(0), 0, 0, 0, Type.LOCAL_MINIMUM);
            assertTrue(points.get(0).hessian().equalsWithin(Matrix.of(new double[][] {{2, 0}, {0, 2}}), DELTA));
        }

        /** 5 − x² − 2y², a dome with its top at the origin */
        @Test
        void domeHasOneMaximum() {
            final List<CriticalPoint> points = find(polynomial(term(5, 0, 0), term(-1, 2, 0), term(-2, 0, 2)), -3, 3);
            assertEquals(1, points.size());
            assertPoint(points.get(0), 0, 0, 5, Type.LOCAL_MAXIMUM);
        }

        /** x² − y², a saddle at the origin */
        @Test
        void saddle() {
            final List<CriticalPoint> points = find(polynomial(term(1, 2, 0), term(-1, 0, 2)), -3, 3);
            assertEquals(1, points.size());
            assertPoint(points.get(0), 0, 0, 0, Type.SADDLE_POINT);
        }

        /** x³ − 3x + y³ − 3y has a maximum, two saddles and a minimum, sorted by x then y */
        @Test
        void fourCriticalPointsSorted() {
            final List<CriticalPoint> points = find(polynomial(term(1, 3, 0), term(-3, 1, 0), term(1, 0, 3),
                    term(-3, 0, 1)), -2, 2);
            assertEquals(4, points.size());
            assertPoint(points.get(0), -1, -1, 4, Type.LOCAL_MAXIMUM);
            assertPoint(points.get(1), -1, 1, 0, Type.SADDLE_POINT);
            assertPoint(points.get(2), 1, -1, 0, Type.SADDLE_POINT);
            assertPoint(points.get(3), 1, 1, -4, Type.LOCAL_MINIMUM);
        }

        /** x·y: a saddle whose Hessian has zeros on the diagonal */
        @Test
        void mixedSaddle() {
            final List<CriticalPoint> points = find(polynomial(term(1, 1, 1)), -1, 1);
            assertEquals(1, points.size());
            assertPoint(points.get(0), 0, 0, 0, Type.SADDLE_POINT);
        }

        /** x⁴ + y²: the Hessian is singular at the minimum, so the test cannot tell */
        @Test
        void singularHessianIsDegenerate() {
            final List<CriticalPoint> points = find(polynomial(term(1, 4, 0), term(1, 0, 2)), -1, 1);
            assertEquals(1, points.size());
            assertPoint(points.get(0), 0, 0, 0, Type.DEGENERATE);
        }

        /** x⁴ + y⁴: Newton's method stops near 0, where the Hessian is tiny but positive definite, so the test cannot tell */
        @Test
        void hessianThatIsZeroAtThePointIsDegenerate() {
            final List<CriticalPoint> points = find(polynomial(term(1, 4, 0), term(1, 0, 4)), -1, 1);
            assertEquals(1, points.size());
            assertEquals(0, points.get(0).point().get(0), 1e-3);
            assertEquals(0, points.get(0).point().get(1), 1e-3);
            assertEquals(Type.DEGENERATE, points.get(0).type());
            final List<CriticalPoint> maximum = find(polynomial(term(-1, 4, 0), term(-1, 0, 4)), -1, 1);
            assertEquals(Type.DEGENERATE, maximum.get(0).type());
        }

        /** A minimum whose curvature is small but steady is still a minimum */
        @Test
        void smallSteadyCurvatureIsNotDegenerate() {
            final List<CriticalPoint> points = find(polynomial(term(1e-6, 2, 0), term(1e-6, 0, 2), term(1, 4, 0)), -1, 1);
            assertEquals(1, points.size());
            assertPoint(points.get(0), 0, 0, 0, Type.LOCAL_MINIMUM);
        }

        /** (x - 0.00005)² + y² + 10⁻¹² √x: the Hessian is not defined just left of the minimum, which is ignored */
        @Test
        void undefinedHessianNearThePointIsIgnored() {
            final MultivariateFunction f = Functions.parse("(x - 0.00005)^2 + y^2 + 0.000000000001 * sqrt(x)");
            final List<CriticalPoint> points = CriticalPoints.find(f, X, Y, 0.00001, 1, -1, 1);
            assertEquals(1, points.size());
            assertEquals(Type.LOCAL_MINIMUM, points.get(0).type());
        }

        @Test
        void zeroHessianIsDegenerate() {
            assertEquals(Type.DEGENERATE, CriticalPoints.classify(Matrix.zero(2, 2)));
        }

        @Test
        void tinyDeterminantIsDegenerate() {
            assertEquals(Type.DEGENERATE, CriticalPoints.classify(Matrix.of(new double[][] {{1, 1}, {1, 1 + 1e-12}})));
            assertEquals(Type.LOCAL_MINIMUM, CriticalPoints.classify(Matrix.of(new double[][] {{1, 1}, {1, 1 + 1e-6}})));
        }
    }

    @Nested
    class Box {

        /** (x² − 1)² + (y² − 1)² has critical points at x, y ∈ {−1, 0, 1}; only (0, 0) is in the box */
        @Test
        void pointsOutsideTheBoxAreLeftOut() {
            final MultivariatePolynomial f = polynomial(term(1, 4, 0), term(-2, 2, 0), term(1, 0, 4), term(-2, 0, 2),
                    term(2, 0, 0));
            final List<CriticalPoint> points = find(f, -0.5, 0.5);
            assertEquals(1, points.size());
            assertPoint(points.get(0), 0, 0, 2, Type.LOCAL_MAXIMUM);
        }

        /** The same function over a box that holds all nine critical points */
        @Test
        void allNinePointsInALargerBox() {
            final MultivariatePolynomial f = polynomial(term(1, 4, 0), term(-2, 2, 0), term(1, 0, 4), term(-2, 0, 2),
                    term(2, 0, 0));
            final List<CriticalPoint> points = find(f, -1.5, 1.5);
            assertEquals(9, points.size());
            assertPoint(points.get(0), -1, -1, 0, Type.LOCAL_MINIMUM);
            assertPoint(points.get(1), -1, 0, 1, Type.SADDLE_POINT);
            assertPoint(points.get(4), 0, 0, 2, Type.LOCAL_MAXIMUM);
            assertPoint(points.get(8), 1, 1, 0, Type.LOCAL_MINIMUM);
        }

        /** A critical point on the edge of the box is kept */
        @Test
        void pointOnTheEdgeIsKept() {
            final List<CriticalPoint> points = CriticalPoints.find(polynomial(term(1, 2, 0), term(1, 0, 2)),
                    X, Y, 0, 1, -1, 0);
            assertEquals(1, points.size());
            assertPoint(points.get(0), 0, 0, 0, Type.LOCAL_MINIMUM);
        }

        /** x + y has no critical points */
        @Test
        void noCriticalPoints() {
            assertTrue(find(polynomial(term(1, 1, 0), term(1, 0, 1)), -1, 1).isEmpty());
        }

        /** x⁴/4 − x² + 2x + y²: Newton's method from x = 0 cycles between 0 and 1 and is given up */
        @Test
        void cyclingStartIsGivenUp() {
            final MultivariatePolynomial f = polynomial(term(0.25, 4, 0), term(-1, 2, 0), term(2, 1, 0), term(1, 0, 2));
            assertTrue(find(f, -1, 1).isEmpty());
        }

        /** A function of the variables in the other order: the point lists x first, as given */
        @Test
        void variablesInTheGivenOrder() {
            final MultivariatePolynomial f = polynomial(term(1, 2, 0), term(-2, 1, 0), term(1, 0, 2), term(4, 0, 1));
            final List<CriticalPoint> xy = CriticalPoints.find(f, X, Y, -5, 5, -5, 5);
            final List<CriticalPoint> yx = CriticalPoints.find(f, Y, X, -5, 5, -5, 5);
            assertPoint(xy.get(0), 1, -2, -5, Type.LOCAL_MINIMUM);
            assertPoint(yx.get(0), -2, 1, -5, Type.LOCAL_MINIMUM);
        }

        /** A function without y is constant along y, so every grid point on its critical line is returned */
        @Test
        void flatDirectionGivesGridPoints() {
            final List<CriticalPoint> points = find(polynomial(term(1, 2, 0)), -1, 1);
            assertEquals(CriticalPoints.GRID_SIZE, points.size());
            for (final CriticalPoint point : points) {
                assertEquals(0, point.point().get(0), DELTA);
                assertEquals(Type.DEGENERATE, point.type());
            }
        }
    }

    @Nested
    class InvalidInput {

        private final MultivariatePolynomial f = polynomial(term(1, 2, 0), term(1, 0, 2));

        @Test
        void nulls() {
            assertThrows(NullPointerException.class, () -> CriticalPoints.find(null, X, Y, 0, 1, 0, 1));
            assertThrows(NullPointerException.class, () -> CriticalPoints.find(f, null, Y, 0, 1, 0, 1));
            assertThrows(NullPointerException.class, () -> CriticalPoints.find(f, X, null, 0, 1, 0, 1));
        }

        @Test
        void sameVariableTwice() {
            assertThrows(IllegalArgumentException.class, () -> CriticalPoints.find(f, X, X, 0, 1, 0, 1));
        }

        @Test
        void badBounds() {
            assertThrows(IllegalArgumentException.class, () -> CriticalPoints.find(f, X, Y, 1, 1, 0, 1));
            assertThrows(IllegalArgumentException.class, () -> CriticalPoints.find(f, X, Y, 2, 1, 0, 1));
            assertThrows(IllegalArgumentException.class, () -> CriticalPoints.find(f, X, Y, Double.NaN, 1, 0, 1));
            assertThrows(IllegalArgumentException.class,
                    () -> CriticalPoints.find(f, X, Y, Double.NEGATIVE_INFINITY, 1, 0, 1));
            assertThrows(IllegalArgumentException.class,
                    () -> CriticalPoints.find(f, X, Y, -Double.MAX_VALUE, Double.MAX_VALUE, 0, 1));
            assertThrows(IllegalArgumentException.class, () -> CriticalPoints.find(f, X, Y, 0, 1, 0, 0));
            assertThrows(IllegalArgumentException.class,
                    () -> CriticalPoints.find(f, X, Y, 0, 1, 0, Double.POSITIVE_INFINITY));
        }

        /** Values that overflow make Newton's method give up instead of failing */
        @Test
        void overflowIsSkipped() {
            final MultivariatePolynomial steep = polynomial(term(1, 300, 0), term(1, 0, 2));
            final List<CriticalPoint> points = find(steep, -1e3, 1e3);
            assertTrue(points.stream().allMatch(p -> Math.abs(p.point().get(0)) < 1e3));
        }
    }

    @Nested
    class LargeInputs {

        /**
         * p(x) + p(y) with p(x) = x⁵/5 − 5x³/3 + 4x, whose derivative (x² − 1)(x² − 4) has the roots
         * ±1 and ±2, so there are 16 critical points
         */
        @Test
        @Timeout(10)
        void sixteenCriticalPoints() {
            final MultivariatePolynomial f = polynomial(term(0.2, 5, 0), term(-5.0 / 3, 3, 0), term(4, 1, 0),
                    term(0.2, 0, 5), term(-5.0 / 3, 0, 3), term(4, 0, 1));
            final List<CriticalPoint> points = find(f, -3, 3);
            assertEquals(16, points.size());
            int minima = 0;
            int maxima = 0;
            int saddles = 0;
            for (final CriticalPoint point : points) {
                switch (point.type()) {
                    case LOCAL_MINIMUM -> minima++;
                    case LOCAL_MAXIMUM -> maxima++;
                    case SADDLE_POINT -> saddles++;
                    default -> throw new AssertionError(point);
                }
            }
            assertEquals(4, minima);
            assertEquals(4, maxima);
            assertEquals(8, saddles);
            assertPoint(points.get(0), -2, -2, f.evaluate(Map.of(X, -2.0, Y, -2.0)), Type.LOCAL_MAXIMUM);
        }

        /** A polynomial with 64 terms (every xⁱ·yʲ for i, j ≤ 7) plus a bowl, searched over the whole grid */
        @Test
        @Timeout(10)
        void manyTerms() {
            final List<MultivariatePolynomialTerm> terms = new ArrayList<>();
            for (int i = 0; i <= 7; i++) {
                for (int j = 0; j <= 7; j++) {
                    terms.add(term(1e-3 / (1 + i + j), i, j));
                }
            }
            terms.add(term(1, 2, 0));
            terms.add(term(1, 0, 2));
            final MultivariatePolynomial f = new MultivariatePolynomial("f", List.of(X, Y), terms);
            final List<CriticalPoint> points = find(f, -0.5, 0.5);
            assertEquals(1, points.size());
            assertEquals(Type.LOCAL_MINIMUM, points.get(0).type());
            final RealVector gradient = MultivariateDerivatives.gradient(f, List.of(X, Y), points.get(0).point());
            assertTrue(gradient.norm() < 1e-12, () -> "gradient was " + gradient);
        }
    }
}
