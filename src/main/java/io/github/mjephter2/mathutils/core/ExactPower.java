package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.internal.BigExponential;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.Objects;
import java.util.Optional;

/**
 * A number (a + b·B^k) / d with whole numbers a, b and d, written exactly with a power that has
 * no simpler exact form, such as e², e^(1/3), 2^(1/3), (e³ - 1)/2 or π/2. B is e, π or a positive
 * fraction other than 1, and k is a fraction. These are the answers of logarithm equations such as
 * ln(x) = 2 (x = e²) or ln(2x + 1) = 3 (x = (e³ - 1)/2), and values such as arctan(1) = π/4.
 *
 * <p>Use {@link #exp(ExactNumber)} and {@link #power(ExactNumber, ExactNumber)}: they give an
 * {@link ExactNumber} whenever the power has one, as 4^(1/2) = 2 or 8^(1/2) = 2√2 do. The number
 * is kept in lowest terms (d positive, no common factor of a, b and d), so two equal numbers built
 * the same way are {@linkplain #equals(Object) equal}.
 */
public final class ExactPower implements ExactValue {

    /** The largest whole exponent worked out in full; a larger one stays a power. */
    private static final int LARGEST_WHOLE_EXPONENT = 64;

    /** The most bits a whole number can have and surely fit in a double. */
    private static final int LONGEST_DOUBLE_BITS = 1_000;

    /** The largest exponent of e, up to sign, whose power is worked out with more digits than a double has. */
    private static final double LARGEST_LONG_EXPONENT = 1_000_000;

    /** A power of ten that is less than the smallest double above 0. */
    private static final int BELOW_DOUBLES = -330;

    /** The base B; null for e or π. */
    private final ExactNumber base;
    /** Whether the base is π (the base field is then null). */
    private final boolean pi;
    /** The exponent k, a fraction other than 0. */
    private final ExactNumber exponent;
    /** The whole number a in (a + b·B^k) / d. */
    private final BigInteger constant;
    /** The coefficient b of the power in (a + b·B^k) / d; never 0. */
    private final BigInteger coefficient;
    /** The denominator d of (a + b·B^k) / d; always positive. */
    private final BigInteger denominator;
    /** A whole number m with no square factor whose root multiplies the power, (a + b·√m·B^k) / d; 1 for none. */
    private final BigInteger radicand;

    private ExactPower(final ExactNumber base, final ExactNumber exponent, final BigInteger constant,
                       final BigInteger coefficient, final BigInteger denominator) {
        this(base, false, exponent, constant, coefficient, denominator);
    }

    private ExactPower(final ExactNumber base, final boolean pi, final ExactNumber exponent, final BigInteger constant,
                       final BigInteger coefficient, final BigInteger denominator) {
        this(base, pi, exponent, constant, coefficient, denominator, BigInteger.ONE);
    }

    private ExactPower(final ExactNumber base, final boolean pi, final ExactNumber exponent, final BigInteger constant,
                       final BigInteger coefficient, final BigInteger denominator, final BigInteger radicand) {
        this.radicand = radicand;
        this.base = base;
        this.pi = pi;
        this.constant = constant;
        // whole factors of a whole base B move from the coefficient into a negative exponent, and
        // from the denominator out of an exponent above 1: 10·2^(-12/5) is 5·2^(-7/5),
        // 2·2^(-1/3) is 2^(2/3) and 2^(7/3)/4 is 2^(1/3)
        ExactNumber k = exponent;
        BigInteger b = coefficient;
        BigInteger d = denominator;
        if (constant.signum() == 0 && base != null && base.isInteger()) {
            final BigInteger whole = base.wholePart();
            while (b.mod(whole).signum() == 0 && k.signum() < 0 && k.add(ExactNumber.ONE).signum() != 0) {
                b = b.divide(whole);
                k = k.add(ExactNumber.ONE);
            }
            while (d.mod(whole).signum() == 0 && k.doubleValue() > 1) {
                d = d.divide(whole);
                k = k.subtract(ExactNumber.ONE);
            }
        }
        this.exponent = k;
        this.coefficient = b;
        this.denominator = d;
    }

