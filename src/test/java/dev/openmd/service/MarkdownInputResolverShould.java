package dev.openmd.service;

import dev.openmd.model.MarkdownSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarkdownInputResolverShould {

    private final MarkdownInputResolver resolver = new MarkdownInputResolver();

    @TempDir
    Path tempDir;

    @Test
    void readMarkdownFromFileOption() throws Exception {
        Path markdownFile = tempDir.resolve("example.md");
        Files.writeString(markdownFile, "# Hello from file\n\nBody");

        MarkdownSource source = resolver.resolve(markdownFile.toString(), new ByteArrayInputStream(new byte[0]), true);

        assertThat(source.sourceName()).isEqualTo("example.md");
        assertThat(source.markdown()).contains("Hello from file");
    }

    @Test
    void readMarkdownFromStdin() throws Exception {
        ByteArrayInputStream stdin = new ByteArrayInputStream("# Hello from stdin".getBytes());

        MarkdownSource source = resolver.resolve(null, stdin, false);

        assertThat(source.sourceName()).isEqualTo("stdin");
        assertThat(source.markdown()).contains("Hello from stdin");
    }

    @Test
    void failWhenInteractiveSessionHasNoFileOrStdin() {
        assertThatThrownBy(() -> resolver.resolve(null, new ByteArrayInputStream(new byte[0]), true))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("No markdown input detected");
    }

    @Test
    void failWhenStdinIsEmpty() {
        assertThatThrownBy(() -> resolver.resolve(null, new ByteArrayInputStream(new byte[0]), false))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Stdin is empty");
    }

    @Test
    void expandTildeToUserHome() {
        Path expanded = resolver.expandHome("~/notes/test.md");

        assertThat(expanded.toString())
            .startsWith(System.getProperty("user.home"))
            .endsWith("notes/test.md");
    }
}
