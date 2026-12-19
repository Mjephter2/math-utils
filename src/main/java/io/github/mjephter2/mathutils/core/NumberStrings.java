package io.github.mjephter2.mathutils.core;

import lombok.NonNull;
import lombok.experimental.UtilityClass;

import java.util.Arrays;

/**
 * Arithmetic on whole numbers written as strings of decimal digits, of any length:
 * {@code NumberStrings.add("12", "7")} is {@code "19"}.
 *
 * <p>An input is an optional sign ({@code +} or {@code -}) followed by one or more ASCII digits,
 * with nothing else: no spaces, decimal point, exponent or digit separators. Leading zeros are
 * allowed. Results are in canonical form: no leading zeros, no plus sign, and {@code "0"} for
 * zero (never {@code "-0"}).
 *
 * <p>The arithmetic is done the way it is on paper, with carries, borrows and long division, but
 * nine digits at a time instead of one: a number is cut into pieces of nine digits from the right
 * ("1234567890123" becomes 1234 and 567890123), each held in an int, and every piece acts as one
 * digit in base 10⁹. Large products use Karatsuba multiplication, which needs three half-size
 * products instead of four, so multiplying two numbers of n digits takes about n^1.6 steps
 * instead of n².
 */
@UtilityClass
public class NumberStrings {

    /**
     * The value of one piece: each piece holds nine decimal digits, 0 to 999,999,999.
     */
    private static final int BASE = 1_000_000_000;

    /**
     * The number of decimal digits in one piece.
     */
    private static final int DIGITS_PER_PIECE = 9;

    /**
     * Products where the shorter number has fewer pieces than this are multiplied by the
     * schoolbook method; above it Karatsuba is faster.
     */
    private static final int KARATSUBA_PIECES = 40;

    private static final int[] ZERO = new int[0];

    /**
     * The sum a + b.
     * @param a -> a whole number string
     * @param b -> a whole number string
     * @return a + b
     * @throws NumberFormatException when a or b is not a whole number string
     */
    public static String add(@NonNull final String a, @NonNull final String b) {
        return add(Whole.read(a), Whole.read(b)).toText();
    }

    /**
     * The difference a − b.
     * @param a -> a whole number string
     * @param b -> a whole number string
     * @return a − b
     * @throws NumberFormatException when a or b is not a whole number string
     */
    public static String subtract(@NonNull final String a, @NonNull final String b) {
        return add(Whole.read(a), Whole.read(b).negate()).toText();
    }

    /**
     * The product a · b.
     * @param a -> a whole number string
     * @param b -> a whole number string
     * @return a · b
     * @throws NumberFormatException when a or b is not a whole number string
     */
    public static String multiply(@NonNull final String a, @NonNull final String b) {
        final Whole x = Whole.read(a);
        final Whole y = Whole.read(b);
        return Whole.of(x.negative != y.negative, multiply(x.pieces, y.pieces)).toText();
    }

    /**
     * The quotient a / b, rounded toward zero, as Java's integer division does:
     * {@code divide("7", "2")} is {@code "3"} and {@code divide("-7", "2")} is {@code "-3"}.
     * @param a -> the dividend, a whole number string
     * @param b -> the divisor, a whole number string other than zero
     * @return a / b rounded toward zero
     * @throws NumberFormatException when a or b is not a whole number string
     * @throws ArithmeticException when b is zero
     */
    public static String divide(@NonNull final String a, @NonNull final String b) {
        final Whole x = Whole.read(a);
        final Whole y = Whole.read(b);
        return Whole.of(x.negative != y.negative, divideAndRemainder(x.pieces, y.pieces)[0]).toText();
    }

    /**
     * The remainder of a / b, as Java's {@code %} gives it: it has the sign of a, and
     * a = b · divide(a, b) + remainder(a, b). {@code remainder("-7", "2")} is {@code "-1"}.
     * @param a -> the dividend, a whole number string
     * @param b -> the divisor, a whole number string other than zero
     * @return the remainder, with the sign of a
     * @throws NumberFormatException when a or b is not a whole number string
     * @throws ArithmeticException when b is zero
     */
    public static String remainder(@NonNull final String a, @NonNull final String b) {
        return remainder(Whole.read(a), Whole.read(b)).toText();
    }

    /**
     * a mod m, always between 0 and m − 1: {@code mod("-7", "3")} is {@code "2"}.
     * @param a -> a whole number string
     * @param m -> the modulus, a positive whole number string
     * @return a mod m
     * @throws NumberFormatException when a or m is not a whole number string
     * @throws ArithmeticException when m is zero or negative
     */
    public static String mod(@NonNull final String a, @NonNull final String m) {
        final Whole x = Whole.read(a);
        final Whole modulus = Whole.read(m);
        if (modulus.negative || modulus.pieces.length == 0) {
            throw new ArithmeticException("The modulus must be positive, but was " + m);
        }
        final Whole r = remainder(x, modulus);
        return (r.negative ? add(r, modulus) : r).toText();
    }

