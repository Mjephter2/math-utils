# math-utils
![workflow badge](https://github.com/mjephter2/math-utils/actions/workflows/pipeline.yml/badge.svg)
![line coverage](https://raw.githubusercontent.com/Mjephter2/math-utils/badges/jacoco.svg)
![branch coverage](https://raw.githubusercontent.com/Mjephter2/math-utils/badges/branches.svg)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.mjephter2/math-utils)](https://central.sonatype.com/artifact/io.github.mjephter2/math-utils)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

Java library for mathematical computation: reading math written as text, evaluating
functions, solving equations and inequalities, derivatives and integrals (of one or several
variables), root finding, Taylor polynomials, set theory and relations, counting and primes,
complex numbers, linear algebra with eigenvalues, statistics and differential equations.

- **Exact answers.** Results stay as √2, 1/3, e² or π/4 for as long as they can, not as rounded decimals.
- **Every step.** Methods ending in `WithSteps` give the answer together with the steps that lead to
  it, each with the rule it used and its LaTeX (the typesetting language most math sites render).
- **No dependencies.** The jar needs nothing but Java 17.

## See it running

[MathTrails](https://mjephter2.github.io/mathtrails/) is a step-by-step math site built on this
library. The library is compiled to WebAssembly, so every answer and every step on the site is
worked out by this code, in the browser, with no server.

[![The MathTrails home page: a quadratic equation solved step by step](docs/mathtrails.jpg)](https://mjephter2.github.io/mathtrails/)

## Requirements

Java 17 or newer.

The jar is a Java module named `io.github.mjephter2.mathutils`. It also works on the class path.
In a modular application, add `requires io.github.mjephter2.mathutils;` to your `module-info.java`.
The `io.github.mjephter2.mathutils.internal` package is not exported and is not part of the API.

## Versioning

From 1.0.0 the library follows [Semantic Versioning](https://semver.org): a minor or patch
release does not remove or change anything in the public API, and breaking changes wait for
2.0. The public API is every public type in the exported packages, that is, every package
except `internal`.

## Installation

Add this to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.mjephter2</groupId>
    <artifactId>math-utils</artifactId>
    <version>1.0.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'io.github.mjephter2:math-utils:1.0.0'
```

Version 1.0.0 is the latest on Maven Central. The `main` branch is ahead of it: complex numbers,
conic sections, eigenvalues, relations, statistics, differential equations and the step-by-step
solutions described below arrive with the next release. To use them now, build from source with
`mvn install`.

## Quick example

```java
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;

import java.util.LinkedList;
import java.util.List;

List<PolynomialTerm> terms = new LinkedList<>(List.of(
        new PolynomialTerm(1, "x", 2),
        new PolynomialTerm(-3, "x", 0)));

PolynomialFunction p = new PolynomialFunction(terms, "P", "x");   // P(x) = x² - 3

double value = p.evaluate(2.0); // 1.0
```

### Reading math from text

`Functions` turns text into functions, equations and inequalities, so they don't have to be
built from constructors:

```java
import io.github.mjephter2.mathutils.parser.Functions;

MultivariateFunction f = Functions.parse("x^2 + sin(x*y)");
f.evaluate(Map.of(x, 2.0, y, 0.0));                     // 4.0
f.partialDerivative(x).evaluate(Map.of(x, 1.0, y, 0.0)); // 2.0

UnivariateFunction p = Functions.parseUnivariate("(x - 1)(x + 3)"); // a PolynomialFunction: x² + 2x - 3
p.derivative();                                           // 2x + 2
Functions.parseUnivariate("x^2").integral(0, 3);         // 9.0

GeneralEquation equation = Functions.parseEquation("x^2 - 4 = 0");
equation.solve();                                         // {-2, 2}
equation.solve().roots();                                 // {-2.0=1, 2.0=1}: each root and its multiplicity
Functions.parseEquation("x^2 = 2").solve();               // {-√2, √2}: exact roots, kept by exactRoots()
Functions.parseEquation("3x = 1").solve();                // {1/3}
Functions.parseEquation("2/x + 3/(x + 1) = 1").solve();   // {2 - √6, 2 + √6}: denominators cleared, their zeros thrown out
Functions.parseEquation("ln(2x + 1) = 3").solve();        // {(e^3 - 1)/2}: powers kept by exactValues()

GeneralInequality inequality = Functions.parseInequality("2x + 1 < 5");
inequality.solve();                                       // (-∞, 2)
GeneralInequality square = Functions.parseInequality("x^2 < 2");
square.solve().toString(square.exactValues());            // (-√2, √2): bounds written exactly
Functions.parseInequality("(x - 1)/(x + 2) <= 0").solve(); // (-2, 1]
```

The text can use numbers, variables (one letter, optionally followed by digits or a subscript,
such as `x`, `y2` or `x_1`; lowercase Greek letters such as `θ` count as letters, and `theta` is
θ), the constants `pi` (or `π`) and `e`, the operators `+ - * / ^`,
parentheses, and the functions `sin cos tan sec csc cot arctan exp ln log sqrt abs floor ceil`
(`floor` rounds down to a whole number and `ceil` rounds up). Operands
written side by side are multiplied: `2x`, `3sin(x)`, `(x + 1)(x - 1)` and `xy` all work.
`parse` reads any expression into a `MultivariateFunction`; `parseUnivariate` builds the
one-variable types (polynomials, trigonometric functions and so on) so their exact derivatives
and integrals apply. There, a fraction power is a real root: `x^(1/3)` is the cube root of x (also
for x < 0) and `x^(2/3)` is the cube root of x².

Text that isn't valid throws a `ParseException` that says what is wrong and where:

```java
Functions.parse("sin(x");
// ParseException: Expected ')' to match the '(' at index 3 but found the end of the expression
// at index 5 in "sin(x"
```

`ExpressionParser.parse` gives the syntax tree itself (an `Expression`), where every node
records the part of the text it came from, and `ExpressionPrinter.print` writes a tree back as
text with only the parentheses it needs, such as `2*x*(x + 1)^(-1)` for `2x(x+1)^-1`.

### Step-by-step solutions

A method ending in `WithSteps` returns a `Solution`: the answer and the steps that produced it.
Each `Step` names the rule it applied and shows the math after it in LaTeX, and `Explanations`
puts the rule into words:

```java
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;

Solution<EquationSolution> solution = Functions.parseEquation("x^2 - 5x + 6 = 0").solveWithSteps();
solution.result();                           // {2, 3}
solution.steps().get(1).rule();              // quadratic.discriminant
solution.steps().get(1).latex();             // \Delta = b^{2} - 4ac = \left(-5\right)^{2} - 4 \cdot 1 \cdot 6 = 1
Explanations.of(solution.steps().get(1));    // Work out the discriminant Δ = b² − 4ac, which tells how many
                                             // real solutions there are: Δ = 1.
```

### Sets

```java
import io.github.mjephter2.mathutils.parser.SetExpressions;
import io.github.mjephter2.mathutils.sets.FiniteSet;

FiniteSet<Integer> a = FiniteSet.of(1, 2, 3);
FiniteSet<Integer> b = FiniteSet.of(3, 4);

a.union(b);                        // {1, 2, 3, 4}
a.symmetricDifference(b);          // {1, 2, 4}
a.filter(x -> x % 2 == 1);         // {1, 3}
a.powerSet();                      // {∅, {1}, {2}, {3}, {1, 2}, {1, 3}, {2, 3}, {1, 2, 3}}
a.cartesianProduct(b);             // {(1, 3), (1, 4), (2, 3), (2, 4), (3, 3), (3, 4)}
FiniteSet.of(1, 2).isSubsetOf(a);  // true
```

`powerSet()` holds every subset in memory, so it suits small sets. For a set of any size,
`subsets()` and `subsets(k)` give the subsets one at a time as a stream, and `powerSetSize()`
counts them exactly:

```java
FiniteSet<Integer> big = FiniteSet.of(IntStream.range(0, 100).boxed().toList());
big.subsets(3).count();            // 161700, without holding them all
big.powerSetSize();                // 2^100, as a BigInteger
```

`FiniteSet` and `RealSet` (sets of real numbers such as [0, 1) ∪ {2}) share the same
operations through the `MathSet` interface.

`SetExpressions` reads set expressions written as text and works them out step by step:

```java
SetExpressions.evaluate("A = {1, 2, 3}; B = {3, 4}; C = {4, 5}; A ∩ (B ∪ C)");   // {3}
SetExpressions.evaluate("U = {1, 2, 3, 4}; A = {1, 2}; A' × {a}");              // {(3, a), (4, a)}
SetExpressions.evaluateWithSteps("A = {1, 2}; P(A)").steps();                   // 𝒫(A) = {∅, {1}, {2}, {1, 2}}
```

A `FiniteRelation` is a set of ordered pairs, with the tests and closures of relations:

```java
import io.github.mjephter2.mathutils.sets.EquivalenceRelation;
import io.github.mjephter2.mathutils.sets.FiniteRelation;

FiniteSet<Integer> numbers = FiniteSet.of(1, 2, 3, 4, 5, 6);
FiniteRelation<Integer, Integer> sameRemainder = FiniteRelation.on(numbers, (x, y) -> (x - y) % 3 == 0);
sameRemainder.isEquivalence();                      // true
EquivalenceRelation.of(sameRemainder).classes();    // {{1, 4}, {2, 5}, {3, 6}}
```

### Counting and primes

```java
import io.github.mjephter2.mathutils.core.Combinatorics;
import io.github.mjephter2.mathutils.core.NumberTheory;

Combinatorics.binomial(52, 5);     // 2598960, exact as a BigInteger
Combinatorics.factorial(25);       // 15511210043330985984000000
NumberTheory.lcm(4, 6);            // 12.0
NumberTheory.isPrime(1_000_000_007L); // true
NumberTheory.primeFactors(360);    // {2=3, 3=2, 5=1}
```

### Complex numbers

`ComplexNumber` is a number a + bi with i² = -1. Each part stays exact as long as it can:

```java
import io.github.mjephter2.mathutils.core.ComplexNumber;

ComplexNumber z = ComplexNumber.of(1, 2);                  // 1 + 2i
z.multiply(ComplexNumber.of(3, 4));                        // -5 + 10i
z.divide(ComplexNumber.of(3, -4));                         // -1/5 + 2i/5
z.conjugate();                                             // 1 - 2i
z.exactModulus();                                          // Optional[√5]
ComplexNumber.I.multiply(ComplexNumber.I);                 // -1
ComplexNumber.of(1, 1).pow(4);                             // -4
ComplexNumber.of(1, 1).exactArgument();                    // Optional[π/4]
ComplexNumber.ofPolar(2, Math.PI / 3);                     // 1 + i√3
ComplexNumber.of(8, 0).roots(3);                           // [2, -1 + i√3, -1 - i√3]
```

`solveComplex` gives every root of a polynomial equation, complex ones included, so a polynomial
of degree n has n roots counted with their multiplicities. `solve` gives the real ones alone:

```java
PolynomialFunction left = (PolynomialFunction) Functions.parseUnivariate("x^2");
PolynomialFunction right = (PolynomialFunction) Functions.parseUnivariate("2x - 2");
QuadraticEquation equation = new QuadraticEquation(left, right);
equation.solve();                                          // ∅: no real roots
equation.solveComplex();                                   // {1 - i, 1 + i}
equation.solveComplexWithSteps().steps();                  // the quadratic formula, √(-4) = 2i, the roots
```

Higher degrees use `PolynomialEquation`: x³ = 8 gives `{-1 - i√3, -1 + i√3, 2}`. A root with no
exact form, such as those of x⁵ = x + 1, is given with decimals.

An equation written as text works too, also with fractions of polynomials on its sides:

```java
Functions.parseEquation("x^2 + 1 = 0").solveComplex();     // {-i, i}
Functions.parseEquation("x + 1/x = 0").solveComplex();     // {-i, i}
Functions.solveComplexEquationWithSteps("(x + 1)^2 = -4"); // {-1 - 2i, -1 + 2i}, multiplying out first
```

### Arithmetic on number strings

Numbers of any length can be written as strings of digits, with or without a decimal point:

```java
import io.github.mjephter2.mathutils.core.NumberStrings;

NumberStrings.add("12", "7");                              // "19"
NumberStrings.multiply("99999999999999999999", "3");       // "299999999999999999997"
NumberStrings.pow("2", 100);                               // "1267650600228229401496703205376"
NumberStrings.mod("-7", "3");                              // "2"
NumberStrings.add("0.1", "0.2");                           // "0.3", exactly
NumberStrings.divide("1", "3", 5);                         // "0.33333", 5 digits after the point
NumberStrings.gcd("123456789012345678901234567890", "987654321098765432109876543210"); // "9000000000900000000090"
NumberStrings.lcm("9007199254740993", "2");                // "18014398509481986", past what a double holds
NumberStrings.gcdWithSteps("1071", "462").steps();         // Euclid: 1071 = 2·462 + 147, 462 = 3·147 + 21, ...
NumberStrings.normalize("+007.50");                        // "7.5"
NumberStrings.isPrime("170141183460469231731687303715884105727"); // true, 2^127 - 1
```

### Linear algebra

Vectors and matrices hold `double` entries and never change once built:

```java
import io.github.mjephter2.mathutils.linalg.Matrix;
import io.github.mjephter2.mathutils.linalg.RealVector;

RealVector u = RealVector.of(1, 2, 3);
RealVector v = RealVector.of(4, 5, 6);
u.dot(v);                          // 32.0
u.cross(v);                        // (-3.0, 6.0, -3.0)
RealVector.of(3, 4).norm();        // 5.0

Matrix a = Matrix.of(new double[] {2, 1}, new double[] {1, 3});
a.determinant();                   // 5.0
a.inverse();                       // [[0.6, -0.2], [-0.2, 0.4]]
a.solve(RealVector.of(3, 5));      // (0.8, 1.4): the x with a · x = (3, 5)
a.rank();                          // 2
a.reducedRowEchelonFormWithSteps().steps(); // by hand, in fractions: R_1 → ½R_1, R_2 → R_2 - R_1, ...
a.lu();                            // P · A = L · U, to solve many right-hand sides at once
```

Entries must be finite, and a result that would overflow throws `ArithmeticException`.
Results of floating-point arithmetic can be compared with `equalsWithin(other, tolerance)`.

`LinearSystem` solves equations written as polynomials (each equal to 0), and says whether
there is one solution, none, or infinitely many:

```java
import io.github.mjephter2.mathutils.linalg.LinearSystem;

Variable x = new Variable("x");
Variable y = new Variable("y");
// 2x + 3y - 5 = 0 and x - y - 1 = 0
LinearSystem system = LinearSystem.of(List.of(
        new MultivariatePolynomial("E1", List.of(x, y), List.of(
                new MultivariatePolynomialTerm(Map.of(x, 1.0), 2.0),
                new MultivariatePolynomialTerm(Map.of(y, 1.0), 3.0),
                new MultivariatePolynomialTerm(Map.of(), -5.0))),
        new MultivariatePolynomial("E2", List.of(x, y), List.of(
                new MultivariatePolynomialTerm(Map.of(x, 1.0), 1.0),
                new MultivariatePolynomialTerm(Map.of(y, 1.0), -1.0),
                new MultivariatePolynomialTerm(Map.of(), -1.0)))));
system.solve();                    // UNIQUE {x=1.6, y=0.6}

// x + y = 2 and 2x + 2y = 4, from a matrix and a vector
LinearSystem.of(Matrix.of(new double[] {1, 1}, new double[] {2, 2}), RealVector.of(2, 4)).solve();
                                   // INFINITELY_MANY {x1=2.0, x2=0.0}, free: x2
```

Eigenvalues come with their multiplicities, exact where they can be and complex when they are:

```java
Matrix m = Matrix.of(new double[] {2, 1}, new double[] {1, 2});
m.eigenvalues();                   // {1=1, 3=1}: each eigenvalue and how many times it counts
m.eigenspaces();                   // eigenvalue 1 with basis (-1, 1), eigenvalue 3 with basis (1, 1)
m.diagonalization();               // P = [[-1, 1], [1, 1]] and its inverse, so that A = P · D · P⁻¹
Matrix.of(new double[] {0, -1}, new double[] {1, 0}).eigenvalues(); // {-i=1, i=1}
```

### Multivariate calculus

`MultivariateFunctions` builds functions of several variables out of others: sums,
differences, products, quotients and compositions, including a function of one variable
applied to one of several, such as sin(x·y):

```java
import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;

Variable x = new Variable("x");
Variable y = new Variable("y");
Variable u = new Variable("u");
MultivariatePolynomial xy = new MultivariatePolynomial("p", List.of(x, y), List.of(
        new MultivariatePolynomialTerm(Map.of(x, 1.0, y, 1.0), 1.0))); // x·y
MultivariatePolynomial xPlusY = new MultivariatePolynomial("q", List.of(x, y), List.of(
        new MultivariatePolynomialTerm(Map.of(x, 1.0), 1.0),
        new MultivariatePolynomialTerm(Map.of(y, 1.0), 1.0)));         // x + y

MultivariateFunction f = MultivariateFunctions.compose(sinU, Map.of(u, xy));
                                   // sin(u) where u = x·y, with sinU a TrigonometricFunction of u
f.evaluate(Map.of(x, 1.0, y, Math.PI / 2));                          // 1.0

MultivariateFunction g = MultivariateFunctions.sum(xy,
        MultivariateFunctions.product(MultivariateFunctions.constant(2), xPlusY));
MultivariateFunctions.formula(g);  // "xy + (2 * (x + y))"
```

Every combination has exact partial derivatives (product, quotient and chain rules), and
`getDomain()` / `getRange()` where they can be worked out exactly; otherwise they throw
`UnsupportedOperationException`.

`MultivariateDerivatives` gives the gradient (a `RealVector`), the Jacobian and the Hessian (each a
`Matrix`) and the directional derivative. `MultivariateIntegrals` integrates numerically over a
box, with iterated adaptive Simpson's rule:

```java
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateDerivatives;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateIntegrals;

List<Variable> xAndY = List.of(x, y);
MultivariateDerivatives.gradient(g, xAndY, RealVector.of(1, 2));     // (4.0, 3.0)
MultivariateDerivatives.hessian(f, xAndY, RealVector.of(0, 0));      // [[0.0, 1.0], [1.0, 0.0]]
MultivariateDerivatives.directionalDerivative(g, xAndY, RealVector.of(1, 2), RealVector.of(1, 1));
                                                                     // 4.9497… = 7 / √2
MultivariateIntegrals.doubleIntegral(xy, x, 0, 1, y, 0, 2);          // 1.0
MultivariateIntegrals.exactDoubleIntegral(Functions.parse("x^2 + y^2"), x, ExactNumber.ZERO, ExactNumber.ONE,
        y, ExactNumber.ZERO, ExactNumber.ONE);                       // Optional[2/3], for polynomials
```

`CriticalPoints` finds where the gradient of a function of two variables is zero inside a box,
and classifies each point with the second derivative test:

```java
import io.github.mjephter2.mathutils.calculus.multivariate.CriticalPoints;

// c(x, y) = x³ - 3x + y³ - 3y
CriticalPoints.find(c, x, y, -2, 2, -2, 2);
// (-1, -1) LOCAL_MAXIMUM, (-1, 1) SADDLE_POINT, (1, -1) SADDLE_POINT, (1, 1) LOCAL_MINIMUM
```

### Conic sections

Circles, ellipses, parabolas and hyperbolas can be built directly or read from their equation.
`shapeWithSteps` completes the square by hand with exact numbers, and `Intersections` finds
where lines and conics meet, with exact points:

```java
import io.github.mjephter2.mathutils.geometry.shapes.curves.ConicEquation;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Intersections;
import io.github.mjephter2.mathutils.geometry.shapes.curves.Line;
import io.github.mjephter2.mathutils.parser.Functions;

ConicEquation circle = Functions.parseConic("x^2 + y^2 - 2x - 6y = -8");
circle.kind();                         // CIRCLE
circle.shape();                        // Optional[(x - 1)^2 + (y - 3)^2 = 2]
circle.shapeWithSteps().steps();       // (x² - 2x + 1) + (y² - 6y + 9) = -8 + 1 + 9, ..., r = √2

Intersections.of(new Line(0, 1, 3), circle);    // (1 - √2, 3), (1 + √2, 3): where y = 3 meets it
Intersections.of(circle, Functions.parseConic("x^2 + y^2 = 4"));  // (0, 2), (6/5, 8/5)
```

Polar coordinates: `PolarPoint` converts between (r, θ) and (x, y), and `PolarCurve` is a curve
r = f(θ), with its points, the area it sweeps (½∫r² dθ) and its length:

```java
import io.github.mjephter2.mathutils.geometry.Point2D;
import io.github.mjephter2.mathutils.geometry.PolarPoint;
import io.github.mjephter2.mathutils.geometry.shapes.curves.PolarCurve;

PolarPoint.of(new Point2D(0, -2));                     // (2, 4.71238898038469): r = 2, θ = 3π/2
PolarCurve cardioid = new PolarCurve(Functions.parseUnivariate("1 + cos(θ)")); // or "1 + cos(theta)"
cardioid.area(0, 2 * Math.PI);                         // 4.712388980384691 (3π/2)
cardioid.arcLength(0, 2 * Math.PI);                    // 7.999999999999998 (8)
```

### Statistics

`DataSet` describes a list of numbers, `PairedData` a list of pairs, and both keep their answers
exact:

```java
import io.github.mjephter2.mathutils.statistics.DataSet;
import io.github.mjephter2.mathutils.statistics.PairedData;

DataSet data = DataSet.of(2, 4, 4, 5, 7, 9);
data.mean();                       // 31/6
data.median();                     // 9/2
data.sampleStandardDeviation();    // √222/6
data.meanWithSteps().steps();      // 2 + 4 + 4 + 5 + 7 + 9 = 31, then x̄ = 31/6

PairedData pairs = PairedData.of(new double[] {1, 2, 3, 4}, new double[] {2, 4, 5, 8});
pairs.regressionLine();            // y = (19/10)x, the best-fit line
pairs.correlation();               // 19√15/75
```

Distributions give probabilities, and `HypothesisTest` says whether a claim holds up:

```java
import io.github.mjephter2.mathutils.statistics.BinomialDistribution;
import io.github.mjephter2.mathutils.statistics.HypothesisTest;
import io.github.mjephter2.mathutils.statistics.NormalDistribution;

new BinomialDistribution(10, ExactNumber.fraction(1, 2)).probability(3);            // 15/128
new NormalDistribution(ExactNumber.of(100), ExactNumber.of(15)).probabilityAtMost(130); // 0.9772...

// 60 heads in 100 tosses: is the coin fair?
HypothesisTest test = HypothesisTest.ofProportion(60, 100, ExactNumber.fraction(1, 2),
        HypothesisTest.Alternative.DIFFERENT);
test.statistic();                  // 2
test.pValue();                     // 0.0455...
test.isSignificant(0.05);          // true
```

### Differential equations

`DifferentialEquation` reads an equation from text and solves it exactly, with constants C₁, C₂
or with starting values:

```java
import io.github.mjephter2.mathutils.differential.DifferentialEquation;
import io.github.mjephter2.mathutils.differential.DifferentialSystem;
import io.github.mjephter2.mathutils.differential.LaplaceTransform;

DifferentialEquation.parse("y'' + 3y' + 2y = 0").solve();        // y = C_1*e^(-x) + C_2*e^(-2*x)
DifferentialEquation.parse("y' = y(1 - y/10)").solve();          // y = 10/(1 + C*e^(-x)) or y = 0
DifferentialEquation.parse("y'' + 3y' + 2y = 0").solveWithSteps().steps();
                                   // r² + 3r + 2 = 0, then r = -1 and r = -2, then the answer

DifferentialSystem.parse("x' = y; y' = -x").solve();             // x = C_1*cos(t) + C_2*sin(t),
                                                                 // y = -C_1*sin(t) + C_2*cos(t)
LaplaceTransform.of("t e^(2t)");                                 // 1/(s - 2)^2
LaplaceTransform.inverse("1/(s^2 + 4)");                         // sin(2*t)/2
```

Equations with no formula for an answer can be followed numerically with `solveNumerically`.

### Roots and Taylor polynomials

`RootFinding` solves f(x) = 0 for a function of one variable with bisection, Newton's method
or Brent's method (`findRoot` uses Brent's method), and `rootsIn` lists every root in an
interval. `Extrema.localIn` lists the peaks and valleys (local maxima and minima) in an
interval, and `Shape` where a function rises and falls (`trendsIn`), where it bends up and down
(`bendsIn`) and its inflection points (`inflectionsIn`). `Asymptotes` finds the vertical asymptotes
in an interval (`verticalIn`) and the horizontal one at either end (`horizontalAt`), and `Limits`
the limit from one side of a point (`left`, `right`) and as x goes to -∞ or +∞ (`atInfinity`),
any of which may be infinite. `Jumps.in` lists where a function with ⌊x⌋ or ⌈x⌉ in it jumps, with
the heights just left and right of each jump and the value there. These look
at where the function is defined in the interval with `getDomain(Range)`, which also takes out the
gaps of tan, sec, cot and csc that `getDomain()` cannot list. `TaylorSeries` gives the Taylor polynomial
of a function of one variable as a `PolynomialFunction`, and `MultivariateTaylorSeries` that of a
function of several variables as a `MultivariatePolynomial`. `TaylorSeries.derivatives(f, n)` lists
f, f′, …, f⁽ⁿ⁾ while keeping each one small (a polynomial over a polynomial stays one), so high
degrees stay fast:

```java
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateTaylorSeries;
import io.github.mjephter2.mathutils.calculus.univariate.Asymptotes;
import io.github.mjephter2.mathutils.calculus.univariate.Extrema;
import io.github.mjephter2.mathutils.calculus.univariate.Jumps;
import io.github.mjephter2.mathutils.calculus.univariate.Limits;
import io.github.mjephter2.mathutils.calculus.univariate.Shape;
import io.github.mjephter2.mathutils.calculus.univariate.TaylorSeries;
import io.github.mjephter2.mathutils.calculus.univariate.roots.RootFinding;

// P(x) = x² - 2
RootFinding.findRoot(p, 0, 2);     // 1.41421356237…, √2 within the default tolerance 1e-12
RootFinding.newton(p, 1);          // 1.414213562373095
RootFinding.rootsIn(Functions.parseUnivariate("sin(x)"), -4, 4);   // [-3.14159…, 0.0, 3.14159…]
Extrema.localIn(Functions.parseUnivariate("x^3 - 3x"), -3, 3);     // a maximum at (-1, 2), a minimum at (1, -2)
Shape.trendsIn(Functions.parseUnivariate("x^3 - 3x"), -3, 3);      // rising on [-3, -1], falling on [-1, 1], rising on [1, 3]
Shape.inflectionsIn(Functions.parseUnivariate("x^3 - 3x"), -3, 3); // [0.0]: bends down before 0, up after it
Jumps.in(Functions.parseUnivariate("floor(x)"), 0.5, 1.5);          // one at x = 1: left 0.0, value 1.0, right 1.0
Asymptotes.verticalIn(Functions.parseUnivariate("(2x + 1)/(x - 3)"), -10, 10);          // [3.0]
Asymptotes.horizontalAt(Functions.parseUnivariate("(2x + 1)/(x - 3)"), Asymptotes.End.RIGHT); // 2.0
Asymptotes.verticalIn(Functions.parseUnivariate("tan(x)"), -4, 4);                      // [-1.5707…, 1.5707…]
Limits.left(Functions.parseUnivariate("1/x"), 0);                                        // -Infinity
Limits.right(Functions.parseUnivariate("abs(x)/x"), 0);                                  // 1.0
Limits.atInfinity(Functions.parseUnivariate("e^x"), Asymptotes.End.RIGHT);               // Infinity
Functions.parseUnivariate("tan(x)").getDomain(Range.closed(0, 4));                      // [0, π/2) ∪ (π/2, 4]

TaylorSeries.taylorPolynomial(sinU, 0, 5);                                   // 0.0083u⁵ - 0.1667u³ + u
TaylorSeries.derivatives(Functions.parseUnivariate("1/(1 - x)"), 20).get(20);  // 20!/(1 - x)²¹, expanded
MultivariateTaylorSeries.taylorPolynomial(f, xAndY, RealVector.of(0, 0), 2); // x·y, for sin(x·y)
```

## Upgrading from 0.7

1.0.0 settles the API, so some names change:

- `models` is gone from package names: `calculus.univariate.models.functions` is now
  `calculus.univariate.functions`, and so on. Multivariate polynomials and constants are in
  `calculus.multivariate.functions`.
- The univariate `Function` interface is now `UnivariateFunction`.
- Multivariate classes have a `Multivariate` prefix: `MultivariatePolynomial`,
  `MultivariatePolynomialTerm` and `MultivariateConstant`. Both implement `MultivariateFunction`
  directly; the abstract base class is gone.
- `linalg.Vector` is now `RealVector`, so it no longer clashes with `java.util.Vector`.
- `calculus.TaylorSeries` is split: `calculus.univariate.TaylorSeries` for one variable and
  `calculus.multivariate.MultivariateTaylorSeries` for several.
- `Range` is a plain interval with `double` bounds. Its helpers that worked on `List<Range>`
  (`union`, `intersection`, `allExcept`, `rangeExcept`, `fromBounds`, `supremum`, `infimum`) and
  `merge` and `toList` are gone: use `RealSet` (`RealSet.of(ranges)`, `union`, `intersection`,
  `complement`, `difference`, `supremum`, `infimum`).
- `solve()` returns its answer and leaves the equation unchanged. For equations it returns an
  `EquationSolution`: `roots()` maps each root to its multiplicity, `intervals()` is where every
  x solves it (it was a `Range` mapped to -1), and `solutionSet()` is all of them as a `RealSet`.
  For inequalities it returns the `RealSet`. `getSolutions()`, `getSolution()` and
  `solutionRangeToDouble()` are gone.
- `UnivariateFunction.evaluate` takes one `double` instead of `Double...`. A constant gives
  its value at any x, so `constant.evaluate()` becomes `constant.evaluate(0)`.
- `deepCopy(name)` is now `withName(name)`. Functions cannot be changed, so the renamed copy
  shares its parts. `PolynomialTerm.deepCopy()` is gone: a term can be used as it is.
- Univariate functions no longer carry an indefinite-integral flag: `isIndefiniteIntegral()`, the
  `boolean` constructor arguments and `PolynomialFunction.toString(boolean)` are gone. `integral()`
  returns the antiderivative, printed without `+ C`.
- The sample-function statics `defaultFunc()` and `defaultFunction()` are gone; build the function
  you need with its builder or constructor. `ConstantFunction.zeroFunction()` stays.
- `printBody()` is now `formula()`, and `printFunc()` is replaced by `toString()`, which every
  univariate function now overrides (`f(x) = x² + 1`; a constant prints as `c() = 2`).
- `PolynomialFunction.divideBy` returns a `PolynomialDivision` with `quotient()` and
  `remainder()`, and `factor()` returns a `Map` that cannot be changed.
- The library no longer uses Lombok, and its module no longer reads `lombok`. Builders, getters
  and null checks work as before; builders no longer override `toString()`.
- Multivariate polynomials and constants no longer carry an indefinite-integral flag, so their
  constructors lose the `boolean` argument: `new MultivariatePolynomial(name, variables, terms)`
  and `new MultivariateConstant(value, name)`. `getFunctionType()` is gone. Their arithmetic takes
  the same type: a polynomial adds, subtracts and multiplies polynomials and divides by a
  polynomial or a `MultivariateConstant`; a constant works with constants. `getValue()` returns
  `double`. `MultivariatePolynomialTerm.defaultPolynomialTerm()` is gone.
- Classes the library does not extend are `final`. `LogFunction`, `LogEquation`,
  `RadicalFunction`, `PolynomialEquation` and `Rectangle` stay open.
- `PolynomialFunction.runDescartesRuleOfSign()` is now `descartesSignChanges()`, and
  `degExists` is gone. `MultivariatePolynomialTerm.verifyCompleteInputValues` is no longer public,
  and `MultivariatePolynomialTerm.evaluate` returns `double`.
- `Triangle` copies the sides it is given, and `sides()` and `angles()` return copies.
- `Equation.print()` and `Inequality.printInequality()` are replaced by `toString()`.
- Univariate functions that compare by value (constants, logarithms, exponentials, rational,
  absolute-value, product and sum functions) now have a matching `hashCode`, so equal functions
  work as `HashSet` elements and `HashMap` keys. `equals(null)` returns `false` instead of
  throwing.
- Multivariate polynomials print like `x^2 + 2xy - 3` instead of `x^2.0 + (2.0 * x^1.0 * y^1.0)`,
  and `MultivariatePolynomial.formula()` gives that text without the name.

## Upgrading from 0.2

0.3.0 cleans up the API before 1.0, so some code needs changes:

- `Variable` and `Range` moved to `io.github.mjephter2.mathutils.core`.
- `Range` is immutable and rejects empty or invalid bounds; `deepCopy()` is gone.
- Domains, ranges and inequality solutions are a `RealSet` instead of a `List<Range>`.
  Use `getIntervals()` for the list of intervals.
- Multivariate functions are immutable: `simplify()` returns a new function,
  `substract` is now `subtract`, `getVariableSet()` is now `getVariables()`,
  and `evaluate` returns `double`.
- Every function implements `calculus.MultivariateFunction`.
- `NumberUtils.gcd` and `isWhole` are now `core.NumberTheory.gcd(double...)` and `NumberTheory.isWhole`.
- The other helpers in `calculus.univariate.utils` moved to `internal` and are no longer public API.

## Packages

All code lives under `io.github.mjephter2.mathutils`:

| Package | Contents |
| --- | --- |
| `core` | Shared building blocks: `Variable`, `Range` (an interval), `RealSet` (a set of real numbers), `ComplexNumber` (a + bi), `Combinatorics` (factorials, n choose k, permutations) and `NumberTheory` (gcd, lcm, primes) and `NumberStrings` (arithmetic on numbers written as strings) |
| `sets` | Set theory: `FiniteSet`, `MathSet` (the operations every set shares), `OrderedPair`, `Tuple`, and relations (`FiniteRelation`, `EquivalenceRelation`, `PartialOrder`) |
| `linalg` | Linear algebra: `RealVector`, `Matrix` (with eigenvalues, `Eigenspace` and `Diagonalization`), `LUDecomposition` and `LinearSystem` |
| `calculus` | `MultivariateFunction`, the common type of every function |
| `calculus.univariate` | Single-variable functions (`UnivariateFunction`), equations, inequalities, `TaylorSeries`, `Extrema`, `Shape`, `Jumps`, `Asymptotes` and `Limits` |
| `calculus.univariate.roots` | `RootFinding`: bisection, Newton's method, Brent's method and every root in an interval |
| `calculus.multivariate` | Functions of several variables: polynomials (`MultivariatePolynomial`), `MultivariateFunctions` (building and combining functions), `MultivariateDerivatives`, `MultivariateIntegrals`, `MultivariateTaylorSeries` and `CriticalPoints` |
| `calculus.multivariate.combinations` | `CombinedFunction` (sums, differences, products, quotients) and `ComposedFunction` |
| `parser` | Reading math written as text: `Functions` (text to functions, equations and inequalities), `ExpressionParser`, `Expression` (the syntax tree) and `ExpressionPrinter` |
| `geometry` | Points (`Point2D`, `ExactPoint`, `PolarPoint`) and shapes such as triangles and rectangles |
| `geometry.shapes.curves` | Conic sections (`Circle`, `Ellipse`, `Parabola`, `Hyperbola`), `ConicEquation`, `Line`, `Intersections` and `PolarCurve` |
| `statistics` | `DataSet`, `PairedData`, `RegressionLine`, probability distributions (binomial, Poisson, normal, Student's t and more) and `HypothesisTest` |
| `differential` | Differential equations: `DifferentialEquation`, `DifferentialSystem`, `LaplaceTransform` and `NumericSolution` |
| `steps` | Step-by-step solutions: `Solution`, `Step` and `Explanations` |
| `internal` | Helpers used by the library itself; not part of the public API and may change in any release |

## Building

```bash
mvn verify
```

This runs the tests and writes a JaCoCo (Java Code Coverage) report to
`target/site/jacoco/index.html`. The build fails if line or branch coverage drops below
the minimums set by `coverage.minimum.lines` and `coverage.minimum.branches` in `pom.xml`.
It also fails if a public or protected class or member is missing its Javadoc, or if a Javadoc
comment is broken, and if the public API is no longer compatible with the 1.0.0 release (see
[RELEASING.md](RELEASING.md#api-compatibility-check)).

## Releasing

See [RELEASING.md](RELEASING.md).

## License

[MIT](LICENSE)
