package dev.openmd.service;

import dev.openmd.model.MarkdownSource;
import jakarta.inject.Singleton;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Singleton
public class MarkdownInputResolver {

    public MarkdownSource resolve(String fileOption, InputStream stdin, boolean interactiveSession) throws IOException {
        if (fileOption != null && !fileOption.isBlank()) {
            return readFromFile(fileOption);
        }

        if (interactiveSession) {
            throw new IllegalArgumentException("No markdown input detected. Use -f/--file or pipe markdown via stdin.");
        }

        String markdown = new String(stdin.readAllBytes(), StandardCharsets.UTF_8);
        if (markdown.isBlank()) {
            throw new IllegalArgumentException("Stdin is empty. Pipe markdown content or pass -f/--file.");
        }
        return new MarkdownSource(markdown, "stdin");
    }

    private MarkdownSource readFromFile(String fileOption) throws IOException {
        Path path = expandHome(fileOption).toAbsolutePath().normalize();

        if (!Files.exists(path)) {
            throw new IllegalArgumentException("Markdown file not found: " + path);
        }

        if (!Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Expected a markdown file path: " + path);
        }

        String markdown = Files.readString(path, StandardCharsets.UTF_8);
        if (markdown.isBlank()) {
            throw new IllegalArgumentException("Markdown file is empty: " + path);
        }

        return new MarkdownSource(markdown, path.getFileName().toString());
    }

    Path expandHome(String fileOption) {
        if (fileOption.equals("~")) {
            return Path.of(System.getProperty("user.home"));
        }
        if (fileOption.startsWith("~/")) {
            return Path.of(System.getProperty("user.home"), fileOption.substring(2));
        }
        return Path.of(fileOption);
    }
}
