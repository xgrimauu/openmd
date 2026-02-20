package dev.openmd.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.openmd.model.ThemeBundle;
import dev.openmd.model.ThemePalette;
import jakarta.inject.Singleton;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Singleton
public class HtmlDocumentBuilder {

    private static final String DEFAULT_THEME_KEY = "dark";
    private static final String DEFAULT_HIGHLIGHT_STYLESHEET =
        "https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.11.1/styles/github-dark.min.css";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String FAVICON_SVG = """
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64">
          <defs>
            <linearGradient id="grad" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#4cc4ff"/>
              <stop offset="1" stop-color="#7dffd2"/>
            </linearGradient>
          </defs>
          <rect width="64" height="64" rx="14" fill="#091426"/>
          <path d="M17 13h22l11 11v24a8 8 0 0 1-8 8H17a8 8 0 0 1-8-8V21a8 8 0 0 1 8-8z" fill="none" stroke="url(#grad)" stroke-width="3.5"/>
          <path d="M39 13v11h11" fill="none" stroke="url(#grad)" stroke-width="3.5"/>
          <path d="M19 40l5-7 5 7 5-7 5 7 5-7" fill="none" stroke="#e8f3ff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
        """;

    private static final String FAVICON_DATA_URI = toDataUri(FAVICON_SVG);

