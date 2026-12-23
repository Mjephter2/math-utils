package io.github.mjephter2.mathutils.sets;

import io.github.mjephter2.mathutils.internal.SetLatex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Shows the work behind the answers of a {@link FiniteRelation}. A property that does not hold is
 * shown to fail by the first elements that break it. Long lists are written with dots.
 */
final class RelationSteps {

    private static final String IN = " \\in R";
    private static final String NOT_IN = " \\notin R";

    private RelationSteps() {
    }

    /** {@return whether the relation is reflexive, with the reason} */
    static <T> Solution<Boolean> reflexive(final FiniteRelation<T, T> relation) {
        if (relation.isReflexive()) {
            final List<T> elements = new ArrayList<>(relation.source().toSet());
            return holds("relation.reflexive", elements.isEmpty() ? ""
                    : SetLatex.shortened(elements, a -> pair(a, a)) + IN);
        }
        final T a = first(relation.source().filter(element -> !relation.relates(element, element)));
        return fails("relation.notReflexive", pair(a, a) + NOT_IN, "a", a);
    }

    /** {@return whether the relation is irreflexive, with the reason} */
    static <T> Solution<Boolean> irreflexive(final FiniteRelation<T, T> relation) {
        if (relation.isIrreflexive()) {
            return holds("relation.irreflexive", "");
        }
        final T a = first(relation.source().filter(element -> relation.relates(element, element)));
        return fails("relation.notIrreflexive", pair(a, a) + IN, "a", a);
    }

    /** {@return whether the relation is symmetric, with the reason} */
    static <T> Solution<Boolean> symmetric(final FiniteRelation<T, T> relation) {
        if (relation.isSymmetric()) {
            return holds("relation.symmetric", "");
        }
        final OrderedPair<T, T> found = firstPair(relation.difference(relation.inverse()));
        final T a = found.first();
        final T b = found.second();
        return fails("relation.notSymmetric", pair(a, b) + IN + ", \\quad " + pair(b, a) + NOT_IN, "a", a, "b", b);
    }

    /** {@return whether the relation is antisymmetric, with the reason} */
    static <T> Solution<Boolean> antisymmetric(final FiniteRelation<T, T> relation) {
        if (relation.isAntisymmetric()) {
            return holds("relation.antisymmetric", "");
        }
        final OrderedPair<T, T> found = firstPair(relation.intersection(relation.inverse())
                .difference(FiniteRelation.identity(relation.source())));
        final T a = found.first();
        final T b = found.second();
        return fails("relation.notAntisymmetric", pair(a, b) + IN + ", \\quad " + pair(b, a) + IN, "a", a, "b", b);
    }

    /** {@return whether the relation is transitive, with the reason} */
    static <T> Solution<Boolean> transitive(final FiniteRelation<T, T> relation) {
        if (relation.isTransitive()) {
            return holds("relation.transitive", "");
        }
        final OrderedPair<T, T> found = firstPair(relation.andThen(relation).difference(relation));
        final T a = found.first();
        final T c = found.second();
        final T b = first(relation.imageOf(a).filter(between -> relation.relates(between, c)));
        return fails("relation.notTransitive", pair(a, b) + IN + ", \\quad " + pair(b, c) + IN + ", \\quad "
                + pair(a, c) + NOT_IN, "a", a, "b", b, "c", c);
    }

    /** {@return whether the relation is connected, with the reason} */
    static <T> Solution<Boolean> connected(final FiniteRelation<T, T> relation) {
        if (relation.isConnected()) {
            return holds("relation.connected", "");
        }
        final OrderedPair<T, T> found = firstPair(
                relation.union(relation.inverse()).union(FiniteRelation.identity(relation.source())).complement());
        final T a = found.first();
        final T b = found.second();
        return fails("relation.notConnected", pair(a, b) + NOT_IN + ", \\quad " + pair(b, a) + NOT_IN, "a", a, "b", b);
    }

    /** {@return whether every element of the source is related to something, with the reason} */
    static <A, B> Solution<Boolean> total(final FiniteRelation<A, B> relation) {
        if (relation.isTotal()) {
            return holds("relation.total", "");
        }
        final A a = first(relation.source().difference(relation.domain()));
        return fails("relation.notTotal", "", "a", a);
    }

    /** {@return whether no element is related to more than one, with the reason} */
    static <A, B> Solution<Boolean> partialFunction(final FiniteRelation<A, B> relation) {
        if (relation.isPartialFunction()) {
            return holds("relation.partialFunction", "");
        }
        final A a = first(relation.source().filter(element -> relation.imageOf(element).cardinality() > 1));
        final List<B> values = new ArrayList<>(relation.imageOf(a).toSet());
        return fails("relation.notPartialFunction", pair(a, values.get(0)) + IN + ", \\quad " + pair(a, values.get(1)) + IN,
                "a", a, "b", values.get(0), "c", values.get(1));
    }

