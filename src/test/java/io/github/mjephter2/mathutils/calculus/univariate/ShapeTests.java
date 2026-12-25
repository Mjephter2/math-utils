package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.Shape.Bend;
import io.github.mjephter2.mathutils.calculus.univariate.Shape.Piece;
import io.github.mjephter2.mathutils.calculus.univariate.Shape.Trend;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShapeTests {

    private static final double TOLERANCE = 1e-9;

    private static List<Piece<Trend>> trends(final String function, final double from, final double to) {
        return Shape.trendsIn(Functions.parseUnivariate(function), from, to);
    }

    private static List<Piece<Bend>> bends(final String function, final double from, final double to) {
        return Shape.bendsIn(Functions.parseUnivariate(function), from, to);
    }

    private static List<Double> inflections(final String function, final double from, final double to) {
        return Shape.inflectionsIn(Functions.parseUnivariate(function), from, to);
    }

    private static <T> void assertPieces(final List<Piece<T>> expected, final List<Piece<T>> actual) {
        assertEquals(expected.size(), actual.size(), "pieces: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).from(), actual.get(i).from(), TOLERANCE, "pieces: " + actual);
            assertEquals(expected.get(i).to(), actual.get(i).to(), TOLERANCE, "pieces: " + actual);
            assertEquals(expected.get(i).kind(), actual.get(i).kind(), "pieces: " + actual);
        }
    }

    private static void assertPoints(final List<Double> expected, final List<Double> actual) {
        assertEquals(expected.size(), actual.size(), "points: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i), actual.get(i), TOLERANCE, "points: " + actual);
        }
    }

    @Test
    void findsWhereACubicRisesAndFalls() {
        assertPieces(List.of(
                        new Piece<>(-3, -1, Trend.RISING),
                        new Piece<>(-1, 1, Trend.FALLING),
                        new Piece<>(1, 3.1, Trend.RISING)),
                trends("x^3 - 3x", -3, 3.1));
    }

    @Test
    void breaksTheTrendOfTanAtItsAsymptotes() {
        assertPieces(List.of(
                        new Piece<>(-4, -Math.PI / 2, Trend.RISING),
                        new Piece<>(-Math.PI / 2, Math.PI / 2, Trend.RISING),
                        new Piece<>(Math.PI / 2, 4, Trend.RISING)),
                trends("tan(x)", -4, 4));
    }

    @Test
    void keepsRisingThroughAFlatPoint() {
        assertPieces(List.of(new Piece<>(-2, 2.5, Trend.RISING)), trends("x^3", -2, 2.5));
    }

    @Test
    void splitsAtAGapInTheDomain() {
        assertPieces(List.of(new Piece<>(-2, 0, Trend.FALLING), new Piece<>(0, 2, Trend.FALLING)),
                trends("1/x", -2, 2));
    }

    @Test
    void leavesOutWhereTheFunctionIsNotDefined() {
        assertPieces(List.of(new Piece<>(1, 4, Trend.RISING)), trends("sqrt(x - 1)", -3, 4));
        assertPieces(List.of(), trends("ln(x)", -3, -1));
    }

    @Test
    void leavesOutAConstantFunction() {
        assertPieces(List.of(), trends("5", -1, 1));
        assertPieces(List.of(), bends("2x + 1", -1, 1));
    }

    @Test
    void findsWhereSineRisesAndFalls() {
        assertPieces(List.of(
                        new Piece<>(0, Math.PI / 2, Trend.RISING),
                        new Piece<>(Math.PI / 2, 3 * Math.PI / 2, Trend.FALLING),
                        new Piece<>(3 * Math.PI / 2, 2 * Math.PI, Trend.RISING)),
                trends("sin(x)", 0, 2 * Math.PI));
    }

    @Test
    void findsWhereACubicBendsUpAndDown() {
        assertPieces(List.of(new Piece<>(-2, 0, Bend.DOWN), new Piece<>(0, 2, Bend.UP)), bends("x^3 - 3x", -2, 2));
        assertPoints(List.of(0.0), inflections("x^3 - 3x", -2, 2));
    }

    @Test
    void findsNoInflectionWhereTheBendStaysTheSame() {
        assertPieces(List.of(new Piece<>(-1, 1, Bend.UP)), bends("x^4", -1, 1));
        assertPoints(List.of(), inflections("x^4", -1, 1));
    }

    @Test
    void findsTheInflectionPointsOfSine() {
        assertPieces(List.of(
                        new Piece<>(0.5, Math.PI, Bend.DOWN),
                        new Piece<>(Math.PI, 2 * Math.PI, Bend.UP),
                        new Piece<>(2 * Math.PI, 7, Bend.DOWN)),
                bends("sin(x)", 0.5, 7));
        assertPoints(List.of(Math.PI, 2 * Math.PI), inflections("sin(x)", 0.5, 7));
    }

    @Test
    void findsNoInflectionAcrossAGapInTheDomain() {
        assertPieces(List.of(new Piece<>(-2, 0, Bend.DOWN), new Piece<>(0, 2, Bend.UP)), bends("1/x", -2, 2));
        assertPoints(List.of(), inflections("1/x", -2, 2));
    }

    @Test
    void keepsPiecesWithTheSameBendApartAcrossAGap() {
        assertPieces(List.of(new Piece<>(-2, 0, Bend.UP), new Piece<>(0, 2, Bend.UP)), bends("1/x^2", -2, 2));
        assertPoints(List.of(), inflections("1/x^2", -2, 2));
        assertPieces(List.of(new Piece<>(-3, -1, Bend.DOWN), new Piece<>(1, 3, Bend.DOWN)), bends("ln(x^2 - 1)", -3, 3));
        assertPoints(List.of(), inflections("ln(x^2 - 1)", -3, 3));
    }

    @Test
    void findsThatALogarithmBendsDown() {
        assertPieces(List.of(new Piece<>(0, 5, Bend.DOWN)), bends("ln(x)", -1, 5));
    }

    @Test
    void findsTheInflectionOfAQuarticWithTwo() {
        final double a = 1 / Math.sqrt(3);
        assertPoints(List.of(-a, a), inflections("x^4 - 2x^2", -2, 2));
    }

    @Test
    void readsEveryRealNumberWhenTheDomainCannotBeWorkedOut() {
        final UnivariateFunction line = Functions.parseUnivariate("2x");
        final UnivariateFunction function = new StubFunction(x -> x * x, null, line) {
            @Override
            public RealSet getDomain() {
                throw new UnsupportedOperationException("no domain");
            }
        };
        assertPieces(List.of(new Piece<>(-1, 0, Trend.FALLING), new Piece<>(0, 1, Trend.RISING)),
                Shape.trendsIn(function, -1, 1));
    }

    @Test
    void leavesOutPartsWhereTheDerivativeCannotBeWorkedOut() {
        final UnivariateFunction broken = new StubFunction(x -> {
            throw new ArithmeticException("no value");
        }, RealSet.all(), null);
        final UnivariateFunction function = new StubFunction(x -> x, RealSet.all(), broken);
        assertPieces(List.of(), Shape.trendsIn(function, -1, 1));
    }

    @Test
    void readsTheDomainOfOnePiece() {
        final UnivariateFunction function = new StubFunction(x -> x, RealSet.of(new Range(0, 1, true, true)),
                Functions.parseUnivariate("1"));
        assertPieces(List.of(new Piece<>(0, 1, Trend.RISING)), Shape.trendsIn(function, -1, 2));
    }

    @Test
    void findsTheShapeOfAWideSineWaveQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final List<Piece<Trend>> trends = trends("sin(x)", -1000, 1000);
            assertEquals(637, trends.size());
            for (int i = 1; i < trends.size(); i++) {
                assertTrue(trends.get(i - 1).kind() != trends.get(i).kind());
            }
            assertEquals(637, inflections("sin(x)", -1000, 1000).size());
        });
    }

    @Test
    void refusesIntervalsThatAreNotValid() {
        final UnivariateFunction function = Functions.parseUnivariate("x");
        assertThrows(IllegalArgumentException.class, () -> Shape.trendsIn(function, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> Shape.trendsIn(function, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> Shape.bendsIn(function, Double.NEGATIVE_INFINITY, 1));
        assertThrows(IllegalArgumentException.class, () -> Shape.bendsIn(function, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Shape.inflectionsIn(function, Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> Shape.trendsIn(function, 0, Double.POSITIVE_INFINITY));
        assertThrows(NullPointerException.class, () -> Shape.trendsIn(null, 0, 1));
        assertThrows(NullPointerException.class, () -> Shape.bendsIn(null, 0, 1));
    }

    @Test
    void slopesThatAreNotDefinedAtAPointSplitTheTrends() {
        // the slope of x^(2/3) is not defined at 0, where it turns from falling to rising
        assertPieces(List.of(new Piece<>(-8.0, 0.0, Trend.FALLING), new Piece<>(0.0, 8.0, Trend.RISING)),
                trends("x^(2/3)", -8, 8));
        assertPieces(List.of(new Piece<>(-8.0, 0.0, Trend.FALLING), new Piece<>(0.0, 8.0, Trend.RISING)),
                trends("x^(4/5)", -8, 8));
        // x^(1/3) rises on both sides of 0, so the pieces join up again
        assertPieces(List.of(new Piece<>(-8.0, 8.0, Trend.RISING)), trends("x^(1/3)", -8, 8));
    }

    @Test
    void bendsThatAreNotDefinedAtAPointSplitTheBends() {
        // x^(1/3) bends up left of 0 and down right of it, with no f'' at 0
        assertPieces(List.of(new Piece<>(-8.0, 0.0, Bend.UP), new Piece<>(0.0, 8.0, Bend.DOWN)), bends("x^(1/3)", -8, 8));
        assertPoints(List.of(0.0), inflections("x^(1/3)", -8, 8));
        // x^(2/3) bends down on each side of its cusp at 0, but not across it
        assertPieces(List.of(new Piece<>(-8.0, 0.0, Bend.DOWN), new Piece<>(0.0, 8.0, Bend.DOWN)), bends("x^(2/3)", -8, 8));
        assertPoints(List.of(), inflections("x^(2/3)", -8, 8));
        // the gap need not be in view
        assertPieces(List.of(new Piece<>(1.0, 8.0, Bend.DOWN)), bends("x^(1/3)", 1, 8));
    }

    @Test
    void absoluteValuesFallThenRiseAroundTheirCorners() {
        assertPieces(List.of(new Piece<>(-5.0, 0.0, Trend.FALLING), new Piece<>(0.0, 5.0, Trend.RISING)),
                Shape.trendsIn(Functions.parseUnivariate("abs(x)"), -5, 5));
        assertPieces(List.of(new Piece<>(-3.0, -2.0, Trend.FALLING), new Piece<>(-2.0, 0.0, Trend.RISING),
                        new Piece<>(0.0, 2.0, Trend.FALLING), new Piece<>(2.0, 3.0, Trend.RISING)),
                Shape.trendsIn(Functions.parseUnivariate("abs(x^2 - 4)"), -3, 3));
    }

    @Test
    void cornersAreNotInflectionPoints() {
        assertPieces(List.of(new Piece<>(-3.0, -2.0, Bend.UP), new Piece<>(-2.0, 2.0, Bend.DOWN),
                        new Piece<>(2.0, 3.0, Bend.UP)),
                Shape.bendsIn(Functions.parseUnivariate("abs(x^2 - 4)"), -3, 3));
        assertPoints(List.of(), inflections("abs(x^2 - 4)", -3, 3));
    }

    @Test
    void bendsStayApartAtCornersThatTurnTheOtherWay() {
        // the slope jumps up at 0, between two parts that bend down
        final double root = Math.sqrt(3);
        assertPieces(List.of(new Piece<>(-3.0, -root, Bend.UP), new Piece<>(-root, 0.0, Bend.DOWN),
                new Piece<>(0.0, root, Bend.DOWN), new Piece<>(root, 3.0, Bend.UP)), bends("abs(x^3 - 3x)", -3, 3));
        assertPieces(List.of(new Piece<>(-2.0, 0.0, Bend.DOWN), new Piece<>(0.0, 2.0, Bend.DOWN)),
                bends("abs(x) + sqrt(4 - x^2)", -5, 5));
        // the slope jumps down at 0, between two parts that bend up
        assertPieces(List.of(new Piece<>(-1.0, 0.0, Bend.UP), new Piece<>(0.0, 1.0, Bend.UP)), bends("x^2 - abs(x)", -1, 1));
    }

    @Test
    void bendsGoOnAcrossCornersThatTurnTheSameWay() {
        assertPieces(List.of(new Piece<>(-1.0, 1.0, Bend.UP)), bends("x^2 + abs(x)", -1, 1));
        assertPieces(List.of(new Piece<>(-1.0, 1.0, Bend.DOWN)), bends("-x^2 - abs(x)", -1, 1));
        // the slope 3x|x| of |x|³ is 0 from both sides of 0
        assertPieces(List.of(new Piece<>(-1.0, 1.0, Bend.UP)), bends("abs(x) x^2", -1, 1));
    }

    /** {@return the bends in [-1, 1] of a function whose slope has no limit from the right at 0} */
    private static List<Piece<Bend>> bendsWithSlopeWithoutLimit(final RealSet slopeDomain) {
        final UnivariateFunction bend = new StubFunction(x -> x * x, RealSet.all(), null);
        final UnivariateFunction slope = new StubFunction(x -> x > 0 ? Double.NaN : x, slopeDomain, bend);
        return Shape.bendsIn(new StubFunction(x -> x, RealSet.all(), slope), -1, 1);
    }

    @Test
    void bendsWithoutKnownSlopesOnBothSidesJoinWhereTheSlopeIsDefined() {
        assertPieces(List.of(new Piece<>(-1.0, 1.0, Bend.UP)), bendsWithSlopeWithoutLimit(RealSet.all()));
        assertPieces(List.of(new Piece<>(-1.0, 0.0, Bend.UP), new Piece<>(0.0, 1.0, Bend.UP)),
                bendsWithSlopeWithoutLimit(RealSet.of(Range.lessThan(0), Range.greaterThan(0))));
    }

    @Test
    void findsInflectionPointsWhereTheTangentIsVerticalOrTheSlopeIsOnlyUndefinedOnPaper() {
        // x^(1/3) has a vertical tangent at 0; the slope 2|x|·x/|x| of x|x| is 0 from both sides
        assertPoints(List.of(0.0), inflections("x^(1/3)", -1, 1));
        assertPoints(List.of(0.0), inflections("x abs(x)", -1, 1));
    }

    private static List<Double> inflectionsWithSlope(final DoubleUnaryOperator slopeValues) {
        final UnivariateFunction bend = new StubFunction(x -> x, RealSet.all(), null);
        final UnivariateFunction slope = new StubFunction(slopeValues, RealSet.all(), bend) {
            @Override
            public RealSet getDomain(final Range window) {
                return RealSet.of(Range.closedOpen(window.getLowerBound(), 0), Range.openClosed(0, window.getUpperBound()));
            }
        };
        return Shape.inflectionsIn(new StubFunction(x -> x * x * x, RealSet.all(), slope), -1, 1);
    }

    @Test
    void keepsAnInflectionPointWhereAOneSidedSlopeIsInfiniteOrCannotBeFound() {
        assertPoints(List.of(0.0), inflectionsWithSlope(x -> Double.NaN));
        assertPoints(List.of(0.0), inflectionsWithSlope(x -> x < 0 ? 1 : 1 / x));
        assertPoints(List.of(), inflectionsWithSlope(x -> x < 0 ? 1 : 2));
        // slopes this close are the same slope, each with its own rounding
        assertPoints(List.of(0.0), inflectionsWithSlope(x -> x == 0 ? Double.NaN : x < 0 ? 1 : 1 + 1e-8));
    }

    @Test
    void breaksTheTrendAtGapsThatAreOnlyFoundNumerically() {
        assertPieces(List.of(new Piece<>(-5, 0, Trend.FALLING), new Piece<>(0, 5, Trend.FALLING)), trends("1/arctan(x)", -5, 5));
        assertPieces(List.of(new Piece<>(-5, 0, Bend.DOWN), new Piece<>(0, 5, Bend.UP)), bends("1/arctan(x)", -5, 5));
        assertPoints(List.of(), inflections("1/arctan(x)", -5, 5));
        final double gap = Math.PI * Math.PI / 4;
        assertPieces(List.of(new Piece<>(0, gap, Trend.RISING), new Piece<>(gap, 5, Trend.RISING)), trends("tan(sqrt(x))", -5, 5));
        assertPieces(List.of(new Piece<>(-5, -3 * Math.PI / 2, Trend.RISING), new Piece<>(-3 * Math.PI / 2, -Math.PI, Trend.FALLING),
                new Piece<>(0, Math.PI / 2, Trend.RISING), new Piece<>(Math.PI / 2, Math.PI, Trend.FALLING)), trends("ln(sin(x))", -5, 5));
    }

    @Test
    void aGapFoundInTwoWaysIsOnePoint() {
        // the gap at 1/3 is also a gap of f' and f'', each found with its own rounding
        assertPieces(List.of(new Piece<>(-5, 1 / 3.0, Bend.DOWN), new Piece<>(1 / 3.0, 5, Bend.UP)), bends("x/arctan(3x - 1)", -5, 5));
        assertPoints(List.of(), inflections("x/arctan(3x - 1)", -5, 5));
    }

    @Test
    void aSawtoothRisesAnewAfterEveryJump() {
        assertPieces(List.of(new Piece<>(-1, 0, Trend.RISING), new Piece<>(0, 1, Trend.RISING),
                new Piece<>(1, 2, Trend.RISING)), trends("x - floor(x)", -1, 2));
    }

    @Test
    void aFunctionThatRisesAcrossItsJumpsRisesAllAlong() {
        assertPieces(List.of(new Piece<>(-3, 3, Trend.RISING)), trends("x + floor(x)", -3, 3));
        assertPieces(List.of(new Piece<>(-3, 3, Trend.FALLING)), trends("-x - ceil(x)", -3, 3));
    }

    @Test
    void theFlatPartsOfAStepFunctionNeitherRiseNorFall() {
        assertPieces(List.of(), trends("floor(x)", -3, 3));
        assertPieces(List.of(new Piece<>(-2, 0, Trend.FALLING), new Piece<>(1, 3, Trend.RISING)),
                trends("x*floor(x)", -2, 3));
    }

    @Test
    void aZigzagTurnsWhereItsSlopeJumps() {
        assertPieces(List.of(new Piece<>(0, 0.5, Trend.FALLING), new Piece<>(0.5, 1, Trend.RISING),
                        new Piece<>(1, 1.5, Trend.FALLING), new Piece<>(1.5, 2, Trend.RISING)),
                trends("abs(x - floor(x) - 1/2)", 0, 2));
    }

    @Test
    void aBendStopsAtEveryJump() {
        assertPieces(List.of(new Piece<>(-1, 0, Bend.UP), new Piece<>(0, 1, Bend.DOWN), new Piece<>(1, 2, Bend.DOWN)),
                bends("floor(x) + sin(x)", -1, 2));
    }

    @Test
    void aJumpIsNoInflectionPoint() {
        assertPoints(List.of(), inflections("floor(x) + sin(x)", -1, 1));
        assertPoints(List.of(Math.PI), inflections("floor(x) + sin(x)", 2.5, 3.5));
    }

    @Test
    void findsTheTrendsOfManySteps() {
        final List<Piece<Trend>> trends = assertTimeoutPreemptively(Duration.ofSeconds(20),
                () -> trends("x - floor(x)", 0, 1_000));
        assertEquals(1_000, trends.size());
    }

    @Test
    void aTrendStopsWhereASinglePointSticksOut() {
        assertPieces(List.of(new Piece<>(1, Math.PI / 2, Trend.RISING), new Piece<>(Math.PI / 2, 2, Trend.RISING)),
                trends("x + floor(sin(x))", 1, 2));
    }
}
