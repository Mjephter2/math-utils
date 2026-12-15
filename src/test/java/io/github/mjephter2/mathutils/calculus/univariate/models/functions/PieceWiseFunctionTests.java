package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PieceWiseFunctionTests {

    @Test
    public void createTests() {
        final PieceWiseFunction func = new PieceWiseFunction("f", "x", this.funcToRangeSample());

        // May need to update PieceWiseFunction definition to allow better testing
        assertTrue(
                func.printFunc().equals("f(x) = x²  for Range::(-∞ --> 0.0], x - 1  for Range::(0.0 --> ∞)") ||
                        func.printFunc().equals("f(x) = x - 1  for Range::(0.0 --> ∞), x²  for Range::(-∞ --> 0.0]")
        );
        assertEquals(FunctionType.PIECEWISE, func.getFuncType());
        assertEquals(this.funcToRangeSample().keySet().size(), func.getFunctionsToRangesMap().keySet().size());
        assertEquals(this.funcToRangeSample().values().size(), func.getFunctionsToRangesMap().values().size());
    }

    @Test
    public void domainTests() {
        final PieceWiseFunction func = new PieceWiseFunction("f", "x", this.funcToRangeSample());
//        final Range funcDomain = func.getDomain().get(0);
//        assertEquals(Range.all(), funcDomain);

        final PieceWiseFunction func2 = new PieceWiseFunction("f", "x", this.funcToRangeSample2());

//        final Range funcDomain2 = func2.getDomain().get(0);
        // The following test should not succeed. We need to rethink the domain method for PieceWiseFunction
//        assertEquals(Range.all(), funcDomain2);
    }

    @Test
    public void exceptionTests() {
        final PieceWiseFunction func = new PieceWiseFunction("f", "x", this.funcToRangeSample());

        // simplify keeps both polynomial pieces; see AbsRationalPieceWiseSimplifyTests
        assertEquals(func.evaluate(-2.0), func.simplify().evaluate(-2.0), 0.0);
        // ∫: x³/3 on (-∞, 0], x²/2 - x on (0, ∞), continuous at 0; see PieceWiseIntegralTests
        assertEquals(-9.0, func.integral().evaluate(-3.0), 1e-12);
        assertEquals(0.0, func.integral().evaluate(2.0), 1e-12);
        // x - 1 on (0, ∞): ∫_1^2 (x - 1) dx = 0.5 (numeric fallback)
        assertEquals(0.5, func.integral(1, 2), 1e-9);
        // x - 1 near 2 → 1 (numeric fallback)
        assertEquals(1.0, func.limit(2), 1e-9);
        // x² → 0 from the left, x - 1 → -1 from the right: no limit at 0
        assertThrows(ArithmeticException.class, () -> func.limit(0));
    }

    @Test
    public void evaluateTests() {
        final PieceWiseFunction func = new PieceWiseFunction("f", "x", this.funcToRangeSample());

        assertEquals(0.0, func.evaluate(1.0));
        assertEquals(0.0, func.evaluate(0.0));
    }

    private Map<Function, Range> funcToRangeSample() {
        final PolynomialFunction p1 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(2)
                    .build());
        }}, "p1", "x");

        final Range p1Range = Range.atMost(0.0);

        final PolynomialFunction p2 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .exponent(1)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(-1.0)
                    .varName("x")
                    .exponent(0)
                    .build());
        }}, "p2", "x");
        final Range p2Range = Range.greaterThan(0.0);

        return Map.of(p1, p1Range, p2, p2Range);
    }

    private Map<Function, Range> funcToRangeSample2() {
        final PolynomialFunction p1 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .coefficient(2)
                    .build());
        }}, "p1", "x");

        final Range p1Range = Range.atMost(-1.0);

        final PolynomialFunction p2 = new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(1.0)
                    .varName("x")
                    .coefficient(1)
                    .build());
            add(PolynomialTerm.builder()
                    .coefficient(-1.0)
                    .varName("x")
                    .coefficient(0.0)
                    .build());
        }}, "p2", "x");
        final Range p2Range = Range.greaterThan(0.0);

        return Map.of(p1, p1Range, p2, p2Range);
    }
}
