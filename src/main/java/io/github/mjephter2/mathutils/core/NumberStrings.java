package io.github.mjephter2.mathutils.core;


import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Arithmetic on numbers written as strings of decimal digits, of any length:
 * {@code NumberStrings.add("12", "7")} is {@code "19"} and {@code NumberStrings.add("0.1", "0.2")}
 * is {@code "0.3"}, exactly.
 *
 * <p>A whole number string is an optional sign ({@code +} or {@code -}) followed by one or more
 * ASCII digits. A decimal string may also have a decimal point with one or more digits on each
 * side, such as {@code "-12.50"}. Nothing else is allowed: no spaces, exponent or digit
 * separators. Leading zeros are allowed. Results are in canonical form: no leading zeros, no
 * zeros at the end of the fraction, no point when the value is whole, no plus sign, and
 * {@code "0"} for zero (never {@code "-0"}).
 *
 * <p>{@link #add}, {@link #subtract}, {@link #multiply}, {@link #pow}, {@link #abs},
 * {@link #negate} and {@link #compare} take decimals and are exact.
 * {@link #divide(String, String, int)} divides decimals to a chosen number of digits after the
 * point. {@link #divide(String, String)}, {@link #remainder} and {@link #mod} take whole numbers
 * only.
 *
 * <p>The arithmetic is done the way it is on paper, with carries, borrows and long division, but
 * nine digits at a time instead of one: a number is cut into pieces of nine digits from the right
 * ("1234567890123" becomes 1234 and 567890123), each held in an int, and every piece acts as one
 * digit in base 10⁹. Large products use Karatsuba multiplication, which needs three half-size
 * products instead of four, so multiplying two numbers of n digits takes about n^1.6 steps
 * instead of n². A decimal is held as a whole number and the count of digits after its point:
 * 12.50 is 1250 with two digits after the point.
 */
public final class NumberStrings {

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

    private static final int[] ONE = {1};

    /**
     * Trial division by the primes below this settles small numbers before the slower tests.
     */
    private static final int SMALL_PRIME_LIMIT = 1000;

    private static final int[] SMALL_PRIMES = NumberTheory.primesUpTo(SMALL_PRIME_LIMIT - 1).stream()
            .mapToInt(Long::intValue).toArray();

    /**
     * Below this number (3,317,044,064,679,887,385,961,981, as pieces lowest first) a Miller–Rabin
     * test with the bases 2 to 41 is exact.
     */
    private static final int[] MILLER_RABIN_LIMIT = {385_961_981, 64_679_887, 3_317_044};

    private static final int[] MILLER_RABIN_BASES = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41};

    /**
     * The sum a + b, exactly.
     * @param a -> a decimal string
     * @param b -> a decimal string
     * @return a + b
     * @throws NumberFormatException when a or b is not a decimal string
     */
    public static String add(final String a, final String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        return Decimal.add(Decimal.read(a), Decimal.read(b)).toText();
    }

    /**
     * The difference a − b, exactly.
     * @param a -> a decimal string
     * @param b -> a decimal string
     * @return a − b
     * @throws NumberFormatException when a or b is not a decimal string
     */
    public static String subtract(final String a, final String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        return Decimal.add(Decimal.read(a), Decimal.read(b).negate()).toText();
    }

    /**
     * The product a · b, exactly.
     * @param a -> a decimal string
     * @param b -> a decimal string
     * @return a · b
     * @throws NumberFormatException when a or b is not a decimal string
     */
    public static String multiply(final String a, final String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        final Decimal x = Decimal.read(a);
        final Decimal y = Decimal.read(b);
        final Whole product = Whole.of(x.value.negative != y.value.negative,
                multiply(x.value.pieces, y.value.pieces));
        return new Decimal(product, Math.addExact(x.scale, y.scale)).toText();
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
    public static String divide(final String a, final String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        final Whole x = Whole.read(a);
        final Whole y = Whole.read(b);
        return Whole.of(x.negative != y.negative, divideAndRemainder(x.pieces, y.pieces)[0]).toText();
    }

    /**
     * The quotient a / b, rounded to the given number of digits after the decimal point, with
     * halves rounded away from zero: {@code divide("1", "3", 4)} is {@code "0.3333"},
     * {@code divide("2", "3", 2)} is {@code "0.67"} and {@code divide("1", "8", 2)} is
     * {@code "0.13"}. Zeros at the end are dropped, so {@code divide("1", "2", 5)} is {@code "0.5"}.
     * @param a -> the dividend, a decimal string
     * @param b -> the divisor, a decimal string other than zero
     * @param decimalPlaces -> how many digits after the point to keep, at least 0
     * @return a / b rounded to decimalPlaces digits after the point
     * @throws NumberFormatException when a or b is not a decimal string
     * @throws ArithmeticException when b is zero or decimalPlaces is negative
     */
    public static String divide(final String a, final String b, final int decimalPlaces) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        final Decimal x = Decimal.read(a);
        final Decimal y = Decimal.read(b);
        if (decimalPlaces < 0) {
            throw new ArithmeticException("The number of decimal places must not be negative, but was "
                    + decimalPlaces);
        }
        // a = A / 10^s and b = B / 10^t, so a / b · 10^p = A · 10^(t + p) / (B · 10^s).
        final int[] numerator = timesPowerOfTen(x.value.pieces, Math.addExact(y.scale, decimalPlaces));
        final int[] denominator = timesPowerOfTen(y.value.pieces, x.scale);
        final int[][] division = divideAndRemainder(numerator, denominator);
        int[] quotient = division[0];
        // Round half away from zero: add one when twice the remainder is at least the divisor.
        if (compareSizes(trim(addSizes(division[1], division[1])), denominator) >= 0) {
            quotient = trim(addSizes(quotient, new int[]{1}));
        }
        return new Decimal(Whole.of(x.value.negative != y.value.negative, quotient), decimalPlaces).toText();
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
    public static String remainder(final String a, final String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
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
    public static String mod(final String a, final String m) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(m, "m");
        final Whole x = Whole.read(a);
        final Whole modulus = Whole.read(m);
        if (modulus.negative || modulus.pieces.length == 0) {
            throw new ArithmeticException("The modulus must be positive, but was " + m);
        }
        final Whole r = remainder(x, modulus);
        return (r.negative ? add(r, modulus) : r).toText();
    }

    /**
     * base raised to the power exponent, exactly: {@code pow("1.5", 2)} is {@code "2.25"}. Any
     * base to the power 0 is 1, including 0.
     * @param base -> a decimal string
     * @param exponent -> the power, at least 0
     * @return base^exponent
     * @throws NumberFormatException when base is not a decimal string
     * @throws ArithmeticException when exponent is negative
     */
    public static String pow(final String base, final int exponent) {
        Objects.requireNonNull(base, "base");
        final Decimal d = Decimal.read(base);
        final Whole x = d.value;
        if (exponent < 0) {
            throw new ArithmeticException("The exponent must not be negative, but was " + exponent);
        }
        final int scale = Math.multiplyExact(d.scale, exponent);
        // Square and multiply: go through the bits of the exponent from the highest, squaring
        // the result at each bit and multiplying it by the base where the bit is 1.
        int[] result = {1};
        for (int bit = Integer.SIZE - 1 - Integer.numberOfLeadingZeros(exponent); bit >= 0; bit--) {
            result = multiply(result, result);
            if ((exponent >> bit & 1) == 1) {
                result = multiply(result, x.pieces);
            }
        }
        return new Decimal(Whole.of(x.negative && (exponent & 1) == 1, result), scale).toText();
    }

    /**
     * The absolute value |a|.
     * @param a -> a decimal string
     * @return |a|
     * @throws NumberFormatException when a is not a decimal string
     */
    public static String abs(final String a) {
        Objects.requireNonNull(a, "a");
        final Decimal d = Decimal.read(a);
        return new Decimal(Whole.of(false, d.value.pieces), d.scale).toText();
    }

    /**
     * The negation −a.
     * @param a -> a decimal string
     * @return −a
     * @throws NumberFormatException when a is not a decimal string
     */
    public static String negate(final String a) {
        Objects.requireNonNull(a, "a");
        return Decimal.read(a).negate().toText();
    }

    /**
     * Compares two decimal strings by value, so {@code "007"} equals {@code "7"}, {@code "7.50"}
     * equals {@code "7.5"} and {@code "-0"} equals {@code "0"}.
     * @param a -> a decimal string
     * @param b -> a decimal string
     * @return a negative number, zero or a positive number when a is less than, equal to or
     *     greater than b
     * @throws NumberFormatException when a or b is not a decimal string
     */
    public static int compare(final String a, final String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        final Decimal p = Decimal.read(a);
        final Decimal q = Decimal.read(b);
        final int scale = Math.max(p.scale, q.scale);
        final Whole x = p.rescale(scale);
        final Whole y = q.rescale(scale);
        if (x.negative != y.negative) {
            return x.negative ? -1 : 1;
        }
        final int sizes = compareSizes(x.pieces, y.pieces);
        return x.negative ? -sizes : sizes;
    }

    /**
     * The greatest common divisor of whole numbers of any size, by Euclid's algorithm: replace
     * (a, b) by (b, a mod b) until b is 0. Signs are ignored, the gcd of 0 and n is |n|, and the
     * gcd of no numbers is 0. {@code gcd("48", "-18")} is {@code "6"}.
     * @param numbers -> whole number strings
     * @return their gcd
     * @throws NumberFormatException when a number is not a whole number string
     */
    public static String gcd(final String... numbers) {
        Objects.requireNonNull(numbers, "numbers");
        int[] result = ZERO;
        for (final String number : numbers) {
            result = gcdOfSizes(result, Whole.read(number).pieces);
        }
        return Whole.of(false, result).toText();
    }

    /**
     * The greatest common divisor of whole numbers of any size, as {@link #gcd} gives it, with the
     * steps of Euclid's algorithm. The steps are, in order:
     * <ul>
     *   <li>{@code gcd.ignoreSigns}, when a number is negative: values {@code numbers} (as given)
     *   and {@code positives} (without signs);</li>
     *   <li>for one number, {@code gcd.single}: value {@code gcd};</li>
     *   <li>for two numbers, the steps of the pair: {@code gcd.zero} (value {@code number}) when
     *   one is 0; otherwise one {@code gcd.divide} per division, larger number first, with LaTeX
     *   such as {@code 1071 = 2 \cdot 462 + 147} and values {@code a}, {@code b},
     *   {@code quotient} and {@code remainder}, then {@code gcd.last} (value {@code gcd});</li>
     *   <li>for more numbers, one {@code gcd.combine} per number after the first, with values
     *   {@code soFar}, {@code next} and {@code gcd} and the steps of that pair inside it, stopping
     *   with {@code gcd.one} (value {@code numbers}, those not used) once the gcd is 1.</li>
     * </ul>
     * Every LaTeX expression is an equation, such as {@code \gcd(1071, 462) = 21}. Values are
     * plain text.
     * @param numbers -> whole number strings, at least one
     * @return the gcd with its steps
     * @throws NumberFormatException when a number is not a whole number string
     * @throws IllegalArgumentException when no number is given
     */
    public static Solution<String> gcdWithSteps(final String... numbers) {
        Objects.requireNonNull(numbers, "numbers");
        if (numbers.length == 0) {
            throw new IllegalArgumentException("gcdWithSteps needs at least one number");
        }
        final String[] given = new String[numbers.length];
        final String[] positive = new String[numbers.length];
        boolean signs = false;
        for (int i = 0; i < numbers.length; i++) {
            final Whole whole = Whole.read(numbers[i]);
            given[i] = whole.toText();
            positive[i] = Whole.of(false, whole.pieces).toText();
            signs |= whole.negative;
        }
        final List<Step> steps = new ArrayList<>();
        if (signs) {
            steps.add(Step.of("gcd.ignoreSigns", "\\gcd(" + String.join(", ", given) + ") = \\gcd("
                    + String.join(", ", positive) + ")", values("numbers", String.join(", ", given),
                    "positives", String.join(", ", positive))));
        }
        if (positive.length == 1) {
            steps.add(Step.of("gcd.single", "\\gcd(" + positive[0] + ") = " + positive[0], values("gcd", positive[0])));
            return new Solution<>(positive[0], steps);
        }
        if (positive.length == 2) {
            final List<Step> pair = new ArrayList<>();
            final String gcd = pairSteps(positive[0], positive[1], pair);
            steps.addAll(pair);
            return new Solution<>(gcd, steps);
        }
        String soFar = positive[0];
        for (int i = 1; i < positive.length; i++) {
            if (soFar.equals("1")) {
                final List<String> rest = Arrays.asList(positive).subList(i, positive.length);
                steps.add(Step.of("gcd.one", "\\gcd(1, " + String.join(", ", rest) + ") = 1",
                        values("numbers", String.join(", ", rest))));
                break;
            }
            final List<Step> pair = new ArrayList<>();
            final String gcd = pairSteps(soFar, positive[i], pair);
            steps.add(new Step("gcd.combine", "\\gcd(" + soFar + ", " + positive[i] + ") = " + gcd,
                    values("soFar", soFar, "next", positive[i], "gcd", gcd), pair));
            soFar = gcd;
        }
        return new Solution<>(soFar, steps);
    }

    /** {@return the gcd of two numbers without signs, adding the steps of Euclid's algorithm} */
    private static String pairSteps(final String first, final String second, final List<Step> steps) {
        if (first.equals("0") || second.equals("0")) {
            final String number = first.equals("0") ? second : first;
            steps.add(Step.of("gcd.zero", "\\gcd(" + first + ", " + second + ") = " + number, values("number", number)));
            return number;
        }
        final boolean firstLarger = compare(first, second) >= 0;
        String a = firstLarger ? first : second;
        String b = firstLarger ? second : first;
        while (!b.equals("0")) {
            final String quotient = divide(a, b);
            final String remainder = remainder(a, b);
            steps.add(Step.of("gcd.divide", a + " = " + quotient + " \\cdot " + b + " + " + remainder,
                    values("a", a, "b", b, "quotient", quotient, "remainder", remainder)));
            a = b;
            b = remainder;
        }
        steps.add(Step.of("gcd.last", "\\gcd(" + first + ", " + second + ") = " + a, values("gcd", a)));
        return a;
    }

    /** {@return the names and values given in pairs, in that order} */
    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }

    /**
     * The least common multiple of whole numbers of any size: the smallest number that each of
     * them divides, built up as lcm(a, b) = a / gcd(a, b) · b. Signs are ignored, the lcm of any
     * numbers including 0 is 0, and the lcm of no numbers is 1. {@code lcm("4", "-6")} is
     * {@code "12"}.
     * @param numbers -> whole number strings
     * @return their lcm
     * @throws NumberFormatException when a number is not a whole number string
     */
    public static String lcm(final String... numbers) {
        Objects.requireNonNull(numbers, "numbers");
        int[] result = {1};
        for (final String number : numbers) {
            final int[] value = Whole.read(number).pieces;
            if (value.length == 0 || result.length == 0) {
                result = ZERO;
            } else {
                result = multiply(divideAndRemainder(result, gcdOfSizes(result, value))[0], value);
            }
        }
        return Whole.of(false, result).toText();
    }

    /**
     * Whether a whole number string is prime: larger than 1 and divisible only by 1 and itself.
     *
     * <p>Numbers are first divided by the primes below 1000, which settles every number below
     * 1,000,000 and most others. Below 3,317,044,064,679,887,385,961,981 (about 3.3 · 10²⁴) the
     * answer is then exact: a Miller–Rabin test with the 13 primes from 2 to 41 as bases has no
     * exceptions there. Above it the Baillie–PSW test is used (a Miller–Rabin test to base 2 and a
     * strong Lucas test). No composite number passing Baillie–PSW is known, and none exists below
     * 2⁶⁴; it is the test most number libraries use.
     * @param n -> a whole number string
     * @return true when n is prime (above about 3.3 · 10²⁴: when n passes Baillie–PSW)
     * @throws NumberFormatException when n is not a whole number string
     */
    public static boolean isPrime(final String n) {
        Objects.requireNonNull(n, "n");
        final Whole number = Whole.read(n);
        if (number.negative) {
            return false;
        }
        final int[] m = number.pieces;
        if (m.length == 0 || m.length == 1 && m[0] == 1) {
            return false;
        }
        for (final int prime : SMALL_PRIMES) {
            if (m.length == 1 && m[0] == prime) {
                return true;
            }
            if (modSmall(m, prime) == 0) {
                return false;
            }
        }
        // No prime below 1000 divides it, so below 1000² it is prime.
        if (m.length == 1 && m[0] < SMALL_PRIME_LIMIT * SMALL_PRIME_LIMIT) {
            return true;
        }
        if (compareSizes(m, MILLER_RABIN_LIMIT) < 0) {
            for (final int base : MILLER_RABIN_BASES) {
                if (!strongProbablePrime(m, new int[]{base})) {
                    return false;
                }
            }
            return true;
        }
        return !isSquare(m) && strongProbablePrime(m, new int[]{2}) && strongLucasProbablePrime(m);
    }

    /**
     * The canonical form of a decimal string: {@code normalize("+007.50")} is {@code "7.5"} and
     * {@code normalize("-0")} is {@code "0"}. Strings with the same value have the same canonical
     * form, so normalizing them first makes a set of number strings hold each value once.
     * @param a -> a decimal string
     * @return the same value with no sign for positives, no leading zeros, no zeros at the end of
     *     the fraction and no point when the value is whole
     * @throws NumberFormatException when a is not a decimal string
     */
    public static String normalize(final String a) {
        Objects.requireNonNull(a, "a");
        return Decimal.read(a).toText();
    }

    /**
     * {@return the Miller–Rabin test to one base a: with m − 1 = d · 2^s and d odd, a prime m has
     * a^d ≡ 1 or a^(d · 2^r) ≡ −1 (mod m) for some r below s}
     */
    private static boolean strongProbablePrime(final int[] m, final int[] base) {
        final int[] minusOne = trim(subtractSizes(m, new int[]{1}));
        int[] d = minusOne;
        int s = 0;
        while (isEven(d)) {
            d = divideByPiece(d, 2)[0];
            s++;
        }
        int[] x = modPow(base, d, m);
        if (compareSizes(x, ONE) == 0 || compareSizes(x, minusOne) == 0) {
            return true;
        }
        for (int r = 1; r < s; r++) {
            x = multiplyMod(x, x, m);
            if (compareSizes(x, minusOne) == 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * {@return the strong Lucas test with Selfridge's parameters: D is the first of 5, −7, 9, −11, … whose
     * Jacobi symbol (D / m) is −1, P = 1 and Q = (1 − D) / 4} With m + 1 = d · 2^s and d odd, a
     * prime m has U_d ≡ 0 or V_(d · 2^r) ≡ 0 (mod m) for some r below s, where U and V are the
     * Lucas sequences U_0 = 0, U_1 = 1, V_0 = 2, V_1 = P and X_(k+2) = P · X_(k+1) − Q · X_k.
     * m must be odd, not a square, and have no prime factor below 1000.
     */
    private static boolean strongLucasProbablePrime(final int[] m) {
        int d = 5;
        while (jacobi(d, m) != -1) {
            d = d > 0 ? -(d + 2) : -d + 2;
        }
        final int[] dModM = residue(d, m);
        final int[] q = residue((1 - d) / 4, m);
        int[] exponent = trim(addSizes(m, new int[]{1}));
        int s = 0;
        while (isEven(exponent)) {
            exponent = divideByPiece(exponent, 2)[0];
            s++;
        }
        // Go through the bits of the exponent from the top, doubling the index at each bit
        // (U_2k = U_k · V_k, V_2k = V_k² − 2 Q^k) and adding one where the bit is 1
        // (U_(k+1) = (U_k + V_k) / 2, V_(k+1) = (D · U_k + V_k) / 2, with P = 1).
        final boolean[] bits = bits(exponent);
        int[] u = {1};
        int[] v = {1};
        int[] qk = q;
        for (int i = bits.length - 2; i >= 0; i--) {
            u = multiplyMod(u, v, m);
            v = subtractMod(multiplyMod(v, v, m), addMod(qk, qk, m), m);
            qk = multiplyMod(qk, qk, m);
            if (bits[i]) {
                final int[] nextU = half(addMod(u, v, m), m);
                v = half(addMod(multiplyMod(dModM, u, m), v, m), m);
                u = nextU;
                qk = multiplyMod(qk, q, m);
            }
        }
        if (u.length == 0 || v.length == 0) {
            return true;
        }
        for (int r = 1; r < s; r++) {
            v = subtractMod(multiplyMod(v, v, m), addMod(qk, qk, m), m);
            if (v.length == 0) {
                return true;
            }
            qk = multiplyMod(qk, qk, m);
        }
        return false;
    }

    /**
     * {@return the Jacobi symbol (a / m) for a small odd a and an odd m with no prime factor below 1000,
     * by quadratic reciprocity: (−1 / m) = (−1)^((m − 1) / 2), and for odd a > 0,
     * (a / m) = (m mod a / a) · (−1)^((a − 1)/2 · (m − 1)/2)}
     */
    private static int jacobi(final int a, final int[] m) {
        final boolean mIsThreeModFour = m[0] % 4 == 3;
        int sign = a < 0 && mIsThreeModFour ? -1 : 1;
        final int size = Math.abs(a);
        if (size % 4 == 3 && mIsThreeModFour) {
            sign = -sign;
        }
        return sign * smallJacobi(modSmall(m, size), size);
    }

    /**
     * {@return the Jacobi symbol (a / n) for 0 ≤ a and odd n > 0, both small, with no common factor
     * (m has no prime factor below 1000), so the symbol is 1 or −1}
     */
    private static int smallJacobi(final int a, final int n) {
        int x = a % n;
        int y = n;
        int result = 1;
        while (x != 0) {
            while (x % 2 == 0) {
                x /= 2;
                if (y % 8 == 3 || y % 8 == 5) {
                    result = -result;
                }
            }
            final int swap = x;
            x = y;
            y = swap;
            if (x % 4 == 3 && y % 4 == 3) {
                result = -result;
            }
            x %= y;
        }
        return result;
    }

    /**
     * {@return whether m is a perfect square, by Newton's method for the integer square root: from any
     * guess at least √m, x ← (x + m / x) / 2 decreases to ⌊√m⌋}
     */
    private static boolean isSquare(final int[] m) {
        int[] x = new int[m.length / 2 + 1];
        x[x.length - 1] = 1;
        while (true) {
            final int[] next = divideByPiece(trim(addSizes(x, divideAndRemainder(m, x)[0])), 2)[0];
            if (compareSizes(next, x) >= 0) {
                return compareSizes(multiply(x, x), m) == 0;
            }
            x = next;
        }
    }

    /**
     * base^exponent mod m, by square and multiply.
     */
    private static int[] modPow(final int[] base, final int[] exponent, final int[] m) {
        final boolean[] bits = bits(exponent);
        int[] result = {1};
        for (int i = bits.length - 1; i >= 0; i--) {
            result = multiplyMod(result, result, m);
            if (bits[i]) {
                result = multiplyMod(result, base, m);
            }
        }
        return result;
    }

    /**
     * {@return the binary digits of a, lowest first, found by dividing by 2³⁰ repeatedly}
     */
    private static boolean[] bits(final int[] a) {
        final int chunk = 1 << 30;
        final List<Integer> chunks = new ArrayList<>();
        int[] rest = a;
        while (rest.length > 0) {
            chunks.add(modSmall(rest, chunk));
            rest = divideByPiece(rest, chunk)[0];
        }
        final int top = chunks.get(chunks.size() - 1);
        final boolean[] bits = new boolean[(chunks.size() - 1) * 30 + Integer.SIZE - Integer.numberOfLeadingZeros(top)];
        for (int i = 0; i < bits.length; i++) {
            bits[i] = (chunks.get(i / 30) >> (i % 30) & 1) == 1;
        }
        return bits;
    }

    private static int[] multiplyMod(final int[] a, final int[] b, final int[] m) {
        return divideAndRemainder(multiply(a, b), m)[1];
    }

    private static int[] addMod(final int[] a, final int[] b, final int[] m) {
        final int[] sum = trim(addSizes(a, b));
        return compareSizes(sum, m) >= 0 ? trim(subtractSizes(sum, m)) : sum;
    }

    private static int[] subtractMod(final int[] a, final int[] b, final int[] m) {
        if (compareSizes(a, b) >= 0) {
            return trim(subtractSizes(a, b));
        }
        return trim(subtractSizes(trim(addSizes(a, m)), b));
    }

    /**
     * x / 2 mod an odd m: x itself when it is even, otherwise x + m, which is.
     */
    private static int[] half(final int[] x, final int[] m) {
        return divideByPiece(isEven(x) ? x : trim(addSizes(x, m)), 2)[0];
    }

    /**
     * {@return a small number as a residue mod m, from 0 to m − 1, for |value| below m}
     */
    private static int[] residue(final int value, final int[] m) {
        final int[] size = trim(new int[]{Math.abs(value)});
        return value < 0 ? trim(subtractSizes(m, size)) : size;
    }

    private static boolean isEven(final int[] a) {
        return modSmall(a, 2) == 0;
    }

    /**
     * a mod k for a small positive k, reading the pieces from the top: r ← (r · B + piece) mod k.
     */
    private static int modSmall(final int[] a, final int k) {
        long remainder = 0;
        for (int i = a.length - 1; i >= 0; i--) {
            remainder = (remainder * BASE + a[i]) % k;
        }
        return (int) remainder;
    }

    private static int[] gcdOfSizes(final int[] a, final int[] b) {
        int[] x = a;
        int[] y = b;
        while (y.length > 0) {
            final int[] remainder = divideAndRemainder(x, y)[1];
            x = y;
            y = remainder;
        }
        return x;
    }

    /**
     * Whether a string is a whole number string: an optional sign followed by one or more ASCII
     * digits and nothing else.
     * @param a -> the string to check
     * @return true when the string can be used with every method
     */
    public static boolean isWholeNumber(final String a) {
        Objects.requireNonNull(a, "a");
        return isDigits(a, signLength(a), a.length());
    }

    /**
     * Whether a string is a decimal string: a whole number string, or one followed by a decimal
     * point and one or more ASCII digits, such as {@code "-12.50"}.
     * @param a -> the string to check
     * @return true when the string can be used with the methods that take decimals
     */
    public static boolean isDecimal(final String a) {
        Objects.requireNonNull(a, "a");
        final int point = a.indexOf('.');
        if (point < 0) {
            return isWholeNumber(a);
        }
        return isDigits(a, signLength(a), point) && isDigits(a, point + 1, a.length());
    }

    private static int signLength(final String a) {
        return a.startsWith("+") || a.startsWith("-") ? 1 : 0;
    }

    /**
     * {@return whether [from, to) holds one or more ASCII digits and nothing else}
     */
    private static boolean isDigits(final String a, final int from, final int to) {
        if (from >= to) {
            return false;
        }
        for (int i = from; i < to; i++) {
            final char c = a.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * A decimal: a whole number and how many of its last digits come after the point.
     */
    private static final class Decimal {

        private final Whole value;
        private final int scale;

        private Decimal(final Whole value, final int scale) {
            this.value = value;
            this.scale = scale;
        }

        static Decimal read(final String text) {
            if (!isDecimal(text)) {
                throw new NumberFormatException("Not a decimal number: \"" + text + "\"");
            }
            final int point = text.indexOf('.');
            if (point < 0) {
                return new Decimal(Whole.read(text), 0);
            }
            return new Decimal(Whole.read(text.substring(0, point) + text.substring(point + 1)),
                    text.length() - point - 1);
        }

        static Decimal add(final Decimal a, final Decimal b) {
            final int scale = Math.max(a.scale, b.scale);
            return new Decimal(NumberStrings.add(a.rescale(scale), b.rescale(scale)), scale);
        }

        Decimal negate() {
            return new Decimal(value.negate(), scale);
        }

        /**
         * {@return the value as a whole number of units of 10^−newScale, for newScale at least scale}
         */
        Whole rescale(final int newScale) {
            return Whole.of(value.negative, timesPowerOfTen(value.pieces, newScale - scale));
        }

        String toText() {
            final String whole = value.toText();
            if (scale == 0 || value.pieces.length == 0) {
                return whole;
            }
            final String sign = value.negative ? "-" : "";
            final String digits = whole.substring(sign.length());
            // Zeros at the end of the fraction are dropped; if the whole fraction goes, so does the point.
            int end = digits.length();
            int fractionDigits = scale;
            while (fractionDigits > 0 && digits.charAt(end - 1) == '0') {
                end--;
                fractionDigits--;
            }
            final String kept = digits.substring(0, end);
            if (fractionDigits == 0) {
                return sign + kept;
            }
            if (kept.length() > fractionDigits) {
                final int point = kept.length() - fractionDigits;
                return sign + kept.substring(0, point) + "." + kept.substring(point);
            }
            return sign + "0." + "0".repeat(fractionDigits - kept.length()) + kept;
        }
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
     * {@return the product of two sizes, without zero pieces at the top}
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
     * a · 10^k, for k at least 0: a shift by k / 9 whole pieces, which only moves them up, and a
     * multiplication by 10^(k mod 9), which is a single piece.
     */
    private static int[] timesPowerOfTen(final int[] a, final int k) {
        if (k == 0 || a.length == 0) {
            return a;
        }
        final int shift = k / DIGITS_PER_PIECE;
        int factor = 1;
        for (int i = 0; i < k % DIGITS_PER_PIECE; i++) {
            factor *= 10;
        }
        final int[] scaled = multiplyByPiece(a, factor, a.length + 1);
        final int[] shifted = new int[scaled.length + shift];
        System.arraycopy(scaled, 0, shifted, shift, scaled.length);
        return trim(shifted);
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

    private NumberStrings() {
    }
}
