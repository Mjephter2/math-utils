package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.internal.NumberUtils;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * An immutable vector (x₁, x₂, …, xₙ) of real numbers, with at least one entry.
 *
 * <p>Entries are finite {@code double} values. Every operation returns a new vector, and an
 * operation whose result would overflow throws {@link ArithmeticException}. The entry -0.0 is
 * stored as 0.0, so {@code equals} treats them as the same number.</p>
 */
public final class RealVector {

    private final double[] entries;

    /** Takes ownership of an array whose entries are finite and free of -0.0. */
    private RealVector(final double[] entries) {
        this.entries = entries;
    }

    /**
     * {@return the vector of the given entries, in order}
     * @param entries the entries
     * @throws IllegalArgumentException when there are no entries, or an entry is NaN or infinite
     */
    public static RealVector of(final double... entries) {
        if (entries.length == 0) {
            throw new IllegalArgumentException("A vector needs at least one entry");
        }
        final double[] copy = new double[entries.length];
        for (int i = 0; i < entries.length; i++) {
            if (!Double.isFinite(entries[i])) {
                throw new IllegalArgumentException("Vector entries must be finite, got " + entries[i]);
            }
            copy[i] = entries[i] + 0.0;
        }
        return new RealVector(copy);
    }

    /**
     * {@return the zero vector (0, 0, …, 0) with the given number of entries}
     * @param dimension the number of entries
     * @throws IllegalArgumentException when the dimension is below 1
     */
    public static RealVector zero(final int dimension) {
        checkDimension(dimension);
        return new RealVector(new double[dimension]);
    }

    /**
     * {@return the standard basis vector eᵢ: 1 at the given position (counting from 0) and 0 elsewhere}
     * @param dimension the number of entries
     * @param index the index of the entry that is 1, counted from 0
     * @throws IllegalArgumentException when the dimension is below 1
     * @throws IndexOutOfBoundsException when the position is negative or not below the dimension
     */
    public static RealVector unit(final int dimension, final int index) {
        checkDimension(dimension);
        final double[] entries = new double[dimension];
        entries[index] = 1.0;
        return new RealVector(entries);
    }

    /**
     * {@return the number of entries, n}
     */
    public int dimension() {
        return this.entries.length;
    }

    /**
     * {@return the entry at a position, counting from 0}
     * @param index the index of the entry that is 1, counted from 0
     * @throws IndexOutOfBoundsException when the position is negative or not below the dimension
     */
    public double get(final int index) {
        return this.entries[index];
    }

    /**
     * {@return the entries as a new array; changing it does not change the vector}
     */
    public double[] toArray() {
        return this.entries.clone();
    }

    /**
     * {@return the sum u + v, entry by entry}
     * @param other the other vector
     * @throws IllegalArgumentException when the dimensions differ
     * @throws ArithmeticException when an entry of the sum overflows
     */
    public RealVector add(final RealVector other) {
        checkSameDimension(other);
        final double[] sum = new double[dimension()];
        for (int i = 0; i < sum.length; i++) {
            sum[i] = this.entries[i] + other.entries[i];
        }
        return result(sum, "The sum");
    }

    /**
     * {@return the difference u - v, entry by entry}
     * @param other the other vector
     * @throws IllegalArgumentException when the dimensions differ
     * @throws ArithmeticException when an entry of the difference overflows
     */
    public RealVector subtract(final RealVector other) {
        checkSameDimension(other);
        final double[] difference = new double[dimension()];
        for (int i = 0; i < difference.length; i++) {
            difference[i] = this.entries[i] - other.entries[i];
        }
        return result(difference, "The difference");
    }

    /**
     * {@return the vector multiplied by a number, c · v}
     * @param factor the number to multiply by
     * @throws IllegalArgumentException when the factor is NaN or infinite
     * @throws ArithmeticException when an entry of the product overflows
     */
    public RealVector scale(final double factor) {
        if (!Double.isFinite(factor)) {
            throw new IllegalArgumentException("The factor must be finite, got " + factor);
        }
        final double[] product = new double[dimension()];
        for (int i = 0; i < product.length; i++) {
            product[i] = this.entries[i] * factor;
        }
        return result(product, "The product");
    }

    /**
     * {@return the opposite vector, -v}
     */
    public RealVector negate() {
        final double[] opposite = new double[dimension()];
        for (int i = 0; i < opposite.length; i++) {
            opposite[i] = -this.entries[i] + 0.0;
        }
        return new RealVector(opposite);
    }

    /**
     * {@return the dot product u · v = u₁v₁ + u₂v₂ + … + uₙvₙ}
     * @param other the other vector
     * @throws IllegalArgumentException when the dimensions differ
     * @throws ArithmeticException when the dot product overflows
     */
    public double dot(final RealVector other) {
        checkSameDimension(other);
        double sum = 0.0;
        for (int i = 0; i < this.entries.length; i++) {
            sum += this.entries[i] * other.entries[i];
        }
        if (Double.isFinite(sum)) {
            return sum + 0.0;
        }
        // A product overflowed: scale both vectors by powers of two (exact), then scale back.
        final int thisExponent = Math.getExponent(this.maxAbs());
        final int otherExponent = Math.getExponent(other.maxAbs());
        double scaledSum = 0.0;
        for (int i = 0; i < this.entries.length; i++) {
            scaledSum += NumberUtils.scalb(this.entries[i], -thisExponent) * NumberUtils.scalb(other.entries[i], -otherExponent);
        }
        return finite(NumberUtils.scalb(scaledSum, thisExponent + otherExponent), "The dot product") + 0.0;
    }

