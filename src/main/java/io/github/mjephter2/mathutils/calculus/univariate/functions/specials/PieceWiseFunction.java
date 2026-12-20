package io.github.mjephter2.mathutils.calculus.univariate.functions.specials;

import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import java.util.ArrayList;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumericExtremes;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Class implementing a Piece Wise function: a list of pieces, each a function and the range where
 * it applies. The same function may appear in several pieces, on different ranges.
 * It never changes once built.
 */
public final class PieceWiseFunction implements UnivariateFunction {

    /**
     * One piece of a piecewise function: a function and the range where it applies.
     * @param function the function used on the range
     * @param range where the function applies
     */
    public record Piece(UnivariateFunction function, Range range) {
        /**
         * Checks that both values are given.
         * @param function the function used on the range
         * @param range where the function applies
         * @throws NullPointerException when the function or the range is null
         */
        public Piece {
            Objects.requireNonNull(function, "function");
            Objects.requireNonNull(range, "range");
        }
    }

    final private String funcName;
    final private String varName;
    /** Each piece and where it applies, in the given order, in a list that cannot be changed. */
    final private List<Piece> pieces;

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    @Override
    public String getVarName() {
        return this.varName;
    }

    /**
     * Builds a piecewise function from a map of each function to the range where it applies, in
     * the map's order. A map holds each function once; to use the same function on several
     * ranges, pass a list of {@link Piece}s instead.
     * @param functionName the function name
     * @param variableName the variable name
     * @param funcToRangeMap each piece mapped to the range where it applies
     * @throws IllegalArgumentException when the map is empty or two ranges overlap
     */
    public PieceWiseFunction(final String functionName, final String variableName, final Map<UnivariateFunction, Range> funcToRangeMap) {
        this(functionName, variableName, funcToRangeMap.entrySet().stream()
                .map(entry -> new Piece(entry.getKey(), entry.getValue()))
                .toList());
    }

