package io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials;


import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Comparator;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.github.mjephter2.mathutils.internal.SuperscriptUtil.convertToSuperscript;

/** This class implements a single term / variate polynomial in the form c * x ^ p.
 * c is the coefficient and p is the exponent of the independent variable x.
 * A PolynomialTerm never changes once built: operations such as multiplyBy, negate and
 * derivative return a new term.
 */
public final class PolynomialTerm {

    // Static members

    /**
     * A comparator to arrange terms in a polynomial by degrees in descending order.
     **/
    public static final Comparator<PolynomialTerm> TERM_COMPARATOR =
            (PolynomialTerm t1, PolynomialTerm t2) -> (t2.exponent - t1.exponent);

    /**
     * Pattern of the coefficients in {@link #toString(boolean)}: up to 4 decimals, rounded half
     * to even, with a 0 before the point when the coefficient is below 1 (0.5, not .5). A DecimalFormat is made for each call, since one shared instance is neither
     * thread-safe nor unchangeable.
     */
    private static final String DECIMAL_PATTERN = "0.####";

    // Instance members

    /**
     * coefficient of polynomial term.
     */
    private final double coefficient;

    /**
     * variable name.
     */
    private final String varName;

    /**
     * exponent/degree of polynomial term.
     */
    private final int exponent;

    /**
     * Creates a PolynomialTerm with provided coefficient, variable name and exponent.
     * @param coefficient -> coefficient of polynomial term
     * @param varName -> variable name
     * @param exponent -> exponent/degree of polynomial term
     */
    public PolynomialTerm(final double coefficient, final String varName, final int exponent) {
        // exponent must be positive
        if (exponent < 0) {
            throw new IllegalArgumentException("Exponent of PolynomialTerm must be positive! Value provided: " + exponent);
        }
        this.coefficient = coefficient;
        this.varName = varName;
        this.exponent = exponent;
    }

    /**
     * Creates a PolynomialTerm with provided coefficient.
     * Defaults variable name to "x" and exponent to 1
     * @param coefficient -> coefficient of polynomial term
     * @return the new Term
     */
    public static PolynomialTerm withCoefficient(final double coefficient) {
        return new PolynomialTerm(coefficient, "x", 1);
    }

    /**
     * Creates a PolynomialTerm with default values.
     * Coefficient = 1
     * variableName = "x"
     * exponent = 1
     * @return the new Term
     */
    public static PolynomialTerm withDefaults() {
        return new PolynomialTerm(1, "x", 1);
    }

    /**
     * Create a Term from a String representation.
     * @param termString -> String representation of the Term
     * @param variable -> variable name
     * @return the Term
     */
    public static PolynomialTerm from(final String termString, final String variable) {
        if (termString == null || termString.isEmpty()) {
            throw new IllegalArgumentException("Term string representation cannot be null or empty!");
        }

        final Matcher matcher = validate(termString, variable);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid term string representation!");
        }

        String sign = matcher.group(1) == null ? "" : matcher.group(1);
        String coefficientString = matcher.group(2);

        if (coefficientString == null) {
            coefficientString = sign + "1";
        } else {
            coefficientString = sign + coefficientString;
        }

