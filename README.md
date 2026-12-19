# math-utils
![workflow badge](https://github.com/mjephter2/math-utils/actions/workflows/pipeline.yml/badge.svg)
![line coverage](https://raw.githubusercontent.com/Mjephter2/math-utils/badges/jacoco.svg)
![branch coverage](https://raw.githubusercontent.com/Mjephter2/math-utils/badges/branches.svg)

Java library for mathematical computation: evaluating functions, solving equations and
inequalities, derivatives and integrals, set theory, and counting and primes.

## Requirements

Java 17 or newer.

## Installation

Add this to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.mjephter2</groupId>
    <artifactId>math-utils</artifactId>
    <version>0.4.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'io.github.mjephter2:math-utils:0.4.0'
```

## Quick example

```java
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;

import java.util.LinkedList;
import java.util.List;

List<PolynomialTerm> terms = new LinkedList<>(List.of(
        new PolynomialTerm(1, "x", 2),
        new PolynomialTerm(-3, "x", 0)));

PolynomialFunction p = new PolynomialFunction(terms, "P", "x");   // P(x) = x² - 3

double value = p.evaluate(2.0); // 1.0
```

### Sets

```java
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
NumberStrings.normalize("+007.50");                        // "7.5"
NumberStrings.isPrime("170141183460469231731687303715884105727"); // true, 2^127 - 1
```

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
| `core` | Shared building blocks: `Variable`, `Range` (an interval), `RealSet` (a set of real numbers), `Combinatorics` (factorials, n choose k, permutations) and `NumberTheory` (gcd, lcm, primes) and `NumberStrings` (arithmetic on numbers written as strings) |
| `sets` | Set theory: `FiniteSet`, `MathSet` (the operations every set shares), `OrderedPair` and `Tuple` |
| `calculus` | `MultivariateFunction`, the common type of every function |
| `calculus.univariate` | Single-variable functions, equations and inequalities |
| `calculus.multivariate` | Multi-variable functions (early stage) |
| `geometry` | Shapes such as circles, triangles and rectangles |
| `internal` | Helpers used by the library itself; not part of the public API and may change in any release |

## Building

```bash
mvn verify
```

This runs the tests and writes a JaCoCo (Java Code Coverage) report to
`target/site/jacoco/index.html`. The build fails if line or branch coverage drops below
the minimums set by `coverage.minimum.lines` and `coverage.minimum.branches` in `pom.xml`.

## Releasing

See [RELEASING.md](RELEASING.md).

## License

[MIT](LICENSE)
