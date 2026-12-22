package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.CriticalPoints.CriticalPoint;
import io.github.mjephter2.mathutils.calculus.multivariate.CriticalPoints.Type;
import io.github.mjephter2.mathutils.calculus.multivariate.ExactCriticalPoints.ExactCriticalPoint;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.Matrix;
import io.github.mjephter2.mathutils.linalg.RealVector;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExactCriticalPointsTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final ExactNumber SQRT_2 = ExactNumber.of(2).sqrt().orElseThrow();

    /** A critical point at (x, y) as {@link CriticalPoints#find} would give it; only the point is read. */
    private static CriticalPoint at(final double x, final double y) {
        return new CriticalPoint(RealVector.of(x, y), 0, Type.DEGENERATE, Matrix.of(new double[][] {{0, 0}, {0, 0}}));
    }

    private static ExactCriticalPoint exact(final String function, final double x, final double y) {
        return ExactCriticalPoints.of(Functions.parse(function), X, Y, at(x, y)).orElseThrow();
    }

    private static List<ExactNumber> row(final ExactNumber... entries) {
        return List.of(entries);
    }

    @Nested
    class Points {

        @Test
        void fractionsAreFoundExactly() {
            // 2x + y - 1 = 0 and x + 2y = 0 at (2/3, -1/3)
            final ExactCriticalPoint point = exact("x^2 + x y + y^2 - x", 2.0 / 3, -1.0 / 3);
            assertEquals(ExactNumber.fraction(2, 3), point.x());
            assertEquals(ExactNumber.fraction(-1, 3), point.y());
            assertEquals(ExactNumber.fraction(-1, 3), point.value());
            assertEquals(List.of(row(ExactNumber.of(2), ExactNumber.ONE), row(ExactNumber.ONE, ExactNumber.of(2))),
                    point.hessian());
            assertEquals(ExactNumber.of(3), point.determinant());
            assertEquals(Type.LOCAL_MINIMUM, point.type());
        }

        @Test
        void squareRootsAreFoundExactly() {
            // 3x² - 6 = 0 at x = √2, where f_xx = 6√2
            final ExactCriticalPoint point = exact("x^3 - 6x + y^2", Math.sqrt(2), 0);
            assertEquals(SQRT_2, point.x());
            assertEquals(ExactNumber.ZERO, point.y());
            assertEquals(SQRT_2.multiply(ExactNumber.of(-4)), point.value());
            assertEquals(SQRT_2.multiply(ExactNumber.of(6)), point.hessian().get(0).get(0));
            assertEquals(Type.LOCAL_MINIMUM, point.type());
        }

        @Test
        void eachTypeComesFromTheExactHessian() {
            final String function = "x^3 - 3x + y^3 - 3y";
            assertEquals(Type.LOCAL_MINIMUM, exact(function, 1, 1).type());
            assertEquals(Type.LOCAL_MAXIMUM, exact(function, -1, -1).type());
            assertEquals(Type.SADDLE_POINT, exact(function, 1, -1).type());
            assertEquals(ExactNumber.ZERO, exact(function, 1, -1).value());
            assertEquals(ExactNumber.of(4), exact(function, -1, -1).value());
        }

        @Test
        void aZeroDeterminantIsDegenerate() {
            final ExactCriticalPoint flat = exact("x^4 + y^4", 1e-12, -1e-12);
            assertEquals(ExactNumber.ZERO, flat.x());
            assertEquals(ExactNumber.ZERO, flat.y());
            assertEquals(ExactNumber.ZERO, flat.determinant());
            assertEquals(Type.DEGENERATE, flat.type());
            // x²y² is flat along both axes
            assertEquals(Type.DEGENERATE, exact("x^2 y^2", 1.5, 0).type());
        }

        @Test
        void pointsFromFindAreMatched() {
            final MultivariateFunction function = Functions.parse("x^3 - 6x + y^2");
            final List<CriticalPoint> found = CriticalPoints.find(function, X, Y, -3, 3, -3, 3);
            assertEquals(2, found.size());
            for (final CriticalPoint point : found) {
                final ExactCriticalPoint exact = ExactCriticalPoints.of(function, X, Y, point).orElseThrow();
                assertEquals(point.point().get(0), exact.x().doubleValue(), 1e-12);
                assertEquals(point.type(), exact.type());
            }
        }

        @Test
        void theVariablesMayComeInEitherOrder() {
            final ExactCriticalPoint point = ExactCriticalPoints.of(Functions.parse("x^2 + x y + y^2 - x"), Y, X,
                    at(-1.0 / 3, 2.0 / 3)).orElseThrow();
            assertEquals(ExactNumber.fraction(-1, 3), point.x());
            assertEquals(ExactNumber.fraction(2, 3), point.y());
        }
    }

    @Nested
    class Nothing {

        private Optional<ExactCriticalPoint> of(final String function, final double x, final double y) {
            return ExactCriticalPoints.of(Functions.parse(function), X, Y, at(x, y));
        }

        @Test
        void forAFunctionThatIsNotAPolynomial() {
            assertTrue(of("sin(x) + y^2", Math.PI / 2, 0).isEmpty());
        }

        @Test
        void forAPolynomialInAnotherVariable() {
            assertTrue(of("x^2 + y^2 + z", 0, 0).isEmpty());
        }

        @Test
        void forAPointThatIsNotExactlyCritical() {
            assertTrue(of("x^2 + y^2", 0.5, 0).isEmpty());
            assertTrue(of("x^2 + y^2", 0, 0.5).isEmpty());
        }

        @Test
        void forACoordinateWithNoSimpleExactValue() {
            assertTrue(of("x^2 + y^2", Math.PI, 0).isEmpty());
            assertTrue(of("x^2 + y^2", 0, Math.E).isEmpty());
        }

        @Test
        void forCoordinatesWithDifferentSquareRoots() {
            // x² - 2 = 0 and y² - 3 = 0: the value mixes √2 and √3
            assertTrue(of("x^3/3 - 2x + y^3/3 - 3y", Math.sqrt(2), Math.sqrt(3)).isEmpty());
        }
    }

    @Nested
    class Near {

        @Test
        void wholeNumbersAndFractions() {
            assertEquals(ExactNumber.of(-7), ExactCriticalPoints.near(-7.0000000001).orElseThrow());
            assertEquals(ExactNumber.fraction(355, 113), ExactCriticalPoints.near(355.0 / 113).orElseThrow());
            assertEquals(ExactNumber.fraction(1, 1000), ExactCriticalPoints.near(0.001).orElseThrow());
        }

        @Test
        void rootsOfQuadratics() {
            final ExactNumber sqrt3 = ExactNumber.of(3).sqrt().orElseThrow();
            // (1 + √3)/2 is a root of 2t² - 2t - 1
            assertEquals(ExactNumber.ONE.add(sqrt3).divide(ExactNumber.of(2)),
                    ExactCriticalPoints.near((1 + Math.sqrt(3)) / 2).orElseThrow());
            assertEquals(ExactNumber.ONE.subtract(sqrt3).divide(ExactNumber.of(2)),
                    ExactCriticalPoints.near((1 - Math.sqrt(3)) / 2).orElseThrow());
            assertEquals(SQRT_2.negate(), ExactCriticalPoints.near(-Math.sqrt(2)).orElseThrow());
        }

        @Test
        void numbersWithNoSimpleForm() {
            assertTrue(ExactCriticalPoints.near(Math.PI).isEmpty());
            assertTrue(ExactCriticalPoints.near(Math.cbrt(2)).isEmpty());
        }

        @Test
        void largeNumbersAreFractions() {
            assertEquals(ExactNumber.of(123_456_789), ExactCriticalPoints.near(123_456_789.0000001).orElseThrow());
            assertEquals(ExactNumber.fraction(1_000_001, 2), ExactCriticalPoints.near(500_000.5).orElseThrow());
        }
    }

    @Nested
    class LargeInputs {

        @Test
        @Timeout(5)
        void aPolynomialOfHighDegree() {
            // f_x = x²⁹ - 1 and f_y = 2y - 2/7
            final ExactCriticalPoint point = exact("x^30 / 30 - x + y^2 - 2 y / 7", 1, 1.0 / 7);
            assertEquals(ExactNumber.ONE, point.x());
            assertEquals(ExactNumber.fraction(1, 7), point.y());
            assertEquals(ExactNumber.of(29), point.hessian().get(0).get(0));
            assertEquals(Type.LOCAL_MINIMUM, point.type());
        }

        @Test
        @Timeout(10)
        void manyCoordinatesAreMatchedQuickly() {
            for (int k = 1; k <= 2_000; k++) {
                final double t = Math.cbrt(k) * (k % 2 == 0 ? 1 : -1);
                final Optional<ExactNumber> near = ExactCriticalPoints.near(t);
                if (near.isPresent()) {
                    assertEquals(t, near.get().doubleValue(), 1e-9 * (1 + Math.abs(t)));
                }
            }
        }
    }

    @Nested
    class Arguments {

        private final MultivariateFunction function = Functions.parse("x^2 + y^2");

        @Test
        void nullsAreRejected() {
            assertThrows(NullPointerException.class, () -> ExactCriticalPoints.of(null, X, Y, at(0, 0)));
            assertThrows(NullPointerException.class, () -> ExactCriticalPoints.of(function, null, Y, at(0, 0)));
            assertThrows(NullPointerException.class, () -> ExactCriticalPoints.of(function, X, null, at(0, 0)));
            assertThrows(NullPointerException.class, () -> ExactCriticalPoints.of(function, X, Y, null));
        }

        @Test
        void theVariablesMustDiffer() {
            assertThrows(IllegalArgumentException.class, () -> ExactCriticalPoints.of(function, X, X, at(0, 0)));
        }
    }
}