    /**
     * {@return the n-th root of this number when it is a power times a fraction with no number
     * added, c·B^k, and the root of c is a fraction (any c for n = 1, a square for n = 2, else only
     * c = 1): √(e^(-2)) is e^(-1), √(4e^3) is 2e^(3/2) and the cube root of 2^(1/2) is 2^(1/6);
     * nothing for a number such as e² + 1, 2e or -e}
     * @param n the root index, 1 or more
     */
    public Optional<ExactValue> root(final int n) {
        if (n < 1 || this.constant.signum() != 0 || this.coefficient.signum() < 0 || hasRoot()) {
            return Optional.empty();
        }
        final ExactNumber scale = ExactNumber.of(new java.math.BigDecimal(this.coefficient))
                .divide(ExactNumber.of(new java.math.BigDecimal(this.denominator)));
        final Optional<ExactNumber> scaleRoot = n == 1 || scale.equals(ExactNumber.ONE) ? Optional.of(scale)
                : n == 2 ? scale.sqrt().filter(ExactNumber::isRational) : Optional.empty();
        if (scaleRoot.isEmpty()) {
            return Optional.empty();
        }
        final ExactNumber k = this.exponent.divide(ExactNumber.of(n));
        final ExactValue power = this.base != null ? power(this.base, k) : this.pi ? piPower(k) : exp(k);
        // the root of a power is a power again: had it been a number, this power would be one too
        return Optional.of(((ExactPower) power).multiply(scaleRoot.get()));
    }

    /**
     * {@return k when this value is exactly e^k, so that ln of it is k: e^(-1) gives -1, while
     * 2e^3, e^3 + 1 and 2^(1/2) give nothing}
     */
    public Optional<ExactNumber> naturalLogarithm() {
        return this.base == null && !this.pi ? plainExponent() : Optional.empty();
    }

    /**
     * {@return k when this value is exactly b^k for the given fraction base b, so that log_b of it is
     * k: 2^(1/3) with base 2 gives 1/3, while 2^(1/3) with base 3 and e^2 give nothing}
     * @param base the base b of the logarithm
     */
    public Optional<ExactNumber> logarithm(final ExactNumber base) {
        return base != null && base.equals(this.base) ? plainExponent() : Optional.empty();
    }

    /**
     * {@return 1 divided by this value, when it is a multiple of the power alone: 1/(2e^3) is
     * e^(-3)/2, while e^3 + 1 gives nothing}
     */
    public Optional<ExactValue> reciprocal() {
        if (this.constant.signum() != 0) {
            return Optional.empty();
        }
        final ExactNumber negated = this.exponent.negate();
        final ExactValue power = this.pi ? piPower(negated) : this.base == null ? exp(negated) : power(this.base, negated);
        // d/(b·√m·B^k) = (d/(b·m))·√m·B^(-k)
        final ExactNumber factor = ExactNumber.of(new BigDecimal(this.denominator))
                .divide(ExactNumber.of(new BigDecimal(this.coefficient.multiply(this.radicand))));
        // B^(-k) is never a fraction, since B^k is not one
        return Optional.of(((ExactPower) ((ExactPower) power).multiply(factor)).withRoot(this.radicand));
    }

    /**
     * {@return r when this value is exactly r·π for a fraction r, such as 3/2 for 3π/2; nothing for
     * any other value, such as π + 1, π² or e}
     */
    public Optional<ExactNumber> piMultiple() {
        return this.pi && this.constant.signum() == 0 && this.exponent.equals(ExactNumber.ONE) && !hasRoot()
                ? Optional.of(ExactNumber.of(new BigDecimal(this.coefficient)).divide(ExactNumber.of(new BigDecimal(this.denominator))))
                : Optional.empty();
    }