    /**
     * base raised to the power exponent. Any base to the power 0 is 1, including 0.
     * @param base -> a whole number string
     * @param exponent -> the power, at least 0
     * @return base^exponent
     * @throws NumberFormatException when base is not a whole number string
     * @throws ArithmeticException when exponent is negative
     */
    public static String pow(@NonNull final String base, final int exponent) {
        final Whole x = Whole.read(base);
        if (exponent < 0) {
            throw new ArithmeticException("The exponent must not be negative, but was " + exponent);
        }
        // Square and multiply: go through the bits of the exponent from the highest, squaring
        // the result at each bit and multiplying it by the base where the bit is 1.
        int[] result = {1};
        for (int bit = Integer.SIZE - 1 - Integer.numberOfLeadingZeros(exponent); bit >= 0; bit--) {
            result = multiply(result, result);
            if ((exponent >> bit & 1) == 1) {
                result = multiply(result, x.pieces);
            }
        }
        return Whole.of(x.negative && (exponent & 1) == 1, result).toText();
    }

    /**
     * The absolute value |a|.
     * @param a -> a whole number string
     * @return |a|
     * @throws NumberFormatException when a is not a whole number string
     */
    public static String abs(@NonNull final String a) {
        return Whole.of(false, Whole.read(a).pieces).toText();
    }

    /**
     * The negation −a.
     * @param a -> a whole number string
     * @return −a
     * @throws NumberFormatException when a is not a whole number string
     */
    public static String negate(@NonNull final String a) {
        return Whole.read(a).negate().toText();
    }

    /**
     * Compares two whole number strings by value, so {@code "007"} equals {@code "7"} and
     * {@code "-0"} equals {@code "0"}.
     * @param a -> a whole number string
     * @param b -> a whole number string
     * @return a negative number, zero or a positive number when a is less than, equal to or
     *     greater than b
     * @throws NumberFormatException when a or b is not a whole number string
     */
    public static int compare(@NonNull final String a, @NonNull final String b) {
        final Whole x = Whole.read(a);
        final Whole y = Whole.read(b);
        if (x.negative != y.negative) {
            return x.negative ? -1 : 1;
        }
        final int sizes = compareSizes(x.pieces, y.pieces);
        return x.negative ? -sizes : sizes;
    }

