package dev.openmd.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.openmd.model.ThemeBundle;
import dev.openmd.model.ThemePalette;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@Singleton
public class ThemeConfigService {

    private static final String DARK_THEME_KEY = "dark";
    private static final String WHITE_THEME_KEY = "white";

    private static final ThemePalette BUILT_IN_DARK_THEME = createDarkTheme();
    private static final ThemePalette BUILT_IN_WHITE_THEME = createWhiteTheme();
    private static final Map<String, ThemePalette> BUILT_IN_THEMES = builtInThemes();

    private final Path configRoot;
    private final ObjectMapper objectMapper;

    @Inject
    public ThemeConfigService() {
        this(defaultConfigRoot(), createObjectMapper());
    }

    ThemeConfigService(Path configRoot) {
        this(configRoot, createObjectMapper());
    }

    ThemeConfigService(Path configRoot, ObjectMapper objectMapper) {
        this.configRoot = Objects.requireNonNull(configRoot, "configRoot");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    public ThemeBundle loadThemeBundle() {
        try {
            ensureDefaultFiles();
            Map<String, ThemePalette> themes = loadThemes();
            String selectedTheme = resolveSelectedTheme(readConfig(), themes);
            return new ThemeBundle(selectedTheme, themes);
        } catch (Exception ignored) {
            return new ThemeBundle(DARK_THEME_KEY, BUILT_IN_THEMES);
        }
    }

    private void ensureDefaultFiles() throws IOException {
        Files.createDirectories(themesDirectory());
        ensureDefaultConfigFile();
        ensureDefaultThemeFile(BUILT_IN_DARK_THEME);
        ensureDefaultThemeFile(BUILT_IN_WHITE_THEME);
    }

    private void ensureDefaultConfigFile() throws IOException {
        Path configFile = configFile();
        if (Files.exists(configFile)) {
            return;
        }

        String serialized = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(
            new ConfigPayload(DARK_THEME_KEY)
        ) + System.lineSeparator();
        writeFileIfMissing(configFile, serialized);
    }

    private void ensureDefaultThemeFile(ThemePalette palette) throws IOException {
        Path themeFile = themesDirectory().resolve(palette.key() + ".json");
        if (Files.exists(themeFile)) {
            return;
        }

        ThemePayload payload = new ThemePayload(palette.label(), palette.highlightStylesheet(), palette.colors());
        String serialized = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(payload)
            + System.lineSeparator();
        writeFileIfMissing(themeFile, serialized);
    }

    private void writeFileIfMissing(Path path, String content) throws IOException {
        try {
            Files.writeString(path, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (FileAlreadyExistsException ignored) {
        }
    }

    private ConfigPayload readConfig() {
        try {
            return objectMapper.readValue(configFile().toFile(), ConfigPayload.class);
        } catch (IOException ignored) {
            return new ConfigPayload(DARK_THEME_KEY);
        }
    }

    private Map<String, ThemePalette> loadThemes() throws IOException {
        LinkedHashMap<String, ThemePalette> loadedThemes = new LinkedHashMap<>();
        for (Path themeFile : listThemeFiles()) {
            String themeKey = fileNameWithoutExtension(themeFile).toLowerCase(Locale.ROOT);
            if (themeKey.isBlank()) {
                continue;
            }

            ThemePalette parsedTheme = parseTheme(themeKey, themeFile);
            if (parsedTheme != null) {
                loadedThemes.put(themeKey, parsedTheme);
            }
        }

        BUILT_IN_THEMES.forEach(loadedThemes::putIfAbsent);

        LinkedHashMap<String, ThemePalette> orderedThemes = new LinkedHashMap<>();
        putIfPresent(orderedThemes, loadedThemes, DARK_THEME_KEY);
        putIfPresent(orderedThemes, loadedThemes, WHITE_THEME_KEY);

        loadedThemes.entrySet().stream()
            .filter(entry -> !entry.getKey().equals(DARK_THEME_KEY) && !entry.getKey().equals(WHITE_THEME_KEY))
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> orderedThemes.put(entry.getKey(), entry.getValue()));

        return Collections.unmodifiableMap(orderedThemes);
    }

    private List<Path> listThemeFiles() throws IOException {
        try (Stream<Path> stream = Files.list(themesDirectory())) {
            return stream
                .filter(path -> Files.isRegularFile(path) && path.getFileName().toString().endsWith(".json"))
                .sorted()
                .toList();
        }
    }

    private ThemePalette parseTheme(String themeKey, Path themeFile) {
        try {
            ThemePayload payload = objectMapper.readValue(themeFile.toFile(), ThemePayload.class);
            return toThemePalette(themeKey, payload);
        } catch (IOException ignored) {
            if (themeKey.equals(DARK_THEME_KEY)) {
                return BUILT_IN_DARK_THEME;
            }
            if (themeKey.equals(WHITE_THEME_KEY)) {
                return BUILT_IN_WHITE_THEME;
            }
            return null;
        }
    }

    private ThemePalette toThemePalette(String themeKey, ThemePayload payload) {
        ThemePalette baseTheme = BUILT_IN_THEMES.getOrDefault(themeKey, BUILT_IN_DARK_THEME);
        LinkedHashMap<String, String> mergedColors = new LinkedHashMap<>(baseTheme.colors());
        if (payload.colors() != null) {
            payload.colors().forEach((colorKey, colorValue) -> {
                String normalizedKey = normalizeColorKey(colorKey);
                if (!normalizedKey.isBlank() && colorValue != null && !colorValue.isBlank()) {
                    mergedColors.put(normalizedKey, colorValue.trim());
                }
            });
        }

        String label = isBlank(payload.label()) ? defaultLabel(themeKey) : payload.label().trim();
        String highlightStylesheet = isBlank(payload.highlightStylesheet())
            ? baseTheme.highlightStylesheet()
            : payload.highlightStylesheet().trim();

        return new ThemePalette(
            themeKey,
            label,
            highlightStylesheet,
            Collections.unmodifiableMap(mergedColors)
        );
    }

    private String resolveSelectedTheme(ConfigPayload configPayload, Map<String, ThemePalette> themes) {
        String configuredTheme = normalizeThemeKey(configPayload.selectedTheme());
        if (themes.containsKey(configuredTheme)) {
            return configuredTheme;
        }
        if (themes.containsKey(DARK_THEME_KEY)) {
            return DARK_THEME_KEY;
        }
        return themes.keySet().stream().findFirst().orElse(DARK_THEME_KEY);
    }

    private static String fileNameWithoutExtension(Path file) {
        String fileName = file.getFileName().toString();
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot <= 0) {
            return fileName;
        }
        return fileName.substring(0, lastDot);
    }

    private static String normalizeColorKey(String colorKey) {
        if (colorKey == null) {
            return "";
        }
        String normalized = colorKey.trim();
        if (normalized.startsWith("--")) {
            normalized = normalized.substring(2);
        }
        return normalized;
    }

    private static String normalizeThemeKey(String themeKey) {
        if (themeKey == null) {
            return "";
        }
        return themeKey.trim().toLowerCase(Locale.ROOT);
    }

    private static String defaultLabel(String themeKey) {
        if (themeKey == null || themeKey.isBlank()) {
            return "Theme";
        }
        return themeKey.substring(0, 1).toUpperCase(Locale.ROOT) + themeKey.substring(1);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static void putIfPresent(Map<String, ThemePalette> target, Map<String, ThemePalette> source, String key) {
        ThemePalette palette = source.get(key);
        if (palette != null) {
            target.put(key, palette);
        }
    }

    private static Path defaultConfigRoot() {
        return Path.of(System.getProperty("user.home"), ".config", "openmd");
    }

    private Path themesDirectory() {
        return configRoot.resolve("themes");
    }

    private Path configFile() {
        return configRoot.resolve("config.json");
    }

    private static ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }

    private static Map<String, ThemePalette> builtInThemes() {
        LinkedHashMap<String, ThemePalette> themes = new LinkedHashMap<>();
        themes.put(BUILT_IN_DARK_THEME.key(), BUILT_IN_DARK_THEME);
        themes.put(BUILT_IN_WHITE_THEME.key(), BUILT_IN_WHITE_THEME);
        return Collections.unmodifiableMap(themes);
    }

    private static ThemePalette createDarkTheme() {
        LinkedHashMap<String, String> colors = new LinkedHashMap<>();
        colors.put("bg-0", "#070d18");
        colors.put("bg-1", "#0d1628");
        colors.put("bg-2", "#1a1830");
        colors.put("panel", "#0f1b2d");
        colors.put("ink", "#e7edf9");
        colors.put("muted", "#95a4bf");
        colors.put("line", "#2b3d59");
        colors.put("accent", "#53b4ff");
        colors.put("accent-soft", "#78ffd2");
        colors.put("glow-a", "rgba(83, 180, 255, 0.14)");
        colors.put("glow-b", "rgba(120, 255, 210, 0.09)");
        colors.put("glow-c", "rgba(111, 110, 255, 0.12)");
        colors.put("shadow", "rgba(2, 7, 17, 0.42)");
        colors.put("header-start", "rgba(21, 35, 56, 0.98)");
        colors.put("header-end", "rgba(15, 27, 45, 0.98)");
        colors.put("title", "#f2f7ff");
        colors.put("content-start", "rgba(15, 27, 45, 1)");
        colors.put("content-end", "rgba(12, 23, 40, 1)");
        colors.put("body-text", "#dce6f8");
        colors.put("heading", "#f4f8ff");
        colors.put("paragraph", "#d6e1f4");
        colors.put("link-underline", "rgba(83, 180, 255, 0.5)");
        colors.put("inline-code-text", "#d6eaff");
        colors.put("inline-code-bg", "#17263e");
        colors.put("inline-code-border", "#2d4262");
        colors.put("pre-bg", "#0a1424");
        colors.put("pre-border", "#2d4161");
        colors.put("blockquote-border", "#3f93cc");
        colors.put("blockquote-text", "#b8d4f2");
        colors.put("blockquote-bg", "#15253d");
        colors.put("table-bg", "#132238");
        colors.put("table-head-bg", "#1c2f4a");
        colors.put("table-cell", "#d4e1f4");

        return new ThemePalette(
            DARK_THEME_KEY,
            "Dark",
            "https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.11.1/styles/github-dark.min.css",
            Collections.unmodifiableMap(colors)
        );
    }

    private static ThemePalette createWhiteTheme() {
        LinkedHashMap<String, String> colors = new LinkedHashMap<>();
        colors.put("bg-0", "#f8fafc");
        colors.put("bg-1", "#eef2f7");
        colors.put("bg-2", "#e2e8f0");
        colors.put("panel", "#ffffff");
        colors.put("ink", "#1f2a37");
        colors.put("muted", "#5f6b7a");
        colors.put("line", "#d8e0ea");
        colors.put("accent", "#0b6bcb");
        colors.put("accent-soft", "#00539f");
        colors.put("glow-a", "rgba(32, 125, 196, 0.14)");
        colors.put("glow-b", "rgba(59, 130, 246, 0.08)");
        colors.put("glow-c", "rgba(148, 163, 184, 0.1)");
        colors.put("shadow", "rgba(14, 24, 39, 0.12)");
        colors.put("header-start", "rgba(250, 252, 255, 0.96)");
        colors.put("header-end", "rgba(240, 245, 251, 0.98)");
        colors.put("title", "#152238");
        colors.put("content-start", "rgba(255, 255, 255, 1)");
        colors.put("content-end", "rgba(248, 251, 255, 1)");
        colors.put("body-text", "#243041");
        colors.put("heading", "#101a2d");
        colors.put("paragraph", "#283548");
        colors.put("link-underline", "rgba(11, 107, 203, 0.35)");
        colors.put("inline-code-text", "#143e73");
        colors.put("inline-code-bg", "#edf4ff");
        colors.put("inline-code-border", "#c8d9ee");
        colors.put("pre-bg", "#f4f8fd");
        colors.put("pre-border", "#cedbeb");
        colors.put("blockquote-border", "#4a8ac5");
        colors.put("blockquote-text", "#36536f");
        colors.put("blockquote-bg", "#edf4fc");
        colors.put("table-bg", "#fdfefe");
        colors.put("table-head-bg", "#edf3fb");
        colors.put("table-cell", "#2a3a4f");

        return new ThemePalette(
            WHITE_THEME_KEY,
            "White",
            "https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.11.1/styles/github.min.css",
            Collections.unmodifiableMap(colors)
        );
    }

    private record ConfigPayload(String selectedTheme) {
    }

    private record ThemePayload(String label, String highlightStylesheet, Map<String, String> colors) {
    }
}