    /** {@return the exponent k, when this value is the power B^k alone} */
    private Optional<ExactNumber> plainExponent() {
        return this.constant.signum() == 0 && this.coefficient.equals(this.denominator) && !hasRoot()
                ? Optional.of(this.exponent) : Optional.empty();
    }

    /** {@return whether a root √m, m above 1, multiplies the power} */
    /**
     * {@return the number s with this number = s·B^k, when no whole number is added: b√m/d; nothing
     * for a number such as e + 1}
     */
    Optional<ExactNumber> scale() {
        if (this.constant.signum() != 0) {
            return Optional.empty();
        }
        return Optional.of(ExactNumber.of(new BigDecimal(this.radicand)).sqrt().orElseThrow()
                .multiply(ExactNumber.of(new BigDecimal(this.coefficient)))
                .divide(ExactNumber.of(new BigDecimal(this.denominator))));
    }

    /** {@return the power B^k alone, with no number added and no coefficient} */
    ExactPower unit() {
        return new ExactPower(this.base, this.pi, this.exponent, BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE);
    }

    private boolean hasRoot() {
        return !this.radicand.equals(BigInteger.ONE);
    }

    /** {@return this number, which has no root and no number added, with its power multiplied by √m} */
    private ExactPower withRoot(final BigInteger m) {
        return new ExactPower(this.base, this.pi, this.exponent, this.constant, this.coefficient, this.denominator, m);
    }

    /**
     * {@return this number times another that is a fraction or a multiple of a square root, q·√n/r,
     * when this number is a multiple of the power alone: √2/2 times e^(-1/2) is √2·e^(-1/2)/2, and
     * √2 times √2·e is 2e; nothing when a number is added to either, as for (1 + √2)·e or e + 1
     * times √2}
     * @param number the number to multiply by; never null
     */
    public Optional<ExactValue> multiplyRoot(final ExactNumber number) {
        Objects.requireNonNull(number, "number");
        if (number.isRational()) {
            return Optional.of(multiply(number));
        }
        if (this.constant.signum() != 0 || number.wholePart().signum() != 0) {
            return Optional.empty();
        }
        // b·√m/d times q·√n/r = b·q·s·√t/(d·r), where m·n = s²·t
        final ExactNumber product = ExactNumber.of(new BigDecimal(this.radicand.multiply(number.radicand()))).sqrt().orElseThrow();
        final BigInteger s = product.isRational() ? product.wholePart() : product.rootCoefficient();
        final BigInteger t = product.isRational() ? BigInteger.ONE : product.radicand();
        final ExactPower scaled = with(BigInteger.ZERO, this.coefficient.multiply(number.rootCoefficient()).multiply(s),
                this.denominator.multiply(number.denominator()));
        return Optional.of(scaled.withRoot(t));
    }

    /** {@return (a + b·B^k) / d in lowest terms, for a positive d} */
    private ExactPower with(final BigInteger a, final BigInteger b, final BigInteger d) {
        final BigInteger common = a.gcd(b).gcd(d);
        return new ExactPower(this.base, this.pi, this.exponent, a.divide(common), b.divide(common), d.divide(common),
                this.radicand);
    }

    /**
     * {@return e to an exact power: {@link ExactNumber#ONE} for the power 0, otherwise the power
     * e^k, where k is a fraction such as 3/2 or a number with a square root such as √2 or
     * (-3 + √5)/2}
     * @param exponent the exponent k
     * @throws IllegalArgumentException when the exponent is null
     */
    public static ExactValue exp(final ExactNumber exponent) {
        if (exponent == null) {
            throw new IllegalArgumentException("The exponent must be a number, not null");
        }
        return exponent.signum() == 0 ? ExactNumber.ONE
                : new ExactPower(null, exponent, BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE);
    }

    /**
     * {@return the number π}
     */
    public static ExactPower pi() {
        return new ExactPower(null, true, ExactNumber.ONE, BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE);
    }