    /**
     * {@return the Euclidean norm (length) ‖v‖ = √(x₁² + x₂² + … + xₙ²)} Entries too large or too small
     * to square in a {@code double} are handled without overflow or underflow.
     * @throws ArithmeticException when the norm itself is too large for a {@code double}
     */
    public double norm() {
        double sumOfSquares = 0.0;
        for (final double entry : this.entries) {
            sumOfSquares += entry * entry;
        }
        if (Double.isFinite(sumOfSquares) && sumOfSquares >= Double.MIN_NORMAL) {
            return Math.sqrt(sumOfSquares);
        }
        if (isZero()) {
            return 0.0;
        }
        // Squares overflowed or underflowed: scale by a power of two (exact), then scale back.
        final int exponent = Math.getExponent(maxAbs());
        return finite(NumberUtils.scalb(scaledNorm(exponent), exponent), "The norm");
    }

    /**
     * {@return the unit vector v / ‖v‖ pointing the same way as this one} Works for any nonzero vector,
     * including ones whose norm is too large or too small for a {@code double}.
     * @throws ArithmeticException when this is the zero vector, which has no direction
     */
    public RealVector normalize() {
        if (isZero()) {
            throw new ArithmeticException("The zero vector cannot be normalized");
        }
        final int exponent = Math.getExponent(maxAbs());
        final double scaledNorm = scaledNorm(exponent);
        final double[] unit = new double[dimension()];
        for (int i = 0; i < unit.length; i++) {
            unit[i] = NumberUtils.scalb(this.entries[i], -exponent) / scaledNorm + 0.0;
        }
        return new RealVector(unit);
    }

    /**
     * {@return the cross product u × v of two vectors with 3 entries: a vector perpendicular to both}
     * @param other the other vector
     * @throws IllegalArgumentException when either vector does not have exactly 3 entries
     * @throws ArithmeticException when an entry of the product overflows
     */
    public RealVector cross(final RealVector other) {
        if (dimension() != 3 || other.dimension() != 3) {
            throw new IllegalArgumentException("The cross product needs two vectors with 3 entries, got "
                    + dimension() + " and " + other.dimension());
        }
        final double[] u = this.entries;
        final double[] v = other.entries;
        return result(new double[] {
            u[1] * v[2] - u[2] * v[1],
            u[2] * v[0] - u[0] * v[2],
            u[0] * v[1] - u[1] * v[0]
        }, "The cross product");
    }

    /**
     * {@return the Euclidean distance ‖u - v‖ between two vectors seen as points}
     * @param other the other vector
     * @throws IllegalArgumentException when the dimensions differ
     * @throws ArithmeticException when the distance is too large for a {@code double}
     */
    public double distanceTo(final RealVector other) {
        return subtract(other).norm();
    }

    /**
     * {@return whether every entry is 0}
     */
    public boolean isZero() {
        for (final double entry : this.entries) {
            if (entry != 0.0) {
                return false;
            }
        }
        return true;
    }

    /**
     * {@return whether the two vectors have the same dimension and each pair of entries differs by at
     * most the tolerance}
     * @param other the other vector
     * @param tolerance the absolute tolerance on the root, greater than 0
     * @throws IllegalArgumentException when the tolerance is negative or NaN
     */
    public boolean equalsWithin(final RealVector other, final double tolerance) {
        if (!(tolerance >= 0.0)) {
            throw new IllegalArgumentException("The tolerance must be 0 or more, got " + tolerance);
        }
        if (dimension() != other.dimension()) {
            return false;
        }
        for (int i = 0; i < this.entries.length; i++) {
            if (!(Math.abs(this.entries[i] - other.entries[i]) <= tolerance)) {
                return false;
            }
        }
        return true;
    }

    /**
     * {@return whether the other object is a vector with exactly the same entries}
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof RealVector && Arrays.equals(this.entries, ((RealVector) other).entries);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(this.entries);
    }

    /**
     * {@return the vector as text, such as "(1.0, -2.5, 3.0)"}
     */
    @Override
    public String toString() {
        final List<String> texts = new ArrayList<>(this.entries.length);
        for (final double entry : this.entries) {
            texts.add(Double.toString(entry));
        }
        return StringUtils.join(texts, ", ", "(", ")");
    }

    /** {@return the norm of the vector divided by 2^exponent, computed without overflow} */
    private double scaledNorm(final int exponent) {
        double sumOfSquares = 0.0;
        for (final double entry : this.entries) {
            final double scaled = NumberUtils.scalb(entry, -exponent);
            sumOfSquares += scaled * scaled;
        }
        return Math.sqrt(sumOfSquares);
    }

    private double maxAbs() {
        double max = 0.0;
        for (final double entry : this.entries) {
            max = Math.max(max, Math.abs(entry));
        }
        return max;
    }

    private void checkSameDimension(final RealVector other) {
        if (dimension() != other.dimension()) {
            throw new IllegalArgumentException("Vectors have different dimensions: "
                    + dimension() + " and " + other.dimension());
        }
    }

    private static void checkDimension(final int dimension) {
        if (dimension < 1) {
            throw new IllegalArgumentException("A vector needs at least one entry, got dimension " + dimension);
        }
    }

    private static double finite(final double value, final String what) {
        if (!Double.isFinite(value)) {
            throw new ArithmeticException(what + " overflows a double");
        }
        return value;
    }

    /** Wraps computed entries, rejecting overflow and storing -0.0 as 0.0. */
    private static RealVector result(final double[] entries, final String what) {
        for (int i = 0; i < entries.length; i++) {
            entries[i] = finite(entries[i], what) + 0.0;
        }
        return new RealVector(entries);
    }
}
