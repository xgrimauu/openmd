package dev.openmd.command;

import dev.openmd.model.MarkdownSource;
import dev.openmd.service.BrowserLauncher;
import dev.openmd.service.MarkdownInputResolver;
import dev.openmd.service.MarkdownRenderer;
import dev.openmd.service.RenderedHtmlWriter;
import jakarta.inject.Inject;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

@Command(
    name = "openmd",
    description = "Render markdown as HTML and open it in your browser",
    mixinStandardHelpOptions = true,
    version = "0.1.0"
)
public class OpenMdCommand implements Callable<Integer> {

    @Option(names = {"-f", "--file"}, description = "Markdown file path")
    private String filePath;

    @Inject
    MarkdownInputResolver markdownInputResolver;

    @Inject
    MarkdownRenderer markdownRenderer;

    @Inject
    RenderedHtmlWriter renderedHtmlWriter;

    @Inject
    BrowserLauncher browserLauncher;

    @Override
    public Integer call() {
        try {
            MarkdownSource markdownSource = markdownInputResolver.resolve(filePath, System.in, System.console() != null);
            String html = markdownRenderer.render(markdownSource.markdown(), markdownSource.sourceName());
            Path renderedHtml = renderedHtmlWriter.write(html);
            browserLauncher.open(renderedHtml);
            System.out.println("Rendered " + markdownSource.sourceName() + " -> " + renderedHtml);
            return 0;
        } catch (IllegalArgumentException exception) {
            System.err.println("openmd: " + exception.getMessage());
            return 2;
        } catch (Exception exception) {
            System.err.println("openmd: failed to render markdown: " + exception.getMessage());
            return 1;
        }
    }
}