    /**
     * {@return π to a fractional power: {@link ExactNumber#ONE} for the power 0, otherwise the
     * power π^k}
     * @param exponent the exponent k; must be a fraction
     * @throws IllegalArgumentException when the exponent is null or not a fraction
     */
    public static ExactValue piPower(final ExactNumber exponent) {
        requireFraction(exponent, "exponent");
        return exponent.signum() == 0 ? ExactNumber.ONE
                : new ExactPower(null, true, exponent, BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE);
    }

    /**
     * {@return a positive fraction B to an exact power k, as an {@link ExactNumber} when it has
     * one (for a fraction k = m/q with m and q up to {@value #LARGEST_WHOLE_EXPONENT} in size: q is
     * 1 or 2, or B has a fractional q-th root, as in 4^(1/2) = 2, 8^(1/2) = 2√2 or
     * (8/27)^(2/3) = 4/9), otherwise as the power B^k, with the smallest base, as 10^(√2) or
     * 2^(2√2) for 4^(√2)}
     * @param base the base B; must be a positive fraction
     * @param exponent the exponent k: a fraction, or a number with a square root such as √2
     * @throws IllegalArgumentException when the base is null, not a fraction or not positive, or
     * the exponent is null
     */
    public static ExactValue power(final ExactNumber base, final ExactNumber exponent) {
        requireFraction(base, "base");
        if (exponent == null) {
            throw new IllegalArgumentException("The exponent must be a number, not null");
        }
        if (base.signum() <= 0) {
            throw new IllegalArgumentException("A power needs a positive base, not " + base);
        }
        if (exponent.signum() == 0 || base.equals(ExactNumber.ONE)) {
            return ExactNumber.ONE;
        }
        if (!exponent.isRational()) {
            return smallestBase(base, exponent);
        }
        final BigInteger top = exponent.numerator();
        final BigInteger bottom = exponent.denominator();
        final BigInteger limit = BigInteger.valueOf(LARGEST_WHOLE_EXPONENT);
        if (bottom.equals(BigInteger.ONE) && top.abs().compareTo(limit) <= 0) {
            return wholePower(base, top.intValueExact());
        }
        if (bottom.equals(BigInteger.TWO) && top.abs().compareTo(limit) <= 0) {
            // B^(m/2) = √(B^m), and a positive fraction always has a square root of the form b√n/d
            return wholePower(base, top.intValueExact()).sqrt().orElseThrow();
        }
        if (bottom.compareTo(limit) <= 0 && top.abs().compareTo(limit) <= 0) {
            // B^(m/q) = (B^(1/q))^m when B^(1/q) is a fraction, as 8^(1/3) = 2
            final int q = bottom.intValueExact();
            final BigInteger rootTop = wholeRoot(base.numerator(), q);
            final BigInteger rootBottom = wholeRoot(base.denominator(), q);
            if (rootTop.pow(q).equals(base.numerator()) && rootBottom.pow(q).equals(base.denominator())) {
                final ExactNumber root = ExactNumber.of(new BigDecimal(rootTop))
                        .divide(ExactNumber.of(new BigDecimal(rootBottom)));
                return wholePower(root, top.intValueExact());
            }
        }
        return smallestBase(base, exponent);
    }

    /**
     * {@return B^k written with the smallest base: when B is a whole power r^j of a fraction r, as
     * 4 = 2² or 8/27 = (2/3)³, the power r^(jk), so 4^(1/3) is written 2^(2/3), and 2^65 to the
     * power 1/65 is 2}
     */
    private static ExactValue smallestBase(final ExactNumber base, final ExactNumber exponent) {
        final int largest = Math.max(base.numerator().bitLength(), base.denominator().bitLength());
        for (int j = largest; j >= 2; j--) {
            final BigInteger rootTop = wholeRoot(base.numerator(), j);
            final BigInteger rootBottom = wholeRoot(base.denominator(), j);
            if (rootTop.pow(j).equals(base.numerator()) && rootBottom.pow(j).equals(base.denominator())) {
                final ExactNumber root = ExactNumber.of(new BigDecimal(rootTop)).divide(ExactNumber.of(new BigDecimal(rootBottom)));
                // the largest such j leaves a root r that is not a whole power itself
                return power(root, exponent.multiply(ExactNumber.of(j)));
            }
        }
        return new ExactPower(base, exponent, BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE);
    }

