package ru.sfedu.horseclub.api.file;

import ru.sfedu.horseclub.model.horses.Horse;

import java.nio.file.Path;

public class CsvFileCheckerTest extends FileCheckerTest {
    @Override
    protected FileCrudRepository<Horse> createRepository(Path directory) {
        return new CsvCrudRepository<>(directory, Horse.class);
    }
}