        final double coefficient = Double.parseDouble(coefficientString.replace(" ", ""));
        final int exponent = matcher.group(4) != null ? Integer.parseInt(matcher.group(4).substring(1)) : (termString.contains(variable) ? 1 : 0);
        return PolynomialTerm.builder()
                .coefficient(coefficient)
                .varName(variable)
                .exponent(exponent)
                .build();
    }

    /**
     * Validate a potential Term String representation.
     * @param strRep -> String representation of the Term
     * @param varName -> variable name
     * @return a regex Matcher object
     */
    private static Matcher validate(final String strRep, final String varName) {
        final String pattern = "(\\+ |- )?([0-9]*[.][0-9]+|[0-9]+)?(" + varName + "(\\^\\d+)?)?";

        Pattern r = Pattern.compile(pattern);
        return r.matcher(strRep);
    }

    /**
     * The product of the current Term and another one: c₁x^p₁ · c₂x^p₂ = (c₁c₂)x^(p₁ + p₂).
     * Neither term changes.
     * @param other Term to multiply by
     * @return a new Term holding the product
     * @throws IllegalArgumentException when the terms have different variables
     */
    public PolynomialTerm multiplyBy(final PolynomialTerm other) {
        if (!this.varName.contains(other.varName)) {
            throw new IllegalArgumentException("This operation is not implemented for terms with different variable names!");
        }
        return new PolynomialTerm(this.coefficient * other.coefficient, this.varName, this.exponent + other.exponent);
    }

    /**
     * Evaluate Term with the given input value.
     * @param input -> value to substitute variable by
     * @return the computed value
     */
    public double evaluate(final double input) {
        return this.coefficient * Math.pow(input, this.exponent);
    }

    /**
     * {@return a String representation of the Term}
     * @param isFirstTerm whether the term comes first, so a positive sign is left out
     */
    public String toString(final boolean isFirstTerm) {
        final DecimalFormat decimalFormat = new DecimalFormat(DECIMAL_PATTERN);
        decimalFormat.setRoundingMode(RoundingMode.HALF_EVEN);

        if (this.coefficient == 0.0) {
            return "0.0";
        }

        final String coefString;
        if ((this.coefficient == 1.0 || this.coefficient == -1.0) && this.exponent != 0) {
            coefString = "";
        } else {
            coefString = decimalFormat.format(Math.abs(this.coefficient));
        }

        String sign;
        if (isFirstTerm && this.coefficient >= 0.0) {
            sign = "";
        } else {
            sign = this.coefficient < 0.0 ? "-" : "+";
        }

        if (this.exponent == 0) {
            return sign.isEmpty() ?  coefString : sign + " " + coefString;
        }
        String strRep = sign + " " + (this.exponent == 1 ? coefString + this.varName : coefString + this.varName + convertToSuperscript(this.exponent));
        return strRep.trim();
    }

    /**
     * {@return the negation of the current Term}
     */
    public PolynomialTerm negate() {
        return PolynomialTerm.builder()
                .coefficient(-this.coefficient)
                .varName(new String(this.varName))
                .exponent(this.exponent)
                .build();
    }

    /**
     * Equal when the coefficient, the variable name and the exponent are all equal. The
     * coefficients are compared like {@link Double#equals}, as {@link #hashCode()} does.
     * @param other -> the other object
     * @return true if other is a Term with the same coefficient, variable name and exponent
     */
    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PolynomialTerm term)) {
            return false;
        }
        return Double.compare(this.coefficient, term.coefficient) == 0
                && Objects.equals(this.varName, term.varName)
                && this.exponent == term.exponent;
    }

    /** Consistent with {@link #equals(Object)}: built from the same three values. */
    @Override
    public int hashCode() {
        return Objects.hash(this.coefficient, this.varName, this.exponent);
    }

    /**
     * {@return the derivative of the current Term}
     */
    public PolynomialTerm derivative() {
        if (this.coefficient == 0.0 || this.exponent == 0) {
            return PolynomialTerm.builder()
                    .coefficient(0.0)
                    .varName(new String(this.varName))
                    .exponent(0)
                    .build();
        }
        return PolynomialTerm.builder()
                .coefficient(this.coefficient * this.exponent)
                .varName(new String(this.varName))
                .exponent(this.exponent - 1)
                .build();
    }

    /**
     * Returns the antiderivative of the current term, without the constant of integration:
     * c * x^n integrates to c / (n + 1) * x^(n + 1). A constant term c integrates to c * x.
     *
     * @return the integral of the current Term.
     */
    public PolynomialTerm integral() {
        if (this.coefficient == 0.0) {
            return PolynomialTerm.builder()
                    .coefficient(0.0)
                    .varName(new String(this.varName))
                    .exponent(0)
                    .build();
        }
        return new PolynomialTerm(this.coefficient / (this.exponent + 1), this.varName, this.exponent + 1);
    }

    /**
     * Builds a {@link PolynomialTerm} one value at a time; see {@link PolynomialTerm#builder()}.
     */
    public static class PolynomialTermBuilder {
        private double coefficient;
        private String varName;
        private int exponent;

        PolynomialTermBuilder() {
        }

        /**
         * coefficient of polynomial term.
         * @param coefficient the coefficient
         * @return {@code this}.
         */
        public PolynomialTermBuilder coefficient(final double coefficient) {
            this.coefficient = coefficient;
            return this;
        }

        /**
         * variable name.
         * @param varName the variable name
         * @return {@code this}.
         */
        public PolynomialTermBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * exponent/degree of polynomial term.
         * @param exponent the exponent
         * @return {@code this}.
         */
        public PolynomialTermBuilder exponent(final int exponent) {
            this.exponent = exponent;
            return this;
        }

        /**
         * {@return a new {@link PolynomialTerm} with the values set on this builder}
         */
        public PolynomialTerm build() {
            return new PolynomialTerm(this.coefficient, this.varName, this.exponent);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static PolynomialTermBuilder builder() {
        return new PolynomialTermBuilder();
    }

    /**
     * {@return the coefficient of polynomial term}
     */
    public double getCoefficient() {
        return this.coefficient;
    }

    /**
     * {@return the variable name}
     */
    public String getVarName() {
        return this.varName;
    }

    /**
     * {@return the exponent/degree of polynomial term}
     */
    public int getExponent() {
        return this.exponent;
    }
}
