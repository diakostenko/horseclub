package ru.sfedu.horseclub.cli;

import java.nio.file.Path;

public final class CliCommand {
    private final CliProvider provider;
    private final String entity;
    private final CliOperation operation;
    private final Long id;
    private final Path jsonFile;

    CliCommand(CliProvider provider, String entity, CliOperation operation, Long id, Path jsonFile) {
        this.provider = provider;
        this.entity = entity;
        this.operation = operation;
        this.id = id;
        this.jsonFile = jsonFile;
    }

    public CliProvider getProvider() {
        return provider;
    }

    public String getEntity() {
        return entity;
    }

    public CliOperation getOperation() {
        return operation;
    }

    public Long getId() {
        return id;
    }

    public Path getJsonFile() {
        return jsonFile;
    }
}
