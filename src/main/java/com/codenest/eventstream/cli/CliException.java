package com.codenest.eventstream.cli;

/** A usage or input problem that should end the run with a clear message and exit code 2. */
public class CliException extends Exception {

    private static final long serialVersionUID = 1L;

    public CliException(String message) {
        super(message);
    }

    public CliException(String message, Throwable cause) {
        super(message, cause);
    }
}