    private static ExactNumber wholePower(final ExactNumber base, final int exponent) {
        ExactNumber result = ExactNumber.ONE;
        for (int i = 0; i < Math.abs(exponent); i++) {
            result = result.multiply(base);
        }
        return exponent < 0 ? ExactNumber.ONE.divide(result) : result;
    }

    /** {@return the largest whole number r with r^q ≤ value, for a positive value} */
    private static BigInteger wholeRoot(final BigInteger value, final int q) {
        BigInteger low = BigInteger.ONE;
        BigInteger high = BigInteger.ONE.shiftLeft(value.bitLength() / q + 1);
        while (low.compareTo(high) < 0) {
            final BigInteger middle = low.add(high).add(BigInteger.ONE).shiftRight(1);
            if (middle.pow(q).compareTo(value) <= 0) {
                low = middle;
            } else {
                high = middle.subtract(BigInteger.ONE);
            }
        }
        return low;
    }

    private static void requireFraction(final ExactNumber value, final String name) {
        if (value == null || !value.isRational()) {
            throw new IllegalArgumentException("The " + name + " must be a fraction, not " + value);
        }
    }

    /**
     * {@return this number plus a fraction}
     * @param fraction the fraction to add
     * @throws IllegalArgumentException when the fraction is null or not a fraction
     */
    public ExactPower add(final ExactNumber fraction) {
        requireFraction(fraction, "number added");
        // (a + bP)/d + p/q = (aq + pd + bqP)/(dq)
        final BigInteger p = fraction.numerator();
        final BigInteger q = fraction.denominator();
        return with(this.constant.multiply(q).add(p.multiply(this.denominator)), this.coefficient.multiply(q),
                this.denominator.multiply(q));
    }

    /**
     * {@return this number plus another with the same power B^k, as e + e = 2e or e - e = 0: an
     * {@link ExactNumber} when the powers cancel; nothing for a different power (e² + e), which has
     * no exact form here}
     * @param other the number to add; never null
     */
    public Optional<ExactValue> addPower(final ExactPower other) {
        if (!samePower(other)) {
            return addShiftedPower(other);
        }
        // (a + bP)/d + (p + qP)/r = (ar + pd + (br + qd)P)/(dr)
        final BigInteger a = this.constant.multiply(other.denominator).add(other.constant.multiply(this.denominator));
        final BigInteger b = this.coefficient.multiply(other.denominator).add(other.coefficient.multiply(this.denominator));
        final BigInteger d = this.denominator.multiply(other.denominator);
        if (b.signum() == 0) {
            return Optional.of(ExactNumber.of(new BigDecimal(a)).divide(ExactNumber.of(new BigDecimal(d))));
        }
        return Optional.of(with(a, b, d));
    }

