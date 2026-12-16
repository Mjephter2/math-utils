package io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials;

import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericExtremes;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Class implementing a Piece Wise function.
 */
@Getter
public class PieceWiseFunction implements Function {

    final private String funcName;
    final private String varName;
    /** Each piece and where it applies, copied into a map that cannot be changed. */
    final private Map<Function, Range> functionsToRangesMap;
    private final boolean isIndefiniteIntegral;

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    @Override
    public String getVarName() {
        return this.varName;
    }

    public PieceWiseFunction(final String functionName, final String variableName, final Map<Function, Range> funcToRangeMap) {
        this(functionName, variableName, funcToRangeMap, false);
    }

    private PieceWiseFunction(final String functionName, final String variableName, final Map<Function, Range> funcToRangeMap,
                              final boolean isIndefiniteIntegral) {
        this.funcName = functionName;
        this.varName = variableName;
        this.functionsToRangesMap = Collections.unmodifiableMap(new LinkedHashMap<>(funcToRangeMap));
        this.isIndefiniteIntegral = isIndefiniteIntegral;
        if (funcToRangeMap.isEmpty()) {
            throw new IllegalArgumentException("A piecewise function needs at least one piece");
        }
        if (!validateDomains()) {
            throw new IllegalArgumentException("Overlapping Domains found!");
        }
    }

    public static Function defaultFunction() {
        return new PieceWiseFunction(
                "DefaultPieceWiseFunction",
                "x",
                Map.of(
                        ConstantFunction.defaultFunc(), Range.lessThan(0),
                        ConstantFunction.builder().funcName("ConstantFunc_-1").value(-1).build(), Range.atLeast(0)
                )
        );
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.PIECEWISE;
    }