    /** {@return whether no two elements are related to the same one, with the reason} */
    static <A, B> Solution<Boolean> injective(final FiniteRelation<A, B> relation) {
        if (relation.isInjective()) {
            return holds("relation.injective", "");
        }
        final FiniteRelation<B, A> inverse = relation.inverse();
        final B c = first(relation.target().filter(element -> inverse.imageOf(element).cardinality() > 1));
        final List<A> from = new ArrayList<>(inverse.imageOf(c).toSet());
        return fails("relation.notInjective", pair(from.get(0), c) + IN + ", \\quad " + pair(from.get(1), c) + IN,
                "a", from.get(0), "b", from.get(1), "c", c);
    }

    /** {@return whether something is related to each element of the target, with the reason} */
    static <A, B> Solution<Boolean> surjective(final FiniteRelation<A, B> relation) {
        if (relation.isSurjective()) {
            return holds("relation.surjective", "");
        }
        return fails("relation.notSurjective", "", "b", first(relation.target().difference(relation.range())));
    }

    /** {@return whether every one of some properties holds, with the steps of each up to the first that fails} */
    static Solution<Boolean> all(final List<Supplier<Solution<Boolean>>> properties) {
        final List<Step> steps = new ArrayList<>();
        for (final Supplier<Solution<Boolean>> property : properties) {
            final Solution<Boolean> solution = property.get();
            steps.addAll(solution.steps());
            if (!solution.result()) {
                return new Solution<>(false, steps);
            }
        }
        return new Solution<>(true, steps);
    }

    /** {@return the composition with a step for each element it starts at} */
    static <A, B, C> Solution<FiniteRelation<A, C>> composition(final FiniteRelation<A, B> first,
                                                                final FiniteRelation<B, C> second) {
        final FiniteRelation<A, C> composition = first.andThen(second);
        final List<Step> steps = new ArrayList<>();
        for (final A a : first.domain().stream().limit(SetLatex.LONGEST_LIST).toList()) {
            steps.add(Step.of("relation.follow", SetLatex.of(a) + " \\to " + set(first.imageOf(a)) + " \\to "
                    + set(composition.imageOf(a)), Map.of("a", a.toString())));
        }
        steps.add(Step.of("relation.composition", "S \\circ R = " + relation(composition)));
        return new Solution<>(composition, steps);
    }

    /** {@return the transitive closure with a step for each round of following pairs} */
    static <T> Solution<FiniteRelation<T, T>> transitiveClosure(final FiniteRelation<T, T> relation) {
        final FiniteRelation<T, T> closure = relation.transitiveClosure();
        final List<Step> steps = new ArrayList<>();
        FiniteRelation<T, T> known = relation;
        while (known.cardinality() < closure.cardinality()) {
            final FiniteRelation<T, T> added = known.andThen(known).difference(known);
            steps.add(Step.of("relation.addPairs", pairs(added), Map.of("count", Long.toString(added.cardinality()))));
            known = known.union(added);
        }
        steps.add(Step.of(steps.isEmpty() ? "relation.closedAlready" : "relation.closed", "R^{+} = " + relation(closure)));
        return new Solution<>(closure, steps);
    }

    /** {@return the classes with a step for each one, up to the longest list shown} */
    static <T> Solution<FiniteSet<FiniteSet<T>>> classes(final EquivalenceRelation<T> equivalence) {
        final FiniteSet<FiniteSet<T>> classes = equivalence.classes();
        final List<Step> steps = new ArrayList<>();
        for (final FiniteSet<T> members : classes.stream().limit(SetLatex.LONGEST_LIST).toList()) {
            final T a = first(members);
            steps.add(Step.of("relation.class", "\\left[" + SetLatex.of(a) + "\\right] = " + set(members),
                    Map.of("a", a.toString())));
        }
        steps.add(Step.of("relation.partition", SetLatex.braces(
                SetLatex.shortened(new ArrayList<>(classes.toSet()), RelationSteps::set)),
                Map.of("count", Integer.toString(classes.cardinality()))));
        return new Solution<>(classes, steps);
    }

    private static Solution<Boolean> holds(final String rule, final String latex) {
        return Solution.of(true, Step.of(rule, latex));
    }

    private static Solution<Boolean> fails(final String rule, final String latex, final Object... namesAndValues) {
        final Map<String, String> values = new HashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put((String) namesAndValues[i], namesAndValues[i + 1].toString());
        }
        return Solution.of(false, Step.of(rule, latex, values));
    }

    private static <T> T first(final FiniteSet<T> set) {
        return set.iterator().next();
    }

    private static <T> OrderedPair<T, T> firstPair(final FiniteRelation<T, T> relation) {
        final T a = first(relation.domain());
        return new OrderedPair<>(a, first(relation.imageOf(a)));
    }

    private static String pair(final Object first, final Object second) {
        return new OrderedPair<>(first, second).toLatex();
    }

    private static String set(final FiniteSet<?> set) {
        return SetLatex.braces(SetLatex.shortened(new ArrayList<>(set.toSet()), SetLatex::of));
    }

    private static String relation(final FiniteRelation<?, ?> relation) {
        return SetLatex.braces(pairs(relation));
    }

    /** {@return the pairs with commas between them, or dots for those in the middle of many} */
    private static String pairs(final FiniteRelation<?, ?> relation) {
        return SetLatex.shortened(relation.pairList(), OrderedPair::toLatex);
    }
}