    private static final String HTML_TEMPLATE = """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width, initial-scale=1">
          <title>{{TITLE}}</title>
          <link rel="icon" type="image/svg+xml" href="{{FAVICON}}">
          <link rel="preconnect" href="https://fonts.googleapis.com">
          <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
          <link href="https://fonts.googleapis.com/css2?family=Newsreader:opsz,wght@6..72,400;6..72,700&family=Public+Sans:wght@400;500;700&family=JetBrains+Mono:wght@400;600&display=swap" rel="stylesheet">
          <link id="hljs-theme" rel="stylesheet" href="{{INITIAL_HIGHLIGHT_STYLESHEET}}">
          <script defer src="https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.11.1/highlight.min.js"></script>
          <style>
            :root {
{{THEME_CSS_VARIABLES}}
            }

            html {
              scroll-behavior: smooth;
            }

            @media (prefers-reduced-motion: reduce) {
              html {
                scroll-behavior: auto;
              }
            }

            * {
              box-sizing: border-box;
            }

            body {
              margin: 0;
              min-height: 100vh;
              font-family: "Public Sans", "Avenir Next", "Segoe UI", sans-serif;
              color: var(--ink);
              background:
                radial-gradient(circle at 12% 12%, var(--glow-a), transparent 34%),
                radial-gradient(circle at 92% 14%, var(--glow-b), transparent 32%),
                radial-gradient(circle at 74% 88%, var(--glow-c), transparent 36%),
                linear-gradient(145deg, var(--bg-0), var(--bg-1) 52%, var(--bg-2));
              padding: 30px 20px;
            }

            .frame {
              max-width: 1240px;
              width: min(1240px, 96vw);
              margin: 0 auto;
              border: 1px solid var(--line);
              border-radius: 20px;
              background: var(--panel);
              box-shadow: 0 28px 56px var(--shadow);
              overflow: hidden;
              animation: frame-in 220ms ease-out;
            }

            .header {
              display: flex;
              justify-content: space-between;
              align-items: flex-start;
              gap: 16px;
              padding: 16px 24px;
              border-bottom: 1px solid var(--line);
              background: linear-gradient(180deg, var(--header-start), var(--header-end));
            }

            .header-meta {
              min-width: 0;
            }

            .title {
              margin: 0;
              font-family: "Newsreader", Georgia, serif;
              font-size: 1.22rem;
              letter-spacing: 0.28px;
              color: var(--title);
            }

            .source {
              margin-top: 4px;
              color: var(--muted);
              font-size: 0.88rem;
              white-space: nowrap;
              overflow: hidden;
              text-overflow: ellipsis;
              max-width: min(74vw, 900px);
            }

            .theme-picker {
              display: inline-flex;
              align-items: center;
              gap: 8px;
              color: var(--muted);
              font-size: 0.76rem;
              font-weight: 700;
              letter-spacing: 0.08em;
              text-transform: uppercase;
            }

            .theme-select {
              font: inherit;
              color: var(--ink);
              background: var(--panel);
              border: 1px solid var(--line);
              border-radius: 10px;
              padding: 6px 10px;
              min-width: 120px;
              cursor: pointer;
            }

            .content {
              padding: 40px 42px 44px;
              background: linear-gradient(180deg, var(--content-start), var(--content-end));
            }

            .markdown-body {
              font-size: 1.06rem;
              line-height: 1.8;
              color: var(--body-text);
            }

            .markdown-body > *:first-child {
              margin-top: 0;
            }

            .markdown-body > *:last-child {
              margin-bottom: 0;
            }

            .markdown-body h1,
            .markdown-body h2,
            .markdown-body h3,
            .markdown-body h4 {
              font-family: "Newsreader", Georgia, serif;
              margin-top: 1.7em;
              margin-bottom: 0.5em;
              line-height: 1.25;
              color: var(--heading);
            }

            .markdown-body h1 {
              font-size: 2.15rem;
              margin-top: 0.4em;
            }

            .markdown-body h2 {
              font-size: 1.65rem;
              border-bottom: 1px solid var(--line);
              padding-bottom: 0.28em;
            }

            .markdown-body p {
              color: var(--paragraph);
            }

            .markdown-body p,
            .markdown-body ul,
            .markdown-body ol,
            .markdown-body blockquote,
            .markdown-body table,
            .markdown-body pre {
              margin: 0.95em 0;
            }

            .markdown-body a {
              color: var(--accent);
              text-decoration-thickness: 2px;
              text-underline-offset: 3px;
              text-decoration-color: var(--link-underline);
            }

            .markdown-body a:hover {
              color: var(--accent-soft);
            }

            .markdown-body code {
              font-family: "JetBrains Mono", "Menlo", monospace;
              font-size: 0.9em;
              color: var(--inline-code-text);
              background: var(--inline-code-bg);
              border: 1px solid var(--inline-code-border);
              border-radius: 6px;
              padding: 0.08em 0.38em;
            }

            .markdown-body pre {
              background: var(--pre-bg);
              border: 1px solid var(--pre-border);
              border-radius: 12px;
              padding: 16px;
              overflow-x: auto;
            }

            .markdown-body pre code {
              background: transparent;
              border: 0;
              padding: 0;
              font-size: 0.9rem;
            }

            .markdown-body blockquote {
              margin-left: 0;
              padding: 6px 16px;
              border-left: 4px solid var(--blockquote-border);
              color: var(--blockquote-text);
              background: var(--blockquote-bg);
              border-radius: 0 10px 10px 0;
            }

            .markdown-body hr {
              border: 0;
              border-top: 1px solid var(--line);
              margin: 2.2em 0;
            }

            .markdown-body table {
              width: 100%;
              border-collapse: collapse;
              font-size: 0.98rem;
              border: 1px solid var(--line);
              border-radius: 10px;
              overflow: hidden;
              background: var(--table-bg);
            }

            .markdown-body thead {
              background: var(--table-head-bg);
            }

            .markdown-body th,
            .markdown-body td {
              border-bottom: 1px solid var(--line);
              padding: 10px 12px;
              text-align: left;
            }

            .markdown-body td {
              color: var(--table-cell);
            }

            .markdown-body tr:last-child td {
              border-bottom: 0;
            }

            @keyframes frame-in {
              from {
                opacity: 0;
                transform: translateY(6px);
              }
              to {
                opacity: 1;
                transform: translateY(0);
              }
            }

            @media (max-width: 760px) {
              body {
                padding: 16px 10px;
              }

              .header {
                flex-direction: column;
              }

              .source {
                max-width: 100%;
              }

              .theme-picker {
                align-self: flex-start;
              }

              .content {
                padding: 24px 18px 30px;
              }

              .markdown-body h1 {
                font-size: 1.8rem;
              }

              .markdown-body h2 {
                font-size: 1.45rem;
              }
            }
          </style>
        </head>
        <body>
          <main class="frame">
            <header class="header">
              <div class="header-meta">
                <h1 class="title">openmd</h1>
                <div class="source">{{SOURCE}}</div>
              </div>
              <label class="theme-picker" for="theme-select">
                Theme
                <select id="theme-select" class="theme-select" aria-label="Select theme">
                  {{THEME_OPTIONS}}
                </select>
              </label>
            </header>
            <section class="content">
              <article class="markdown-body">
              {{BODY}}
              </article>
            </section>
          </main>
          <script>
            window.addEventListener("DOMContentLoaded", function () {
              const themes = {{THEMES_JSON}};
              const configuredTheme = {{SELECTED_THEME_JSON}};
              const storageKey = "openmd.selectedTheme";
              const root = document.documentElement;
              const themeSelect = document.getElementById("theme-select");
              const highlightStylesheet = document.getElementById("hljs-theme");
              const availableThemeNames = Object.keys(themes);

              const resolveThemeName = function (candidate) {
                if (candidate && themes[candidate]) {
                  return candidate;
                }
                if (configuredTheme && themes[configuredTheme]) {
                  return configuredTheme;
                }
                if (themes.dark) {
                  return "dark";
                }
                return availableThemeNames[0];
              };

              const applyTheme = function (themeName, persistSelection) {
                const resolvedThemeName = resolveThemeName(themeName);
                if (!resolvedThemeName) {
                  return;
                }

                const theme = themes[resolvedThemeName];
                if (!theme) {
                  return;
                }

                Object.entries(theme.colors || {}).forEach(function (entry) {
                  root.style.setProperty("--" + entry[0], entry[1]);
                });

                if (highlightStylesheet && theme.highlightStylesheet) {
                  highlightStylesheet.href = theme.highlightStylesheet;
                }

                if (themeSelect) {
                  themeSelect.value = resolvedThemeName;
                }

                if (!persistSelection) {
                  return;
                }

                try {
                  window.localStorage.setItem(storageKey, resolvedThemeName);
                } catch (error) {
                }
              };

              let initialTheme = resolveThemeName(configuredTheme);
              try {
                const storedTheme = window.localStorage.getItem(storageKey);
                if (storedTheme) {
                  initialTheme = resolveThemeName(storedTheme);
                }
              } catch (error) {
                initialTheme = resolveThemeName(configuredTheme);
              }

              applyTheme(initialTheme, false);

              if (themeSelect) {
                themeSelect.addEventListener("change", function (event) {
                  applyTheme(event.target.value, true);
                });
              }

              if (window.hljs) {
                window.hljs.highlightAll();
              }

              const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
              let targetScrollPosition = window.scrollY;
              let scrollAnimationHandle = null;

              const maxScrollTop = function () {
                return Math.max(0, document.documentElement.scrollHeight - window.innerHeight);
              };

              const setScrollTop = function (position) {
                const clampedPosition = Math.min(maxScrollTop(), Math.max(0, position));
                document.documentElement.scrollTop = clampedPosition;
                if (document.body) {
                  document.body.scrollTop = clampedPosition;
                }
              };

              const normalizeScrollStep = function (event) {
                const viewportStep = Math.round(window.innerHeight * 0.085);
                if (event.shiftKey) {
                  return Math.max(140, viewportStep * 2);
                }
                return Math.max(68, viewportStep);
              };

              const startSmoothScroll = function (delta) {
                const nextTarget = Math.min(maxScrollTop(), Math.max(0, targetScrollPosition + delta));
                targetScrollPosition = nextTarget;

                if (prefersReducedMotion) {
                  setScrollTop(targetScrollPosition);
                  return;
                }

                if (scrollAnimationHandle !== null) {
                  return;
                }

                const tick = function () {
                  const current = window.scrollY;
                  const distance = targetScrollPosition - current;

                  if (Math.abs(distance) <= 1) {
                    setScrollTop(targetScrollPosition);
                    scrollAnimationHandle = null;
                    return;
                  }

                  const rawIncrement = distance * 0.24;
                  const increment = Math.sign(distance) * Math.max(1, Math.abs(rawIncrement));
                  const nextScrollTop = current + increment;

                  if ((distance > 0 && nextScrollTop >= targetScrollPosition)
                    || (distance < 0 && nextScrollTop <= targetScrollPosition)) {
                    setScrollTop(targetScrollPosition);
                    scrollAnimationHandle = null;
                    return;
                  }

                  setScrollTop(nextScrollTop);
                  scrollAnimationHandle = window.requestAnimationFrame(tick);
                };

                scrollAnimationHandle = window.requestAnimationFrame(tick);
              };

              const stopSmoothScroll = function () {
                if (scrollAnimationHandle === null) {
                  return;
                }

                targetScrollPosition = window.scrollY;
                window.cancelAnimationFrame(scrollAnimationHandle);
                scrollAnimationHandle = null;
              };

              window.addEventListener("scroll", function () {
                if (scrollAnimationHandle === null) {
                  targetScrollPosition = window.scrollY;
                }
              }, { passive: true });

              window.addEventListener("wheel", stopSmoothScroll, { passive: true });
              window.addEventListener("touchstart", stopSmoothScroll, { passive: true });
              window.addEventListener("blur", stopSmoothScroll);
              document.addEventListener("visibilitychange", function () {
                if (document.hidden) {
                  stopSmoothScroll();
                }
              });

              window.addEventListener("keydown", function (event) {
                if (event.metaKey || event.ctrlKey || event.altKey) {
                  return;
                }

                const target = event.target;
                const tagName = target && target.tagName ? target.tagName.toLowerCase() : "";
                const isEditable = target && (
                  target.isContentEditable ||
                  tagName === "input" ||
                  tagName === "textarea" ||
                  tagName === "select"
                );

                if (isEditable) {
                  return;
                }

                const key = event.key.toLowerCase();

                if (key === "j") {
                  startSmoothScroll(normalizeScrollStep(event));
                  event.preventDefault();
                }

                if (key === "k") {
                  startSmoothScroll(-normalizeScrollStep(event));
                  event.preventDefault();
                }
              });
            });
          </script>
        </body>
        </html>
        """;

