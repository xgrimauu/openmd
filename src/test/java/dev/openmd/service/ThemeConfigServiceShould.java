package dev.openmd.service;

import dev.openmd.model.ThemeBundle;
import dev.openmd.model.ThemePalette;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ThemeConfigServiceShould {

    @TempDir
    Path tempDir;

    @Test
    void createDefaultConfigAndThemesWhenMissing() {
        Path configRoot = tempDir.resolve(".config").resolve("openmd");
        ThemeConfigService service = new ThemeConfigService(configRoot);

        ThemeBundle bundle = service.loadThemeBundle();

        assertThat(configRoot.resolve("config.json")).exists();
        assertThat(configRoot.resolve("themes").resolve("dark.json")).exists();
        assertThat(configRoot.resolve("themes").resolve("white.json")).exists();
        assertThat(bundle.selectedTheme()).isEqualTo("dark");
        assertThat(bundle.themes()).containsKeys("dark", "white");
    }

    @Test
    void fallBackToDarkWhenConfiguredThemeDoesNotExist() throws Exception {
        Path configRoot = tempDir.resolve(".config").resolve("openmd");
        Files.createDirectories(configRoot);
        Files.writeString(configRoot.resolve("config.json"), """
            {
              "selectedTheme": "missing-theme"
            }
            """);

        ThemeConfigService service = new ThemeConfigService(configRoot);

        ThemeBundle bundle = service.loadThemeBundle();

        assertThat(bundle.selectedTheme()).isEqualTo("dark");
    }

    @Test
    void loadCustomThemeAndMergeMissingColorsFromDarkDefaults() throws Exception {
        Path configRoot = tempDir.resolve(".config").resolve("openmd");
        Path themesDirectory = configRoot.resolve("themes");
        Files.createDirectories(themesDirectory);

        Files.writeString(configRoot.resolve("config.json"), """
            {
              "selectedTheme": "sunrise"
            }
            """);

        Files.writeString(themesDirectory.resolve("sunrise.json"), """
            {
              "label": "Sunrise",
              "highlightStylesheet": "https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.11.1/styles/atom-one-light.min.css",
              "colors": {
                "bg-0": "#fff7ed",
                "--accent": "#c2410c"
              }
            }
            """);

        ThemeConfigService service = new ThemeConfigService(configRoot);

        ThemeBundle bundle = service.loadThemeBundle();
        ThemePalette sunrise = bundle.themes().get("sunrise");

        assertThat(bundle.selectedTheme()).isEqualTo("sunrise");
        assertThat(sunrise).isNotNull();
        assertThat(sunrise.label()).isEqualTo("Sunrise");
        assertThat(sunrise.highlightStylesheet()).contains("atom-one-light.min.css");
        assertThat(sunrise.colors().get("bg-0")).isEqualTo("#fff7ed");
        assertThat(sunrise.colors().get("accent")).isEqualTo("#c2410c");
        assertThat(sunrise.colors()).containsKey("line");
    }
}
