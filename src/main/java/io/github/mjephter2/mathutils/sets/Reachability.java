package io.github.mjephter2.mathutils.sets;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Finds, for each element of a relation on one set, every element that can be reached from it by
 * following one or more pairs.
 *
 * <p>Elements that can reach each other form a group, and all of them reach the same elements. So
 * the work is done once per group: Tarjan's algorithm finds the groups, each after every group it
 * leads to, and a group reaches the groups its pairs lead to and all that those reach.
 */
final class Reachability<T> {

    private static final int UNSEEN = -1;

    private final List<T> elements;
    /** For each element's position, the positions it is related to. */
    private final int[][] next;

    /** The group of each position, or UNSEEN until its group is complete. */
    private final int[] groupOf;
    private final List<int[]> groups = new ArrayList<>();

    private Reachability(final FiniteRelation<T, T> relation) {
        this.elements = new ArrayList<>(relation.source().toSet());
        final Map<T, Integer> positions = new HashMap<>();
        this.elements.forEach(element -> positions.put(element, positions.size()));
        this.next = new int[this.elements.size()][];
        for (int i = 0; i < this.next.length; i++) {
            this.next[i] = relation.imageOf(this.elements.get(i)).stream().mapToInt(positions::get).toArray();
        }
        this.groupOf = new int[this.next.length];
        Arrays.fill(this.groupOf, UNSEEN);
    }

    /**
     * {@return for each element of the set, the elements that can be reached from it, possibly none, in the
     * order of the set}
     * @param relation a relation on one set
     * @param <T> the type of the elements
     */
    static <T> Map<T, FiniteSet<T>> of(final FiniteRelation<T, T> relation) {
        return new Reachability<>(relation).reached();
    }

    private Map<T, FiniteSet<T>> reached() {
        this.findGroups();
        final List<Set<Integer>> reachedGroups = new ArrayList<>();
        final Map<T, FiniteSet<T>> reached = new LinkedHashMap<>();
        for (int group = 0; group < this.groups.size(); group++) {
            final Set<Integer> reachedGroup = this.groupsReachedFrom(group, reachedGroups);
            reachedGroups.add(reachedGroup);
            final FiniteSet<T> image = this.elementsOf(reachedGroup);
            for (final int member : this.groups.get(group)) {
                reached.put(this.elements.get(member), image);
            }
        }
        return reached;
    }

    /**
     * {@return the groups a group reaches} The groups it leads to are taken from the latest one found
     * down: a later group can lead to an earlier one but never the other way, so those that are
     * already reached can be skipped.
     */
    private Set<Integer> groupsReachedFrom(final int group, final List<Set<Integer>> reachedGroups) {
        final Set<Integer> direct = new TreeSet<>(Collections.reverseOrder());
        for (final int member : this.groups.get(group)) {
            for (final int target : this.next[member]) {
                direct.add(this.groupOf[target]);
            }
        }
        final Set<Integer> reached = new HashSet<>();
        for (final int target : direct) {
            // Only a group with a pair inside it is here itself, and its own set is not made yet
            if (reached.add(target) && target != group) {
                reached.addAll(reachedGroups.get(target));
            }
        }
        return reached;
    }

    private FiniteSet<T> elementsOf(final Set<Integer> reachedGroups) {
        return FiniteSet.of(reachedGroups.stream().flatMapToInt(group -> Arrays.stream(this.groups.get(group)))
                .sorted().mapToObj(this.elements::get).toList());
    }

    /** Tarjan's algorithm, with its own stack so that a long chain cannot overflow the call stack. */
    private void findGroups() {
        final int size = this.next.length;
        final int[] found = new int[size];
        Arrays.fill(found, UNSEEN);
        // The earliest found position that each one is known to reach among those without a group
        final int[] earliest = new int[size];
        final int[] followed = new int[size];
        final Deque<Integer> path = new ArrayDeque<>();
        final Deque<Integer> waiting = new ArrayDeque<>();
        int count = 0;
        for (int start = 0; start < size; start++) {
            if (found[start] != UNSEEN) {
                continue;
            }
            path.push(start);
            while (!path.isEmpty()) {
                final int at = path.peek();
                if (found[at] == UNSEEN) {
                    found[at] = count;
                    earliest[at] = count++;
                    waiting.push(at);
                }
                if (followed[at] < this.next[at].length) {
                    final int target = this.next[at][followed[at]++];
                    if (found[target] == UNSEEN) {
                        path.push(target);
                    } else if (this.groupOf[target] == UNSEEN) {
                        earliest[at] = Math.min(earliest[at], found[target]);
                    }
                    continue;
                }
                path.pop();
                if (!path.isEmpty()) {
                    earliest[path.peek()] = Math.min(earliest[path.peek()], earliest[at]);
                }
                if (earliest[at] == found[at]) {
                    this.closeGroup(at, waiting);
                }
            }
        }
    }

    /** Makes a group of the waiting positions down to the first one found of them. */
    private void closeGroup(final int first, final Deque<Integer> waiting) {
        final List<Integer> members = new ArrayList<>();
        int member;
        do {
            member = waiting.pop();
            this.groupOf[member] = this.groups.size();
            members.add(member);
        } while (member != first);
        this.groups.add(members.stream().mapToInt(Integer::intValue).toArray());
    }
}
