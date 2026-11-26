package com.codenest.eventstream.cli;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Parsed and validated command-line arguments. */
public final class CliOptions {

    public static final String USAGE =
            "Usage: java -jar analyzer.jar --file <events.txt> [--outdir <directory>]";

    private final Path file;
    private final Path outputDirectory;

    private CliOptions(Path file, Path outputDirectory) {
        this.file = file;
        this.outputDirectory = outputDirectory;
    }

    public Path file() {
        return file;
    }

    public Path outputDirectory() {
        return outputDirectory;
    }

    /**
     * Parses {@code --file} (required) and {@code --outdir} (optional, defaults to the
     * current directory).
     *
     * @throws CliException on unknown flags, missing values, a missing {@code --file}, or a
     *                      file that does not exist or is not readable
     */
    public static CliOptions parse(String[] args) throws CliException {
        String fileValue = null;
        String outdirValue = null;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--file", "--outdir" -> {
                    if (i + 1 >= args.length) {
                        throw new CliException("Missing value for " + arg + ".\n" + USAGE);
                    }
                    String value = args[++i];
                    if (arg.equals("--file")) {
                        fileValue = value;
                    } else {
                        outdirValue = value;
                    }
                }
                case "--help", "-h" -> throw new CliException(USAGE);
                default -> throw new CliException("Unknown argument: " + arg + "\n" + USAGE);
            }
        }

        if (fileValue == null || fileValue.isBlank()) {
            throw new CliException("Missing required argument --file.\n" + USAGE);
        }

        Path file = toPath(fileValue, "--file");
        if (!Files.exists(file)) {
            throw new CliException("Input file does not exist: " + file);
        }
        if (Files.isDirectory(file)) {
            throw new CliException("Input file is a directory, not a file: " + file);
        }
        if (!Files.isReadable(file)) {
            throw new CliException("Input file is not readable: " + file);
        }

        Path outdir = outdirValue == null || outdirValue.isBlank()
                ? Paths.get("")
                : toPath(outdirValue, "--outdir");
        return new CliOptions(file, outdir.toAbsolutePath().normalize());
    }

    private static Path toPath(String value, String flag) throws CliException {
        try {
            return Paths.get(value);
        } catch (InvalidPathException e) {
            throw new CliException("Invalid path for " + flag + ": " + value);
        }
    }
}