    /**
     * {@return this number times another, when both are bare multiples of powers of the same base,
     * b·B^k / d times q·B^m / r = (bq/dr)·B^(k+m), as e · e = e² and √2·e · √3·e = √6·e²: an
     * {@link ExactNumber} when the exponents cancel; nothing otherwise, as for (e + 1) · e or e · 2^(1/3)}
     * @param other the number to multiply by; never null
     */
    public Optional<ExactValue> multiplyPower(final ExactPower other) {
        if (!sameBase(other) || this.constant.signum() != 0 || other.constant.signum() != 0) {
            return Optional.empty();
        }
        final ExactNumber exponentSum;
        try {
            exponentSum = this.exponent.add(other.exponent);
        } catch (final ArithmeticException differentRoots) {
            // e^√2 · e^√3 has the exponent √2 + √3, which is no ExactNumber
            return Optional.empty();
        }
        final ExactValue power = this.pi ? piPower(exponentSum)
                : this.base == null ? exp(exponentSum) : power(this.base, exponentSum);
        final ExactNumber factor = ExactNumber.of(new BigDecimal(this.coefficient.multiply(other.coefficient)))
                .divide(ExactNumber.of(new BigDecimal(this.denominator.multiply(other.denominator))));
        final ExactNumber roots = ExactNumber.of(new BigDecimal(this.radicand.multiply(other.radicand))).sqrt().orElseThrow()
                .multiply(factor);
        return power instanceof ExactPower p ? p.multiplyRoot(roots) : ExactArithmetic.multiply(power, roots);
    }

    /** {@return whether the other number has the same power B^k} */
    private boolean samePower(final ExactPower other) {
        return sameBase(other) && this.exponent.equals(other.exponent) && this.radicand.equals(other.radicand);
    }

    /**
     * {@return this number plus another whose power of the same fraction B has an exponent that
     * differs by a whole number n, written with the lower power P: B^(k + n) is B^n·P and B^n is a
     * fraction, as 2^(1/3) + 2^(-2/3) = 3·2^(-2/3); nothing for powers of e or π, or exponents that
     * differ by more than a whole number}
     */
    private Optional<ExactValue> addShiftedPower(final ExactPower other) {
        if (!sameBase(other) || this.base == null || !this.radicand.equals(other.radicand)) {
            return Optional.empty();
        }
        final ExactPower low = this.exponent.doubleValue() < other.exponent.doubleValue() ? this : other;
        final ExactPower high = low == this ? other : this;
        final ExactNumber shift;
        try {
            shift = high.exponent.subtract(low.exponent);
        } catch (final ArithmeticException differentRoots) {
            // 2^(√2) and 2^(√3) differ by √3 - √2, which is no ExactNumber
            return Optional.empty();
        }
        if (!shift.isRational() || !shift.denominator().equals(BigInteger.ONE)
                || shift.numerator().compareTo(BigInteger.valueOf(LARGEST_WHOLE_EXPONENT)) > 0) {
            return Optional.empty();
        }
        final ExactNumber factor = wholePower(this.base, shift.numerator().intValueExact());
        final ExactNumber coefficient = low.fraction(low.coefficient).add(high.fraction(high.coefficient).multiply(factor));
        final ExactNumber number = low.fraction(low.constant).add(high.fraction(high.constant));
        final ExactPower power = new ExactPower(this.base, low.exponent, BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE);
        final ExactValue scaled = power.multiply(coefficient);
        return Optional.of(scaled instanceof ExactPower result ? result.withRoot(this.radicand).add(number) : number);
    }

    /** {@return a whole number over this number's denominator, as a fraction} */
    private ExactNumber fraction(final BigInteger value) {
        return ExactNumber.of(new BigDecimal(value)).divide(ExactNumber.of(new BigDecimal(this.denominator)));
    }

    /** {@return whether the other number has the same base B} */
    private boolean sameBase(final ExactPower other) {
        return this.pi == other.pi && Objects.equals(this.base, other.base);
    }

    /**
     * {@return this number times a fraction: {@link ExactNumber#ZERO} when the fraction is 0}
     * @param fraction the fraction to multiply by
     * @throws IllegalArgumentException when the fraction is null or not a fraction
     */
    public ExactValue multiply(final ExactNumber fraction) {
        requireFraction(fraction, "factor");
        if (fraction.signum() == 0) {
            return ExactNumber.ZERO;
        }
        final BigInteger p = fraction.numerator();
        return with(this.constant.multiply(p), this.coefficient.multiply(p), this.denominator.multiply(fraction.denominator()));
    }

