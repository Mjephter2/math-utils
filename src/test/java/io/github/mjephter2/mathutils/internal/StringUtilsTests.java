package io.github.mjephter2.mathutils.internal;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class StringUtilsTests {

    @Test
    public void trim_leading_plus_tests() {
        final String str0 = "";
        final String str1 = "+ 3x²";
        final String str2 = "3x²";
        final String str3 = "3x² + 2x + 1";
        final String str4 = "+ 3x² + 2x + 1";
        final String str5 = "+ 3x² + 2x + 1 +";
        final String str6 = "+ 3x² + 2x + 1 + +";
        final String str7 = "+ 3x² + 2x + 1 + + +";

        assertEquals("", StringUtils.trimTrailingLeadingPlus(str0));
        assertEquals("3x²", StringUtils.trimTrailingLeadingPlus(str1));
        assertEquals("3x²", StringUtils.trimTrailingLeadingPlus(str2));
        assertEquals("3x² + 2x + 1", StringUtils.trimTrailingLeadingPlus(str3));
        assertEquals("3x² + 2x + 1", StringUtils.trimTrailingLeadingPlus(str4));
        assertEquals("3x² + 2x + 1", StringUtils.trimTrailingLeadingPlus(str5));
        assertEquals("3x² + 2x + 1", StringUtils.trimTrailingLeadingPlus(str6));
        assertEquals("3x² + 2x + 1", StringUtils.trimTrailingLeadingPlus(str7));
    }

    @Test
    public void join_puts_the_delimiter_between_parts_inside_the_prefix_and_suffix() {
        assertEquals("{1, 2, 3}", StringUtils.join(List.of("1", "2", "3"), ", ", "{", "}"));
        assertEquals("(a)", StringUtils.join(List.of("a"), ", ", "(", ")"));
        assertEquals("[]", StringUtils.join(List.of(), ", ", "[", "]"));
        assertEquals("a ∪ b", StringUtils.join(List.of("a", "b"), " ∪ ", "", ""));
        assertEquals("ab", StringUtils.join(List.of("a", "b"), "", "", ""));
        assertEquals(", ", StringUtils.join(List.of("", ""), ", ", "", ""));
    }

    @Test
    public void number_leaves_out_the_point_of_whole_numbers() {
        assertEquals("2", StringUtils.number(2.0));
        assertEquals("-3", StringUtils.number(-3.0));
        assertEquals("0", StringUtils.number(0.0));
        assertEquals("0", StringUtils.number(-0.0));
        assertEquals("999999999999999", StringUtils.number(999_999_999_999_999.0));
    }

    @Test
    public void number_writes_other_numbers_as_java_does() {
        assertEquals("2.5", StringUtils.number(2.5));
        assertEquals("-0.1", StringUtils.number(-0.1));
        assertEquals("1.0E15", StringUtils.number(1e15));
        assertEquals("Infinity", StringUtils.number(Double.POSITIVE_INFINITY));
        assertEquals("NaN", StringUtils.number(Double.NaN));
    }

    @Test
    public void joining_matches_collectors_joining() {
        final List<List<String>> inputs = List.of(List.of(), List.of("x"), List.of("x", "y"), List.of("1", "", "3"));
        for (final List<String> input : inputs) {
            assertEquals(input.stream().collect(Collectors.joining(", ", "{", "}")),
                    input.stream().collect(StringUtils.joining(", ", "{", "}")));
            assertEquals(input.stream().collect(Collectors.joining(" + ")),
                    input.stream().collect(StringUtils.joining(" + ")));
        }
    }

    @Test
    public void joining_keeps_the_order_of_a_parallel_stream() {
        final List<String> numbers = IntStream.range(0, 10_000).mapToObj(Integer::toString).toList();
        assertEquals(String.join(",", numbers), numbers.parallelStream().collect(StringUtils.joining(",")));
    }

    @Test
    public void joining_handles_a_large_input() {
        final String joined = Stream.generate(() -> "ab").limit(1_000_000).collect(StringUtils.joining("-", "<", ">"));
        assertEquals(2 + 2 * 1_000_000 + 999_999, joined.length());
        assertEquals("<ab-ab", joined.substring(0, 6));
        assertEquals("ab-ab>", joined.substring(joined.length() - 6));
    }
}
