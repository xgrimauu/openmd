package dev.openmd.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class MarkdownRendererShould {

    @TempDir
    Path tempDir;

    @Test
    void renderFullHtmlWithMarkdownFeaturesThemeSelectorAndHighlightAssets() {
        ThemeConfigService themeConfigService = new ThemeConfigService(tempDir.resolve(".config").resolve("openmd"));
        MarkdownRenderer renderer = new MarkdownRenderer(new HtmlDocumentBuilder(), themeConfigService);

        String markdown = """
            # Beautiful Title

            A paragraph with `inline code` and a [link](https://example.com).

            | Brand | Model |
            | --- | --- |
            | Tesla | Model Y |

            ```java
            System.out.println("hello");
            ```
            """;

        String html = renderer.render(markdown, "demo.md");

        assertThat(html).contains("<!doctype html>");
        assertThat(html).contains("Beautiful Title");
        assertThat(html).contains("<table>");
        assertThat(html).contains("language-java");
        assertThat(html).contains("id=\"hljs-theme\"");
        assertThat(html).contains("github-dark.min.css");
        assertThat(html).contains("github.min.css");
        assertThat(html).contains("rel=\"icon\"");
        assertThat(html).contains("data:image/svg+xml;base64,");
        assertThat(html).doesNotContain("{{FAVICON}}");
        assertThat(html).contains("id=\"theme-select\"");
        assertThat(html).contains("openmd.selectedTheme");
        assertThat(html).contains("window.localStorage.setItem");
        assertThat(html).contains("const themes =");
        assertThat(html).contains("const configuredTheme = \"dark\"");
        assertThat(html).contains("window.addEventListener(\"keydown\"");
        assertThat(html).contains("scroll-behavior: smooth");
        assertThat(html).contains("const startSmoothScroll = function (delta)");
        assertThat(html).contains("const stopSmoothScroll = function ()");
        assertThat(html).contains("const setScrollTop = function (position)");
        assertThat(html).contains("window.requestAnimationFrame");
        assertThat(html).contains("window.cancelAnimationFrame");
        assertThat(html).contains("window.addEventListener(\"wheel\"");
        assertThat(html).contains("window.addEventListener(\"touchstart\"");
        assertThat(html).contains("if (key === \"j\")");
        assertThat(html).contains("if (key === \"k\")");
        assertThat(html).contains("openmd - demo.md");
    }
}
