package dev.openmd;

import dev.openmd.command.OpenMdCommand;
import io.micronaut.configuration.picocli.PicocliRunner;

public final class OpenMdApplication {

    private OpenMdApplication() {
    }

    public static void main(String[] args) {
        int exitCode = PicocliRunner.execute(OpenMdCommand.class, args);
        System.exit(exitCode);
    }
}
