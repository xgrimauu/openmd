package dev.openmd.service;

import com.vladsch.flexmark.ext.autolink.AutolinkExtension;
import com.vladsch.flexmark.ext.gfm.strikethrough.StrikethroughExtension;
import com.vladsch.flexmark.ext.tables.TablesExtension;
import com.vladsch.flexmark.ext.gfm.tasklist.TaskListExtension;
import com.vladsch.flexmark.ext.typographic.TypographicExtension;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.data.MutableDataSet;
import dev.openmd.model.ThemeBundle;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class MarkdownRenderer {

    private final Parser parser;
    private final HtmlRenderer renderer;
    private final HtmlDocumentBuilder htmlDocumentBuilder;
    private final ThemeConfigService themeConfigService;

    public MarkdownRenderer(HtmlDocumentBuilder htmlDocumentBuilder, ThemeConfigService themeConfigService) {
        this.htmlDocumentBuilder = htmlDocumentBuilder;
        this.themeConfigService = themeConfigService;

        MutableDataSet options = new MutableDataSet();
        options.set(Parser.EXTENSIONS, List.of(
            AutolinkExtension.create(),
            StrikethroughExtension.create(),
            TablesExtension.create(),
            TaskListExtension.create(),
            TypographicExtension.create()
        ));
        options.set(HtmlRenderer.GENERATE_HEADER_ID, true);
        options.set(HtmlRenderer.SUPPRESS_HTML, true);

        this.parser = Parser.builder(options).build();
        this.renderer = HtmlRenderer.builder(options).build();
    }

    public String render(String markdown, String sourceName) {
        Node document = parser.parse(markdown);
        String htmlBody = renderer.render(document);
        ThemeBundle themeBundle = themeConfigService.loadThemeBundle();
        return htmlDocumentBuilder.buildDocument(htmlBody, sourceName, themeBundle);
    }
}