    /**
     * Builds a piecewise function from pieces, in the given order. The list is copied, so changing
     * it later leaves this function alone.
     * @param functionName the function name
     * @param variableName the variable name
     * @param pieces the pieces, in any order
     * @throws IllegalArgumentException when there are no pieces or two ranges overlap
     */
    public PieceWiseFunction(final String functionName, final String variableName, final List<Piece> pieces) {
        this.funcName = functionName;
        this.varName = variableName;
        this.pieces = List.copyOf(pieces);
        if (pieces.isEmpty()) {
            throw new IllegalArgumentException("A piecewise function needs at least one piece");
        }
        if (!validateDomains()) {
            throw new IllegalArgumentException("Overlapping Domains found!");
        }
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
        final Range[] domains = this.pieces.stream().map(Piece::range).toArray(Range[]::new);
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
     * {@return where the function is defined: each piece's range, cut down to where that piece's own
     * function is defined (ln x on [-1, 1] only counts (0, 1]), then merged where pieces join
     * (see {@link Range#union(List)})}
     * @throws UnsupportedOperationException when a piece's domain is not implemented
     */
    public RealSet getDomain() {
        final List<Range> ranges = new LinkedList<>();
        this.pieces.forEach(piece ->
                ranges.addAll(piece.function().getDomain().intersection(RealSet.of(piece.range())).getIntervals()));
        return RealSet.of(ranges);
    }

    /** {@inheritDoc} The gaps each piece's function has in the window and in its own range are taken out too. */
    @Override
    public RealSet getDomain(final Range window) {
        final List<Range> ranges = new LinkedList<>();
        this.pieces.forEach(piece -> ranges.addAll(piece.function().getDomain(window)
                .intersection(RealSet.of(piece.range())).getIntervals()));
        return RealSet.of(ranges);
    }

    /** {@inheritDoc} The exact values of each piece's gaps in the window are kept too. */
    @Override
    public Map<Double, ExactValue> exactDomainValues(final Range window) {
        final List<ExactValue> known = new ArrayList<>();
        this.pieces.forEach(piece -> known.addAll(piece.function().exactDomainValues(window).values()));
        return ExactBounds.valuesOf(getDomain(window), known);
    }

    /**
     * {@return the values of every piece over its own range, merged} A polynomial piece is exact over any
     * range (see {@link PolynomialFunction#getRange(Range)}) and a constant piece gives its value.
     * Any other piece gives its own range, which is only right when the piece's range covers
     * everywhere that function is defined (such as √x on [0, ∞)).
     * @throws UnsupportedOperationException when another kind of piece is cut short by its range,
     *     such as sin x on [0, 1]
     */
    @Override
    public RealSet getRange() {
        final List<Range> values = new LinkedList<>();
        this.pieces.forEach(entry -> {
            final UnivariateFunction piece = entry.function();
            final Range range = entry.range();
            if (piece instanceof PolynomialFunction polynomial) {
                values.addAll(polynomial.getRange(range).getIntervals());
            } else if (piece instanceof ConstantFunction constant) {
                values.add(Range.singleton(constant.getValue() + 0.0));
            } else {
                final RealSet pieceDomain = piece.getDomain();
                final RealSet used = pieceDomain.intersection(RealSet.of(range));
                if (used.isEmpty()) {
                    return;
                }
                if (!used.equals(pieceDomain)) {
                    throw new UnsupportedOperationException("getRange of a piecewise function is only implemented"
                            + " for polynomial and constant pieces, or pieces whose range covers their whole domain;"
                            + " got " + piece.toString() + " on " + range);
                }
                values.addAll(piece.getRange().getIntervals());
            }
        });
        return RealSet.of(values);
    }

    /** {@return the exact value of the piece whose range holds x, or nothing when no piece does} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        ExactArithmetic.checked(x);
        return this.pieces.stream().filter(piece -> piece.range().includes(x.doubleValue())).findFirst()
                .flatMap(piece -> piece.function().exactValueAt(x));
    }

    @Override
    public double evaluate(final double x) {
        final Optional<UnivariateFunction> funcToEval = this.pieces.stream()
                .filter(piece -> piece.range().includes(x))
                .map(Piece::function)
                .findFirst();

        if (funcToEval.isPresent()) {
            return funcToEval.get().evaluate(x);
        }

        throw new IllegalArgumentException("This function is not defined for the provided value!");
    }

    @Override
    /**
     * Simplifies every piece, keeping its range. A single piece over all real numbers simplifies
     * to that piece itself. Pieces that simplify to equal functions stay separate pieces.
     */
    public UnivariateFunction simplify() {
        final List<Piece> simplifiedPieces = this.pieces.stream()
                .map(piece -> new Piece(piece.function().simplify(), piece.range()))
                .toList();
        if (simplifiedPieces.size() == 1 && simplifiedPieces.get(0).range().equals(Range.all())) {
            return simplifiedPieces.get(0).function();
        }
        return new PieceWiseFunction(this.funcName, this.varName, simplifiedPieces);
    }

    @Override
    public UnivariateFunction derivative() {
        final List<Piece> derivatives = this.pieces.stream()
                .map(piece -> new Piece(piece.function().derivative(), piece.range()))
                .toList();
        return new PieceWiseFunction(this.funcName + "'", this.varName, derivatives);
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
    public UnivariateFunction integral() {
        final List<Piece> pieces = this.pieces.stream()
                .sorted(Comparator.comparingDouble((Piece piece) -> piece.range().getLowerBound())
                        .thenComparing(piece -> !piece.range().isIncludeLowerBound()))
                .toList();
        final List<Piece> antiderivatives = new LinkedList<>();
        double previousEndValue = Double.NaN;
        for (int i = 0; i < pieces.size(); i++) {
            final UnivariateFunction piece = pieces.get(i).function();
            final Range range = pieces.get(i).range();
            if (i > 0) {
                final Range previous = pieces.get(i - 1).range();
                final boolean boundsMeet = previous.getUpperBound() == range.getLowerBound();
                if (!boundsMeet || !(previous.isIncludeUpperBound() || range.isIncludeLowerBound())) {
                    throw new ArithmeticException(String.format(
                            "The indefinite integral of %s is undefined: there is a gap between the pieces on %s and %s",
                            this.funcName, previous, range));
                }
            }
            // A ConstantFunction has no variable of its own, so it is integrated in this function's variable
            UnivariateFunction antiderivative = piece instanceof ConstantFunction constant
                    ? constant.integral(this.varName)
                    : piece.integral();
            if (i > 0) {
                final double shift = previousEndValue - finiteValue(antiderivative, range.getLowerBound());
                antiderivative = shifted(antiderivative, shift);
            }
            if (i < pieces.size() - 1) {
                previousEndValue = finiteValue(antiderivative, range.getUpperBound());
            }
            antiderivatives.add(new Piece(antiderivative, range));
        }
        return new PieceWiseFunction("∫" + this.funcName, this.varName, antiderivatives);
    }

    /** {@return the value of an antiderivative at a joining endpoint, which must be finite} */
    private double finiteValue(final UnivariateFunction antiderivative, final double x) {
        final double value = antiderivative.evaluate(x);
        if (!Double.isFinite(value)) {
            throw new ArithmeticException(String.format(
                    "The antiderivative %s is not finite at x = %s, where two pieces of %s join",
                    antiderivative.toString(), x, this.funcName));
        }
        return value;
    }

    /** F + shift, kept a polynomial when F is one. */
    private UnivariateFunction shifted(final UnivariateFunction antiderivative, final double shift) {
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
    public String formula() {
        return this.pieces.stream()
                .map(piece -> piece.function().formula() + "  for " + piece.range().toString())
                .collect(StringUtils.joining(", "));
    }

    @Override
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return new PieceWiseFunction(
                newFuncName,
                this.varName,
                this.pieces);
    }

    /**
     * {@return the highest value of the piecewise function: the highest of each piece's
     * {@link UnivariateFunction#getMaxValue(Range)} over the range where that piece applies} A piece whose
     * highest value is not reached (such as x on (-∞, 0)) contributes its supremum.
     * @throws UnsupportedOperationException if a piece cannot find its max over its range
     */
    @Override
    public double getMaxValue() {
        return this.pieces.stream()
                .mapToDouble(piece -> piece.function().getMaxValue(piece.range()))
                .max().orElseThrow();
    }

    /**
     * {@return the highest value of the piecewise function over a range, found numerically by
     * {@link NumericExtremes#max(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMaxValue(final Range range) {
        return NumericExtremes.max(this, range);
    }

    /**
     * {@return the lowest value of the piecewise function: the lowest of each piece's
     * {@link UnivariateFunction#getMinValue(Range)} over the range where that piece applies} A piece whose
     * lowest value is not reached (such as x on (0, ∞)) contributes its infimum.
     * @throws UnsupportedOperationException if a piece cannot find its min over its range
     */
    @Override
    public double getMinValue() {
        return this.pieces.stream()
                .mapToDouble(piece -> piece.function().getMinValue(piece.range()))
                .min().orElseThrow();
    }

    /**
     * {@return the lowest value of the piecewise function over a range, found numerically by
     * {@link NumericExtremes#min(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMinValue(final Range range) {
        return NumericExtremes.min(this, range);
    }

    /**
     * {@return each piece and where it applies, in the given order, in a list that cannot be changed}
     */
    public List<Piece> getPieces() {
        return this.pieces;
    }
}