    /**
     * Whether a string is a whole number string: an optional sign followed by one or more ASCII
     * digits and nothing else.
     * @param a -> the string to check
     * @return true when the string can be used with the other methods
     */
    public static boolean isWholeNumber(@NonNull final String a) {
        final int start = a.startsWith("+") || a.startsWith("-") ? 1 : 0;
        if (start == a.length()) {
            return false;
        }
        for (int i = start; i < a.length(); i++) {
            final char c = a.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * A signed whole number: a sign and the size as pieces of nine digits, lowest piece first,
     * with no zero pieces at the top. Zero has no pieces and is never negative.
     */
    private static final class Whole {

        private final boolean negative;
        private final int[] pieces;

        private Whole(final boolean negative, final int[] pieces) {
            this.negative = negative;
            this.pieces = pieces;
        }

        /**
         * @param pieces -> the size, which may have zero pieces at the top
         */
        static Whole of(final boolean negative, final int[] pieces) {
            final int[] trimmed = trim(pieces);
            return new Whole(negative && trimmed.length > 0, trimmed);
        }

        static Whole read(final String text) {
            if (!isWholeNumber(text)) {
                throw new NumberFormatException("Not a whole number: \"" + text + "\"");
            }
            final boolean negative = text.charAt(0) == '-';
            int start = negative || text.charAt(0) == '+' ? 1 : 0;
            while (start < text.length() - 1 && text.charAt(start) == '0') {
                start++;
            }
            // Cut the digits into pieces of nine from the right; the leftmost piece may be shorter.
            final int count = (text.length() - start + DIGITS_PER_PIECE - 1) / DIGITS_PER_PIECE;
            final int[] pieces = new int[count];
            int end = text.length();
            for (int i = 0; i < count; i++) {
                final int from = Math.max(start, end - DIGITS_PER_PIECE);
                int piece = 0;
                for (int j = from; j < end; j++) {
                    piece = piece * 10 + (text.charAt(j) - '0');
                }
                pieces[i] = piece;
                end = from;
            }
            return of(negative, pieces);
        }

        Whole negate() {
            return of(!negative, pieces);
        }

        String toText() {
            if (pieces.length == 0) {
                return "0";
            }
            final StringBuilder text = new StringBuilder(pieces.length * DIGITS_PER_PIECE + 1);
            if (negative) {
                text.append('-');
            }
            text.append(pieces[pieces.length - 1]);
            // Every piece below the top one is written with all nine digits, zeros included.
            final char[] digits = new char[DIGITS_PER_PIECE];
            for (int i = pieces.length - 2; i >= 0; i--) {
                int piece = pieces[i];
                for (int j = DIGITS_PER_PIECE - 1; j >= 0; j--) {
                    digits[j] = (char) ('0' + piece % 10);
                    piece /= 10;
                }
                text.append(digits);
            }
            return text.toString();
        }
    }

    private static Whole add(final Whole a, final Whole b) {
        if (a.negative == b.negative) {
            return Whole.of(a.negative, addSizes(a.pieces, b.pieces));
        }
        // Opposite signs: subtract the smaller size from the larger; the larger gives the sign.
        if (compareSizes(a.pieces, b.pieces) >= 0) {
            return Whole.of(a.negative, subtractSizes(a.pieces, b.pieces));
        }
        return Whole.of(b.negative, subtractSizes(b.pieces, a.pieces));
    }

    private static Whole remainder(final Whole a, final Whole b) {
        return Whole.of(a.negative, divideAndRemainder(a.pieces, b.pieces)[1]);
    }

    /**
     * Compares two sizes: the one with more pieces is larger, otherwise the first piece from the
     * top where they differ decides.
     */
    private static int compareSizes(final int[] a, final int[] b) {
        if (a.length != b.length) {
            return Integer.compare(a.length, b.length);
        }
        for (int i = a.length - 1; i >= 0; i--) {
            if (a[i] != b[i]) {
                return Integer.compare(a[i], b[i]);
            }
        }
        return 0;
    }

    /**
     * Column addition with carries. The result may have a zero piece at the top.
     */
    private static int[] addSizes(final int[] a, final int[] b) {
        final int[] longer = a.length >= b.length ? a : b;
        final int[] shorter = longer == a ? b : a;
        final int[] sum = new int[longer.length + 1];
        int carry = 0;
        for (int i = 0; i < longer.length; i++) {
            final int piece = longer[i] + carry + (i < shorter.length ? shorter[i] : 0);
            carry = piece >= BASE ? 1 : 0;
            sum[i] = piece - carry * BASE;
        }
        sum[longer.length] = carry;
        return sum;
    }

    /**
     * Column subtraction with borrows, for a at least b. The result may have zero pieces at the
     * top.
     */
    private static int[] subtractSizes(final int[] a, final int[] b) {
        final int[] difference = new int[a.length];
        int borrow = 0;
        for (int i = 0; i < a.length; i++) {
            final int piece = a[i] - borrow - (i < b.length ? b[i] : 0);
            borrow = piece < 0 ? 1 : 0;
            difference[i] = piece + borrow * BASE;
        }
        return difference;
    }

    /**
     * The product of two sizes, without zero pieces at the top.
     */
    private static int[] multiply(final int[] a, final int[] b) {
        if (a.length == 0 || b.length == 0) {
            return ZERO;
        }
        if (Math.min(a.length, b.length) < KARATSUBA_PIECES) {
            return trim(schoolbookMultiply(a, b));
        }
        return trim(karatsubaMultiply(a, b));
    }

    /**
     * Long multiplication: every piece of a times every piece of b, added into the column of the
     * product they belong to. A piece product is below 10¹⁸, so it and the running column fit in a
     * long.
     */
    private static int[] schoolbookMultiply(final int[] a, final int[] b) {
        final int[] product = new int[a.length + b.length];
        for (int i = 0; i < a.length; i++) {
            long carry = 0;
            final long piece = a[i];
            for (int j = 0; j < b.length; j++) {
                final long column = product[i + j] + piece * b[j] + carry;
                carry = column / BASE;
                product[i + j] = (int) (column - carry * BASE);
            }
            product[i + b.length] = (int) carry;
        }
        return product;
    }

    /**
     * Karatsuba multiplication. With h pieces in the lower half, a = a1 · B^h + a0 and
     * b = b1 · B^h + b0 (B = 10⁹), so
     * a · b = z2 · B^2h + z1 · B^h + z0 with z0 = a0 · b0, z2 = a1 · b1 and
     * z1 = (a0 + a1)(b0 + b1) − z0 − z2: three half-size products instead of four.
     */
    private static int[] karatsubaMultiply(final int[] a, final int[] b) {
        final int half = Math.max(a.length, b.length) / 2;
        final int[] a0 = trim(Arrays.copyOf(a, Math.min(half, a.length)));
        final int[] a1 = a.length > half ? Arrays.copyOfRange(a, half, a.length) : ZERO;
        final int[] b0 = trim(Arrays.copyOf(b, Math.min(half, b.length)));
        final int[] b1 = b.length > half ? Arrays.copyOfRange(b, half, b.length) : ZERO;
        final int[] z0 = multiply(a0, b0);
        final int[] z2 = multiply(a1, b1);
        final int[] z1 = subtractSizes(subtractSizes(
                multiply(trim(addSizes(a0, a1)), trim(addSizes(b0, b1))), z0), z2);
        final int[] product = new int[a.length + b.length + 1];
        addInto(product, z0, 0);
        addInto(product, trim(z1), half);
        addInto(product, z2, 2 * half);
        return product;
    }

    /**
     * Adds x · B^shift into target, carrying upward. target must be large enough for the sum.
     */
    private static void addInto(final int[] target, final int[] x, final int shift) {
        int carry = 0;
        int i = 0;
        while (i < x.length || carry != 0) {
            final int piece = target[shift + i] + carry + (i < x.length ? x[i] : 0);
            carry = piece >= BASE ? 1 : 0;
            target[shift + i] = piece - carry * BASE;
            i++;
        }
    }

    /**
     * Long division of sizes, rounding toward zero.
     * @return the quotient and the remainder, without zero pieces at the top
     * @throws ArithmeticException when the divisor is zero
     */
    private static int[][] divideAndRemainder(final int[] dividend, final int[] divisor) {
        if (divisor.length == 0) {
            throw new ArithmeticException("Division by zero");
        }
        if (compareSizes(dividend, divisor) < 0) {
            return new int[][]{ZERO, dividend};
        }
        if (divisor.length == 1) {
            return divideByPiece(dividend, divisor[0]);
        }
        return longDivide(dividend, divisor);
    }

    /**
     * Short division by one piece, from the top piece down, as by hand with a one-digit divisor.
     */
    private static int[][] divideByPiece(final int[] dividend, final int divisor) {
        final int[] quotient = new int[dividend.length];
        long remainder = 0;
        for (int i = dividend.length - 1; i >= 0; i--) {
            final long current = remainder * BASE + dividend[i];
            quotient[i] = (int) (current / divisor);
            remainder = current % divisor;
        }
        return new int[][]{trim(quotient), trim(new int[]{(int) remainder})};
    }

    /**
     * Long division by a divisor of two or more pieces (Knuth's Algorithm D). Both numbers are
     * first multiplied by a factor that makes the divisor's top piece at least B / 2; then each
     * quotient piece guessed from the top pieces alone is at most two too large. Each step
     * guesses a quotient piece, subtracts guess · divisor from the running remainder, and while
     * that leaves it negative, lowers the guess by one and adds the divisor back.
     */
    private static int[][] longDivide(final int[] dividend, final int[] divisor) {
        final int n = divisor.length;
        final int factor = BASE / (divisor[n - 1] + 1);
        final int[] v = multiplyByPiece(divisor, factor, n);
        final int[] u = multiplyByPiece(dividend, factor, dividend.length + 1);
        final int[] quotient = new int[dividend.length - n + 1];
        final long top = v[n - 1];
        for (int j = dividend.length - n; j >= 0; j--) {
            long guess = Math.min((u[j + n] * (long) BASE + u[j + n - 1]) / top, BASE - 1L);
            long carry = 0;
            int borrow = 0;
            for (int i = 0; i < n; i++) {
                final long product = guess * v[i] + carry;
                carry = product / BASE;
                final int piece = u[i + j] - (int) (product - carry * BASE) - borrow;
                borrow = piece < 0 ? 1 : 0;
                u[i + j] = piece + borrow * BASE;
            }
            long head = u[j + n] - carry - borrow;
            while (head < 0) {
                guess--;
                int back = 0;
                for (int i = 0; i < n; i++) {
                    final int piece = u[i + j] + v[i] + back;
                    back = piece >= BASE ? 1 : 0;
                    u[i + j] = piece - back * BASE;
                }
                head += back;
            }
            u[j + n] = (int) head;
            quotient[j] = (int) guess;
        }
        // The remainder is what is left in the lowest n pieces, divided back by the factor.
        final int[] remainder = divideByPiece(Arrays.copyOf(u, n), factor)[0];
        return new int[][]{trim(quotient), remainder};
    }

    /**
     * a times a single piece, in an array of the given length.
     */
    private static int[] multiplyByPiece(final int[] a, final int piece, final int length) {
        final int[] product = new int[length];
        long carry = 0;
        for (int i = 0; i < a.length; i++) {
            final long column = (long) a[i] * piece + carry;
            carry = column / BASE;
            product[i] = (int) (column - carry * BASE);
        }
        if (length > a.length) {
            product[a.length] = (int) carry;
        }
        return product;
    }

    /**
     * Drops zero pieces from the top.
     */
    private static int[] trim(final int[] pieces) {
        int length = pieces.length;
        while (length > 0 && pieces[length - 1] == 0) {
            length--;
        }
        return length == pieces.length ? pieces : Arrays.copyOf(pieces, length);
    }
}
