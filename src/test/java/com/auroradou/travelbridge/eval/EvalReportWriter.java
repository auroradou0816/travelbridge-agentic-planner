package com.auroradou.travelbridge.eval;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

public final class EvalReportWriter {

    private static final Path REPORT = Path.of("target", "eval-report.md");

    private EvalReportWriter() {
    }

    public static synchronized void appendSection(String title, String markdownBody) {
        try {
            Files.createDirectories(REPORT.getParent());
            if (Files.notExists(REPORT)) {
                Files.writeString(REPORT, "# Eval Report\n\nGenerated at " + Instant.now() + "\n\n",
                    StandardOpenOption.CREATE);
            }
            Files.writeString(REPORT, "## " + title + "\n\n" + markdownBody.strip() + "\n\n",
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to write eval report", ex);
        }
    }
}