    public String buildDocument(String renderedMarkdown, String sourceName, ThemeBundle themeBundle) {
        ThemePalette selectedTheme = resolveSelectedTheme(themeBundle);

        return HTML_TEMPLATE
            .replace("{{TITLE}}", escapeHtml("openmd - " + sourceName))
            .replace("{{FAVICON}}", FAVICON_DATA_URI)
            .replace("{{SOURCE}}", escapeHtml(sourceName))
            .replace("{{INITIAL_HIGHLIGHT_STYLESHEET}}", escapeHtml(selectedTheme.highlightStylesheet()))
            .replace("{{THEME_CSS_VARIABLES}}", buildCssVariables(selectedTheme))
            .replace("{{THEME_OPTIONS}}", buildThemeOptions(themeBundle, selectedTheme.key()))
            .replace("{{THEMES_JSON}}", toJsonLiteral(themeBundle.themes()))
            .replace("{{SELECTED_THEME_JSON}}", toJsonLiteral(selectedTheme.key()))
            .replace("{{BODY}}", renderedMarkdown);
    }

    private ThemePalette resolveSelectedTheme(ThemeBundle themeBundle) {
        Map<String, ThemePalette> themes = themeBundle.themes();
        ThemePalette selected = themes.get(themeBundle.selectedTheme());
        if (selected != null) {
            return selected;
        }

        ThemePalette darkTheme = themes.get(DEFAULT_THEME_KEY);
        if (darkTheme != null) {
            return darkTheme;
        }

        return themes.values().stream()
            .findFirst()
            .orElseGet(this::fallbackTheme);
    }

