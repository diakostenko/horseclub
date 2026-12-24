package ru.sfedu.horseclub.cli;

public class CliUsageException extends IllegalArgumentException {
    public CliUsageException(String message) {
        super(message);
    }

    public CliUsageException(String message, Throwable cause) {
        super(message, cause);
    }
}
