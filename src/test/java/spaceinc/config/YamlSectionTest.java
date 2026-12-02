package spaceinc.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class YamlSectionTest {
    private static final String VALUES = """
        word: hello
        blank: "  "
        whole: 7
        fraction: 2.5
        negative: -1
        zero: 0
        nothing:
        words: [a, b]
        mixed: [a, 3]
        colour: [1, 0.5, 0]
        odd: [1, two, 3]
        child: { name: inner }
        rows:
          - { id: first }
          - { id: second }
        plain: [1]
        named:
          B: { n: 2 }
          A: { n: 1 }
        switches:
          ON: { n: 1 }
        """;

    private final YamlSection values = EconomyYaml.section(VALUES);

    @Test
    void readsTextAndNumbers() {
        assertEquals("hello", values.text("word"));
        assertEquals(7, values.wholeNumber("whole", 7));
        assertEquals(2.5, values.positiveNumber("fraction"));
        assertEquals(7.0, values.positiveNumber("whole"));
        assertEquals(-1.0, values.optionalNumber("negative", 9.0));
    }

    @Test
    void aMissingOrEmptyKeyCountsAsNotThere() {
        assertTrue(values.has("zero"));
        assertFalse(values.has("nothing") || values.has("absent"));
        assertEquals(9.0, values.optionalNumber("absent", 9.0));
        assertEquals(8.0, values.optionalNumber("nothing", 8.0));
    }

    @Test
    void readsListsAndBlocks() {
        assertEquals(List.of("a", "b"), values.texts("words"));
        assertArrayEquals(new float[]{1f, 0.5f, 0f}, values.numbers("colour", 3));
        assertEquals("inner", values.block("child").text("name"));
        assertEquals(List.of("first", "second"), values.blocks("rows").stream().map(r -> r.text("id")).toList());
    }

    @Test
    void namedBlocksKeepTheOrderOfTheFile() {
        assertEquals(List.of("B", "A"), List.copyOf(values.namedBlocks("named").keySet()));
        assertEquals(1, values.namedBlocks("named").get("A").wholeNumber("n", 0));
    }

    static Stream<Arguments> mistakes() {
        return Stream.of(
            mistake(v -> v.text("absent"), "absent is missing"),
            mistake(v -> v.text("nothing"), "nothing is missing"),
            mistake(v -> v.text("whole"), "whole must be text"),
            mistake(v -> v.text("blank"), "blank must be text"),
            mistake(v -> v.positiveNumber("zero"), "zero must be a number above 0"),
            mistake(v -> v.positiveNumber("word"), "word must be a number above 0"),
            mistake(v -> v.optionalNumber("word", 1), "word must be a number"),
            mistake(v -> v.wholeNumber("fraction", 0), "fraction must be a whole number of at least 0"),
            mistake(v -> v.wholeNumber("zero", 1), "zero must be a whole number of at least 1"),
            mistake(v -> v.texts("word"), "word must be a list"),
            mistake(v -> v.texts("mixed"), "mixed must list text; put 3 in quotes"),
            mistake(v -> v.numbers("colour", 2), "colour must list 2 numbers"),
            mistake(v -> v.numbers("odd", 3), "odd must list 3 numbers"),
            mistake(v -> v.block("word"), "word must be a block of key: value pairs"),
            mistake(v -> v.blocks("plain"), "plain[0] must be a block of key: value pairs"),
            mistake(v -> v.namedBlocks("words"), "words must be a block of key: value pairs"),
            mistake(v -> v.namedBlocks("child"), "child.name must be a block of key: value pairs"),
            mistake(v -> v.namedBlocks("switches"), "switches.true is not read as text; put the key in quotes"),
            mistake(v -> v.block("child").text("absent"), "child.absent is missing"),
            mistake(v -> v.blocks("rows").get(1).text("absent"), "rows[1].absent is missing"));
    }

    private static Arguments mistake(Consumer<YamlSection> read, String complaint) {
        return arguments(read, complaint);
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("mistakes")
    void aMistakeIsReportedWithThePathThatFailed(Consumer<YamlSection> read, String complaint) {
        String message = assertThrows(IllegalStateException.class, () -> read.accept(values)).getMessage();

        assertTrue(message.startsWith("/economy-test-") && message.endsWith(".yaml." + complaint), message);
    }

    @Test
    void aMissingFileIsReportedByName() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
            () -> YamlSection.fromResource("/config/no-such-file.yaml"));

        assertEquals("Missing /config/no-such-file.yaml", e.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"- a\n- b\n", "just words", ""})
    void aFileThatIsNotABlockIsRefused(String text) {
        assertThrows(IllegalStateException.class, () -> EconomyYaml.section(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"a: 1\na: 2\n", "a: !!java.net.URL [\"http://localhost\"]\n"})
    void duplicateKeysAndJavaTypesAreRefused(String text) {
        assertThrows(RuntimeException.class, () -> EconomyYaml.section(text));
    }
}