    private ThemePalette fallbackTheme() {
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

        return new ThemePalette(DEFAULT_THEME_KEY, "Dark", DEFAULT_HIGHLIGHT_STYLESHEET, colors);
    }

    private String buildThemeOptions(ThemeBundle themeBundle, String selectedTheme) {
        return themeBundle.themes().values().stream()
            .map(theme -> {
                String selected = theme.key().equals(selectedTheme) ? " selected" : "";
                return "<option value=\"" + escapeHtml(theme.key()) + "\"" + selected + ">"
                    + escapeHtml(theme.label()) + "</option>";
            })
            .collect(Collectors.joining("\n                  "));
    }

    private String buildCssVariables(ThemePalette themePalette) {
        return themePalette.colors().entrySet().stream()
            .map(entry -> "              --" + escapeHtml(entry.getKey()) + ": " + escapeHtml(entry.getValue()) + ";")
            .collect(Collectors.joining("\n"));
    }

    private String toJsonLiteral(Object value) {
        try {
            String json = OBJECT_MAPPER.writeValueAsString(value);
            return json
                .replace("<", "\\u003c")
                .replace(">", "\\u003e")
                .replace("&", "\\u0026");
        } catch (JsonProcessingException exception) {
            return "{}";
        }
    }

    private static String toDataUri(String svg) {
        String encoded = Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        return "data:image/svg+xml;base64," + encoded;
    }

    private String escapeHtml(String value) {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }
}
