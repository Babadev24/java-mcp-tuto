package dev.ndione.mcpstdio.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Sandboxed file access: every file the tools read or write lives in one of the sub-folders
 * of the workspace directory ({@code mcp.stdio.workdir}). File names are restricted to a safe
 * character set, so a tool call can never escape the workspace (no "..", no separators).
 */
@Component
public class WorkspaceFiles {

    static final String REPORTS = "reports";
    static final String EXPORTS = "exports";
    static final String IMPORTS = "imports";

    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,99}");

    private final Path root;

    public WorkspaceFiles(@Value("${mcp.stdio.workdir:./workspace}") String workdir) {
        this.root = Path.of(workdir).toAbsolutePath().normalize();
    }

    Path resolve(String folder, String fileName) {
        if (fileName == null || !SAFE_NAME.matcher(fileName).matches()) {
            throw new IllegalArgumentException(
                    "Invalid file name '" + fileName + "': use letters, digits, '.', '_' or '-' only");
        }
        return root.resolve(folder).resolve(fileName).normalize();
    }

    Path write(String folder, String fileName, String content) {
        Path file = resolve(folder, fileName);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, content, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + file, e);
        }
    }

    List<String> readLines(String folder, String fileName) {
        Path file = resolve(folder, fileName);
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("File not found in " + folder + "/: " + fileName);
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }

    List<String> list(String folder) {
        Path dir = root.resolve(folder);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot list " + dir, e);
        }
    }

    Path root() {
        return root;
    }
}
