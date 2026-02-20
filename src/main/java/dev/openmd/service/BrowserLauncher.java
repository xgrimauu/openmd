package dev.openmd.service;

import jakarta.inject.Singleton;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Singleton
public class BrowserLauncher {

    public void open(Path htmlFile) throws IOException {
        IOException openError = tryOpenWithSystemCommand(htmlFile);
        if (openError != null) {
            throw new IOException("Could not launch browser automatically. Open this file manually: " + htmlFile, openError);
        }
    }

    private IOException tryOpenWithSystemCommand(Path htmlFile) {
        List<String> command = buildOpenCommand(htmlFile);
        if (command == null) {
            return new IOException("Unsupported operating system for browser command");
        }

        try {
            Process process = new ProcessBuilder(command).start();
            if (process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() != 0) {
                return new IOException("Browser command exited with code " + process.exitValue());
            }
            return null;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new IOException("Browser launch was interrupted", exception);
        } catch (IOException exception) {
            return exception;
        }
    }

    private List<String> buildOpenCommand(Path htmlFile) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("mac")) {
            return List.of("open", htmlFile.toString());
        }
        if (os.contains("win")) {
            return List.of("cmd", "/c", "start", "", htmlFile.toUri().toString());
        }
        if (os.contains("nix") || os.contains("nux") || os.contains("aix")) {
            return List.of("xdg-open", htmlFile.toString());
        }
        return null;
    }
}
