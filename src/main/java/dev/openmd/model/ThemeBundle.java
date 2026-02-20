package dev.openmd.model;

import java.util.Map;

public record ThemeBundle(
    String selectedTheme,
    Map<String, ThemePalette> themes
) {
}