    /**
     * {@return this number divided by a fraction}
     * @param fraction the fraction to divide by; never 0
     * @throws IllegalArgumentException when the fraction is null or not a fraction
     * @throws ArithmeticException when the fraction is 0
     */
    public ExactPower divide(final ExactNumber fraction) {
        requireFraction(fraction, "divisor");
        return (ExactPower) multiply(ExactNumber.ONE.divide(fraction));
    }

    /** {@return the power B^k alone as a double} */
    private double powerValue() {
        if (this.pi) {
            return Math.pow(Math.PI, this.exponent.doubleValue());
        }
        return this.base == null ? Math.exp(this.exponent.doubleValue())
                : Math.pow(this.base.doubleValue(), this.exponent.doubleValue());
    }

    /**
     * {@return the double nearest this number, up to rounding errors} When the whole numbers in it are too
     * long for a double, or the number added nearly cancels a power of e with a fraction as exponent, as in
     * 1 - 2.5e^(-1), it is worked out with more digits.
     */
    @Override
    public double doubleValue() {
        final double added = this.constant.doubleValue();
        final double sum = added + this.coefficient.doubleValue() * Math.sqrt(this.radicand.doubleValue()) * powerValue();
        final boolean isLong = Math.max(Math.max(this.constant.bitLength(), this.coefficient.bitLength()),
                this.denominator.bitLength()) > LONGEST_DOUBLE_BITS;
        final boolean cancels = this.constant.signum() != 0 && Math.abs(sum) < Math.abs(added) / 8;
        return isLong || cancels ? longValue() : sum / this.denominator.doubleValue();
    }

    /** {@return the number as a double, worked out with as many digits as it takes to keep the last ones right} */
    private double longValue() {
        if (!anyDigits() && Double.isInfinite(powerValue())) {
            return this.coefficient.signum() * powerValue();
        }
        return numerator(true).divide(new BigDecimal(this.denominator), MathContext.DECIMAL128).doubleValue();
    }

    /** {@return true when the power can be worked out with any number of digits} */
    private boolean anyDigits() {
        return this.base == null && !this.pi && !hasRoot() && this.exponent.isRational()
                && Math.abs(this.exponent.doubleValue()) <= LARGEST_LONG_EXPONENT;
    }

    /**
     * {@return a + b·√r·B^k, the number without its denominator, with as many digits as it takes to keep
     * the last ones right}
     * @param isForDouble whether 0 will do for a number too small for a double, which can take thousands of
     *                    digits to tell apart from 0
     */
    private BigDecimal numerator(final boolean isForDouble) {
        final boolean anyDigits = anyDigits();
        final BigDecimal root = BigDecimal.valueOf(Math.sqrt(this.radicand.doubleValue()));
        final BigDecimal added = new BigDecimal(this.constant);
        final BigDecimal least = new BigDecimal(this.denominator).scaleByPowerOfTen(BELOW_DOUBLES);
        int digits = 40;
        while (true) {
            final MathContext context = new MathContext(digits);
            final BigDecimal power = anyDigits ? BigExponential.exp(new BigDecimal(this.exponent.wholePart())
                    .divide(new BigDecimal(this.exponent.denominator()), context), context)
                    : BigDecimal.valueOf(powerValue()).multiply(root);
            final BigDecimal term = new BigDecimal(this.coefficient).multiply(power, context);
            final BigDecimal sum = added.add(term);
            // The term is right to all but its last few digits, so the sum is when it is not much smaller
            final BigDecimal error = term.abs().scaleByPowerOfTen(25 - digits);
            if (!anyDigits || sum.abs().compareTo(error) > 0) {
                return sum;
            }
            if (isForDouble && error.compareTo(least) < 0) {
                return BigDecimal.ZERO;
            }
            digits *= 2;
        }
    }

    /** {@return false: a power that has no simpler exact form is never a fraction} */
    @Override
    public boolean isRational() {
        return false;
    }