    /**
     * Validates the pieces' ranges: no two ranges may overlap.
     * Every pair of ranges is compared, so this works for any number of pieces;
     * a single piece is always valid. Ranges that only touch at an endpoint
     * included by at most one of them, such as (-∞, 0) and [0, ∞), do not overlap.
     * @return true when no two ranges overlap
     */
    public boolean validateDomains() {
        final Range[] domains = this.functionsToRangesMap.values().toArray(new Range[0]);
        for (int i = 0; i < domains.length; i++) {
            for (int j = i + 1; j < domains.length; j++) {
                if (domains[i].intersection(domains[j]) != null) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    /**
     * Where the function is defined: each piece's range, cut down to where that piece's own
     * function is defined (ln x on [-1, 1] only counts (0, 1]), then merged where pieces join
     * (see {@link Range#union(List)}).
     * @throws UnsupportedOperationException when a piece's domain is not implemented
     */
    public List<Range> getDomain() {
        final List<Range> ranges = new LinkedList<>();
        this.functionsToRangesMap.forEach((piece, range) ->
                ranges.addAll(Range.intersection(List.of(range), piece.getDomain())));
        return Range.union(ranges);
    }

    /**
     * The values of every piece over its own range, merged. A polynomial piece is exact over any
     * range (see {@link PolynomialFunction#getRange(Range)}) and a constant piece gives its value.
     * Any other piece gives its own range, which is only right when the piece's range covers
     * everywhere that function is defined (such as √x on [0, ∞)).
     * @throws UnsupportedOperationException when another kind of piece is cut short by its range,
     *     such as sin x on [0, 1]
     */
    @Override
    public List<Range> getRange() {
        final List<Range> values = new LinkedList<>();
        this.functionsToRangesMap.forEach((piece, range) -> {
            if (piece instanceof PolynomialFunction polynomial) {
                values.addAll(polynomial.getRange(range));
            } else if (piece instanceof ConstantFunction constant) {
                values.add(Range.singleton(constant.getValue() + 0.0));
            } else {
                final List<Range> pieceDomain = Range.union(piece.getDomain());
                final List<Range> used = Range.union(Range.intersection(List.of(range), pieceDomain));
                if (used.isEmpty()) {
                    return;
                }
                if (!used.equals(pieceDomain)) {
                    throw new UnsupportedOperationException("getRange of a piecewise function is only implemented"
                            + " for polynomial and constant pieces, or pieces whose range covers their whole domain;"
                            + " got " + piece.printFunc() + " on " + range);
                }
                values.addAll(piece.getRange());
            }
        });
        return Range.union(values);
    }

    @Override
    public double evaluate(Double... values) {
        final Optional<Function> funcToEval = functionsToRangesMap.keySet().stream().filter(
                function -> functionsToRangesMap.get(function).includes(values[0])
        ).findFirst();

        if (funcToEval.isPresent()) {
            return funcToEval.get().evaluate(values);
        }

        throw new IllegalArgumentException("This function is not defined for the provided value!");
    }

    @Override
    /**
     * Simplifies every piece, keeping its range. A single piece over all real numbers simplifies
     * to that piece itself.
     * @throws IllegalStateException when two pieces simplify to equal functions, which one map
     * can't hold
     */
    public Function simplify() {
        final Map<Function, Range> simplifiedPieces = new LinkedHashMap<>();
        this.functionsToRangesMap.forEach((piece, range) -> simplifiedPieces.put(piece.simplify(), range));
        if (simplifiedPieces.size() != this.functionsToRangesMap.size()) {
            throw new IllegalStateException("Two pieces simplify to equal functions: " + this.printFunc());
        }
        if (simplifiedPieces.size() == 1 && simplifiedPieces.values().iterator().next().equals(Range.all())) {
            return simplifiedPieces.keySet().iterator().next();
        }
        return new PieceWiseFunction(this.funcName, this.varName, simplifiedPieces, this.isIndefiniteIntegral);
    }

    @Override
    public Function derivative() {
        Map<Function, Range> newFunctionsToRangesMap = this.functionsToRangesMap.entrySet().stream()
                .collect(Collectors.toMap(entry -> entry.getKey().derivative(), Map.Entry::getValue));
        return new PieceWiseFunction(this.funcName + "'", this.varName, newFunctionsToRangesMap);
    }

    /**
     * Antiderivative, piece by piece: each piece's own antiderivative, shifted by a constant so
     * that the result is continuous where pieces join. The leftmost piece keeps its antiderivative
     * unshifted (the constant of integration left out). Every other piece is shifted so that its
     * value at its lower bound equals the previous piece's value at that same point.
     * Pieces must join with no gap: each piece's lower bound must equal the previous piece's upper
     * bound, and one of the two must include that point. A single point left out at a join, as in
     * (-∞, 0) and (0, ∞), is a gap too.
     * @throws UnsupportedOperationException when a piece has no indefinite integral
     * @throws ArithmeticException when there is a gap between two pieces, or when a piece's
     * antiderivative is not finite where two pieces join (the integral diverges there, as for
     * 1/x on (0, 1])
     */
    @Override
    public Function integral() {
        final List<Map.Entry<Function, Range>> pieces = this.functionsToRangesMap.entrySet().stream()
                .sorted(Comparator.comparingDouble((Map.Entry<Function, Range> entry) -> entry.getValue().getLowerBound())
                        .thenComparing(entry -> !entry.getValue().isIncludeLowerBound()))
                .toList();
        final Map<Function, Range> antiderivatives = new LinkedHashMap<>();
        double previousEndValue = Double.NaN;
        for (int i = 0; i < pieces.size(); i++) {
            final Function piece = pieces.get(i).getKey();
            final Range range = pieces.get(i).getValue();
            if (i > 0) {
                final Range previous = pieces.get(i - 1).getValue();
                final boolean boundsMeet = previous.getUpperBound().doubleValue() == range.getLowerBound().doubleValue();
                if (!boundsMeet || !(previous.isIncludeUpperBound() || range.isIncludeLowerBound())) {
                    throw new ArithmeticException(String.format(
                            "The indefinite integral of %s is undefined: there is a gap between the pieces on %s and %s",
                            this.funcName, previous, range));
                }
            }
            // A ConstantFunction has no variable of its own, so it is integrated in this function's variable
            Function antiderivative = piece instanceof ConstantFunction constant
                    ? constant.integral(this.varName)
                    : piece.integral();
            if (i > 0) {
                final double shift = previousEndValue - finiteValue(antiderivative, range.getLowerBound());
                antiderivative = shifted(antiderivative, shift);
            }
            if (i < pieces.size() - 1) {
                previousEndValue = finiteValue(antiderivative, range.getUpperBound());
            }
            antiderivatives.put(antiderivative, range);
        }
        if (antiderivatives.size() != pieces.size()) {
            throw new IllegalStateException("Two pieces have equal antiderivatives: " + this.printFunc());
        }
        return new PieceWiseFunction("∫" + this.funcName, this.varName, antiderivatives, true);
    }

    /** The value of an antiderivative at a joining endpoint, which must be finite. */
    private double finiteValue(final Function antiderivative, final double x) {
        final double value = antiderivative.evaluate(x);
        if (!Double.isFinite(value)) {
            throw new ArithmeticException(String.format(
                    "The antiderivative %s is not finite at x = %s, where two pieces of %s join",
                    antiderivative.printFunc(), x, this.funcName));
        }
        return value;
    }

    /** F + shift, kept a polynomial when F is one. */
    private Function shifted(final Function antiderivative, final double shift) {
        if (shift == 0) {
            return antiderivative;
        }
        if (antiderivative instanceof PolynomialFunction polynomial) {
            return polynomial.addTerm(new PolynomialTerm(shift, this.varName, 0));
        }
        return ComplexFunction.builder()
                .funcName(antiderivative.getFuncName())
                .varName(this.varName)
                .functions(List.of(
                        new CompositeFunction(antiderivative.getFuncName(), List.of(antiderivative)),
                        new CompositeFunction(antiderivative.getFuncName(),
                                List.of(PolynomialFunction.constant(shift, antiderivative.getFuncName(), this.varName)))))
                .build();
    }



    @Override
    public String printBody() {
        return this.functionsToRangesMap.entrySet().stream()
                .map(entry ->  entry.getKey().printBody() + "  for " + entry.getValue().toString())
                .collect(Collectors.joining(", "));
    }

    @Override
    public Function deepCopy(final String newFuncName) {
        return new PieceWiseFunction(
                newFuncName,
                this.varName,
                this.functionsToRangesMap.entrySet().stream()
                        .collect(Collectors.toMap(entry -> entry.getKey().deepCopy(entry.getKey().getFuncName()), Map.Entry::getValue)));
    }

    /**
     * The highest value of the piecewise function: the highest of each piece's
     * {@link Function#getMaxValue(Range)} over the range where that piece applies. A piece whose
     * highest value is not reached (such as x on (-∞, 0)) contributes its supremum.
     * @throws UnsupportedOperationException if a piece cannot find its max over its range
     */
    @Override
    public double getMaxValue() {
        return this.functionsToRangesMap.entrySet().stream()
                .mapToDouble(piece -> piece.getKey().getMaxValue(piece.getValue()))
                .max().orElseThrow();
    }

    /**
     * The highest value of the piecewise function over a range, found numerically by
     * {@link NumericExtremes#max(Function, Range)}: every piece of the range inside the domain is sampled.
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMaxValue(final Range range) {
        return NumericExtremes.max(this, range);
    }

    /**
     * The lowest value of the piecewise function: the lowest of each piece's
     * {@link Function#getMinValue(Range)} over the range where that piece applies. A piece whose
     * lowest value is not reached (such as x on (0, ∞)) contributes its infimum.
     * @throws UnsupportedOperationException if a piece cannot find its min over its range
     */
    @Override
    public double getMinValue() {
        return this.functionsToRangesMap.entrySet().stream()
                .mapToDouble(piece -> piece.getKey().getMinValue(piece.getValue()))
                .min().orElseThrow();
    }

    /**
     * The lowest value of the piecewise function over a range, found numerically by
     * {@link NumericExtremes#min(Function, Range)}: every piece of the range inside the domain is sampled.
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMinValue(final Range range) {
        return NumericExtremes.min(this, range);
    }
}
