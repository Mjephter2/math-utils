/**
 * Linear algebra: vectors and matrices of real numbers.
 *
 * <p>Every type here is immutable and holds {@code double} entries. Entries must be finite:
 * NaN (not a number) and infinities are rejected, and an operation whose result would
 * overflow throws {@link java.lang.ArithmeticException} instead of returning infinity.
 * Exact equality ({@code equals}) compares entries bit for bit; {@code equalsWithin}
 * compares them up to a tolerance, which suits results of floating-point arithmetic.
 */
package io.github.mjephter2.mathutils.linalg;
