package ru.sfedu.horseclub.cli;

import ru.sfedu.horseclub.model.LongIdentifiable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CliCommand {
    private final CliProvider provider;
    private final String entity;
    private final CliOperation operation;
    private final Long id;
    private final Path jsonFile;
    private final List<String> arguments;
    private final LongIdentifiable inputEntity;

    CliCommand(CliProvider provider, String entity, CliOperation operation, Long id, Path jsonFile,
               List<String> arguments) {
        this(provider, entity, operation, id, jsonFile, arguments, null);
    }

    CliCommand(CliProvider provider, String entity, CliOperation operation, Long id, Path jsonFile,
               List<String> arguments, LongIdentifiable inputEntity) {
        this.provider = provider;
        this.entity = entity;
        this.operation = operation;
        this.id = id;
        this.jsonFile = jsonFile;
        this.arguments = Collections.unmodifiableList(new ArrayList<>(arguments));
        this.inputEntity = inputEntity;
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

    public List<String> getArguments() {
        return arguments;
    }

    public LongIdentifiable getInputEntity() {
        return inputEntity;
    }
}
