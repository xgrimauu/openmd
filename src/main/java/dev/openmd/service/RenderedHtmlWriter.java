package dev.openmd.service;

import jakarta.inject.Singleton;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Singleton
public class RenderedHtmlWriter {

    public Path write(String html) throws IOException {
        Path outputFile = Files.createTempFile("openmd-", ".html");
        Files.writeString(outputFile, html, StandardCharsets.UTF_8);
        return outputFile;
    }
}
