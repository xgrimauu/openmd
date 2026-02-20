package dev.openmd.model;

import java.util.Map;

public record ThemePalette(
    String key,
    String label,
    String highlightStylesheet,
    Map<String, String> colors
) {
}
