# math-utils
![workflow badge](https://github.com/mjephter2/math-utils/actions/workflows/pipeline.yml/badge.svg)
![line coverage](https://raw.githubusercontent.com/Mjephter2/math-utils/badges/jacoco.svg)
![branch coverage](https://raw.githubusercontent.com/Mjephter2/math-utils/badges/branches.svg)

Java library for mathematical computation: evaluating functions, solving equations and
inequalities, derivatives and integrals, with plans to grow into set theory.

## Requirements

Java 17 or newer.

## Installation

Add this to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.mjephter2</groupId>
    <artifactId>math-utils</artifactId>
    <version>0.3.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'io.github.mjephter2:math-utils:0.3.0'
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
| `core` | Shared building blocks: `Variable`, `Range` (an interval), `RealSet` (a set of real numbers) and `NumberTheory` (gcd) |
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