    /**
     * {@return -1, 0 or 1 as the number is negative, zero or positive} When a number is added to the
     * power, as in e - 2, its double value tells, or more digits when that is too small for a double.
     */
    @Override
    public int signum() {
        // a multiple of the power alone has the sign of its coefficient, even when it is too small for a
        // double, as e^(-1000) is
        if (this.constant.signum() == 0) {
            return this.coefficient.signum();
        }
        final int sign = (int) Math.signum(doubleValue());
        return sign == 0 ? numerator(false).signum() : sign;
    }

    @Override
    public String toLatex() {
        final String baseLatex = this.pi ? "\\pi" : this.base == null ? "e"
                : this.base.isInteger() ? this.base.toLatex() : "\\left(" + this.base.toLatex() + "\\right)";
        final String power = this.exponent.equals(ExactNumber.ONE) ? baseLatex
                : baseLatex + "^{" + this.exponent.toLatex() + "}";
        final String term = term(this.coefficient.abs(), power, " \\cdot ", "\\sqrt{" + this.radicand + "}");
        if (this.constant.signum() == 0 && this.coefficient.signum() < 0) {
            return "-" + (this.denominator.equals(BigInteger.ONE) ? term : "\\frac{" + term + "}{" + this.denominator + "}");
        }
        final String top = top(term);
        return this.denominator.equals(BigInteger.ONE) ? top : "\\frac{" + top + "}{" + this.denominator + "}";
    }

    /**
     * {@return the number as plain text, such as {@code "e"}, {@code "e^2"}, {@code "2^(1/3)"},
     * {@code "π/2"}, {@code "-3e^(1/2)"}, {@code "(e^3 - 1)/2"} or {@code "1 - e^2"}}
     */
    @Override
    public String toString() {
        final String baseText = this.pi ? "\u03C0" : this.base == null ? "e" : this.base.isInteger() ? this.base.toString() : "(" + this.base + ")";
        final String exponentText = this.exponent.isInteger() && this.exponent.signum() > 0
                ? this.exponent.toString() : "(" + this.exponent + ")";
        final String power = this.exponent.equals(ExactNumber.ONE) ? baseText : baseText + "^" + exponentText;
        final String term = term(this.coefficient.abs(), power, "\u00B7", "\u221A" + this.radicand);
        if (this.constant.signum() == 0) {
            final String sign = this.coefficient.signum() < 0 ? "-" : "";
            return sign + term + (this.denominator.equals(BigInteger.ONE) ? "" : "/" + this.denominator);
        }
        final String top = top(term);
        return this.denominator.equals(BigInteger.ONE) ? top : "(" + top + ")/" + this.denominator;
    }

    /**
     * {@return a + b·B^k with the power first when b is positive ("e^3 - 1"), and the whole
     * number first when b is negative ("1 - e^3"); the term is |b|·B^k}
     */
    private String top(final String term) {
        if (this.constant.signum() == 0) {
            return term;
        }
        if (this.coefficient.signum() > 0) {
            return term + (this.constant.signum() < 0 ? " - " : " + ") + this.constant.abs();
        }
        return this.constant + " - " + term;
    }

    /**
     * {@return the power times a positive coefficient: "e^2", "3e^2", "3π", "3·2^(1/3)" for a
     * numeric base, or "3√2·e^2" with a root}
     */
    private String term(final BigInteger coefficient, final String power, final String times, final String root) {
        final String number = coefficient.equals(BigInteger.ONE) ? "" : coefficient.toString();
        if (hasRoot()) {
            return number + root + times + power;
        }
        return number.isEmpty() ? power : number + (this.base == null ? "" : times) + power;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof ExactPower that && sameBase(that)
                && this.exponent.equals(that.exponent) && this.constant.equals(that.constant)
                && this.coefficient.equals(that.coefficient) && this.denominator.equals(that.denominator)
                && this.radicand.equals(that.radicand);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.base, this.pi, this.exponent, this.constant, this.coefficient, this.denominator, this.radicand);
    }
}
